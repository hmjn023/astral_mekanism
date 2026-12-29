package ame_addon_tests;

import com.cyanogen.cognition.registries.RegisterFluids;

import ame_cognition.AMECognition;
import ame_cognition.Metamorpher;
import ame_dynamics.AMEDynamics;
import ame_dynamics.Squeezer;
import ame_the_valine.AMETheValine;
import ame_the_valine.ValineReactor;
import mekanism.api.RelativeSide;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.tile.TileEntityChemicalTank;
import mekanism.common.tile.TileEntityFluidTank;
import mekanism.common.tile.component.config.DataType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class EjectionGameTests {
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);

    private static ChestBlockEntity chest(GameTestHelper test, Direction side) {
        test.setBlock(CENTER.relative(side), Blocks.CHEST);
        return test.getBlockEntity(CENTER.relative(side));
    }

    @GameTest(template = "empty")
    public static void changedFaceTransfersOnlyTheAcceptedCount(GameTestHelper test) {
        test.setBlock(CENTER, Attribute.setFacing(AMEDynamics.SQUEEZERS.get(AMEDynamics.Tier.ASTRAL).defaultState(),
                Direction.EAST));
        Squeezer machine = test.getBlockEntity(CENTER);
        var config = machine.getConfig().getConfig(TransmissionType.ITEM);
        var first = chest(test, RelativeSide.LEFT.getDirection(machine.getDirection()));
        var second = chest(test, RelativeSide.RIGHT.getDirection(machine.getDirection()));
        config.setDataType(DataType.OUTPUT, RelativeSide.LEFT);
        config.setDataType(DataType.INPUT, RelativeSide.RIGHT);
        config.setEjecting(false);
        first.setItem(0, new ItemStack(Items.BRICK, 60));
        for (int i = 1; i < first.getContainerSize(); i++) {
            first.setItem(i, new ItemStack(Items.DIRT, 64));
        }
        var slots = machine.getInventorySlots(null);
        slots.getFirst().setStack(new ItemStack(Items.BRICKS, 3));
        machine.energy().setEnergy(30_000);
        test.startSequence().thenExecuteAfter(3, () -> {
            test.assertValueEqual(slots.get(1).getCount(), 12, "Disabled ejection");
            test.assertValueEqual(first.getItem(0).getCount(), 60, "Disabled transfer");
            config.setEjecting(true);
        }).thenExecuteAfter(12, () -> {
            test.assertValueEqual(first.getItem(0).getCount(), 64, "Partial transfer");
            test.assertValueEqual(slots.get(1).getCount(), 8, "Only four accepted bricks should leave the machine");
            test.assertTrue(second.isEmpty(), "Sent to the old output side");
            config.setDataType(DataType.NONE, RelativeSide.LEFT);
            config.setDataType(DataType.INPUT_OUTPUT, RelativeSide.RIGHT);
            slots.getFirst().setStack(new ItemStack(Items.BRICKS));
        }).thenExecuteAfter(15, () -> {
            test.assertTrue(slots.get(1).isEmpty(), "Completed transfer did not debit machine output");
            test.assertValueEqual(slots.getFirst().getCount(), 1, "Exported unprocessed input");
            test.assertTrue(ItemStack.matches(second.getItem(0), new ItemStack(Items.BRICK, 8)) && second.getItem(1).isEmpty(),
                    "Duplicated bricks after changing the output face");
        }).thenSucceed();
    }

    @GameTest(template = "empty")
    public static void metamorpherEjectsProductsAndRemaindersOnce(GameTestHelper test) {
        test.setBlock(CENTER, AMECognition.METAMORPHERS.get(AMECognition.Tier.ASTRAL).defaultState());
        Metamorpher machine = test.getBlockEntity(CENTER);
        var target = chest(test, RelativeSide.RIGHT.getDirection(machine.getDirection()));
        machine.getConfig().getConfig(TransmissionType.ITEM).setEjecting(true);
        machine.tank().setStack(new FluidStack(RegisterFluids.COGNITIUM_SOURCE.get(), 20));
        var slots = machine.getInventorySlots(null);
        slots.get(0).setStack(new ItemStack(Items.HONEY_BOTTLE, 2));
        slots.get(1).setStack(new ItemStack(Items.WATER_BUCKET));
        slots.get(2).setStack(new ItemStack(Items.MILK_BUCKET));
        test.runAfterDelay(45, () -> {
            test.assertTrue(slots.stream().allMatch(slot -> slot.isEmpty()), "Retained exported ingredients or outputs");
            test.assertValueEqual(target.countItem(Items.SUGAR), 3, "Sugar delivered");
            test.assertValueEqual(target.countItem(Items.GLASS_BOTTLE), 2, "Glass bottles delivered");
            test.assertValueEqual(target.countItem(Items.BUCKET), 2, "Buckets delivered from two slots");
            test.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void squeezerTransfersWaterWithoutLosingItems(GameTestHelper test) {
        test.setBlock(CENTER, AMEDynamics.SQUEEZERS.get(AMEDynamics.Tier.ASTRAL).defaultState());
        Squeezer machine = test.getBlockEntity(CENTER);
        test.setBlock(CENTER.above(), MekanismBlocks.BASIC_FLUID_TANK.get());
        TileEntityFluidTank tank = test.getBlockEntity(CENTER.above());
        machine.getConfig().getConfig(TransmissionType.FLUID).setEjecting(true);
        machine.getInventorySlots(null).getFirst().setStack(new ItemStack(Items.WET_SPONGE, 3));
        machine.energy().setEnergy(30_000);
        test.succeedWhen(() -> {
            test.assertValueEqual(tank.getFluidTanks(null).getFirst().getFluidAmount(), 150, "Water transferred");
            test.assertTrue(machine.outputTank().isEmpty(), "Transferred water was retained");
            test.assertValueEqual(machine.getInventorySlots(null).get(1).getCount(), 3, "Sponge output");
        });
    }

    @GameTest(template = "empty")
    public static void reactorSeparatesBothChemicalsAndExportsPower(GameTestHelper test) {
        test.setBlock(CENTER, Attribute.setFacing(AMETheValine.REACTOR.defaultState(), Direction.WEST));
        ValineReactor reactor = test.getBlockEntity(CENTER);
        var recipe = test.getLevel().getRecipeManager().getAllRecipesFor(AMETheValine.RECIPES.get()).stream()
                .filter(holder -> holder.id().getPath().equals("sodium")).findFirst().orElseThrow().value();
        var tanks = reactor.getChemicalTanks(null);
        var first = receiver(test, RelativeSide.RIGHT.getDirection(reactor.getDirection()));
        var second = receiver(test, Direction.DOWN);
        test.setBlock(CENTER.west(), AMEDynamics.SQUEEZERS.get(AMEDynamics.Tier.ESSENTIAL).getBlock());
        Squeezer sink = test.getBlockEntity(CENTER.west());
        var energyConfig = reactor.getConfig().getConfig(TransmissionType.ENERGY);
        energyConfig.setDataType(DataType.NONE, RelativeSide.RIGHT);
        energyConfig.setDataType(DataType.OUTPUT, RelativeSide.FRONT);
        energyConfig.setEjecting(true);
        reactor.getConfig().getConfig(TransmissionType.CHEMICAL).setEjecting(true);
        tanks.get(0).setStack(recipe.leftInput().getRepresentations().getFirst().copy());
        tanks.get(1).setStack(recipe.rightInput().getRepresentations().getFirst().copy());
        test.succeedWhen(() -> {
            test.assertValueEqual(first.getChemicalTank().getStack(), recipe.leftOutput(), "First product");
            test.assertValueEqual(second.getChemicalTank().getStack(), recipe.rightOutput(), "Second product");
            test.assertTrue(tanks.stream().allMatch(tank -> tank.isEmpty()), "Residual chemicals");
            test.assertValueEqual(sink.energy().getEnergy(), sink.energy().getMaxEnergy(), "Power to adjacent machine");
            test.assertValueEqual(sink.energy().getEnergy() + reactor.energy().getEnergy(), recipe.energy(), "Total energy");
        });
    }

    private static TileEntityChemicalTank receiver(GameTestHelper test, Direction side) {
        var pos = CENTER.relative(side);
        test.setBlock(pos, MekanismBlocks.BASIC_CHEMICAL_TANK.get());
        TileEntityChemicalTank tank = test.getBlockEntity(pos);
        var config = tank.getConfig().getConfig(TransmissionType.CHEMICAL);
        config.setDataType(DataType.INPUT, RelativeSide.fromDirections(tank.getDirection(), side.getOpposite()));
        config.setEjecting(false);
        return tank;
    }
}
