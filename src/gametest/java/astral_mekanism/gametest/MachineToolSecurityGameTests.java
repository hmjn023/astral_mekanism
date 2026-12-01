package astral_mekanism.gametest;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import astral_mekanism.registries.AMEItems;
import mekanism.api.SerializationConstants;
import mekanism.api.security.SecurityMode;
import mekanism.common.content.miner.MinerItemStackFilter;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.tile.TileEntityBoundingBlock;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.machine.TileEntityDigitalMiner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class MachineToolSecurityGameTests {

    @GameTest(template = "empty")
    public static void filterToolRespectsSecurityOnDigitalMinerAndBoundingBlock(GameTestHelper test) {
        var machinePos = new BlockPos(3, 1, 3);
        var boundingPos = machinePos.above();
        test.setBlock(machinePos, MekanismBlocks.DIGITAL_MINER.defaultState());
        test.setBlock(boundingPos, MekanismBlocks.BOUNDING_BLOCK.defaultState());
        TileEntityDigitalMiner miner = test.getBlockEntity(machinePos);
        TileEntityBoundingBlock bounding = test.getBlockEntity(boundingPos);
        bounding.setMainLocation(test.absolutePos(machinePos), false);
        var owner = test.makeMockPlayer(GameType.SURVIVAL);
        var visitor = test.makeMockPlayer(GameType.SURVIVAL);
        loadPrivateOwner(miner, owner);

        var tool = AMEItems.DEGITALMINER_FILTER_TOOL.get();
        var toolStack = tool.getDefaultInstance();
        tool.getConfigInventory(toolStack).setStack(0, new GenericStack(AEItemKey.of(Items.IRON_ORE), 1));
        useFilter(visitor, toolStack, test.absolutePos(machinePos));
        useFilter(visitor, toolStack, test.absolutePos(boundingPos));
        var filters = miner.getFilterManager();
        test.assertValueEqual(filters.count(), 0, "Visitor must not edit the owner's private Digital Miner");

        useFilter(owner, toolStack, test.absolutePos(boundingPos));
        test.assertTrue(filters.count() == 1 && filters.getFilters().get(0) instanceof MinerItemStackFilter filter
                && filter.getItemStack().is(Items.IRON_ORE), "Owner should add the configured ore from the bounding block");

        miner.getSecurity().setMode(SecurityMode.PUBLIC);
        tool.getConfigInventory(toolStack).setStack(0, new GenericStack(AEItemKey.of(Items.GOLD_ORE), 1));
        useFilter(visitor, toolStack, test.absolutePos(machinePos));
        test.assertTrue(filters.count() == 2 && filters.getFilters().get(1) instanceof MinerItemStackFilter filter
                && filter.getItemStack().is(Items.GOLD_ORE), "Visitor should add the configured ore to a public miner");
        test.succeed();
    }

    static void loadPrivateOwner(TileEntityMekanism machine, Player owner) {
        // GameTest players do not log in, so load ownership without a profile-cache lookup.
        var security = new CompoundTag();
        security.putUUID(SerializationConstants.OWNER_UUID, owner.getUUID());
        security.putInt(SerializationConstants.SECURITY_MODE, SecurityMode.PRIVATE.ordinal());
        machine.getSecurity().deserialize(security, owner.registryAccess());
    }

    private static void useFilter(Player player, ItemStack tool, BlockPos target) {
        player.setPos(Vec3.atBottomCenterOf(target.above()));
        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        var use = new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(target), Direction.UP, target, false));
        tool.useOn(use);
    }
}
