package astral_mekanism.mixin.mekanism;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import astral_mekanism.util.AMEUpgradeUtils;
import mekanism.api.Upgrade;
import mekanism.common.util.UpgradeUtils;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;

@Mixin(value = UpgradeUtils.class, remap = false)
public class UpgradeUtilsMixin {

    @Inject(method = "getItem", at = @At("HEAD"), cancellable = true)
    private static void astral_mekanism$getItem(Upgrade upgrade, CallbackInfoReturnable<Holder<Item>> cir) {
        var item = AMEUpgradeUtils.getUpgradeIRO(upgrade);
        if (item != null) {
            cir.setReturnValue(item);
        }
    }
}
