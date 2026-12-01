package astral_mekanism.mixin.ae2;

import org.spongepowered.asm.mixin.Mixin;

import appeng.api.stacks.AEKey;
import appeng.helpers.externalstorage.GenericStackInv;
import appeng.helpers.patternprovider.PatternProviderReturnInventory;

@Mixin(value = PatternProviderReturnInventory.class, remap = false)
public abstract class PatternProviderReturnInventoryMixin extends GenericStackInv {

    protected PatternProviderReturnInventoryMixin(Runnable onChange, int size) {
        super(onChange, size);
    }

    @Override
    public long getMaxAmount(AEKey key) {
        return Long.MAX_VALUE;
    }
}
