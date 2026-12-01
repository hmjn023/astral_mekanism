package astral_mekanism.gametest;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import astral_mekanism.block.blockentity.storage.BEEvenlyInserter;
import astral_mekanism.block.blockentity.storage.BEItemSortableStorage;
import astral_mekanism.block.blockentity.storage.BERatioSeparator;
import astral_mekanism.block.blockentity.storage.BEUniversalStorage;
import astral_mekanism.enumexpansion.AMEDataType;
import astral_mekanism.registries.AMEItems;
import astral_mekanism.registries.AMEMachines;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.RelativeSide;
import mekanism.api.chemical.IChemicalHandler;
import mekanism.api.fluid.IExtendedFluidHandler;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class StorageSidedIOGameTests {
    private static final BlockPos MACHINE = new BlockPos(4, 1, 4);
    private static final TransmissionType[] MEDIA = {
            TransmissionType.ITEM, TransmissionType.FLUID, TransmissionType.CHEMICAL
    };

    @GameTest(template = "empty", timeoutTicks = 90)
    public static void evenlyInserterRespectsReceiverSidesForAllMedia(GameTestHelper test) {
        test.setBlock(MACHINE, AMEMachines.EVENLY_INSERTER.getBlock());
        BEEvenlyInserter machine = test.getBlockEntity(MACHINE);
        Direction left = side(machine, RelativeSide.LEFT);
        Direction right = side(machine, RelativeSide.RIGHT);
        Direction top = Direction.UP;
        BEEvenlyInserter lockedItems = placeNeighbor(test, left, AMEMachines.EVENLY_INSERTER.getBlock());
        BEEvenlyInserter receiver = placeNeighbor(test, right, AMEMachines.EVENLY_INSERTER.getBlock());
        BEUniversalStorage lockedTanks = placeNeighbor(test, top, AMEMachines.UNIVERSAL_STORAGE.getBlock());

        setSide(lockedItems, TransmissionType.ITEM, left.getOpposite(), DataType.OUTPUT);
        setSide(machine, TransmissionType.ITEM, left, DataType.OUTPUT);
        setSide(machine, TransmissionType.ITEM, right, DataType.OUTPUT);
        for (var type : new TransmissionType[] { TransmissionType.FLUID, TransmissionType.CHEMICAL }) {
            setSide(lockedTanks, type, top.getOpposite(), DataType.OUTPUT);
            setSide(machine, type, top, DataType.OUTPUT);
            setSide(machine, type, right, DataType.OUTPUT);
        }

        var iron = new ItemStack(Items.IRON_INGOT, 8);
        var hydrogen = MekanismChemicals.HYDROGEN.asStack(34);
        var water = new FluidStack(Fluids.WATER, 8);
        test.assertValueEqual(items(test, lockedItems.getBlockPos(), left.getOpposite()).insertItem(0, iron, true)
                .getCount(), 8, "Output-only item capability rejects input");
        test.assertValueEqual(fluid(test, lockedTanks.getBlockPos(), top.getOpposite()).fill(water, FluidAction.SIMULATE),
                0, "Output-only fluid capability rejects input");
        test.assertValueEqual(chemical(test, lockedTanks.getBlockPos(), top.getOpposite())
                .insertChemical(hydrogen, Action.SIMULATE).getAmount(), 34L,
                "Output-only chemical capability rejects input");

        Direction front = side(machine, RelativeSide.FRONT);
        test.assertTrue(items(test, machine.getBlockPos(), front).insertItem(0, iron, false).isEmpty(), "Load items");
        test.assertValueEqual(fluid(test, machine.getBlockPos(), front).fill(water, FluidAction.EXECUTE), 8, "Load water");
        test.assertTrue(chemical(test, machine.getBlockPos(), front).insertChemical(hydrogen, Action.EXECUTE).isEmpty(),
                "Load hydrogen");

        test.startSequence().thenExecuteAfter(5, () -> {
            test.assertTrue(lockedItems.getInventorySlots(null).getFirst().isEmpty(),
                    "Evenly Inserter bypassed output-only item side");
            test.assertTrue(lockedTanks.getFluidTanks(null).stream().allMatch(tank -> tank.isEmpty()),
                    "Evenly Inserter bypassed output-only fluid side");
            test.assertTrue(lockedTanks.getChemicalTanks(null).stream().allMatch(tank -> tank.isEmpty()),
                    "Evenly Inserter bypassed output-only chemical side");
            test.assertTrue(ItemStack.matches(receiver.getInventorySlots(null).getFirst().getStack(), iron),
                    "All items reach the input side");
            test.assertValueEqual(receiver.fluidTank.getFluidAmount(), 8, "All water reaches the input side");
            test.assertValueEqual(receiver.chemicalTank.getStored(), 34L, "All hydrogen reaches the input side");
        }).thenExecute(() -> {
            setSide(lockedItems, TransmissionType.ITEM, left.getOpposite(), DataType.INPUT);
            setSide(lockedTanks, TransmissionType.FLUID, top.getOpposite(), DataType.INPUT);
            setSide(lockedTanks, TransmissionType.CHEMICAL, top.getOpposite(), DataType.INPUT);
            test.assertTrue(items(test, machine.getBlockPos(), front).insertItem(0, iron.copyWithCount(9), false).isEmpty(),
                    "Reload items after changing target faces");
            test.assertValueEqual(fluid(test, machine.getBlockPos(), front)
                    .fill(water.copyWithAmount(11), FluidAction.EXECUTE), 11, "Reload water after changing target faces");
            test.assertTrue(chemical(test, machine.getBlockPos(), front)
                    .insertChemical(hydrogen.copyWithAmount(35), Action.EXECUTE).isEmpty(),
                    "Reload hydrogen after changing target faces");
        }).thenWaitUntil(() -> {
            test.assertValueEqual(lockedItems.getInventorySlots(null).getFirst().getCount(), 4,
                    "Newly enabled item face receives its share");
            test.assertValueEqual(receiver.getInventorySlots(null).getFirst().getCount(), 12,
                    "Existing item face receives its share");
            for (var tank : lockedTanks.getFluidTanks(null)) {
                test.assertValueEqual(tank.getFluidAmount(), 2, "Water shared with every newly enabled tank");
            }
            for (var tank : lockedTanks.getChemicalTanks(null)) {
                test.assertValueEqual(tank.getStored(), 2L, "Hydrogen shared with every newly enabled tank");
            }
            test.assertValueEqual(receiver.fluidTank.getFluidAmount(), 10, "Water shared with the original receiver");
            test.assertValueEqual(receiver.chemicalTank.getStored(), 36L, "Hydrogen shared with the original receiver");
            test.assertValueEqual(machine.getInventorySlots(null).getFirst().getCount(), 1, "Item remainder stays buffered");
            test.assertValueEqual(machine.fluidTank.getFluidAmount(), 1, "Water remainder stays buffered");
            test.assertValueEqual(machine.chemicalTank.getStored(), 1L, "Hydrogen remainder stays buffered");
        }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 90)
    public static void universalStorageAccessesTheLastSlotAndTanksThroughTheirAssignedSides(GameTestHelper test) {
        test.setBlock(MACHINE, AMEMachines.UNIVERSAL_STORAGE.getBlock());
        BEUniversalStorage machine = test.getBlockEntity(MACHINE);
        Direction right = side(machine, RelativeSide.RIGHT);
        Direction front = side(machine, RelativeSide.FRONT);
        Direction back = side(machine, RelativeSide.BACK);
        BEUniversalStorage receiver = placeNeighbor(test, right, AMEMachines.UNIVERSAL_STORAGE.getBlock());
        for (var type : MEDIA) {
            setSide(machine, type, front, DataType.INPUT);
            setSide(machine, type, right, DataType.OUTPUT);
            setSide(machine, type, back, DataType.NONE);
            setSide(receiver, type, right.getOpposite(), DataType.INPUT);
        }

        var itemIn = items(test, machine.getBlockPos(), front);
        var itemOut = items(test, machine.getBlockPos(), right);
        var waterIn = (IExtendedFluidHandler) fluid(test, machine.getBlockPos(), front);
        var hydrogenIn = chemical(test, machine.getBlockPos(), front);
        var copper = new ItemStack(Items.COPPER_INGOT, 7);
        var water = new FluidStack(Fluids.WATER, 7);
        var hydrogen = MekanismChemicals.HYDROGEN.asStack(7);
        test.assertValueEqual(itemIn.getSlots(), 81, "Item capability covers all three pages");
        test.assertValueEqual(waterIn.getTanks(), 4, "Fluid capability covers all tanks");
        test.assertValueEqual(hydrogenIn.getChemicalTanks(), 16, "Chemical capability covers all four pages");
        test.assertTrue(itemIn.insertItem(80, copper, false).isEmpty(), "Last item slot accepts copper");
        test.assertTrue(waterIn.insertFluid(3, water, Action.EXECUTE).isEmpty(), "Last fluid tank accepts water");
        test.assertTrue(hydrogenIn.insertChemical(15, hydrogen, Action.EXECUTE).isEmpty(),
                "Last chemical tank accepts hydrogen");
        test.assertTrue(itemIn.extractItem(80, 7, true).isEmpty(), "Item input-only face blocks extraction");
        test.assertTrue(waterIn.extractFluid(3, 7, Action.SIMULATE).isEmpty(), "Fluid input-only face blocks extraction");
        test.assertTrue(hydrogenIn.extractChemical(15, 7, Action.SIMULATE).isEmpty(),
                "Chemical input-only face blocks extraction");
        test.assertTrue(ItemStack.matches(itemOut.extractItem(80, 7, true), copper), "Item output face sees the last slot");
        test.assertTrue(items(test, machine.getBlockPos(), back) == null && fluid(test, machine.getBlockPos(), back) == null
                && chemical(test, machine.getBlockPos(), back) == null, "Disabled sides expose no capabilities");

        for (var type : MEDIA) {
            machine.getConfig().getConfig(type).setEjecting(true);
        }
        test.succeedWhen(() -> assertContents(test, receiver, 7));
    }

    @GameTest(template = "empty", timeoutTicks = 90)
    public static void ratioSeparatorAutomaticallyEjectsTheAssignedOutputGroup(GameTestHelper test) {
        test.setBlock(MACHINE, AMEMachines.RATIO_SEPARATOR.getBlock());
        BERatioSeparator machine = test.getBlockEntity(MACHINE);
        Direction left = side(machine, RelativeSide.LEFT);
        Direction right = side(machine, RelativeSide.RIGHT);
        Direction front = side(machine, RelativeSide.FRONT);
        BEUniversalStorage first = placeNeighbor(test, left, AMEMachines.UNIVERSAL_STORAGE.getBlock());
        BEUniversalStorage second = placeNeighbor(test, right, AMEMachines.UNIVERSAL_STORAGE.getBlock());
        for (var type : MEDIA) {
            machine.setValue(type, true, 2);
            machine.setValue(type, false, 3);
            setSide(machine, type, front, DataType.INPUT);
            setSide(machine, type, left, DataType.OUTPUT_1);
            setSide(machine, type, right, DataType.OUTPUT_2);
            setSide(first, type, left.getOpposite(), DataType.INPUT);
            setSide(second, type, right.getOpposite(), DataType.INPUT);
        }

        var copper = new ItemStack(Items.COPPER_INGOT, 10);
        var water = new FluidStack(Fluids.WATER, 10);
        var hydrogen = MekanismChemicals.HYDROGEN.asStack(10);
        test.assertTrue(items(test, machine.getBlockPos(), front).insertItem(0, copper, false).isEmpty(),
                "Input face accepts copper");
        test.assertValueEqual(fluid(test, machine.getBlockPos(), front).fill(water, FluidAction.EXECUTE), 10,
                "Input face accepts water");
        test.assertTrue(chemical(test, machine.getBlockPos(), front).insertChemical(hydrogen, Action.EXECUTE).isEmpty(),
                "Input face accepts hydrogen");
        for (var type : MEDIA) {
            machine.getConfig().getConfig(type).setEjecting(true);
        }

        test.succeedWhen(() -> {
            assertContents(test, first, 4);
            assertContents(test, second, 6);
            test.assertTrue(machine.outputFluidTankA.isEmpty() && machine.outputFluidTankB.isEmpty(), "Fluid outputs drained");
            test.assertTrue(machine.outputChemicalTankA.isEmpty() && machine.outputChemicalTankB.isEmpty(),
                    "Chemical outputs drained");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 90)
    public static void sortableStorageCombinedOutputRoutesWithoutLeakingInput(GameTestHelper test) {
        test.setBlock(MACHINE, AMEMachines.ITEM_SORTABLE_STORAGE.getBlock());
        BEItemSortableStorage machine = test.getBlockEntity(MACHINE);
        Direction left = side(machine, RelativeSide.LEFT);
        Direction right = side(machine, RelativeSide.RIGHT);
        test.setBlock(MACHINE.relative(left), Blocks.CHEST);
        test.setBlock(MACHINE.relative(right), Blocks.CHEST);
        setSide(machine, TransmissionType.ITEM, left, AMEDataType.OUTPUTleft);
        setSide(machine, TransmissionType.ITEM, right, AMEDataType.INPUT_OUTPUT2);
        machine.getConfig().getConfig(TransmissionType.ITEM).setEjecting(true);

        var filterCard = AMEItems.FILTER_CARD.get();
        var card = filterCard.getDefaultInstance();
        filterCard.getConfigInventory(card).setStack(0, new GenericStack(AEItemKey.of(Items.IRON_INGOT), 1));
        int secondFilterSlot = 27 + 9 + 18;
        test.assertTrue(machine.getInventorySlots(null).get(secondFilterSlot)
                .insertItem(card, Action.EXECUTE, AutomationType.MANUAL).isEmpty(), "Second filter slot accepts its card");

        var mixedFace = items(test, machine.getBlockPos(), right);
        var iron = new ItemStack(Items.IRON_INGOT, 3);
        var gold = new ItemStack(Items.GOLD_INGOT, 4);
        test.assertValueEqual(mixedFace.getSlots(), 45, "Combined side exposes 27 input and 18 filtered output slots");
        test.assertTrue(mixedFace.insertItem(0, iron, false).isEmpty(), "Combined face accepts filtered input");
        test.assertTrue(mixedFace.insertItem(1, gold, false).isEmpty(), "Combined face accepts unmatched input");
        test.assertTrue(mixedFace.extractItem(1, 4, true).isEmpty(), "Combined face cannot extract an unsorted input slot");

        test.succeedWhen(() -> {
            var filtered = items(test, machine.getBlockPos().relative(right), right.getOpposite());
            var unmatched = items(test, machine.getBlockPos().relative(left), left.getOpposite());
            test.assertTrue(ItemStack.matches(filtered.getStackInSlot(0), iron),
                    "Filter 2 should eject only iron to the combined face");
            test.assertTrue(ItemStack.matches(unmatched.getStackInSlot(0), gold),
                    "Unmatched output should eject gold to the other face");
            test.assertTrue(filtered.getStackInSlot(1).isEmpty() && unmatched.getStackInSlot(1).isEmpty(),
                    "Outputs must not leak to the wrong face");
        });
    }

    private static void assertContents(GameTestHelper test, BEUniversalStorage receiver, int expected) {
        var copper = new ItemStack(Items.COPPER_INGOT, expected);
        test.assertTrue(ItemStack.matches(receiver.getInventorySlots(null).getFirst().getStack(), copper),
                "Item output matched receiver at " + receiver.getBlockPos());
        test.assertValueEqual(receiver.getFluidTanks(null).stream().mapToInt(t -> t.getFluidAmount()).sum(), expected,
                "Received water");
        test.assertValueEqual(receiver.getChemicalTanks(null).stream().mapToLong(t -> t.getStored()).sum(),
                (long) expected, "Received hydrogen");
    }

    private static Direction side(TileEntityConfigurableMachine machine, RelativeSide relative) {
        return relative.getDirection(machine.getDirection());
    }

    private static void setSide(TileEntityConfigurableMachine machine, TransmissionType type, Direction direction,
            DataType dataType) {
        var side = RelativeSide.fromDirections(machine.getDirection(), direction);
        var config = machine.getConfig();
        if (config.getConfig(type).setDataType(dataType, side)) {
            config.sideChanged(type, side);
        }
    }

    private static <T extends TileEntityConfigurableMachine> T placeNeighbor(GameTestHelper test, Direction direction,
            Block block) {
        BlockPos position = MACHINE.relative(direction);
        test.setBlock(position, block);
        return test.getBlockEntity(position);
    }

    private static IItemHandler items(GameTestHelper test, BlockPos pos, Direction direction) {
        return test.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, pos, direction);
    }

    private static IFluidHandler fluid(GameTestHelper test, BlockPos pos, Direction direction) {
        return test.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, pos, direction);
    }

    private static IChemicalHandler chemical(GameTestHelper test, BlockPos pos, Direction direction) {
        return test.getLevel().getCapability(mekanism.common.capabilities.Capabilities.CHEMICAL.block(), pos, direction);
    }
}
