package astral_mekanism.block.blockentity.appliedmachine.prefab;

import com.glodblock.github.appflux.common.me.key.FluxKey;
import com.glodblock.github.appflux.common.me.key.type.EnergyType;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.storage.MEStorage;
import astral_mekanism.block.blockentity.base.BENetworkMekanismMachine;
import astral_mekanism.integration.AMEEmpowered;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import mekanism.api.Action;
import mekanism.api.Upgrade;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.energy.IEnergyConversionHelper;
import mekanism.api.math.MathUtils;
import mekanism.common.config.MekanismConfig;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableLong;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public abstract class BEAppliedEnergizedMachine extends BENetworkMekanismMachine {

    private final long fePerProcess;
    private long fePerOperation;
    public final FluxKey feKey;

    public BEAppliedEnergizedMachine(Holder<Block> blockProvider, BlockPos pos, BlockState state, long fePerProcess) {
        super(blockProvider, pos, state);
        feKey = FluxKey.of(EnergyType.FE);
        this.fePerProcess = fePerProcess;
        fePerOperation = Math.max(1, fePerProcess);
    }

    @Override
    public void onReady() {
        super.onReady();
        recalculateRecipeInfo();
    }

    protected abstract void recalculateRecipeInfo();

    protected static long forgeEnergy(long energy) {
        return IEnergyConversionHelper.INSTANCE.feConversion().convertTo(energy);
    }

    @Override
    public void recalculateUpgrades(Upgrade upgrade) {
        boolean empowered = AMEEmpowered.empoweredIsLoaded();
        if (upgrade != Upgrade.ENERGY && !(empowered && AMEEmpowered.isEmpoweredEnergy(upgrade))) {
            return;
        }
        fePerOperation = applyEnergyUpgrades(fePerProcess);
    }

    protected long applyEnergyUpgrades(long baseEnergy) {
        double energy = baseEnergy * Math.pow(MekanismConfig.general.maxUpgradeMultiplier.get(),
                -upgradeComponent.getUpgrades(Upgrade.ENERGY) / 8d);
        if (AMEEmpowered.empoweredIsLoaded()) {
            energy *= Math.pow(20, -AMEEmpowered.getEmpoweredEnergies(this) / 8d);
        }
        return Math.max(1, MathUtils.ceilToLong(energy));
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableLong.create(() -> fePerOperation, value -> fePerOperation = value));
    }

    protected long getSupportableOperations(MEStorage storage, IActionSource source) {
        return getSupportableOperations(storage, source, fePerOperation);
    }

    protected long getSupportableOperations(MEStorage storage, IActionSource source, long energyPerOperation) {
        return storage.extract(feKey, Long.MAX_VALUE, Actionable.SIMULATE, source) / energyPerOperation;
    }

    protected void consumeEnergy(MEStorage storage, IActionSource source, long operations) {
        consumeEnergy(storage, source, operations, fePerOperation);
    }

    protected void consumeEnergy(MEStorage storage, IActionSource source, long operations, long energyPerOperation) {
        storage.extract(feKey, MathUtils.multiplyClamped(operations, energyPerOperation), Actionable.MODULATE, source);
    }

    protected long getEnergyPerOperation() {
        return fePerOperation;
    }

    protected static void flushChemicalOutput(MEStorage storage, IChemicalTank pending, IActionSource source) {
        if (!pending.isEmpty()) {
            ChemicalStack stack = pending.getStack();
            long inserted = storage.insert(MekanismKey.of(stack), stack.getAmount(), Actionable.MODULATE, source);
            pending.shrinkStack(inserted, Action.EXECUTE);
        }
    }
}
