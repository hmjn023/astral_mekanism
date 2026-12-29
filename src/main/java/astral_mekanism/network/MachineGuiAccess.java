package astral_mekanism.network;

import org.jetbrains.annotations.Nullable;

import astral_mekanism.AMEConstants;
import astral_mekanism.registration.BlockTypeMachine;
import mekanism.api.security.IBlockSecurityUtils;
import mekanism.common.content.blocktype.BlockType;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.util.WorldUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class MachineGuiAccess {
    private MachineGuiAccess() {
    }

    public static @Nullable TileEntityMekanism getTarget(Player player, BlockPos pos) {
        if (!(player instanceof ServerPlayer serverPlayer)
                || !(player.containerMenu instanceof MekanismTileContainer<?> menu)) {
            return null;
        }
        var tile = menu.getTileEntity();
        return tile.getBlockPos().equals(pos) && canUse(serverPlayer, tile) ? tile : null;
    }

    public static boolean canUse(ServerPlayer player, TileEntityMekanism tile) {
        var level = player.serverLevel();
        var pos = tile.getBlockPos();
        return !player.isSpectator() && tile.getLevel() == level && tile.hasGui() && !tile.isRemoved()
                && player.canInteractWithBlock(pos, 1.0) && level.mayInteract(player, pos)
                && WorldUtils.getTileEntity(level, pos) == tile
                && IBlockSecurityUtils.INSTANCE.canAccess(player, level, pos, tile);
    }

    public static boolean isAMEMachine(@Nullable BlockEntity tile) {
        // Machines registered through AME can belong to a separate add-on namespace.
        return tile instanceof TileEntityMekanism
                && (BlockType.get(tile.getBlockState().getBlock()) instanceof BlockTypeMachine<?>
                        || AMEConstants.MODID.equals(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(tile.getType()).getNamespace()));
    }
}
