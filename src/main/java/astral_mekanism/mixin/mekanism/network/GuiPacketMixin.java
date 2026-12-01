package astral_mekanism.mixin.mekanism.network;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import astral_mekanism.network.MachineGuiAccess;
import mekanism.common.network.to_server.PacketDropperUse;
import mekanism.common.network.to_server.PacketGuiInteract;
import mekanism.common.network.to_server.button.PacketTileButtonPress;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

@Mixin(value = {PacketGuiInteract.class, PacketDropperUse.class, PacketTileButtonPress.class}, remap = false)
public class GuiPacketMixin {
    @WrapOperation(method = "handle", at = @At(value = "INVOKE", target = "Lmekanism/common/util/WorldUtils;"
            + "getTileEntity(Ljava/lang/Class;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)"
            + "Lnet/minecraft/world/level/block/entity/BlockEntity;"))
    private BlockEntity astral_mekanism$validateGuiTarget(Class<? extends BlockEntity> type, BlockGetter level,
            BlockPos pos, Operation<BlockEntity> original, IPayloadContext context) {
        var tile = original.call(type, level, pos);
        if (MachineGuiAccess.isAMEMachine(tile) && MachineGuiAccess.getTarget(context.player(), pos) != tile) {
            return null;
        }
        return tile;
    }
}
