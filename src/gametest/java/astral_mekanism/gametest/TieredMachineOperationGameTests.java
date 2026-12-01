package astral_mekanism.gametest;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

import astral_mekanism.block.blockentity.basemachine.BEAMEMelter;
import astral_mekanism.block.blockentity.elements.slot.paged.PagedInputInventorySlot;
import astral_mekanism.block.blockentity.elements.slot.paged.PagedOutputInventorySlot;
import astral_mekanism.block.blockentity.interf.IAMEFormulaicAssemblicator;
import astral_mekanism.registration.MachineRegistryObject;
import astral_mekanism.registries.AMEGases;
import astral_mekanism.registries.AMEMachines;
import fixdol.mekanismelements.common.registries.MSGases;
import fr.iglee42.evolvedmekanism.recipes.SolidificationRecipe;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.MekanismAPI;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.generators.common.registries.GeneratorsChemicals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;

@GameTestHolder("astral_mekanism")
public final class TieredMachineOperationGameTests {
    private static final BlockPos MACHINE = new BlockPos(2, 1, 2);

    @GameTestGenerator
    public static Collection<TestFunction> tieredMachinesProcessRepresentativeRecipes() {
        List<TestFunction> tests = new ArrayList<>();
        // Resolve stacks in the test body once the world and dependency registries are ready.
        add(tests, machine -> machine.input(new ItemStack(Items.SANDSTONE)).produces(new ItemStack(Items.SAND, 2)),
                AMEMachines.ASTRAL_CRUSHER);
        add(tests, machine -> machine.input(new ItemStack(Items.RAW_IRON, 3)).produces(item("dust_iron", 4)),
                AMEMachines.ASTRAL_ENRICHMENT_CHAMBER);
        add(tests, machine -> machine.input(new ItemStack(Items.IRON_ORE)).input(chemical("hydrogen_chloride", 1_000))
                .produces(item("shard_iron", 4)),
                AMEMachines.ENCHANTED_CHEMICAL_INJECTION_CHAMBER, AMEMachines.ASTRAL_CHEMICAL_INJECTION_CHAMBER);
        add(tests, machine -> machine.input(new ItemStack(Items.IRON_ORE)).input(chemical("oxygen", 1_000))
                .produces(item("clump_iron", 3)),
                AMEMachines.ENCHANTED_PURIFICATION_CHAMBER, AMEMachines.ASTRAL_PURIFICATION_CHAMBER);
        add(tests, machine -> machine.input(item("dust_refined_obsidian", 1)).input(chemical("osmium", 1_000))
                .produces(item("ingot_refined_obsidian", 1)),
                AMEMachines.ESSENTIAL_OSMIUM_COMPRESSOR, AMEMachines.ENCHANTED_OSMIUM_COMPRESSOR,
                AMEMachines.ASTRAL_OSMIUM_COMPRESSOR);
        add(tests, machine -> machine.input(new ItemStack(Items.IRON_INGOT)).input(chemical("carbon", 10))
                .produces(item("enriched_iron", 1)),
                AMEMachines.ENCHANTED_METALLURGIC_INFUSER, AMEMachines.ASTRAL_METALLURGIC_INFUSER);
        add(tests, machine -> machine.input(new ItemStack(Items.RAW_GOLD)).produces(new ItemStack(Items.GOLD_INGOT)),
                AMEMachines.ENCHANTED_ENERGIZED_SMELTER);
        add(tests, machine -> machine.input(chemical("hydrogen", 1)).input(chemical("chlorine", 1))
                .produces(chemical("hydrogen_chloride", 1)),
                AMEMachines.ENCHANTED_CHEMICAL_INFUSER, AMEMachines.ASTRAL_CHEMICAL_INFUSER);
        add(tests, machine -> machine.input(item("dust_sulfur", 1)).produces(chemical("sulfur_dioxide", 100)),
                AMEMachines.ENCHANTED_CHEMICAL_OXIDIZER, AMEMachines.ASTRAL_CHEMICAL_OXIDIZER);
        add(tests, machine -> machine.input(chemical("dirty_iron", 1)).input(new FluidStack(Fluids.WATER, 5))
                .produces(chemical("clean_iron", 1)),
                AMEMachines.ENCHANTED_CHEMICAL_WASHER, AMEMachines.ASTRAL_CHEMICAL_WASHER);
        add(tests, machine -> machine.input(new ItemStack(Items.IRON_ORE)).input(chemical("sulfuric_acid", 1_000))
                .produces(chemical("dirty_iron", 1_000)),
                AMEMachines.ENCHANTED_DISSOLUTION_CHAMBER, AMEMachines.ASTRAL_DISSOLUTION_CHAMBER);
        add(tests, machine -> machine.input(chemical("uranium_hexafluoride", 1)).produces(chemical("fissile_fuel", 1)),
                AMEMachines.ENCHANTED_ISTOPIC_CENTRIFUGE, AMEMachines.ASTRAL_ISOTOPIC_CENTRIFUGE);
        add(tests, machine -> machine.input(chemical("brine", 1)).produces(fluid("brine", 1)),
                AMEMachines.ENCHANTED_ROTARY_CONDENSENTRATOR, AMEMachines.ASTRAL_ROTARY_CONDENSENTRATOR);
        add(tests, machine -> machine.input(new ItemStack(Items.BARREL)).produces(new ItemStack(Items.OAK_PLANKS, 7)),
                AMEMachines.ENCHANTED_PRECISION_SAWMILL, AMEMachines.ASTRAL_PRECISION_SAWMILL);
        add(tests, machine -> machine.input(new ItemStack(Items.WHITE_WOOL)).input(chemical("red", 256))
                .produces(new ItemStack(Items.RED_WOOL)), AMEMachines.ENCHANTED_PAINTING_MACHINE);
        add(tests, machine -> machine.input(new ItemStack(Items.FLINT)).input(new ItemStack(Items.COBBLESTONE))
                .produces(new ItemStack(Items.GRAVEL)), AMEMachines.ASTRAL_COMBINER);
        add(tests, machine -> machine.input(chemical("brine", 15)).produces(item("salt", 1)),
                AMEMachines.ASTRAL_CRYSTALLIZER);
        add(tests, machine -> machine.input(new FluidStack(Fluids.WATER, 2)).produces(chemical("hydrogen", 2))
                .produces(chemical("oxygen", 1)), AMEMachines.ASTRAL_ELECTROLYTIC_SEPARATOR);
        add(tests, machine -> machine.input(item("bio_fuel", 2)).input(new FluidStack(Fluids.WATER, 10))
                .input(chemical("hydrogen", 100)).produces(item("substrate", 1)).produces(chemical("ethene", 100)),
                AMEMachines.ASTRAL_PRC);
        add(tests, machine -> machine.producesAtLeast(new ChemicalStack(MSGases.COMPRESSED_AIR, 1)),
                AMEMachines.ENCHANTED_AIR_COMPRESSOR);
        add(tests, machine -> machine.input(stack("astral_mekanism:alloy_enchanted", 16))
                .input(stack("evolvedmekanism:alloy_exoversal", 8)).input(stack("mekanism_extras:alloy_spectrum", 8))
                .produces(stack("astral_mekanism:alloy_infuse", 1)), AMEMachines.ASTRAL_ALLOYER);
        add(tests, machine -> machine.input(new ItemStack(Items.DIAMOND)).input(stack("ae2:singularity", 16))
                .input(AMEGases.ASTRAL_ETHER.asStack(1_000)).produces(stack("astral_mekanism:astral_diamond", 1)),
                AMEMachines.ASTRAL_CHEMIXER);
        add(tests, machine -> machine.input(stack("mekanismelements:pellet_neutron_source", 1))
                .input(chemical("lithium", 100)).produces(GeneratorsChemicals.TRITIUM.asStack(500)),
                AMEMachines.ASTRAL_RADIATION_IRRADIATOR);
        add(tests, machine -> machine.input(stack("astral_mekanism:printed_autonomy_processor", 4))
                .input(stack("ae2:printed_silicon", 4)).input(new ItemStack(Items.REDSTONE, 4))
                .input(new FluidStack(Fluids.WATER, 100)).produces(stack("astral_mekanism:autonomy_processor", 4)),
                AMEMachines.ASTRAL_REACTION_CHAMBER);
        add(tests, machine -> machine.input(new ItemStack(Items.CLAY)).input(chemical("antimatter", 1_000))
                .produces(new ItemStack(Items.SOUL_SOIL)), AMEMachines.ENCHANTED_ANTIPROTONIC_NUCLEOSYNTHESIZER,
                AMEMachines.ASTRAL_ANTIPROTONIC_NUCLEOSYNTHESIZER);
        add(tests, machine -> machine.keepItem(stack("mekanismelements:high_performance_adsorbent_uranium", 1))
                .input(fluidIn("mekanismelements:seawater", 500)).producesAtLeast(chemical("dirty_uranium", 400)),
                AMEMachines.ENCHANTED_ADSORPTION_SEPARATOR);
        add(tests, TieredMachineOperationGameTests::solidifyIron,
                AMEMachines.ENCHANTED_SOLIDIFIER, AMEMachines.ASTRAL_SOLIDIFICATION_CHAMBER);
        add(tests, TieredMachineOperationGameTests::craftOakPlanks,
                AMEMachines.ESSENTIAL_FORMULAIC_ASSEMBLICATOR, AMEMachines.ENCHANTED_FORMULAIC_ASSEMBLICATOR,
                AMEMachines.ASTRAL_FORMULAIC_ASSEMBLICATOR);
        tests.add(machineTest(AMEMachines.ENCHANTED_MELTER, TieredMachineOperationGameTests::meltNetherrack));
        tests.add(machineTest(AMEMachines.ASTRAL_THERMALIZER, TieredMachineOperationGameTests::meltNetherrack));

        AMEMachines.ENERGIZED_SMELTING_FACTORIES.values()
                .forEach(factory -> tests.add(machineTest(factory, TieredMachineOperationGameTests::smeltInFirstAndLastLane)));
        AMEMachines.ASTRAL_ENERGIZED_SMELTING_FACTRIES.values()
                .forEach(factory -> tests.add(machineTest(factory, TieredMachineOperationGameTests::smeltInFirstAndLastLane)));
        return tests;
    }

