package astral_mekanism.gametest;

import java.util.UUID;

import com.mojang.authlib.GameProfile;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import astral_mekanism.block.blockentity.storage.BEEvenlyInserter;
import astral_mekanism.block.blockentity.storage.BEItemSortableStorage;
import astral_mekanism.block.blockentity.storage.BERatioSeparator;
import astral_mekanism.block.blockentity.storage.BEXpTank;
import astral_mekanism.registries.AMEItems;
import astral_mekanism.registries.AMEMachines;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.RelativeSide;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.machine.TileEntityCrusher;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class StorageOperationGameTests {
    private static final BlockPos MACHINE = new BlockPos(4, 1, 4);

    @GameTest(template = "empty")
    public static void ratioSeparatorSplitsItemsFluidsAndChemicals(GameTestHelper test) {
        test.setBlock(MACHINE, AMEMachines.RATIO_SEPARATOR.getBlock());
        BERatioSeparator machine = test.getBlockEntity(MACHINE);
        for (var type : new TransmissionType[] { TransmissionType.ITEM, TransmissionType.FLUID, TransmissionType.CHEMICAL }) {
            machine.setValue(type, true, 2);
            machine.setValue(type, false, 3);
        }
        var slots = machine.getInventorySlots(null);
        insert(test, slots.getFirst(), new ItemStack(Items.IRON_INGOT, 11));
        test.assertTrue(machine.inputFluidTank.insert(new FluidStack(Fluids.WATER, 11), Action.EXECUTE,
                AutomationType.MANUAL).isEmpty(), "Ratio Separator rejected water");
        test.assertTrue(machine.inputChemicalTank.insert(MekanismChemicals.HYDROGEN.asStack(11), Action.EXECUTE,
                AutomationType.MANUAL).isEmpty(), "Ratio Separator rejected hydrogen");

        test.succeedWhen(() -> {
            assertStack(test, slots.get(1), new ItemStack(Items.IRON_INGOT, 4));
            assertStack(test, slots.get(2), new ItemStack(Items.IRON_INGOT, 6));
            assertStack(test, slots.getFirst(), new ItemStack(Items.IRON_INGOT));
            test.assertValueEqual(machine.outputFluidTankA.getFluidAmount(), 4, "Fluid output A");
            test.assertValueEqual(machine.outputFluidTankB.getFluidAmount(), 6, "Fluid output B");
            test.assertValueEqual(machine.inputFluidTank.getFluidAmount(), 1, "Remaining water");
            test.assertValueEqual(machine.outputChemicalTankA.getStored(), 4L, "Chemical output A");
            test.assertValueEqual(machine.outputChemicalTankB.getStored(), 6L, "Chemical output B");
            test.assertValueEqual(machine.inputChemicalTank.getStored(), 1L, "Remaining hydrogen");
        });
    }

    @GameTest(template = "empty")
    public static void evenlyInserterSuppliesBothNeighbors(GameTestHelper test) {
        test.setBlock(MACHINE, AMEMachines.EVENLY_INSERTER.getBlock());
        BEEvenlyInserter machine = test.getBlockEntity(MACHINE);
        var config = machine.getConfig().getConfig(TransmissionType.ITEM);
        var left = placeInputNeighbor(test, machine, RelativeSide.LEFT);
        var right = placeInputNeighbor(test, machine, RelativeSide.RIGHT);
        config.setDataType(DataType.OUTPUT, RelativeSide.LEFT);
        config.setDataType(DataType.OUTPUT, RelativeSide.RIGHT);
        var source = machine.getInventorySlots(null).getFirst();
        insert(test, source, new ItemStack(Items.SANDSTONE, 9));

        test.succeedWhen(() -> {
            assertStack(test, left, new ItemStack(Items.SANDSTONE, 4));
            assertStack(test, right, new ItemStack(Items.SANDSTONE, 4));
            assertStack(test, source, new ItemStack(Items.SANDSTONE));
        });
    }

    private static IInventorySlot placeInputNeighbor(GameTestHelper test, BEEvenlyInserter machine, RelativeSide side) {
        var direction = side.getDirection(machine.getDirection());
        var pos = MACHINE.relative(direction);
        test.setBlock(pos, MekanismBlocks.CRUSHER.get());
        TileEntityCrusher receiver = test.getBlockEntity(pos);
        var inputSide = RelativeSide.fromDirections(receiver.getDirection(), direction.getOpposite());
        receiver.getConfig().getConfig(TransmissionType.ITEM).setDataType(DataType.INPUT, inputSide);
        return receiver.getInventorySlots(null).getFirst();
    }

    @GameTest(template = "empty")
    public static void sortableStorageRoutesFilteredAndUnmatchedItems(GameTestHelper test) {
        test.setBlock(MACHINE, AMEMachines.ITEM_SORTABLE_STORAGE.getBlock());
        BEItemSortableStorage machine = test.getBlockEntity(MACHINE);
        var card = AMEItems.FILTER_CARD.get().getDefaultInstance();
        AMEItems.FILTER_CARD.get().getConfigInventory(card).setStack(0, new GenericStack(AEItemKey.of(Items.IRON_INGOT), 1));
        var slots = machine.getInventorySlots(null);
        insert(test, slots.get(27), card);
        insert(test, slots.getFirst(), new ItemStack(Items.IRON_INGOT, 3));
        insert(test, slots.get(1), new ItemStack(Items.GOLD_INGOT, 4));
        var config = machine.getConfig().getConfig(TransmissionType.ITEM);
        config.setDataType(DataType.OUTPUT_1, RelativeSide.LEFT);
        var output = machine.getInventorySlots(RelativeSide.LEFT.getDirection(machine.getDirection())).getFirst();

        test.succeedWhen(() -> {
            assertStack(test, output, new ItemStack(Items.IRON_INGOT, 3));
            test.assertTrue(slots.stream().anyMatch(slot -> ItemStack.matches(slot.getStack(), new ItemStack(Items.GOLD_INGOT, 4))),
                    "Unmatched input was lost");
            test.assertTrue(slots.getFirst().isEmpty() && slots.get(1).isEmpty(), "Sorting retained input slots");
        });
    }

    @GameTest(template = "empty")
    public static void xpTankStoresAndReturnsPlayerExperience(GameTestHelper test) {
        test.setBlock(MACHINE, AMEMachines.XP_TANK.getBlock());
        BEXpTank machine = test.getBlockEntity(MACHINE);
        var player = new FakePlayer(test.getLevel(), new GameProfile(UUID.randomUUID(), "xp-tank-player"));
        player.experienceLevel = 1;
        player.experienceProgress = 0;
        player.totalExperience = 7;
        machine.receiveXP(player, 1);
        test.assertValueEqual(player.experienceLevel, 0, "Deposited level");
        test.assertValueEqual(machine.getInfusionTank().getStored(), 700L, "Stored experience");
        machine.giveXp(player, 1);
        test.assertValueEqual(player.experienceLevel, 1, "Returned level");
        test.assertValueEqual(machine.getInfusionTank().getStored(), 0L, "Remaining experience");
        test.succeed();
    }

    private static void insert(GameTestHelper test, IInventorySlot slot, ItemStack stack) {
        test.assertTrue(slot.insertItem(stack, Action.EXECUTE, AutomationType.MANUAL).isEmpty(), "Rejected " + stack);
    }

    private static void assertStack(GameTestHelper test, IInventorySlot slot, ItemStack stack) {
        test.assertTrue(ItemStack.matches(slot.getStack(), stack), "Expected " + stack + " but found " + slot.getStack());
    }
}
