package astral_mekanism.mixin.mekanism;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.config.ConfigInfo;
import net.minecraft.core.Direction;

@Mixin(value = TileComponentEjector.class, remap = false)
public class TileComponentEjectorMixin {
    @Shadow
    private int tickDelay;

    @Inject(method = "outputItems", at = @At("RETURN"))
    private void astral_mekanism$outputItemsInject(Direction facing, ConfigInfo info, CallbackInfo ci) {
        tickDelay = 0;
    }

}
