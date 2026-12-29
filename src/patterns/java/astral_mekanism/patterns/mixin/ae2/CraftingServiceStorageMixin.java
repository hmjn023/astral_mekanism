package astral_mekanism.patterns.mixin.ae2;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import astral_mekanism.patterns.integration.PatternRefundActionSource;

@Mixin(targets = "appeng.me.service.helpers.CraftingServiceStorage$1", remap = false)
public abstract class CraftingServiceStorageMixin {
    @Inject(method = "insert", at = @At("HEAD"), cancellable = true)
    private void skipPatternRefund(AEKey key, long amount, Actionable action, IActionSource source,
            CallbackInfoReturnable<Long> result) {
        // The network still tries its storage cells after the crafting CPU mount declines the refund.
        if (source.context(PatternRefundActionSource.class).isPresent()) {
            result.setReturnValue(0L);
        }
    }
}
