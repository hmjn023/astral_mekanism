package dev.useminecraft.mixin;

import dev.useminecraft.ClientActions;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Screen.class)
abstract class ScreenModifiers {
    @Inject(method = "hasShiftDown", at = @At("HEAD"), cancellable = true)
    private static void useminecraft$syntheticShift(CallbackInfoReturnable<Boolean> result) {
        if (ClientActions.isShiftClick()) {
            result.setReturnValue(true);
        }
    }
}