    private static void add(List<TestFunction> tests, Consumer<Fixture> configure, MachineRegistryObject<?, ?, ?, ?>... machines) {
        for (var machine : machines) {
            tests.add(machineTest(machine, test -> {
                var fixture = new Fixture(test, test.getBlockEntity(MACHINE));
                configure.accept(fixture);
                fixture.run();
            }));
        }
    }

    private static TestFunction machineTest(MachineRegistryObject<?, ?, ?, ?> machine, Consumer<GameTestHelper> body) {
        return new TestFunction("tiered_operation", "tiered_operation." + machine.getName(), "astral_mekanism:empty", 440, 0,
                true, test -> {
                    test.setBlock(MACHINE, machine.getBlock());
                    body.accept(test);
                });
    }

    private static void smeltInFirstAndLastLane(GameTestHelper test) {
        TileEntityMekanism factory = test.getBlockEntity(MACHINE);
        var slots = factory.getInventorySlots(null);
        var inputs = slots.stream().filter(PagedInputInventorySlot.class::isInstance).toList();
        var outputs = slots.stream().filter(PagedOutputInventorySlot.class::isInstance).toList();
        test.assertTrue(inputs.size() > 1 && outputs.size() == inputs.size(), "Unexpected factory lane count");
        test.assertTrue(inputs.getFirst().insertItem(new ItemStack(Items.RAW_IRON), Action.EXECUTE, AutomationType.MANUAL)
                .isEmpty(), "First factory lane rejected raw iron");
        test.assertTrue(inputs.getLast().insertItem(new ItemStack(Items.RAW_GOLD), Action.EXECUTE, AutomationType.MANUAL)
                .isEmpty(), "Last factory lane rejected raw gold");
        keepPowered(test, factory);
        test.succeedWhen(() -> {
            test.assertTrue(ItemStack.matches(outputs.getFirst().getStack(), new ItemStack(Items.IRON_INGOT)),
                    "First factory lane did not smelt iron");
            test.assertTrue(ItemStack.matches(outputs.getLast().getStack(), new ItemStack(Items.GOLD_INGOT)),
                    "Last factory lane did not smelt gold");
            test.assertTrue(inputs.getFirst().isEmpty() && inputs.getLast().isEmpty(), "Factory did not consume both inputs");
        });
    }

