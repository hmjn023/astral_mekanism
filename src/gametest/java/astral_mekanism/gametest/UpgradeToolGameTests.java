package astral_mekanism.gametest;

import appeng.api.config.Actionable;
import appeng.api.features.GridLinkables;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.blockentity.networking.WirelessAccessPointBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import astral_mekanism.block.blockentity.storage.BEUniversalStorage;
import astral_mekanism.enums.AMEUpgrade;
import astral_mekanism.registries.AMEItems;
import astral_mekanism.registries.AMEMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class UpgradeToolGameTests {
    private static final BlockPos MACHINE = new BlockPos(2, 1, 4);
    private static final BlockPos DRIVE = new BlockPos(4, 1, 2);
    private static final BlockPos ACCESS_POINT = DRIVE.east();

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void upgradeToolAppliesConfiguredUpgradesFromWirelessMeGrid(GameTestHelper test) {
        test.setBlock(MACHINE, AMEMachines.UNIVERSAL_STORAGE.getBlock());
        test.setBlock(DRIVE.west(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        test.setBlock(DRIVE, AEBlocks.DRIVE.block());
        var accessPointBlock = AEBlocks.WIRELESS_ACCESS_POINT.block();
        test.setBlock(ACCESS_POINT, accessPointBlock.getOrientationStrategy()
                .setFacing(accessPointBlock.defaultBlockState(), Direction.EAST));
        DriveBlockEntity drive = test.getBlockEntity(DRIVE);
        drive.getInternalInventory().setItemDirect(0, AEItems.ITEM_CELL_1K.stack());
        WirelessAccessPointBlockEntity accessPoint = test.getBlockEntity(ACCESS_POINT);
        BEUniversalStorage machine = test.getBlockEntity(MACHINE);
        long capacityBefore = machine.getFluidTank(0).getCapacity();

        var level = test.getLevel();
        var tool = AMEItems.MEK_MACHINE_UPGRADE_TOOL.get();
        var toolStack = tool.getDefaultInstance();
        var upgrade = AMEUpgrade.TANK_CAPACITY.getValue();
        var key = AEItemKey.of(AMEItems.TANK_CAPACITY_UPGRADE.get());
        tool.getConfigInventory(toolStack).setStack(0, new GenericStack(key, 1));
        var linkHandler = GridLinkables.get(tool);
        test.assertTrue(linkHandler != null, "Upgrade tool has no ME link handler");
        test.assertTrue(linkHandler.canLink(toolStack), "Upgrade tool refused wireless linking");
        linkHandler.link(toolStack, GlobalPos.of(level.dimension(), test.absolutePos(ACCESS_POINT)));
        var owner = test.makeMockPlayer(GameType.SURVIVAL);
        var visitor = test.makeMockPlayer(GameType.SURVIVAL);
        MachineToolSecurityGameTests.loadPrivateOwner(machine, owner);
        var target = test.absolutePos(MACHINE);
        var source = IActionSource.ofPlayer(owner);

        test.startSequence()
                .thenWaitUntil(() -> test.assertTrue(accessPoint.isActive() && drive.getMainNode().isOnline(),
                        "ME Drive or Wireless Access Point is offline"))
                .thenExecute(() -> {
                    var grid = tool.getLinkedGrid(toolStack, test.getLevel());
                    test.assertTrue(grid != null && grid == accessPoint.getGrid(),
                            "The upgrade tool did not find its linked grid");
                    var storage = grid.getStorageService().getInventory();
                    test.assertValueEqual(storage.insert(key, 2L, Actionable.MODULATE, source), 2L,
                            "Stock the configured upgrade in ME storage");
                    useTool(visitor, toolStack, target);
                    test.assertValueEqual(machine.getComponent().getUpgrades(upgrade), 0,
                            "Visitor must not upgrade the owner's private machine");
                    test.assertValueEqual(storage.extract(key, Long.MAX_VALUE, Actionable.SIMULATE, source), 2L,
                            "Denied operation must leave upgrades in ME storage");

                    test.assertTrue(useTool(owner, toolStack, target).consumesAction(),
                            "Upgrade tool rejected the owner's private machine");
                    test.assertValueEqual(machine.getComponent().getUpgrades(upgrade), 2, "Installed upgrade count");
                    test.assertValueEqual(storage.extract(key, Long.MAX_VALUE, Actionable.SIMULATE, source), 0L,
                            "Installed upgrades were withdrawn from ME storage");
                    test.assertTrue(machine.getFluidTank(0).getCapacity() > capacityBefore,
                            "Tank Capacity Upgrade did not enlarge the machine's fluid tank");
                })
                .thenSucceed();
    }

    private static InteractionResult useTool(Player player, ItemStack toolStack, BlockPos target) {
        player.setPos(Vec3.atBottomCenterOf(target.above()));
        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, toolStack);
        var use = new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(target), Direction.UP, target, false));
        return toolStack.useOn(use);
    }
}
