package astral_mekanism.block.blockentity.elements.energyContainer;

import org.jetbrains.annotations.Nullable;

import mekanism.api.IContentsListener;
import mekanism.api.math.MathUtils;
import mekanism.common.capabilities.energy.BasicEnergyContainer;

public class UniversalStorageEnergyContainer extends BasicEnergyContainer {

    private long currentMaxEnergy;

    public UniversalStorageEnergyContainer(long baseMaxEnergy, @Nullable IContentsListener listener) {
        super(baseMaxEnergy, type -> true, type -> true, listener);
        this.currentMaxEnergy = baseMaxEnergy;
    }

    @Override
    public long getMaxEnergy() {
        return currentMaxEnergy;
    }

    public long getBaseMaxEnergy() {
        return super.getMaxEnergy();
    }

    public void recalculateEnergyUpgrade(int energyUpgrades) {
        int exponent = 1 + 3 * energyUpgrades;
        currentMaxEnergy = exponent >= 63 ? Long.MAX_VALUE : MathUtils.multiplyClamped(getBaseMaxEnergy(), 1L << exponent);
        if (getEnergy() > currentMaxEnergy) {
            setEnergy(currentMaxEnergy);
        }
    }

}
