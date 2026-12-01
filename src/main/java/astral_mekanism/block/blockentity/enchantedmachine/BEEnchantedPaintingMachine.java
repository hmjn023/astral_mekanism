package astral_mekanism.block.blockentity.enchantedmachine;

import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;

import com.jerry.mekextras.api.ExtraUpgrade;

import astral_mekanism.block.blockentity.basemachine.BEAMEPaintingMachine;
import astral_mekanism.integration.AMEEmpowered;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.Upgrade;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import net.minecraft.core.Holder;
import mekanism.common.capabilities.chemical.VariableCapacityChemicalTank;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.container.sync.SyncableLong;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class BEEnchantedPaintingMachine extends BEAMEPaintingMachine {

    private int baselineMaxOperations = 1;
    private long pigmentTankCapacity = 1 * 5000;

    public BEEnchantedPaintingMachine(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);
    }

    @Override
    protected int getBaselineMaxOperations() {
        return baselineMaxOperations;
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableInt.create(this::getBaselineMaxOperations, v -> baselineMaxOperations = v));
        container.track(SyncableLong.create(this::getPigmentTankCapacity, v -> pigmentTankCapacity = v));
    }

    @Override
    public void recalculateUpgrades(Upgrade upgrade) {
        super.recalculateUpgrades(upgrade);
        if (AMEEmpowered.empoweredIsLoaded()) {
            if (AMEEmpowered.isEmpoweredSpeed(upgrade) || upgrade == Upgrade.SPEED || upgrade == ExtraUpgrade.STACK) {
                baselineMaxOperations = 1 * ((1 << upgradeComponent.getUpgrades(Upgrade.SPEED)) + (2 << AMEEmpowered
                        .getEmpoweredSpeeds(this))) << upgradeComponent.getUpgrades(ExtraUpgrade.STACK);
            }
        } else if (upgrade == Upgrade.SPEED || upgrade == ExtraUpgrade.STACK) {
            baselineMaxOperations = 1 << (upgradeComponent.getUpgrades(Upgrade.SPEED)
                    + upgradeComponent.getUpgrades(ExtraUpgrade.STACK));
        }
        pigmentTankCapacity = 5000l * baselineMaxOperations;
    }

    private long getPigmentTankCapacity() {
        return pigmentTankCapacity;
    }

    @Override
    protected IChemicalTank createPigmentTank(Predicate<ChemicalStack> canInsert, Predicate<ChemicalStack> validator,
            @Nullable IContentsListener listener) {
        return VariableCapacityChemicalTank.create(this::getPigmentTankCapacity,
                (pigment, type) -> type == AutomationType.MANUAL,
                (pigment, type) -> canInsert.test(pigment), validator, listener);
    }

}
