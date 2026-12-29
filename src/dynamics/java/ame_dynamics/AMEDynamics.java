package ame_dynamics;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;

import com.jerry.mekextras.api.ExtraUpgrade;

import astral_mekanism.enums.AMEUpgrade;
import astral_mekanism.registration.MachineDeferredRegister;
import astral_mekanism.registration.MachineRegistryObject;
import mekanism.api.Upgrade;
import mekanism.api.math.MathUtils;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registration.impl.CreativeTabDeferredRegister;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

@Mod(AMEDynamics.MOD_ID)
public final class AMEDynamics {
    public static final String MOD_ID = "ame_dynamics";
    public static final MachineDeferredRegister MACHINES = new MachineDeferredRegister(MOD_ID);
    public static final EnumMap<Tier, MachineRegistryObject<Squeezer, ?, MekanismTileContainer<Squeezer>, ?>> SQUEEZERS =
            new EnumMap<>(Tier.class);
    public static final EnumMap<Tier, MachineRegistryObject<DryingBasin, ?, MekanismTileContainer<DryingBasin>, ?>> BASINS =
            new EnumMap<>(Tier.class);

    public AMEDynamics(IEventBus bus, ModContainer container) {
        ModConfigSpec.Builder config = new ModConfigSpec.Builder();
        EnergyConfig squeezer = new EnergyConfig(config, "essentialSqueezer");
        EnergyConfig basin = new EnergyConfig(config, "essentialDryingBasin");
        container.registerConfig(ModConfig.Type.SERVER, config.build());

        VoxelShape shape = Block.box(1, 0, 1, 15, 16, 15);
        for (Tier tier : Tier.values()) {
            String prefix = tier.name().toLowerCase(Locale.ROOT);
            SQUEEZERS.put(tier, MACHINES.registerSimple(prefix + "_squeezer",
                    (block, pos, state) -> new Squeezer(block, pos, state, tier), Squeezer.class,
                    () -> "description.ame_dynamics.machine",
                    builder -> builder.withSideConfig(TransmissionType.ITEM, TransmissionType.FLUID, TransmissionType.ENERGY)
                            .withEnergyConfig(() -> squeezer.usage(tier), () -> squeezer.storage(tier, 12_800))
                            .changeAttributeUpgrade(tier.upgrades(false))));
            BASINS.put(tier, MACHINES.registerSimple(prefix + "_drying_basin",
                    (block, pos, state) -> new DryingBasin(block, pos, state, tier), DryingBasin.class,
                    () -> "description.ame_dynamics.machine",
                    builder -> builder.withSideConfig(TransmissionType.ITEM, TransmissionType.FLUID, TransmissionType.ENERGY)
                            .withCustomShape(new VoxelShape[]{shape, shape, shape, shape})
                            .withEnergyConfig(() -> basin.usage(tier), () -> basin.storage(tier, 400))
                            .changeAttributeUpgrade(tier.upgrades(true))));
        }
        MACHINES.register(bus);
        CreativeTabDeferredRegister tabs = new CreativeTabDeferredRegister(MOD_ID);
        tabs.register("ame_dynamics_tab", () -> "tab.ame_dynamics.tab_name",
                SQUEEZERS.get(Tier.ASTRAL).getBlockObject().getItemHolder(),
                builder -> builder.displayItems((parameters, output) ->
                        CreativeTabDeferredRegister.addToDisplay(MACHINES.blockRegister, output)));
        tabs.register(bus);
    }

    public enum Tier {
        ESSENTIAL, ENCHANTED, ASTRAL;

        private EnumSet<Upgrade> upgrades(boolean basin) {
            EnumSet<Upgrade> upgrades = EnumSet.of(Upgrade.ENERGY, AMEUpgrade.COBBLESTONE_SUPPLY.getValue());
            if (basin) {
                upgrades.add(AMEUpgrade.WATER_SUPPLY.getValue());
            }
            if (this != ASTRAL) {
                upgrades.add(Upgrade.SPEED);
                upgrades.add(ExtraUpgrade.STACK);
            }
            return upgrades;
        }
    }

    private record EnergyConfig(ModConfigSpec.LongValue usage, ModConfigSpec.LongValue storage) {
        EnergyConfig(ModConfigSpec.Builder builder, String machine) {
            this(builder.comment("Energy per operation tick in joules.").defineInRange("usage." + machine, 50L, 0L, Long.MAX_VALUE),
                    builder.comment("Base energy capacity in joules.").defineInRange("storage." + machine, 250_000L, 1L, Long.MAX_VALUE));
        }

        long usage(Tier tier) {
            return MathUtils.multiplyClamped(usage.getAsLong(), tier == Tier.ESSENTIAL ? 1 : 200);
        }

        long storage(Tier tier, int enchantedMultiplier) {
            return switch (tier) {
                case ESSENTIAL -> storage.getAsLong();
                case ENCHANTED -> MathUtils.multiplyClamped(storage.getAsLong(), enchantedMultiplier);
                case ASTRAL -> Long.MAX_VALUE;
            };
        }
    }
}