    private static void solidifyIron(Fixture fixture) {
        var recipe = (SolidificationRecipe) fixture.test().getLevel().getRecipeManager()
                .byKey(ResourceLocation.parse("evolvedmekanism:solidifying/iron/to_nugget")).orElseThrow().value();
        ItemStack mold = stack("evolvedmekanism:mold_nugget", 1);
        if (recipe.shouldKeepItem()) {
            fixture.keepItem(mold);
        } else {
            fixture.input(mold);
        }
        fixture.input(fluidIn("evolvedmekanism:molten_iron", 10)).input(fluid("oxygen", 10))
                .produces(new ItemStack(Items.IRON_NUGGET));
    }

    private static void craftOakPlanks(Fixture fixture) {
        var machine = (IAMEFormulaicAssemblicator) fixture.machine();
        machine.setSavedRecipe(ResourceLocation.withDefaultNamespace("oak_planks"));
        fixture.input(new ItemStack(Items.OAK_LOG)).produces(new ItemStack(Items.OAK_PLANKS, 4));
    }

    private static void meltNetherrack(GameTestHelper test) {
        BEAMEMelter melter = test.getBlockEntity(MACHINE);
        var heat = melter.getHeatCapacitor();
        heat.setHeat(2_000 * heat.getHeatCapacity());
        new Fixture(test, melter).input(new ItemStack(Items.NETHERRACK, 64))
                .produces(fluidIn("astral_mekanism:netherrack", 1)).verify();
    }

