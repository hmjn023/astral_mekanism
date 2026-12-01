package astral_mekanism.lang;

import appeng.core.definitions.BlockDefinition;
import astral_mekanism.AMEConstants;
import astral_mekanism.registration.MachineRegistryObject;
import astral_mekanism.registries.AMEBlockDefinitions;
import astral_mekanism.registries.AMEBlocks;
import astral_mekanism.registries.AMEFluids;
import astral_mekanism.registries.AMEGases;
import astral_mekanism.registries.AMEInfuseTypes;
import astral_mekanism.registries.AMEItems;
import astral_mekanism.registries.AMEMachines;
import astral_mekanism.registries.AMESlurries;
import mekanism.api.chemical.Chemical;
import mekanism.api.providers.IBlockProvider;
import mekanism.common.util.text.InputValidator;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.LanguageProvider;
import net.neoforged.neoforge.registries.DeferredHolder;

public class AstralMekanismEnglishLangProvider extends LanguageProvider {

    public AstralMekanismEnglishLangProvider(PackOutput output) {
        super(output, AMEConstants.MODID, "en_us_generated");
    }

    @Override
    protected void addTranslations() {
        AMEMachines.MACHINES.getAllMachines().forEach(this::addMachine);
        AMEBlocks.BLOCKS.getPrimaryEntries().forEach(this::addRegisteredBlock);
        AMEBlockDefinitions.INSTANCE.getBlocks().forEach(this::addBlock);
        AMEItems.ITEMS.getEntries().forEach(this::addItem);
        AMEFluids.FLUIDS.getFluidTypeEntries().forEach(fluid -> {
            String path = fluid.getId().getPath();
            add("fluid.astral_mekanism." + path, toTitle(path));
        });
        AMEFluids.FLUIDS.getBlockEntries().forEach(this::addRegisteredBlock);
        AMEFluids.FLUIDS.getBucketEntries().forEach(item -> {
            String path = item.getId().getPath();
            add(item.get(), toTitle(path));
        });
        AMEGases.GASES.getEntries().forEach(this::addChemical);
        AMEInfuseTypes.INFUSE_TYPES.getEntries().forEach(this::addChemical);
        AMESlurries.SLURRIES.getEntries().forEach(this::addChemical);
    }

    private void addMachine(MachineRegistryObject<?, ?, ?, ?> machine) {
        addBlock(machine);
        add("container.astral_mekanism." + machine.getRegistryName().getPath(),
                toTitle(machine.getRegistryName().getPath()));
    }

    private void addBlock(BlockDefinition<?> definition) {
        add(definition.block(), toTitle(definition.id().getPath()));
    }

    private void addBlock(IBlockProvider block) {
        add(block.getBlock(), toTitle(block.getRegistryName().getPath()));
    }

    private void addRegisteredBlock(DeferredHolder<Block, ? extends Block> block) {
        add(block.get(), toTitle(block.getId().getPath()));
    }

    private void addItem(DeferredHolder<Item, ? extends Item> item) {
        add(item.get(), toTitle(item.getId().getPath()));
    }

    private void addChemical(DeferredHolder<Chemical, ? extends Chemical> chemical) {
        add(chemical.get().getTranslationKey(), toTitle(chemical.getId().getPath()));
    }

    private static String toTitle(String path) {
        String[] parts = path.split("_");
        StringBuilder sb = new StringBuilder();

        if (parts[0].equals("crystal") && parts[parts.length - 1].equals("charged")) {
            parts[0] = "charged";
            parts[parts.length - 1] = "crystal";
        } else if (parts[0].equals("alloy")
                || parts[0].equals("clump")
                || parts[0].equals("crystal")
                || parts[0].equals("shard")
                || parts[0].equals("dust")
                || parts[0].equals("starlight")) {
            String[] neo = new String[parts.length];
            for (int i = 0; i < neo.length - 1; i++) {
                neo[i] = parts[i + 1];
            }
            neo[neo.length - 1] = parts[0];
            parts = neo;
        } else if (parts[0].equals("dirty") && parts[1].equals("dust")) {
            String[] neo = new String[parts.length];
            for (int i = 0; i < neo.length - 2; i++) {
                neo[i] = parts[i + 2];
            }
            neo[neo.length - 2] = parts[0];
            neo[neo.length - 1] = parts[1];
            parts = neo;
        } else if (parts[0].equals("crushed")) {
            String[] neo = new String[parts.length];
            for (int i = 0; i < neo.length - 1; i++) {
                neo[i] = parts[i + 1];
            }
            neo[neo.length - 1] = "debris";
            parts = neo;
        }

        for (int i = 0; i < parts.length; i++) {
            if (parts[i].isEmpty()) {
                continue;
            }
            if (parts[i].equals("tep")) {
                sb.append("Thermal Evaporation Plant");
            } else if (parts[i].equals("fir")) {
                sb.append("Fission Reactor");
            } else if (parts[i].equals("sps")) {
                sb.append("SPS");
            } else if (parts[i].equals("prc")) {
                sb.append("Pressurized Reaction Chamber");
            } else if (parts[i].equals("gna")) {
                sb.append("Glowstone Neutron Activator");
            } else if (parts[i].equals("ame")) {
                sb.append("AME");
            } else if (InputValidator.DIGIT.test(parts[i].charAt(0))) {
                sb.append(parts[i]);
            } else {
                sb.append(Character.toUpperCase(parts[i].charAt(0)));
                if (parts[i].length() > 1) {
                    sb.append(parts[i].substring(1));
                }
            }
            if (i < parts.length - 1) {
                sb.append(" ");
            }
        }
        return sb.toString();
    }

}
