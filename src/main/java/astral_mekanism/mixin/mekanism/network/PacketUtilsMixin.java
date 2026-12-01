package astral_mekanism.mixin.mekanism.network;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import astral_mekanism.network.MachineGuiAccess;
import mekanism.common.network.PacketUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

@Mixin(value = PacketUtils.class, remap = false)
public class PacketUtilsMixin {
    @Inject(method = "blockEntity(Lnet/neoforged/neoforge/network/handling/IPayloadContext;"
            + "Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;",
            at = @At("RETURN"), cancellable = true)
    private static void astral_mekanism$validateGuiTarget(IPayloadContext context, BlockPos pos,
            CallbackInfoReturnable<BlockEntity> callback) {
        var tile = callback.getReturnValue();
        if (MachineGuiAccess.isAMEMachine(tile) && MachineGuiAccess.getTarget(context.player(), pos) != tile) {
            callback.setReturnValue(null);
        }
    }
}
