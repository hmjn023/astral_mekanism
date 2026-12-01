package astral_mekanism.gametest;

import astral_mekanism.block.blockentity.basemachine.BEAbstractFluidInfuser;
import astral_mekanism.block.blockentity.basemachine.BEAbstractTransformer;
import astral_mekanism.block.blockentity.interf.IEnergizedMachine;
import astral_mekanism.block.blockentity.interf.IMekanicalInscriber;
import astral_mekanism.block.blockentity.normalmachine.BETransformer;
import astral_mekanism.block.blockentity.prefab.BEItemToItemBlock;
import astral_mekanism.registries.AMEItems;
import astral_mekanism.registries.AMEMachines;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.RelativeSide;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismFluids;
import mekanism.common.registries.MekanismItems;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.component.config.DataType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class AddonRecipeGameTests {
    private static final BlockPos MACHINE = new BlockPos(2, 1, 2);

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void fluidInfuserProcessesReversedInputs(GameTestHelper test) {
        checkFluidInfuser(test, AMEMachines.FLUID_INFUSER.getBlock());
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void astralFluidInfuserProcessesReversedInputs(GameTestHelper test) {
        checkFluidInfuser(test, AMEMachines.ASTRAL_FLUID_INFUSER.getBlock());
    }

    private static void checkFluidInfuser(GameTestHelper test, Block block) {
        test.setBlock(MACHINE, block);
        BEAbstractFluidInfuser infuser = test.getBlockEntity(MACHINE);
        var config = infuser.getConfig().getConfig(TransmissionType.FLUID);
        config.setDataType(DataType.INPUT_1, RelativeSide.LEFT);
        config.setDataType(DataType.INPUT_2, RelativeSide.RIGHT);
        config.setDataType(DataType.OUTPUT, RelativeSide.TOP);

        // The recipe names lava as the first input, but accepts either assignment to the tanks.
        var left = fluidHandler(test, RelativeSide.LEFT.getDirection(infuser.getDirection()));
        var right = fluidHandler(test, RelativeSide.RIGHT.getDirection(infuser.getDirection()));
        var output = fluidHandler(test, Direction.UP);
        test.assertValueEqual(left.fill(new FluidStack(Fluids.WATER, 10), IFluidHandler.FluidAction.EXECUTE),
                10, "first tank accepts 10 mB of water");
        test.assertValueEqual(right.fill(new FluidStack(Fluids.LAVA, 1_000), IFluidHandler.FluidAction.EXECUTE),
                1_000, "second tank accepts 1,000 mB of lava");
        charge(test);

        var moltenObsidian = BuiltInRegistries.FLUID.getOptional(
                ResourceLocation.fromNamespaceAndPath("evolvedmekanism", "molten_obsidian")).orElseThrow();
        test.succeedWhen(() -> {
            FluidStack result = output.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
            test.assertTrue(result.is(moltenObsidian) && result.getAmount() == 810,
                    "Fluid Infuser outputs exactly 810 mB of molten obsidian");
            test.assertTrue(left.getFluidInTank(0).isEmpty() && right.getFluidInTank(0).isEmpty(),
                    "Fluid Infuser consumes both input quantities");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void mekanicalChargerChargesAntimatterCrystal(GameTestHelper test) {
        checkCharger(test, AMEMachines.MEKANICAL_CHARGER.getBlock());
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void astralMekanicalChargerChargesAntimatterCrystal(GameTestHelper test) {
        checkCharger(test, AMEMachines.ASTRAL_MEKANICAL_CHARGER.getBlock());
    }

    private static void checkCharger(GameTestHelper test, Block block) {
        test.setBlock(MACHINE, block);
        TileEntityMekanism charger = test.getBlockEntity(MACHINE);
        var energy = ((IEnergizedMachine) charger).getEnergyContainer();
        IItemHandler input = itemHandler(test, MACHINE, Direction.UP);
        IItemHandler output = itemHandler(test, MACHINE, RelativeSide.RIGHT.getDirection(charger.getDirection()));
        insert(test, input, 0, new ItemStack(AMEItems.CRYSTAL_ANTIMATTER.asItem()));
        charge(test);
        long energyBefore = energy.getEnergy();

        test.succeedWhen(() -> {
            assertOutput(test, output, new ItemStack(AMEItems.CRYSTAL_ANTIMATTER_CHARGED.asItem()));
            test.assertTrue(input.getStackInSlot(0).isEmpty(), "Charger consumes the uncharged crystal");
            test.assertTrue(energy.getEnergy() < energyBefore, "Charger consumes energy");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void mekanicalInscriberPrintsPhotonProcessorWithoutConsumingPress(GameTestHelper test) {
        checkInscriber(test, AMEMachines.MEKANICAL_INSCRIBER.getBlock());
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void enchantedMekanicalInscriberPrintsPhotonProcessorWithoutConsumingPress(GameTestHelper test) {
        checkInscriber(test, AMEMachines.ENCHANTED_MEKANICAL_INSCRIBER.getBlock());
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void astralMekanicalInscriberPrintsPhotonProcessorWithoutConsumingPress(GameTestHelper test) {
        checkInscriber(test, AMEMachines.ASTRAL_MEKANICAL_INSCRIBER.getBlock());
    }

    private static void checkInscriber(GameTestHelper test, Block block) {
        test.setBlock(MACHINE, block);
        TileEntityMekanism inscriber = test.getBlockEntity(MACHINE);
        var energy = ((IMekanicalInscriber) inscriber).getEnergyContainer();
        IItemHandler input = itemHandler(test, MACHINE, Direction.UP);
        IItemHandler output = itemHandler(test, MACHINE, RelativeSide.RIGHT.getDirection(inscriber.getDirection()));
        ItemStack press = new ItemStack(AMEItems.PHOTON_PROCESSOR_PRESS.asItem());
        insert(test, input, 0, press.copy());
        insert(test, input, 1, new ItemStack(AMEItems.ASTRAL_GLOWSTONE_INGOT.asItem()));
        charge(test);
        long energyBefore = energy.getEnergy();

        test.succeedWhen(() -> {
            assertOutput(test, output, new ItemStack(AMEItems.PRINTED_PHOTON_PROCESSOR.asItem()));
            test.assertTrue(ItemStack.matches(input.getStackInSlot(0), press), "Inscriber retains the photon press");
            test.assertTrue(input.getStackInSlot(1).isEmpty() && input.getStackInSlot(2).isEmpty(),
                    "Inscriber consumes the middle ingredient and works with an empty bottom slot");
            test.assertTrue(energy.getEnergy() < energyBefore, "Inscriber consumes energy");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void transformerProcessesAe2InWorldRecipe(GameTestHelper test) {
        checkTransformerAe2Mode(test, AMEMachines.TRANSFORMER.getBlock());
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void astralTransformerProcessesAe2InWorldRecipe(GameTestHelper test) {
        checkTransformerAe2Mode(test, AMEMachines.ASTRAL_TRANSFORMER.getBlock());
    }

    private static void checkTransformerAe2Mode(GameTestHelper test, Block block) {
        test.setBlock(MACHINE, block);
        BEAbstractTransformer transformer = test.getBlockEntity(MACHINE);
        test.assertFalse(transformer.getMode(), "Transformer starts in AE2 mode");
        var itemConfig = transformer.getConfig().getConfig(TransmissionType.ITEM);
        itemConfig.setDataType(DataType.INPUT, RelativeSide.TOP);
        itemConfig.setDataType(DataType.OUTPUT, RelativeSide.BOTTOM);
        transformer.getConfig().getConfig(TransmissionType.FLUID).setDataType(DataType.INPUT_1, RelativeSide.TOP);

        IItemHandler input = itemHandler(test, MACHINE, Direction.UP);
        IItemHandler output = itemHandler(test, MACHINE, Direction.DOWN);
        IFluidHandler fluid = fluidHandler(test, Direction.UP);
        insert(test, input, 0, new ItemStack(AMEItems.ORIGIN_ALLOY_INGOT.asItem()));
        test.assertValueEqual(fluid.fill(new FluidStack(Fluids.LAVA, 1_000), IFluidHandler.FluidAction.EXECUTE),
                1_000, "Transformer accepts the lava required by the AE2 recipe");
        charge(test);

        test.succeedWhen(() -> {
            assertOutput(test, output, new ItemStack(AMEItems.AUTONOMY_ALLOY_INGOT.asItem()));
            test.assertTrue(input.getStackInSlot(0).isEmpty(), "Transformer consumes the Origin Alloy Ingot");
            test.assertValueEqual(fluid.getFluidInTank(0).getAmount(), 1_000, "Transformer retains the lava");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void transformerProducesHeavyWaterAndRetainsCatalysts(GameTestHelper test) {
        checkTransformerMekanicalMode(test, AMEMachines.TRANSFORMER.getBlock());
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void astralTransformerProducesHeavyWaterAndRetainsCatalysts(GameTestHelper test) {
        checkTransformerMekanicalMode(test, AMEMachines.ASTRAL_TRANSFORMER.getBlock());
    }

    private static void checkTransformerMekanicalMode(GameTestHelper test, Block block) {
        test.setBlock(MACHINE, block);
        BEAbstractTransformer transformer = test.getBlockEntity(MACHINE);
        transformer.changeMode();
        var itemConfig = transformer.getConfig().getConfig(TransmissionType.ITEM);
        itemConfig.setDataType(DataType.INPUT, RelativeSide.TOP);
        var fluidConfig = transformer.getConfig().getConfig(TransmissionType.FLUID);
        fluidConfig.setDataType(DataType.INPUT_1, RelativeSide.LEFT);
        fluidConfig.setDataType(DataType.INPUT_2, RelativeSide.RIGHT);
        fluidConfig.setDataType(DataType.OUTPUT, RelativeSide.BOTTOM);

        IItemHandler items = itemHandler(test, MACHINE, Direction.UP);
        IFluidHandler left = fluidHandler(test, RelativeSide.LEFT.getDirection(transformer.getDirection()));
        IFluidHandler right = fluidHandler(test, RelativeSide.RIGHT.getDirection(transformer.getDirection()));
        IFluidHandler output = fluidHandler(test, Direction.DOWN);
        ItemStack bucket = new ItemStack(Items.BUCKET);
        ItemStack filter = new ItemStack(MekanismItems.FILTER_UPGRADE.asItem());
        ItemStack pump = new ItemStack(MekanismBlocks.ELECTRIC_PUMP.asItem());
        insert(test, items, 0, bucket.copy());
        insert(test, items, 1, filter.copy());
        insert(test, items, 2, pump.copy());
        test.assertValueEqual(left.fill(new FluidStack(Fluids.WATER, 1_000), IFluidHandler.FluidAction.EXECUTE),
                1_000, "first Transformer tank accepts water");
        test.assertValueEqual(right.fill(new FluidStack(Fluids.WATER, 1_000), IFluidHandler.FluidAction.EXECUTE),
                1_000, "second Transformer tank accepts water");
        // The catalyst recipe can otherwise run as many Astral operations as the energy container supports.
        var energy = transformer.getEnergyContainer();
        int ticks = transformer instanceof BETransformer normal ? normal.getTicksRequired() : 1;
        long energyForOneOperation = energy.getEnergyPerTick() * ticks;
        test.assertTrue(energyForOneOperation > 0, "Expected a powered Transformer recipe");
        test.assertValueEqual(energy.insert(energyForOneOperation, Action.EXECUTE, AutomationType.INTERNAL),
                0L, "Transformer accepts the energy for one operation");

        test.succeedWhen(() -> {
            FluidStack result = output.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
            test.assertTrue(result.is(MekanismFluids.HEAVY_WATER.get()) && result.getAmount() == 100,
                    "Transformer should output 100 mB of heavy water in Mekanical mode, got " + result);
            test.assertTrue(ItemStack.matches(items.getStackInSlot(0), bucket)
                    && ItemStack.matches(items.getStackInSlot(1), filter)
                    && ItemStack.matches(items.getStackInSlot(2), pump), "Transformer retains all item catalysts");
            test.assertTrue(left.getFluidInTank(0).getAmount() == 1_000 && right.getFluidInTank(0).getAmount() == 1_000,
                    "Transformer retains both fluid catalysts");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void compressorAndUnzipperRoundTripIron(GameTestHelper test) {
        BlockPos unzipperPosition = MACHINE.offset(0, 0, 2);
        test.setBlock(MACHINE, AMEMachines.ITEM_COMPRESSOR.getBlock());
        test.setBlock(unzipperPosition, AMEMachines.ITEM_UNZIPPER.getBlock());
        BEItemToItemBlock compressor = test.getBlockEntity(MACHINE);
        BEItemToItemBlock unzipper = test.getBlockEntity(unzipperPosition);

        IItemHandler compressorInput = itemHandler(test, MACHINE, Direction.UP);
        IItemHandler compressorOutput = itemHandler(test, MACHINE,
                RelativeSide.RIGHT.getDirection(compressor.getDirection()));
        IItemHandler unzipperInput = itemHandler(test, unzipperPosition, Direction.UP);
        IItemHandler unzipperOutput = itemHandler(test, unzipperPosition,
                RelativeSide.RIGHT.getDirection(unzipper.getDirection()));
        insert(test, compressorInput, 0, new ItemStack(Items.IRON_INGOT, 9));

        test.startSequence()
                .thenWaitUntil(() -> assertOutput(test, compressorOutput, new ItemStack(Blocks.IRON_BLOCK)))
                .thenExecute(() -> {
                    test.assertTrue(compressorInput.getStackInSlot(0).isEmpty(), "Compressor consumes nine ingots");
                    insert(test, unzipperInput, 0, compressorOutput.extractItem(0, 1, false));
                })
                .thenWaitUntil(() -> assertOutput(test, unzipperOutput, new ItemStack(Items.IRON_INGOT, 9)))
                .thenExecute(() -> test.assertTrue(unzipperInput.getStackInSlot(0).isEmpty(),
                        "Unzipper consumes the compressed block"))
                .thenSucceed();
    }

    private static IFluidHandler fluidHandler(GameTestHelper test, Direction side) {
        var handler = test.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, test.absolutePos(MACHINE), side);
        test.assertTrue(handler != null && handler.getTanks() > 0, "Fluid capability is exposed on " + side);
        return handler;
    }

    private static IItemHandler itemHandler(GameTestHelper test, BlockPos position, Direction side) {
        var handler = test.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, test.absolutePos(position), side);
        test.assertTrue(handler != null && handler.getSlots() > 0, "Item capability is exposed on " + side);
        return handler;
    }

    private static void insert(GameTestHelper test, IItemHandler handler, int slot, ItemStack ingredient) {
        test.assertFalse(ingredient.isEmpty(), "Recipe ingredient exists");
        test.assertTrue(handler.insertItem(slot, ingredient, false).isEmpty(), "Input accepts " + ingredient);
    }

    private static void assertOutput(GameTestHelper test, IItemHandler handler, ItemStack expected) {
        ItemStack output = handler.extractItem(0, Integer.MAX_VALUE, true);
        test.assertTrue(ItemStack.matches(output, expected), "Expected " + expected + " but found " + output);
    }

    private static void charge(GameTestHelper test) {
        var energy = test.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, test.absolutePos(MACHINE),
                Direction.UP);
        test.assertTrue(energy != null && energy.receiveEnergy(Integer.MAX_VALUE, false) > 0,
                "Machine accepts Forge Energy");
    }
}
