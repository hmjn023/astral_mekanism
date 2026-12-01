package astral_mekanism.mixin.mekanism_extras;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.jerry.mekextras.common.inventory.slot.ExtraFactoryInputInventorySlot;
import com.jerry.mekextras.common.inventory.slot.ExtraFactoryOutputInventorySlot;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

@Mixin(value = { ExtraFactoryInputInventorySlot.class, ExtraFactoryOutputInventorySlot.class }, remap = false)
public class ExtrasFactorySlotMixin {
    @ModifyReturnValue(method = "getLimit(Lnet/minecraft/world/item/ItemStack;)I", at = @At("RETURN"))
    private int astral_mekanism$getLimitModify(int original) {
        return 0x3fffffff;
    }
}
