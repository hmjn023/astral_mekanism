package astral_mekanism.gametest;

import astral_mekanism.block.blockentity.enchantedmachine.BEEnchantedPRC;
import astral_mekanism.registries.AMEMachines;
import mekanism.api.Action;
import mekanism.api.RelativeSide;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalHandler;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.registries.MekanismItems;
import mekanism.common.resource.PrimaryResource;
import mekanism.common.resource.ResourceType;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class MekanismRecipeGameTests {
    private static final BlockPos MACHINE = new BlockPos(2, 1, 2);

    private MekanismRecipeGameTests() {
    }

    @GameTest(template = "empty")
    public static void crusherProcessesSandstone(GameTestHelper test) {
        testItemRecipe(test, AMEMachines.ENCHANTED_CRUSHER.getBlock(), new ItemStack(Items.SANDSTONE),
                new ItemStack(Items.SAND, 2));
    }

    @GameTest(template = "empty")
    public static void enrichmentChamberProcessesRawIron(GameTestHelper test) {
        ItemStack ironDust = MekanismItems.PROCESSED_RESOURCES.get(ResourceType.DUST, PrimaryResource.IRON).asStack(4);
        testItemRecipe(test, AMEMachines.ENCHANTED_ENRICHMENT_CHAMBER.getBlock(),
                new ItemStack(Items.RAW_IRON, 3), ironDust);
    }

    @GameTest(template = "empty", timeoutTicks = 240)
    public static void energizedSmelterProcessesIronOre(GameTestHelper test) {
        testItemRecipe(test, AMEMachines.ESSENTIAL_ENERGIZED_SMELTER.getBlock(), new ItemStack(Items.IRON_ORE),
                new ItemStack(Items.IRON_INGOT));
    }

    @GameTest(template = "empty", timeoutTicks = 240)
    public static void metallurgicInfuserProcessesIronAndCarbon(GameTestHelper test) {
        TileEntityMekanism machine = placeMachine(test, AMEMachines.ESSENTIAL_METALLURGIC_INFUSER.getBlock());
        IItemHandler input = items(test, machine, RelativeSide.LEFT);
        IItemHandler output = items(test, machine, RelativeSide.RIGHT);
        IChemicalHandler chemicalInput = chemicals(test, machine, RelativeSide.LEFT);

        insertItem(test, input, new ItemStack(Items.IRON_INGOT));
        insertChemical(test, chemicalInput, MekanismChemicals.CARBON.asStack(10));
        supplyPower(test, machine);

        test.succeedWhen(() -> {
            assertItemOutput(test, output, MekanismItems.ENRICHED_IRON.asStack());
            test.assertTrue(input.getStackInSlot(0).isEmpty(), "The iron ingot was not consumed");
            test.assertTrue(chemicalInput.getChemicalInTank(0).isEmpty(), "Carbon was not consumed");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 180)
    public static void pressurizedReactionChamberProducesSubstrateAndEthene(GameTestHelper test) {
        BEEnchantedPRC machine = (BEEnchantedPRC) placeMachine(test, AMEMachines.ENCHANTED_PRC.getBlock());
        IItemHandler itemInput = items(test, machine, RelativeSide.LEFT);
        IItemHandler itemOutput = items(test, machine, RelativeSide.RIGHT);
        IChemicalHandler chemicalInput = chemicals(test, machine, RelativeSide.LEFT);
        IChemicalHandler chemicalOutput = chemicals(test, machine, RelativeSide.RIGHT);
        IFluidHandler water = fluids(test, machine, RelativeSide.LEFT);

        insertItem(test, itemInput, MekanismItems.BIO_FUEL.asStack(2));
        insertWater(test, water, 10);
        insertChemical(test, chemicalInput, MekanismChemicals.HYDROGEN.asStack(100));
        supplyPower(test, machine);

        test.succeedWhen(() -> {
            assertItemOutput(test, itemOutput, MekanismItems.SUBSTRATE.asStack());
            assertChemicalOutput(test, chemicalOutput, MekanismChemicals.ETHENE.asStack(100));
            test.assertTrue(itemInput.getStackInSlot(0).isEmpty(), "Bio fuel was not consumed");
            test.assertTrue(water.getFluidInTank(0).isEmpty(), "Water was not consumed");
            test.assertTrue(chemicalInput.getChemicalInTank(0).isEmpty(), "Hydrogen was not consumed");
            machine.onCachedRecipeChanged(null, 0);
            test.assertValueEqual(machine.getRecipeEnergyRequired(), 0L, "Energy requirement after clearing the recipe");
        });
    }

    @GameTest(template = "empty")
    public static void electrolyticSeparatorProducesHydrogenAndOxygen(GameTestHelper test) {
        TileEntityMekanism machine = placeMachine(test, AMEMachines.ENCHANTED_ELECTROLYTIC_SEPARATOR.getBlock());
        IFluidHandler water = fluids(test, machine, RelativeSide.FRONT);
        IChemicalHandler leftOutput = chemicals(test, machine, RelativeSide.LEFT);
        IChemicalHandler rightOutput = chemicals(test, machine, RelativeSide.RIGHT);

        insertWater(test, water, 2);
        supplyPower(test, machine);

        test.succeedWhen(() -> {
            assertChemicalOutput(test, leftOutput, MekanismChemicals.HYDROGEN.asStack(2));
            assertChemicalOutput(test, rightOutput, MekanismChemicals.OXYGEN.asStack(1));
            test.assertTrue(water.getFluidInTank(0).isEmpty(), "Water was not consumed");
        });
    }

    private static void testItemRecipe(GameTestHelper test, Block block, ItemStack ingredient, ItemStack expected) {
        TileEntityMekanism machine = placeMachine(test, block);
        IItemHandler input = items(test, machine, RelativeSide.LEFT);
        IItemHandler output = items(test, machine, RelativeSide.RIGHT);
        insertItem(test, input, ingredient);
        supplyPower(test, machine);

        test.succeedWhen(() -> {
            assertItemOutput(test, output, expected);
            test.assertTrue(input.getStackInSlot(0).isEmpty(), "The recipe input was not consumed");
        });
    }

    private static TileEntityMekanism placeMachine(GameTestHelper test, Block block) {
        test.setBlock(MACHINE, block);
        TileEntityMekanism machine = test.getBlockEntity(MACHINE);
        test.assertTrue(machine != null, "Missing machine block entity");
        return machine;
    }

    private static IItemHandler items(GameTestHelper test, TileEntityMekanism machine, RelativeSide side) {
        IItemHandler handler = test.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, machine.getBlockPos(),
                side.getDirection(machine.getDirection()));
        test.assertTrue(handler != null && handler.getSlots() > 0, "Missing item capability on " + side);
        return handler;
    }

    private static IFluidHandler fluids(GameTestHelper test, TileEntityMekanism machine, RelativeSide side) {
        IFluidHandler handler = test.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, machine.getBlockPos(),
                side.getDirection(machine.getDirection()));
        test.assertTrue(handler != null && handler.getTanks() > 0, "Missing fluid capability on " + side);
        return handler;
    }

    private static IChemicalHandler chemicals(GameTestHelper test, TileEntityMekanism machine, RelativeSide side) {
        IChemicalHandler handler = test.getLevel().getCapability(mekanism.common.capabilities.Capabilities.CHEMICAL.block(),
                machine.getBlockPos(), side.getDirection(machine.getDirection()));
        test.assertTrue(handler != null && handler.getChemicalTanks() > 0, "Missing chemical capability on " + side);
        return handler;
    }

    private static void supplyPower(GameTestHelper test, TileEntityMekanism machine) {
        var energy = test.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, machine.getBlockPos(),
                RelativeSide.TOP.getDirection(machine.getDirection()));
        test.assertTrue(energy != null && energy.canReceive(), "Missing Forge Energy input");
        test.assertTrue(energy.receiveEnergy(Integer.MAX_VALUE, false) > 0, "The machine rejected Forge Energy");
    }

    private static void insertItem(GameTestHelper test, IItemHandler handler, ItemStack input) {
        test.assertTrue(handler.insertItem(0, input, false).isEmpty(), "The machine rejected " + input);
    }

    private static void insertWater(GameTestHelper test, IFluidHandler handler, int amount) {
        test.assertValueEqual(handler.fill(new FluidStack(Fluids.WATER, amount), IFluidHandler.FluidAction.EXECUTE),
                amount, "Water accepted");
    }

    private static void insertChemical(GameTestHelper test, IChemicalHandler handler, ChemicalStack input) {
        test.assertTrue(handler.insertChemical(input, Action.EXECUTE).isEmpty(), "The machine rejected " + input);
    }

    private static void assertItemOutput(GameTestHelper test, IItemHandler handler, ItemStack expected) {
        ItemStack actual = handler.extractItem(0, Integer.MAX_VALUE, true);
        test.assertTrue(ItemStack.matches(actual, expected), "Expected " + expected + ", found " + actual);
    }

    private static void assertChemicalOutput(GameTestHelper test, IChemicalHandler handler, ChemicalStack expected) {
        ChemicalStack actual = handler.extractChemical(Long.MAX_VALUE, Action.SIMULATE);
        test.assertTrue(ChemicalStack.isSameChemical(actual, expected), "Unexpected chemical output " + actual);
        test.assertValueEqual(actual.getAmount(), expected.getAmount(), "Chemical output amount");
    }
}
