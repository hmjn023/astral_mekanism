package astral_mekanism.patterns.block.block;

import appeng.core.definitions.AEItems;
import astral_mekanism.patterns.block.blockentity.appliedmachine.prefab.BEAppliedPatternMachine;
import astral_mekanism.registration.BlockTypeMachine;
import mekanism.api.security.IBlockSecurityUtils;
import mekanism.common.block.prefab.BlockTile.BlockTileModel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;

public class BlockAppliedPatternMachine
        extends BlockTileModel<BEAppliedPatternMachine, BlockTypeMachine<BEAppliedPatternMachine>> {

    public BlockAppliedPatternMachine(BlockTypeMachine<BEAppliedPatternMachine> type) {
        super(type, properties -> properties.strength(1.5f, 6.0f).sound(SoundType.STONE).mapColor(MapColor.STONE));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(AEItems.PROCESSING_PATTERN.asItem())) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof BEAppliedPatternMachine machine
                && IBlockSecurityUtils.INSTANCE.canAccessOrDisplayError(player, level, pos, machine)) {
            boolean installed = machine.installPattern(stack);
            if (installed) {
                stack.consume(1, player);
            }
            player.displayClientMessage(Component.translatable(installed
                    ? "message.astral_mekanism.pattern_installed"
                    : "message.astral_mekanism.pattern_rejected"), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()) {
            return super.useWithoutItem(state, level, pos, player, hit);
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof BEAppliedPatternMachine machine
                && IBlockSecurityUtils.INSTANCE.canAccessOrDisplayError(player, level, pos, machine)) {
            ItemStack pattern = machine.removePattern();
            if (!pattern.isEmpty() && !player.addItem(pattern)) {
                player.drop(pattern, false);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
