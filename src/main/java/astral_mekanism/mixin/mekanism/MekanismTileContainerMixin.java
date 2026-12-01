package astral_mekanism.mixin.mekanism;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import astral_mekanism.network.MachineGuiAccess;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

@Mixin(value = MekanismTileContainer.class, remap = false)
public class MekanismTileContainerMixin {
    @Shadow @Final protected TileEntityMekanism tile;

    @Inject(method = "stillValid", at = @At("RETURN"), cancellable = true)
    private void astral_mekanism$validateGuiUse(Player player, CallbackInfoReturnable<Boolean> callback) {
        if (callback.getReturnValueZ() && player instanceof ServerPlayer serverPlayer
                && MachineGuiAccess.isAMEMachine(tile) && !MachineGuiAccess.canUse(serverPlayer, tile)) {
            callback.setReturnValue(false);
        }
    }
}
