package astral_mekanism.patterns.datagen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import astral_mekanism.AstralMekanismDataGenerator;
import astral_mekanism.loottable.AstralMekanismBlockLoot;
import astral_mekanism.patterns.PatternAddon;
import astral_mekanism.patterns.registries.PatternMachines;
import astral_mekanism.registration.MachineRegistryObject;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.conditions.ConditionalOps;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.conditions.WithConditions;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

@EventBusSubscriber(modid = PatternAddon.MOD_ID)
public final class PatternDataGenerator {
    private PatternDataGenerator() {
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        if (!event.includeServer()) {
            return;
        }
        AstralMekanismDataGenerator.bootstrapConfigs();
        var generator = event.getGenerator();
        var output = generator.getPackOutput();
        var lookup = event.getLookupProvider();
        var companions = new LinkedHashMap<MachineRegistryObject<?, ?, ?, ?>, String>();
        PatternMachines.PATTERN_PROCESSORS.forEach((kind, machine) -> {
            if (kind.addonBase != null) {
                companions.put(machine, kind.addonBase.getNamespace());
            }
        });
        var core = PatternMachines.MACHINES.getAllMachines().stream().filter(machine -> !companions.containsKey(machine)).toList();
        generator.addProvider(true, new LootTableProvider(output, Set.of(),
                List.of(new LootTableProvider.SubProviderEntry(provider -> new PatternLoot(provider, core), LootContextParamSets.BLOCK)), lookup));
        generator.addProvider(true, new AddonLoot(output, lookup, companions));
        generator.addProvider(true, new PatternTags(output, lookup, event.getExistingFileHelper(), companions.keySet()));
        generator.addProvider(true, new PatternMachineRecipeProvider(output, lookup));
    }

    private static final class PatternLoot extends AstralMekanismBlockLoot {
        private final List<MachineRegistryObject<?, ?, ?, ?>> machines;

        private PatternLoot(HolderLookup.Provider lookup, List<MachineRegistryObject<?, ?, ?, ?>> machines) {
            super(lookup);
            this.machines = machines;
        }

        @Override
        protected void generate() {
            machines.forEach(this::createMachineDrop);
        }

        @Override
        protected Iterable<Block> getKnownBlocks() {
            return machines.stream().map(MachineRegistryObject::getBlock).toList();
        }
    }

    // The vanilla loot provider always writes unconditional tables. Encode the same machine
    // drops with NeoForge conditions so absent companion mods never leave dangling item IDs.
    private record AddonLoot(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup,
            Map<MachineRegistryObject<?, ?, ?, ?>, String> companions) implements DataProvider {
        @Override
        public CompletableFuture<?> run(CachedOutput cache) {
            var paths = output.createRegistryElementsPathProvider(Registries.LOOT_TABLE);
            var codec = ConditionalOps.createConditionalCodecWithConditions(LootTable.DIRECT_CODEC);
            return lookup.thenCompose(registries -> {
                var files = new ArrayList<CompletableFuture<?>>();
                var mods = companions.entrySet().stream().collect(Collectors.toMap(
                        entry -> entry.getKey().getBlock().getLootTable(), Map.Entry::getValue));
                new PatternLoot(registries, List.copyOf(companions.keySet())).generate((id, builder) -> {
                    var table = builder.setParamSet(LootContextParamSets.BLOCK).setRandomSequence(id.location()).build();
                    var conditional = new WithConditions<>(table, new ModLoadedCondition(mods.get(id)));
                    files.add(DataProvider.saveStable(cache, registries, codec, Optional.of(conditional), paths.json(id.location())));
                });
                return CompletableFuture.allOf(files.toArray(CompletableFuture[]::new));
            });
        }

        @Override
        public String getName() {
            return "Optional pattern machine loot tables";
        }
    }

    private static final class PatternTags extends BlockTagsProvider {
        private final Set<MachineRegistryObject<?, ?, ?, ?>> companions;

        private PatternTags(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup,
                ExistingFileHelper existingFiles, Set<MachineRegistryObject<?, ?, ?, ?>> companions) {
            super(output, lookup, PatternAddon.MOD_ID, existingFiles);
            this.companions = companions;
        }

        @Override
        protected void addTags(HolderLookup.Provider provider) {
            var pickaxe = tag(BlockTags.MINEABLE_WITH_PICKAXE);
            for (var machine : PatternMachines.MACHINES.getAllMachines()) {
                if (companions.contains(machine)) {
                    pickaxe.addOptional(machine.getId());
                } else {
                    pickaxe.add(machine.getBlock());
                }
            }
        }
    }
}
