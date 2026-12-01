package astral_mekanism.block.blockentity.generator;

import java.util.Arrays;
import java.util.Optional;

import org.jetbrains.annotations.NotNull;

import astral_mekanism.util.AMESideConfig;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.heat.HeatAPI.HeatTransfer;
import mekanism.api.math.MathUtils;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.capabilities.energy.BasicEnergyContainer;
import mekanism.common.capabilities.heat.BasicHeatCapacitor;
import mekanism.common.capabilities.heat.CachedAmbientTemperature;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.heat.HeatCapacitorHelper;
import mekanism.common.capabilities.holder.heat.IHeatCapacitorHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableDouble;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import mekanism.common.util.EnumUtils;
import mekanism.common.util.WorldUtils;
import mekanism.generators.common.config.MekanismGeneratorsConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

public class BEHeatGenerator extends TileEntityConfigurableMachine {

    private static final double THERMAL_EFFICIENCY = 0.5;

    BasicHeatCapacitor heatCapacitor;
    BasicEnergyContainer energyContainer;
    EnergyInventorySlot energySlot;
    private long lastProduced;
    private double heatEnergyRemainder;
    private double lastTransferLoss;
    private double lastEnvironmentLoss;

    public BEHeatGenerator(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);

        AMESideConfig.setupOutputConfig(configComponent, TransmissionType.ENERGY, energyContainer, RelativeSide.values());
        AMESideConfig.setupInputConfig(configComponent, TransmissionType.HEAT, heatCapacitor);
        ejectorComponent = new TileComponentEjector(this, () -> getTier().energyCapacity, true);
        ejectorComponent.setOutputData(configComponent, TransmissionType.ENERGY);
    }

    @NotNull
    @Override
    protected IEnergyContainerHolder getInitialEnergyContainers(IContentsListener listener) {
        EnergyContainerHelper builder = EnergyContainerHelper.forSideWithConfig(this);
        builder.addContainer(energyContainer = BasicEnergyContainer.output(getTier().energyCapacity, listener));
        return builder.build();
    }

    @NotNull
    @Override
    protected IHeatCapacitorHolder getInitialHeatCapacitors(IContentsListener listener,
            CachedAmbientTemperature ambientTemperature) {
        HeatCapacitorHelper builder = HeatCapacitorHelper.forSideWithConfig(this);
        builder.addCapacitor(heatCapacitor = BasicHeatCapacitor.create(10, 5, 100, ambientTemperature, listener));
        return builder.build();
    }

    @NotNull
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        builder.addSlot(energySlot = EnergyInventorySlot.drain(energyContainer, listener, 143, 35));
        return builder.build();
    }

    @Override
    protected boolean onUpdateServer() {
        energySlot.drainContainer();
        boolean sendUpdate = super.onUpdateServer();
        heatCapacitor.handleHeat(getBoost());
        HeatTransfer loss = simulate();
        lastTransferLoss = loss.adjacentTransfer();
        lastEnvironmentLoss = loss.environmentTransfer();
        return sendUpdate;
    }

    @NotNull
    @Override
    public HeatTransfer simulate() {
        double ambientTemp = ambientTemperature.getAsDouble();
        double temp = getTotalTemperature();
        double carnotEfficiency = 1 - Math.min(ambientTemp, temp) / Math.max(ambientTemp, temp);
        double heatLost = THERMAL_EFFICIENCY * (temp - ambientTemp);
        heatCapacitor.handleHeat(-heatLost);
        double energyFromHeat = Math.abs(heatLost) * carnotEfficiency + heatEnergyRemainder;
        long wholeEnergy = MathUtils.clampToLong(energyFromHeat);
        heatEnergyRemainder = energyFromHeat < Long.MAX_VALUE ? energyFromHeat - wholeEnergy : 0;
        long produced = Math.min(wholeEnergy, energyContainer.getNeeded());
        lastProduced = produced - energyContainer.insert(produced, Action.EXECUTE, AutomationType.INTERNAL);
        return super.simulate();
    }

    private double getBoost() {
        if (level == null) {
            return 0;
        }
        double boost = 0;
        long passiveLavaAmount = MekanismGeneratorsConfig.generators.heatGenerationLava.get();
        if (passiveLavaAmount > 0) {
            long lavaSides = Arrays.stream(EnumUtils.DIRECTIONS).filter(side -> {
                Optional<FluidState> fluidState = WorldUtils.getFluidState(level, worldPosition.relative(side));
                return fluidState.isPresent() && fluidState.get().is(FluidTags.LAVA);
            }).count();
            if (getBlockState().getFluidState().is(FluidTags.LAVA)) {
                lavaSides++;
            }
            boost = (double) passiveLavaAmount * lavaSides;
        }
        if (level.dimensionType().ultraWarm()) {
            boost += MekanismGeneratorsConfig.generators.heatGenerationNether.get();
        }
        return boost;
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        double remainder = tag.getDouble("heatEnergyRemainder");
        heatEnergyRemainder = remainder >= 0 && remainder < 1 ? remainder : 0;
    }

    @Override
    public void saveAdditional(@NotNull CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putDouble("heatEnergyRemainder", heatEnergyRemainder);
    }

    public double getLastTransferLoss() {
        return lastTransferLoss;
    }

    public double getLastEnvironmentLoss() {
        return lastEnvironmentLoss;
    }

    public long getProduced() {
        return lastProduced;
    }

    public BasicEnergyContainer getEnergyContainer() {
        return energyContainer;
    }

    public BasicHeatCapacitor getHeatCapacitor(){
        return heatCapacitor;
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableLong.create(this::getProduced, v -> lastProduced = v));
        container.track(SyncableDouble.create(this::getLastTransferLoss, value -> lastTransferLoss = value));
        container.track(SyncableDouble.create(this::getLastEnvironmentLoss, value -> lastEnvironmentLoss = value));
    }

    public AstralMekGeneratorTier getTier() {
        return Attribute.getTier(getBlockHolder().value(), AstralMekGeneratorTier.class);
    }

}
