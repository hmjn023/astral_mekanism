package astral_mekanism.gametest;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.MEStorage;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import astral_mekanism.block.blockentity.appliedmachine.BEAppliedSmelter;
import astral_mekanism.registries.AMEItems;
import astral_mekanism.registries.AMEMachines;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.energy.IEnergyConversionHelper;
import mekanism.common.config.MekanismConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class AppliedOutputCapacityGameTests {

    private static final BlockPos MACHINE = new BlockPos(2, 1, 2);
    private static final BlockPos DRIVE = MACHINE.east();
    private static final int XP_PER_GOLD = 100;

    @GameTest(template = "empty", timeoutTicks = 125)
    public static void smelterWaitsForItemAndExperienceCapacity(GameTestHelper test) {
        test.setBlock(MACHINE, AMEMachines.APPLIED_SMELTER.getBlock());
        test.setBlock(DRIVE, AEBlocks.DRIVE.block());
        test.setBlock(DRIVE.east(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        BEAppliedSmelter machine = test.getBlockEntity(MACHINE);
        DriveBlockEntity drive = test.getBlockEntity(DRIVE);
        drive.getInternalInventory().setItemDirect(0, AEItems.ITEM_CELL_1K.stack());
        drive.getInternalInventory().setItemDirect(1, cell("appmek", "chemical_storage_cell_1k"));
        drive.getInternalInventory().setItemDirect(2, cell("appflux", "fe_1k_cell"));

        var rawGold = AEItemKey.of(Items.RAW_GOLD);
        var gold = AEItemKey.of(Items.GOLD_INGOT);
        var xp = machine.xpKey;
        var fe = machine.feKey;
        var source = IActionSource.empty();
        long energyPerGold = Math.max(1, IEnergyConversionHelper.INSTANCE.feConversion()
                .convertTo(MekanismConfig.usage.energizedSmelter.get()));

        test.startSequence()
                .thenWaitUntil(() -> test.assertTrue(machine.getMainNode().isOnline(), "ME grid is still booting"))
                .thenExecute(() -> {
                    MEStorage storage = machine.getMeStorage();
                    test.assertValueEqual(storage.insert(rawGold, 2, Actionable.MODULATE, source), 2L, "Stock raw gold");
                    test.assertValueEqual(storage.insert(fe, energyPerGold * 2, Actionable.MODULATE, source),
                            energyPerGold * 2, "Stock energy for both operations");
                    fill(test, storage, gold, 2);
                    fill(test, storage, xp, XP_PER_GOLD);

                    var itemCard = AMEItems.ITEM_INFORMATION_CARD.get();
                    var card = itemCard.getDefaultInstance();
                    itemCard.getConfigInventory(card).setStack(0, new GenericStack(rawGold, 1));
                    test.assertTrue(machine.getInventorySlots(null).getFirst()
                            .insertItem(card, Action.EXECUTE, AutomationType.MANUAL).isEmpty(), "Insert raw gold card");
                })
                .thenExecuteAfter(5, () -> {
                    MEStorage storage = machine.getMeStorage();
                    assertStored(test, storage, rawGold, 2L, "Both outputs full, raw gold unchanged");
                    assertStored(test, storage, fe, energyPerGold * 2, "Both outputs full, energy unchanged");
                    test.assertValueEqual(storage.extract(gold, 2, Actionable.MODULATE, source), 2L,
                            "Free item output capacity only");
                })
                .thenExecuteAfter(5, () -> {
                    MEStorage storage = machine.getMeStorage();
                    assertStored(test, storage, rawGold, 2L, "XP full, raw gold unchanged");
                    assertStored(test, storage, fe, energyPerGold * 2, "XP full, energy unchanged");
                    test.assertValueEqual(storage.extract(xp, XP_PER_GOLD - 1, Actionable.MODULATE, source),
                            (long) XP_PER_GOLD - 1, "Free too little XP room for an operation");
                })
                .thenExecuteAfter(5, () -> {
                    MEStorage storage = machine.getMeStorage();
                    assertStored(test, storage, rawGold, 2L, "Partial XP space, raw gold unchanged");
                    assertStored(test, storage, fe, energyPerGold * 2, "Partial XP space, energy unchanged");
                    test.assertValueEqual(storage.extract(xp, 1, Actionable.MODULATE, source), 1L,
                            "Free the last unit of XP capacity required for one operation");
                })
                .thenWaitUntil(() -> {
                    MEStorage storage = machine.getMeStorage();
                    assertStored(test, storage, rawGold, 1L, "One operation used its raw gold");
                    assertStored(test, storage, fe, energyPerGold, "One operation used its energy");
                    assertRoom(test, storage, gold, 2L, "One operation returned the gold ingot");
                    assertRoom(test, storage, xp, 0L, "One operation returned all its XP");
                })
                .thenExecute(() -> {
                    MEStorage storage = machine.getMeStorage();
                    test.assertValueEqual(storage.extract(xp, XP_PER_GOLD, Actionable.MODULATE, source),
                            (long) XP_PER_GOLD, "Free XP capacity for the last operation");
                })
                .thenWaitUntil(() -> {
                    MEStorage storage = machine.getMeStorage();
                    assertStored(test, storage, rawGold, 0L, "Last operation used its raw gold");
                    assertStored(test, storage, fe, 0L, "Last operation used its energy");
                    assertRoom(test, storage, xp, 0L, "Last operation returned all its XP");
                })
                .thenSucceed();
    }

    private static void fill(GameTestHelper test, MEStorage storage, AEKey key, int minimumRoom) {
        var source = IActionSource.empty();
        long room = storage.insert(key, Long.MAX_VALUE, Actionable.SIMULATE, source);
        test.assertTrue(room >= minimumRoom, "Not enough room to set up storage for " + key);
        test.assertValueEqual(storage.insert(key, room, Actionable.MODULATE, source), room, "Fill storage for " + key);
    }

    private static void assertStored(GameTestHelper test, MEStorage storage, AEKey key, long expected, String label) {
        test.assertValueEqual(storage.extract(key, Long.MAX_VALUE, Actionable.SIMULATE, IActionSource.empty()), expected,
                label);
    }

    private static void assertRoom(GameTestHelper test, MEStorage storage, AEKey key, long expected, String label) {
        test.assertValueEqual(storage.insert(key, Long.MAX_VALUE, Actionable.SIMULATE, IActionSource.empty()), expected,
                label);
    }

    private static ItemStack cell(String namespace, String path) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(namespace, path))
                .orElseThrow().getDefaultInstance();
    }
}
