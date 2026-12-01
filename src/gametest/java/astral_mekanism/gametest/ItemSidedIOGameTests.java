package astral_mekanism.gametest;

import astral_mekanism.AMETier;
import astral_mekanism.block.blockentity.astralfactory.BEAstralEnergizedSmeltingFactory;
import astral_mekanism.block.blockentity.enchantedmachine.electric.BEEnchantedCrusher;
import astral_mekanism.block.blockentity.normalmachine.BEMekanicalInscriber;
import astral_mekanism.registries.AMEItems;
import astral_mekanism.registries.AMEMachines;
import mekanism.api.RelativeSide;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.lib.transmitter.ConnectionType;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.interfaces.ISideConfiguration;
import mekanism.common.tile.transmitter.TileEntityLogisticalTransporter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class ItemSidedIOGameTests {
    private static final BlockPos MACHINE = new BlockPos(4, 1, 4);

    @GameTest(template = "empty", timeoutTicks = 130)
    public static void inscriberSidedItemGroupsKeepTheirSlotRoles(GameTestHelper test) {
        BEMekanicalInscriber machine = place(test, AMEMachines.MEKANICAL_INSCRIBER.getBlock());
        clearItemSides(machine);
        setItemSide(machine, RelativeSide.LEFT, DataType.INPUT_1);
        setItemSide(machine, RelativeSide.TOP, DataType.INPUT_2);
        setItemSide(machine, RelativeSide.BOTTOM, DataType.OUTPUT);
        var ingredient = itemHandler(test, machine, RelativeSide.LEFT, 1);
        var presses = itemHandler(test, machine, RelativeSide.TOP, 2);
        var output = itemHandler(test, machine, RelativeSide.BOTTOM, 1);
        assertNoSlots(test, machine, RelativeSide.RIGHT);

        var press = AMEItems.PHOTON_PROCESSOR_PRESS.asStack();
        var ingot = AMEItems.ASTRAL_GLOWSTONE_INGOT.asStack();
        test.assertTrue(ItemStack.matches(ingredient.insertItem(0, press.copy(), false), press),
                "The middle input accepted a press");
        test.assertTrue(ItemStack.matches(presses.insertItem(0, ingot.copy(), false), ingot),
                "The top press input accepted the ingredient");
        test.assertTrue(ItemStack.matches(presses.insertItem(1, ingot.copy(), false), ingot),
                "The bottom press input accepted the ingredient");
        test.assertTrue(ItemStack.matches(output.insertItem(0, ingot.copy(), false), ingot),
                "The output face accepted input");
        insert(test, presses, 0, press);
        insert(test, ingredient, 0, ingot);
        test.assertTrue(presses.extractItem(0, 1, false).isEmpty(), "The press input allowed extraction");
        test.assertTrue(ingredient.extractItem(0, 1, false).isEmpty(), "The middle input allowed extraction");
        charge(test, machine);

        test.succeedWhen(() -> {
            var expected = AMEItems.PRINTED_PHOTON_PROCESSOR.asStack();
            assertStack(test, output.extractItem(0, 1, true), expected, "Selected output face serves the processor");
            assertStack(test, presses.getStackInSlot(0), press, "Top slot retains the press");
            test.assertTrue(ingredient.getStackInSlot(0).isEmpty() && presses.getStackInSlot(1).isEmpty(),
                    "The middle ingredient is consumed and the bottom slot remains empty");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void factorySidedHandlersCoverFirstAndLastPagedLanes(GameTestHelper test) {
        BEAstralEnergizedSmeltingFactory machine = place(test,
                AMEMachines.ASTRAL_ENERGIZED_SMELTING_FACTRIES.get(AMETier.ASTRAL).getBlock());
        clearItemSides(machine);
        setItemSide(machine, RelativeSide.TOP, DataType.INPUT);
        setItemSide(machine, RelativeSide.BOTTOM, DataType.OUTPUT);
        setItemSide(machine, RelativeSide.BACK, DataType.ENERGY);
        int laneCount = AMETier.ASTRAL.processes;
        var input = itemHandler(test, machine, RelativeSide.TOP, laneCount);
        var output = itemHandler(test, machine, RelativeSide.BOTTOM, laneCount);
        var energy = itemHandler(test, machine, RelativeSide.BACK, 1);
        assertNoSlots(test, machine, RelativeSide.FRONT);

        var rawIron = new ItemStack(Items.RAW_IRON);
        test.assertTrue(ItemStack.matches(energy.insertItem(0, rawIron.copy(), false), rawIron),
                "The energy slot accepted ore");
        test.assertTrue(ItemStack.matches(output.insertItem(laneCount - 1, rawIron.copy(), false), rawIron),
                "The last output lane accepted ore");
        insert(test, input, 0, rawIron);
        insert(test, input, laneCount - 1, new ItemStack(Items.RAW_GOLD));
        test.assertTrue(input.extractItem(laneCount - 1, 1, false).isEmpty(), "The last input lane allowed extraction");
        charge(test, machine);

        test.succeedWhen(() -> {
            assertStack(test, output.extractItem(0, 1, true), new ItemStack(Items.IRON_INGOT), "First output lane");
            assertStack(test, output.extractItem(laneCount - 1, 1, true), new ItemStack(Items.GOLD_INGOT), "Last output lane");
            test.assertTrue(input.getStackInSlot(0).isEmpty() && input.getStackInSlot(laneCount - 1).isEmpty(),
                    "The first and last input lanes were consumed");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 260)
    public static void transporterFeedsCrusherAndAutoEjectFollowsChangedFaces(GameTestHelper test) {
        test.setBlock(MACHINE, Attribute.setFacing(AMEMachines.ENCHANTED_CRUSHER.getBlock().defaultBlockState(),
                Direction.EAST));
        BEEnchantedCrusher machine = test.getBlockEntity(MACHINE);
        clearItemSides(machine);
        setItemSide(machine, RelativeSide.RIGHT, DataType.OUTPUT);
        var config = machine.getConfig().getConfig(TransmissionType.ITEM);
        config.setEjecting(false);

        Direction left = RelativeSide.LEFT.getDirection(machine.getDirection());
        BlockPos pipePosition = MACHINE.relative(left);
        var source = placeChest(test, pipePosition.relative(left));
        var right = placeChest(test, MACHINE.relative(RelativeSide.RIGHT.getDirection(machine.getDirection())));
        var front = placeChest(test, MACHINE.relative(machine.getDirection()));
        test.setBlock(pipePosition, MekanismBlocks.ULTIMATE_LOGISTICAL_TRANSPORTER.get());
        TileEntityLogisticalTransporter pipe = test.getBlockEntity(pipePosition);
        pipe.getTransmitter().setConnectionTypeRaw(left, ConnectionType.PULL);
        pipe.getTransmitter().refreshConnections();
        charge(test, machine);
        var sandstone = new ItemStack(Items.SANDSTONE);
        source.setItem(0, sandstone.copy());
        var rightOutput = itemHandler(test, machine, RelativeSide.RIGHT, 1);
        var sand = new ItemStack(Items.SAND, 2);

        test.startSequence().thenExecuteFor(20, () -> {
            assertStack(test, source.getItem(0), sandstone, "PULL leaves the source untouched with no input face");
            test.assertTrue(rightOutput.getStackInSlot(0).isEmpty(), "The disabled crusher face accepted input");
        }).thenExecute(() -> setItemSide(machine, RelativeSide.LEFT, DataType.INPUT)).thenWaitUntil(() -> {
            test.assertTrue(source.isEmpty(), "The pulling transporter did not extract from its source chest");
            assertStack(test, rightOutput.extractItem(0, 2, true), sand, "Transporter-fed crusher output");
        }).thenExecuteFor(12, () -> {
            assertStack(test, rightOutput.getStackInSlot(0), sand, "Disabled auto-eject retains the output");
            test.assertTrue(right.isEmpty() && front.isEmpty(), "Auto-eject was disabled while a chest received items");
        }).thenExecute(() -> {
            for (int slot = 0; slot < right.getContainerSize(); slot++) {
                right.setItem(slot, new ItemStack(Items.DIRT, 64));
            }
            config.setEjecting(true);
        }).thenExecuteFor(12, () -> {
            assertStack(test, rightOutput.getStackInSlot(0), sand, "A full output chest cannot lose the product");
            test.assertTrue(front.isEmpty(), "A full output chest diverted items to a disabled face");
        }).thenExecute(right::clearContent).thenWaitUntil(() -> {
            assertStack(test, right.getItem(0), sand, "Right chest receives the first batch by auto-eject");
            test.assertTrue(front.isEmpty() && rightOutput.getStackInSlot(0).isEmpty(), "Only the selected output receives items");
        }).thenExecute(() -> {
            setItemSide(machine, RelativeSide.RIGHT, DataType.NONE);
            setItemSide(machine, RelativeSide.FRONT, DataType.OUTPUT);
            assertNoSlots(test, machine, RelativeSide.RIGHT);
            itemHandler(test, machine, RelativeSide.FRONT, 1);
            source.setItem(0, sandstone.copy());
        }).thenWaitUntil(() -> {
            assertStack(test, front.getItem(0), sand, "Front chest receives the second batch after switching faces");
            assertStack(test, right.getItem(0), sand, "Former output chest does not receive the second batch");
            test.assertTrue(source.isEmpty(), "Source chest retained its second batch");
        }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void crusherResumesAfterClearingItsFullOutput(GameTestHelper test) {
        BEEnchantedCrusher machine = place(test, AMEMachines.ENCHANTED_CRUSHER.getBlock());
        clearItemSides(machine);
        setItemSide(machine, RelativeSide.TOP, DataType.INPUT);
        setItemSide(machine, RelativeSide.RIGHT, DataType.OUTPUT);
        var input = itemHandler(test, machine, RelativeSide.TOP, 1);
        var output = itemHandler(test, machine, RelativeSide.RIGHT, 1);
        var stored = new ItemStack(Items.SAND, 64);
        var sandstone = new ItemStack(Items.SANDSTONE);
        machine.getInventorySlots(null).get(1).setStack(stored.copy());
        charge(test, machine);
        insert(test, input, 0, sandstone);
        long suppliedEnergy = machine.getEnergyContainer().getEnergy();

        test.startSequence().thenWaitUntil(() -> {
            test.assertTrue(machine.getWarningCheck(RecipeError.NOT_ENOUGH_OUTPUT_SPACE).getAsBoolean(),
                    "The crusher did not report being blocked by a full output");
            assertStack(test, input.getStackInSlot(0), sandstone, "The stalled crusher retains the input");
            test.assertValueEqual(machine.getEnergyContainer().getEnergy(), suppliedEnergy, "The stalled crusher uses no energy");
        }).thenExecute(() -> assertStack(test, output.extractItem(0, 64, false), stored, "Drain the configured output face"))
                .thenWaitUntil(() -> {
                    assertStack(test, output.getStackInSlot(0), new ItemStack(Items.SAND, 2), "The crusher resumes automatically");
                    test.assertTrue(input.getStackInSlot(0).isEmpty(), "The crusher retained the resumed input");
                }).thenSucceed();
    }

    private static <BE extends TileEntityMekanism> BE place(GameTestHelper test, Block block) {
        test.setBlock(MACHINE, block);
        return test.getBlockEntity(MACHINE);
    }

    private static ChestBlockEntity placeChest(GameTestHelper test, BlockPos position) {
        test.setBlock(position, Blocks.CHEST);
        return test.getBlockEntity(position);
    }

    private static <BE extends TileEntityMekanism & ISideConfiguration> void clearItemSides(BE machine) {
        for (var side : RelativeSide.values()) {
            setItemSide(machine, side, DataType.NONE);
        }
    }

    private static <BE extends TileEntityMekanism & ISideConfiguration> void setItemSide(BE machine, RelativeSide side,
            DataType type) {
        var component = machine.getConfig();
        if (component.getConfig(TransmissionType.ITEM).setDataType(type, side)) {
            component.sideChanged(TransmissionType.ITEM, side);
        }
    }

    private static IItemHandler itemHandler(GameTestHelper test, TileEntityMekanism machine, RelativeSide side, int slots) {
        var handler = test.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, machine.getBlockPos(),
                side.getDirection(machine.getDirection()));
        test.assertTrue(handler != null, "Missing item handler on " + side);
        test.assertValueEqual(handler.getSlots(), slots, "Item slots on " + side);
        return handler;
    }

    private static void assertNoSlots(GameTestHelper test, TileEntityMekanism machine, RelativeSide side) {
        var handler = test.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, machine.getBlockPos(),
                side.getDirection(machine.getDirection()));
        test.assertTrue(handler == null || handler.getSlots() == 0, "Unconfigured face leaked item slots on " + side);
    }

    private static void insert(GameTestHelper test, IItemHandler handler, int slot, ItemStack stack) {
        test.assertTrue(handler.insertItem(slot, stack.copy(), false).isEmpty(), "Rejected " + stack + " in slot " + slot);
    }

    private static void charge(GameTestHelper test, TileEntityMekanism machine) {
        var energy = test.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, machine.getBlockPos(), Direction.UP);
        test.assertTrue(energy != null && energy.receiveEnergy(Integer.MAX_VALUE, false) > 0, "Machine rejected Forge Energy");
    }

    private static void assertStack(GameTestHelper test, ItemStack actual, ItemStack expected, String reason) {
        test.assertTrue(ItemStack.matches(actual, expected), reason + " expected " + expected + ", got " + actual);
    }
}
