package astral_mekanism.block.blockentity.appliedmachine.prefab;

import java.util.Set;
import org.jetbrains.annotations.NotNull;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.storage.MEStorage;
import astral_mekanism.block.blockentity.base.BENetworkConfigurableMachine;
import astral_mekanism.block.blockentity.interf.IPacketReceiverSetLong;
import astral_mekanism.enums.AppliedMixingReactorMode;
import astral_mekanism.util.AMESideConfig;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import mekanism.api.IContentsListener;
import mekanism.api.heat.HeatAPI;
import mekanism.api.heat.HeatAPI.HeatTransfer;
import net.minecraft.core.Holder;
import mekanism.common.capabilities.heat.BasicHeatCapacitor;
import mekanism.common.capabilities.heat.CachedAmbientTemperature;
import mekanism.common.capabilities.heat.VariableHeatCapacitor;
import mekanism.common.capabilities.holder.heat.HeatCapacitorHelper;
import mekanism.common.capabilities.holder.heat.IHeatCapacitorHolder;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableDouble;
import mekanism.common.inventory.container.sync.SyncableEnum;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.interfaces.IHasMode;
import mekanism.common.util.NBTUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

public abstract class BEAbstractAppliedMixingReactor extends BENetworkConfigurableMachine
        implements IPacketReceiverSetLong, IHasMode {

    private static final double caseHeatCapacity = 1;
    private static final double inverseInsulation = 100_000;
    private long efficiency;
    protected BasicHeatCapacitor heatCapacitor;
    private double lastEnvironmentLoss;
    private double lastTransferLoss;
    public final MekanismKey mixedFuelKey;
    public final MekanismKey leftFuelKey;
    public final MekanismKey rightFuelKey;
    public final AEFluidKey waterKey;
    public final MekanismKey steamKey;
    private AppliedMixingReactorMode mode;

    public BEAbstractAppliedMixingReactor(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);
        configComponent = new TileComponentConfig(this, Set.of(TransmissionType.HEAT));
        AMESideConfig.setupOutputConfig(configComponent, TransmissionType.HEAT, heatCapacitor);
        ejectorComponent = new TileComponentEjector(this, () -> Long.MAX_VALUE);
        efficiency = 0;
        lastEnvironmentLoss = 0d;
        lastTransferLoss = 0d;
        this.mixedFuelKey = getMixedFuelKey();
        this.leftFuelKey = getLeftFuelKey();
        this.rightFuelKey = getRightFuelKey();
        this.waterKey = AEFluidKey.of(Fluids.WATER);
        this.steamKey = getSteamKey();
        this.mode = AppliedMixingReactorMode.MIXED_ONLY;
    }

    protected abstract MekanismKey getMixedFuelKey();

    protected abstract MekanismKey getLeftFuelKey();

    protected abstract MekanismKey getRightFuelKey();

    protected abstract MekanismKey getSteamKey();

    @NotNull
    @Override
    protected IHeatCapacitorHolder getInitialHeatCapacitors(IContentsListener listener,
            CachedAmbientTemperature ambientTemperature) {
        HeatCapacitorHelper builder = HeatCapacitorHelper.forSideWithConfig(this);
        double biomeAmbientTemp = HeatAPI.getAmbientTemp(getLevel(), getBlockPos());
        builder.addCapacitor(
                heatCapacitor = VariableHeatCapacitor.create(caseHeatCapacity, this::getInverseConductionCoefficient,
                        () -> inverseInsulation, () -> biomeAmbientTemp, this));
        return builder.build();
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdate = super.onUpdateServer();
        HeatTransfer loss = simulate();
        lastEnvironmentLoss = loss.environmentTransfer();
        lastTransferLoss = loss.adjacentTransfer();
        if (canFunction()) {
            long burned = burn();
            heat(burned);
            generateSteam(burned);
        }
        return sendUpdate;
    }

    protected long burn() {
        MEStorage storage = getMeStorage();
        if (storage == null || heatCapacitor.getTemperature() < workableTemp()) {
            return 0;
        }
        IActionSource source = IActionSource.ofMachine(this);
        if (mode == AppliedMixingReactorMode.MIXED_ONLY) {
            return storage.extract(mixedFuelKey, efficiency, Actionable.MODULATE, source);
        } else if (mode == AppliedMixingReactorMode.MIXED_PRIORITIZE) {
            long mixed = storage.extract(mixedFuelKey, efficiency, Actionable.MODULATE, source);
            if (mixed + 1 < efficiency) {
                long unmixed = (efficiency - mixed) >> 1;
                unmixed = burnUnmixed(storage, unmixed, Actionable.SIMULATE, source);
                burnUnmixed(storage, unmixed, Actionable.MODULATE, source);
                return (unmixed << 1) + mixed;
            } else {
                return mixed;
            }
        } else if (mode == AppliedMixingReactorMode.UNMIXED_PRIORITIZE) {
            long unmixed = burnUnmixed(storage, efficiency >> 1, Actionable.SIMULATE, source);
            burnUnmixed(storage, unmixed, Actionable.MODULATE, source);
            if (unmixed << 1 < efficiency) {
                return (unmixed << 1)
                        + storage.extract(mixedFuelKey, efficiency - (unmixed << 1), Actionable.MODULATE, source);
            } else {
                return unmixed << 1;
            }
        } else {
            long unmixed = burnUnmixed(storage, efficiency >> 1, Actionable.SIMULATE, source);
            burnUnmixed(storage, unmixed, Actionable.MODULATE, source);
            return unmixed << 1;
        }
    }

    private long burnUnmixed(MEStorage storage, long value, Actionable actionable, IActionSource source) {
        value = storage.extract(leftFuelKey, value, actionable, source);
        value = storage.extract(rightFuelKey, value, actionable, source);
        return value;
    }

    protected abstract void heat(long burned);

    protected abstract void generateSteam(long usedFuel);

    protected abstract double workableTemp();

    @Override
    public void receive(int num, long value) {
        if (num == 0 && value >= 0 && value != efficiency) {
            efficiency = value;
            markForSave();
        }
    }

    public long getEfficiency() {
        return efficiency;
    }

    public double getLastTransferLoss() {
        return lastTransferLoss;
    }

    public double getLastEnvironmentLoss() {
        return lastEnvironmentLoss;
    }

    public BasicHeatCapacitor getHeatCapacitor() {
        return heatCapacitor;
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableLong.create(this::getEfficiency, value -> efficiency = value));
        container.track(SyncableDouble.create(this::getLastTransferLoss, value -> lastTransferLoss = value));
        container.track(SyncableDouble.create(this::getLastEnvironmentLoss, value -> lastEnvironmentLoss = value));
        container.track(SyncableEnum.create(AppliedMixingReactorMode::byIndex, AppliedMixingReactorMode.MIXED_ONLY,
                this::getMode, v -> mode = v));
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag nbt, HolderLookup.Provider registries) {
        super.loadAdditional(nbt, registries);
        try {
            NBTUtils.setLongIfPresent(nbt, "mixingRate", value -> efficiency = Math.max(0, value));
            NBTUtils.setStringIfPresent(nbt, "mode", v -> mode = AppliedMixingReactorMode.valueOf(v));
        } catch (Exception e) {
        }
    }

    @Override
    public void saveAdditional(@NotNull CompoundTag nbtTags, HolderLookup.Provider registries) {
        super.saveAdditional(nbtTags, registries);
        nbtTags.putLong("mixingRate", efficiency);
        nbtTags.putString("mode", mode.name());
    }

    protected abstract double getInverseConductionCoefficient();

    public abstract ResourceLocation getJEICategoryName();

    @Override
    public void nextMode() {
        mode = mode.getNext();
        markForSave();
    }

    @Override
    public void previousMode() {
        mode = mode.getPrev();
        markForSave();
    }

    public AppliedMixingReactorMode getMode() {
        return mode;
    }
}