    private static void keepPowered(GameTestHelper test, TileEntityMekanism machine) {
        var energy = machine.getEnergyContainers(null).getFirst();
        energy.insert(energy.getNeeded(), Action.EXECUTE, AutomationType.INTERNAL);
        test.assertTrue(energy.getEnergy() > 0, "Machine did not accept energy");
        test.onEachTick(() -> energy.insert(energy.getNeeded(), Action.EXECUTE, AutomationType.INTERNAL));
    }

    private static ItemStack item(String path, int amount) {
        return stack("mekanism:" + path, amount);
    }

    private static ItemStack stack(String id, int amount) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElseThrow(), amount);
    }

    private static ChemicalStack chemical(String path, long amount) {
        var id = ResourceLocation.fromNamespaceAndPath("mekanism", path);
        return new ChemicalStack(MekanismAPI.CHEMICAL_REGISTRY.getHolder(id).orElseThrow(), amount);
    }

    private static FluidStack fluid(String path, int amount) {
        return fluidIn("mekanism:" + path, amount);
    }

    private static FluidStack fluidIn(String id, int amount) {
        return new FluidStack(BuiltInRegistries.FLUID.getOptional(ResourceLocation.parse(id)).orElseThrow(), amount);
    }

    private record Fixture(GameTestHelper test, TileEntityMekanism machine, List<Runnable> assertions) {
        private Fixture(GameTestHelper test, TileEntityMekanism machine) {
            this(test, machine, new ArrayList<>());
        }

        Fixture input(ItemStack input) {
            var slot = insertItem(input);
            assertions.add(() -> test.assertTrue(slot.isEmpty(), "Retained item input " + input));
            return this;
        }

        Fixture keepItem(ItemStack input) {
            var slot = insertItem(input);
            assertions.add(() -> test.assertTrue(ItemStack.matches(slot.getStack(), input), "Consumed catalyst " + input));
            return this;
        }

        private IInventorySlot insertItem(ItemStack input) {
            var slot = machine.getInventorySlots(null).stream().filter(IInventorySlot::isEmpty)
                    .filter(candidate -> candidate.insertItem(input, Action.SIMULATE, AutomationType.MANUAL).isEmpty())
                    .findFirst().orElseThrow(() -> new IllegalStateException("No item input accepts " + input));
            slot.insertItem(input, Action.EXECUTE, AutomationType.MANUAL);
            return slot;
        }

        Fixture input(ChemicalStack input) {
            var tank = machine.getChemicalTanks(null).stream().filter(IChemicalTank::isEmpty)
                    .filter(candidate -> candidate.insert(input, Action.SIMULATE, AutomationType.EXTERNAL).isEmpty())
                    .findFirst().orElseThrow(() -> new IllegalStateException("No chemical input accepts " + input));
            tank.insert(input, Action.EXECUTE, AutomationType.EXTERNAL);
            assertions.add(() -> test.assertTrue(tank.getStored() < input.getAmount(), "Retained chemical input " + input));
            return this;
        }

        Fixture input(FluidStack input) {
            var tank = machine.getFluidTanks(null).stream().filter(IExtendedFluidTank::isEmpty)
                    .filter(candidate -> candidate.insert(input, Action.SIMULATE, AutomationType.EXTERNAL).isEmpty())
                    .findFirst().orElseThrow(() -> new IllegalStateException("No fluid input accepts " + input));
            tank.insert(input, Action.EXECUTE, AutomationType.EXTERNAL);
            assertions.add(() -> test.assertTrue(tank.getFluidAmount() < input.getAmount(), "Retained fluid input " + input));
            return this;
        }

        Fixture produces(ItemStack output) {
            assertions.add(() -> test.assertTrue(machine.getInventorySlots(null).stream()
                    .anyMatch(slot -> ItemStack.matches(slot.getStack(), output)), "Missing item output " + output));
            return this;
        }

        Fixture produces(ChemicalStack output) {
            assertions.add(() -> test.assertTrue(machine.getChemicalTanks(null).stream()
                    .anyMatch(tank -> ChemicalStack.isSameChemical(tank.getStack(), output)
                            && tank.getStored() == output.getAmount()), "Missing chemical output " + output));
            return this;
        }

        Fixture producesAtLeast(ChemicalStack output) {
            assertions.add(() -> test.assertTrue(machine.getChemicalTanks(null).stream()
                    .anyMatch(tank -> ChemicalStack.isSameChemical(tank.getStack(), output)
                            && tank.getStored() >= output.getAmount()), "Missing chemical output " + output));
            return this;
        }

        Fixture produces(FluidStack output) {
            assertions.add(() -> test.assertTrue(machine.getFluidTanks(null).stream()
                    .anyMatch(tank -> FluidStack.matches(tank.getFluid(), output)), "Missing fluid output " + output));
            return this;
        }

        void run() {
            keepPowered(test, machine);
            verify();
        }

        void verify() {
            test.succeedWhen(() -> assertions.forEach(Runnable::run));
        }
    }
}
