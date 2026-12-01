package astral_mekanism.block.blockentity.compact;

import java.util.function.LongSupplier;
import org.jetbrains.annotations.NotNull;

import astral_mekanism.AMETier;
import astral_mekanism.block.blockentity.elements.ExtendedComponentEjector;
import astral_mekanism.block.blockentity.interf.IPacketReceiverSetLong;
import astral_mekanism.enumexpansion.AMEDataType;
import astral_mekanism.util.AMESideConfig;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.SerializationConstants;
import mekanism.api.RelativeSide;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.api.chemical.attribute.ChemicalAttributeValidator;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.api.heat.IHeatCapacitor;
import mekanism.api.heat.HeatAPI;
import mekanism.api.heat.HeatAPI.HeatTransfer;
import mekanism.api.math.MathUtils;
import net.minecraft.core.Holder;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.capabilities.energy.BasicEnergyContainer;
import mekanism.common.capabilities.fluid.BasicFluidTank;
import mekanism.common.capabilities.fluid.VariableCapacityFluidTank;
import mekanism.common.capabilities.heat.CachedAmbientTemperature;
import mekanism.common.capabilities.heat.VariableHeatCapacitor;
import mekanism.common.capabilities.holder.chemical.ChemicalTankHelper;
import mekanism.common.capabilities.holder.chemical.IChemicalTankHolder;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.fluid.FluidTankHelper;
import mekanism.common.capabilities.holder.fluid.IFluidTankHolder;
import mekanism.common.capabilities.holder.heat.HeatCapacitorHelper;
import mekanism.common.capabilities.holder.heat.IHeatCapacitorHolder;
import mekanism.common.config.value.CachedDoubleValue;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableDouble;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.slot.ChemicalSlotInfo;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import mekanism.common.util.HeatUtils;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.NBTUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public abstract class BECompactMixingReactor extends TileEntityConfigurableMachine
        implements IPacketReceiverSetLong {

    private final double burnTemperature = initBurnTemperature();
    private static final double plasmaHeatCapacity = 100;
    private static final double caseHeatCapacity = 1;
    private static final double inverseInsulation = 100_000;
    private static final double plasmaCaseConductivity = 0.2;

    private AMETier tier;
    private long injectionRate;
    public IHeatCapacitor heatCapacitor;
    protected IChemicalTank leftFuelTank;
    protected IChemicalTank mixedFuelTank;
    protected IChemicalTank rightFuelTank;
    protected BasicFluidTank waterTank;
    protected IChemicalTank steamTank;
    protected BasicEnergyContainer energyContainer;
    protected long lastBurnedFuel = 0;

    private double lastPlasmaTemperature;
    private double lastCaseTemperature;
    private double lastEnvironmentLoss;
    private double lastTransferLoss;
    public double plasmaTemperature;

    private int maxWater;
    public long energyGeneration;

    private final CachedDoubleValue casingThermalConductivity;
    private final CachedDoubleValue thermocoupleEfficiency;
    private final LongSupplier energyPerFuel;
    private final CachedDoubleValue waterHeatingRatio;

    public BECompactMixingReactor(Holder<Block> blockProvider, BlockPos pos, BlockState state,
            CachedDoubleValue casingThermalConductivity, CachedDoubleValue thermocoupleEfficiency,
            LongSupplier energyPerFuel, CachedDoubleValue waterHeatingRatio) {
        super(blockProvider, pos, state);
        this.casingThermalConductivity = casingThermalConductivity;
        this.thermocoupleEfficiency = thermocoupleEfficiency;
        this.energyPerFuel = energyPerFuel;
        this.waterHeatingRatio = waterHeatingRatio;

        ConfigInfo gasInfo = configComponent.getConfig(TransmissionType.CHEMICAL);
        gasInfo.addSlotInfo(AMEDataType.LEFT_FUEL, new ChemicalSlotInfo(true, false, leftFuelTank));
        gasInfo.addSlotInfo(AMEDataType.MIXED_FUEL, new ChemicalSlotInfo(true, false, mixedFuelTank));
        gasInfo.addSlotInfo(AMEDataType.RIGHT_FUEL, new ChemicalSlotInfo(true, false, rightFuelTank));
        gasInfo.addSlotInfo(AMEDataType.STEAM, new ChemicalSlotInfo(false, true, steamTank));
        gasInfo.setCanEject(true);
        for (RelativeSide side : RelativeSide.values()) {
            gasInfo.setDataType(AMEDataType.MIXED_FUEL, side);
        }
        gasInfo.setDataType(AMEDataType.STEAM, RelativeSide.RIGHT);
        AMESideConfig.setupInputConfig(configComponent, TransmissionType.FLUID, waterTank);
        AMESideConfig.setupIOConfig(configComponent, TransmissionType.HEAT, heatCapacitor, heatCapacitor,
                RelativeSide.RIGHT, true, true);
        AMESideConfig.setupOutputConfig(configComponent, TransmissionType.ENERGY, energyContainer, RelativeSide.values());
        ejectorComponent = new ExtendedComponentEjector(this, () -> Long.MAX_VALUE, () -> 0,
                () -> Long.MAX_VALUE)
                .setOutputData(configComponent, TransmissionType.CHEMICAL, TransmissionType.HEAT, TransmissionType.ENERGY)
                .setCanChemicalTankEject((tank, type) -> tank == steamTank && type == AMEDataType.STEAM);
        injectionRate = 0;
        lastEnvironmentLoss = 0d;
        lastTransferLoss = 0d;
    }

    @Override
    protected void presetVariables() {
        super.presetVariables();
        tier = Attribute.getTier(getBlockHolder().value(), AMETier.class);
    }

    @NotNull
    @Override
    protected IEnergyContainerHolder getInitialEnergyContainers(IContentsListener listener) {
        EnergyContainerHelper builder = EnergyContainerHelper.forSideWithConfig(this);
        builder.addContainer(energyContainer = BasicEnergyContainer.output(initEnergyCapacity(), listener));
        return builder.build();
    }

    @NotNull
    @Override
    protected IHeatCapacitorHolder getInitialHeatCapacitors(IContentsListener listener,
            CachedAmbientTemperature ambientTemperature) {
        HeatCapacitorHelper builder = HeatCapacitorHelper.forSideWithConfig(this);
        builder.addCapacitor(
                heatCapacitor = VariableHeatCapacitor.create(caseHeatCapacity, this::getInverseConductionCoefficient,
                        () -> inverseInsulation, ambientTemperature, listener));
        return builder.build();
    }

    @Override
    public IChemicalTankHolder getInitialChemicalTanks(IContentsListener listener) {
        ChemicalTankHelper builder = ChemicalTankHelper
                .forSideWithConfig(this);
        builder.addTank(leftFuelTank = BasicChemicalTank.createModern(tier.longValue,
                (gas, a) -> false,
                (gas, a) -> isLeftFuel(gas),
                this::isLeftFuel,
                ChemicalAttributeValidator.ALWAYS_ALLOW, listener));
        builder.addTank(mixedFuelTank = BasicChemicalTank.createModern(tier.longValue,
                (gas, a) -> false,
                (gas, a) -> isMixedFuel(gas),
                this::isMixedFuel,
                ChemicalAttributeValidator.ALWAYS_ALLOW, listener));
        builder.addTank(rightFuelTank = BasicChemicalTank.createModern(tier.longValue,
                (gas, a) -> false,
                (gas, a) -> isRightFuel(gas),
                this::isRightFuel,
                ChemicalAttributeValidator.ALWAYS_ALLOW, listener));
        builder.addTank(steamTank = BasicChemicalTank.output(Math.max(tier.longValue, 0x7fffffff), listener));
        return builder.build();
    }

    @Override
    public IFluidTankHolder getInitialFluidTanks(IContentsListener listener) {
        FluidTankHelper builder = FluidTankHelper.forSideWithConfig(this);
        builder.addTank(waterTank = VariableCapacityFluidTank.input(this::getMaxWater,
                fluid -> fluid.is(FluidTags.WATER), listener));
        return builder.build();
    }

    protected abstract long initEnergyCapacity();

    protected abstract boolean isLeftFuel(ChemicalStack gas);

    protected abstract boolean isRightFuel(ChemicalStack gas);

    protected abstract Holder<Chemical> mixedFuel();

    protected abstract boolean isMixedFuel(ChemicalStack gas);

    protected abstract double initBurnTemperature();

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdate = super.onUpdateServer();
        if (canFunction()) {
            mixFuel();
            burnFuel();
        } else {
            lastBurnedFuel = 0;
        }
        setActive(lastBurnedFuel > 0);
        transferHeat();
        updateHeatCapacitors(null);
        updateTemperatures();
        return sendUpdate;
    }

    private void burnFuel() {
        long fuelBurned = MathUtils
                .clampToLong(Mth.clamp((lastPlasmaTemperature - burnTemperature), 0, mixedFuelTank.getStored()));
        mixedFuelTank.shrinkStack(fuelBurned, Action.EXECUTE);
        setPlasmaTemp(
                getPlasmaTemp() + energyPerFuel.getAsLong() * (double) fuelBurned / plasmaHeatCapacity);
        lastBurnedFuel = fuelBurned;
        return;
    }

    private void transferHeat() {
        double biomeAmbientTemp = ambientTemperature.getAsDouble();
        double plasmaCaseHeat = plasmaCaseConductivity * (lastPlasmaTemperature - lastCaseTemperature);
        if (Math.abs(plasmaCaseHeat) > HeatAPI.EPSILON) {
            setPlasmaTemp(getPlasmaTemp() - plasmaCaseHeat / plasmaHeatCapacity);
            heatCapacitor.handleHeat(plasmaCaseHeat);
        }
        double caseWaterHeat = waterHeatingRatio.get() * (lastCaseTemperature - biomeAmbientTemp);
        if (Math.abs(caseWaterHeat) > HeatAPI.EPSILON) {
            int waterToSteam = (int) (HeatUtils.getSteamEnergyEfficiency() * caseWaterHeat
                    / HeatUtils.getWaterThermalEnthalpy());
            waterToSteam = Math.min(waterToSteam,
                    Math.min(waterTank.getFluidAmount(), MathUtils.clampToInt(steamTank.getNeeded())));
            if (waterToSteam > 0) {
                ChemicalStack steam = steamOutput(waterToSteam);
                long generated = steam.getAmount() - steamTank.insert(steam, Action.EXECUTE, AutomationType.INTERNAL).getAmount();
                int waterUsed = MathUtils.clampToInt(generated);
                MekanismUtils.logMismatchedStackSize(waterTank.shrinkStack(waterUsed, Action.EXECUTE), waterUsed);
                caseWaterHeat = waterUsed * HeatUtils.getWaterThermalEnthalpy()
                        / HeatUtils.getSteamEnergyEfficiency();
                heatCapacitor.handleHeat(-caseWaterHeat);
            }
        }

        HeatTransfer heatTransfer = simulate();
        lastEnvironmentLoss = heatTransfer.environmentTransfer();
        lastTransferLoss = heatTransfer.adjacentTransfer();

        double caseAirHeat = casingThermalConductivity.get() * (lastCaseTemperature - biomeAmbientTemp);
        if (Math.abs(caseAirHeat) > HeatAPI.EPSILON) {
            heatCapacitor.handleHeat(-caseAirHeat);
            energyGeneration = MathUtils.clampToLong(Math.max(0, caseAirHeat * thermocoupleEfficiency.get()));
            energyContainer.insert(energyGeneration,
                    Action.EXECUTE, AutomationType.INTERNAL);
        } else {
            energyGeneration = 0;
        }
    }

    protected abstract ChemicalStack steamOutput(int waterToSteam);

    public void updateTemperatures() {
        lastPlasmaTemperature = getPlasmaTemp();
        lastCaseTemperature = heatCapacitor.getTemperature();
    }

    public void setPlasmaTemp(double temp) {
        if (plasmaTemperature != temp) {
            plasmaTemperature = temp;
        }
    }

    public void setLastPlasmaTemp(double temp) {
        lastPlasmaTemperature = temp;
    }

    public double getLastPlasmaTemp() {
        return lastPlasmaTemperature;
    }

    public double getLastCaseTemp() {
        return lastCaseTemperature;
    }

    public double getPlasmaTemp() {
        return plasmaTemperature;
    }

    public double getCaseTemp() {
        return heatCapacitor.getTemperature();
    }

    public int getMaxWater() {
        return maxWater;
    }

    public void setInjectionRate(long rate) {
        rate = Math.max(0, rate);
        if (injectionRate != rate) {
            injectionRate = rate;
            maxWater = injectionRate > 2147 ? 0x7fffffff : (int) injectionRate * 1000000;
            if (level != null && !isRemote()) {
                if (!waterTank.isEmpty()) {
                    waterTank.setStackSize(Math.min(waterTank.getFluidAmount(), waterTank.getCapacity()),
                            Action.EXECUTE);
                }
            }
        }
    }

    private void mixFuel() {
        if (leftFuelTank.isEmpty() || rightFuelTank.isEmpty() || mixedFuelTank.getNeeded() < 2 || injectionRate < 2) {
            return;
        }
        if (!mixedFuelTank.isEmpty()) {
            return;
        }
        long amount = Math.min(Math.min(injectionRate / 2, mixedFuelTank.getNeeded() / 2),
                Math.min(leftFuelTank.getStored(), rightFuelTank.getStored()));
        ChemicalStack fuel = new ChemicalStack(mixedFuel(), amount * 2);
        if (!mixedFuelTank.insert(fuel, Action.SIMULATE, AutomationType.INTERNAL).isEmpty()) {
            return;
        }
        leftFuelTank.shrinkStack(amount, Action.EXECUTE);
        rightFuelTank.shrinkStack(amount, Action.EXECUTE);
        mixedFuelTank.insert(fuel, Action.EXECUTE, AutomationType.INTERNAL);
    }

    public void receive(int num, long value) {
        setInjectionRate(value);
        markForSave();
    }

    public long getInjectionRate() {
        return injectionRate;
    }

    public double getLastTransferLoss() {
        return lastTransferLoss;
    }

    public double getLastEnvironmentLoss() {
        return lastEnvironmentLoss;
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableLong.create(this::getInjectionRate, value -> injectionRate = value));
        container.track(SyncableDouble.create(this::getLastTransferLoss, value -> lastTransferLoss = value));
        container.track(SyncableDouble.create(this::getLastEnvironmentLoss, value -> lastEnvironmentLoss = value));
        container.track(SyncableInt.create(this::getMaxWater, v -> maxWater = v));
        container.track(SyncableLong.create(() -> lastBurnedFuel, v -> lastBurnedFuel = v));
        container.track(SyncableDouble.create(this::getLastPlasmaTemp, this::setLastPlasmaTemp));
        container.track(SyncableLong.create(() -> energyGeneration, v -> energyGeneration = v));
        container.track(SyncableDouble.create(this::getPlasmaTemp, this::setPlasmaTemp));
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag nbt, HolderLookup.Provider registries) {
        NBTUtils.setLongIfPresent(nbt, "mixingRate", this::setInjectionRate);
        super.loadAdditional(nbt, registries);
        NBTUtils.setDoubleIfPresent(nbt, SerializationConstants.PLASMA_TEMP, this::setPlasmaTemp);
        updateTemperatures();
    }

    @Override
    public void saveAdditional(@NotNull CompoundTag nbtTags, HolderLookup.Provider registries) {
        super.saveAdditional(nbtTags, registries);
        nbtTags.putLong("mixingRate", injectionRate);
        nbtTags.putDouble(SerializationConstants.PLASMA_TEMP, getPlasmaTemp());
    }

    public IChemicalTank getLeftFuelTank() {
        return leftFuelTank;
    }

    public IChemicalTank getMixedFuelTank() {
        return mixedFuelTank;
    }

    public IChemicalTank getRightFuelTank() {
        return rightFuelTank;
    }

    public IChemicalTank getSteamTank() {
        return steamTank;
    }

    public IExtendedFluidTank getWaterTank() {
        return waterTank;
    }

    protected abstract double getInverseConductionCoefficient();

    public abstract ResourceLocation getJEICategoryName();

    public BasicEnergyContainer getEnergyContainer() {
        return energyContainer;
    }

}
