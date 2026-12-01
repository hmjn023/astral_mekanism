package astral_mekanism.block.blockentity.compact;

import java.util.List;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import astral_mekanism.AMETier;
import astral_mekanism.block.blockentity.elements.ExtendedComponentEjector;
import astral_mekanism.block.blockentity.interf.IPacketReceiverSetLong;
import astral_mekanism.enumexpansion.AMEDataType;
import astral_mekanism.util.AMESideConfig;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.chemical.attribute.ChemicalAttributes;
import mekanism.api.datamaps.IMekanismDataMapTypes;
import mekanism.api.datamaps.chemical.attribute.CooledCoolant;
import mekanism.api.heat.HeatAPI.HeatTransfer;
import net.minecraft.core.Holder;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.capabilities.fluid.BasicFluidTank;
import mekanism.common.capabilities.heat.BasicHeatCapacitor;
import mekanism.common.capabilities.heat.CachedAmbientTemperature;
import mekanism.common.capabilities.holder.chemical.ChemicalTankHelper;
import mekanism.common.capabilities.holder.chemical.IChemicalTankHolder;
import mekanism.common.capabilities.holder.fluid.FluidTankHelper;
import mekanism.common.capabilities.holder.fluid.IFluidTankHolder;
import mekanism.common.capabilities.holder.heat.HeatCapacitorHelper;
import mekanism.common.capabilities.holder.heat.IHeatCapacitorHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.slot.SlotOverlay;
import mekanism.common.inventory.container.sync.SyncableDouble;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.inventory.slot.FluidInventorySlot;
import mekanism.common.inventory.slot.chemical.ChemicalInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.slot.FluidSlotInfo;
import mekanism.common.tile.component.config.slot.ChemicalSlotInfo;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import mekanism.common.util.HeatUtils;
import mekanism.common.util.NBTUtils;
import mekanism.generators.common.config.MekanismGeneratorsConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

public class BECompactFissionReactor extends TileEntityConfigurableMachine implements IPacketReceiverSetLong {

    private BasicHeatCapacitor heatCapacitor;
    private double lastEnvironmentLoss;
    private double lastTransferLoss;

    private IChemicalTank fissionFuelTank;
    private IChemicalTank nuclearWasteTank;
    private long efficiency;

    private BasicFluidTank coolantFluidTank;
    private IChemicalTank coolantGasTank;
    private IChemicalTank heatedFluidCoolantGasTank;
    private IChemicalTank heatedGasCoolantGasTank;

    private ChemicalInventorySlot fissionFuelSlot;
    private ChemicalInventorySlot nuclearWasteSlot;
    private FluidInventorySlot fluidCoolantSlot;
    private ChemicalInventorySlot gasCoolantSlot;
    private ChemicalInventorySlot heatedFluidSlot;
    private ChemicalInventorySlot heatedGasSlot;
    private AMETier tier;

    public BECompactFissionReactor(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);

        ConfigInfo gasConfig = configComponent.getConfig(TransmissionType.CHEMICAL);
        if (gasConfig != null) {
            gasConfig.addSlotInfo(AMEDataType.FISSION_FUEL, new ChemicalSlotInfo(true, false, fissionFuelTank));
            gasConfig.addSlotInfo(AMEDataType.NUCLEAR_WASTE, new ChemicalSlotInfo(false, true, nuclearWasteTank));
            gasConfig.addSlotInfo(AMEDataType.GAS_COOLANT, new ChemicalSlotInfo(true, false, coolantGasTank));
            gasConfig.addSlotInfo(AMEDataType.HEATED_FLUID_COOLANT,
                    new ChemicalSlotInfo(false, true, heatedFluidCoolantGasTank));
            gasConfig.addSlotInfo(AMEDataType.HEATED_GAS_COOLANT,
                    new ChemicalSlotInfo(false, true, heatedGasCoolantGasTank));
            gasConfig.addSlotInfo(AMEDataType.DOUBLE_GAS_COOLANT,
                    new ChemicalSlotInfo(true, true, coolantGasTank, heatedGasCoolantGasTank));
            gasConfig.setCanEject(true);
        }
        ConfigInfo fluidConfig = configComponent.getConfig(TransmissionType.FLUID);
        if (fluidConfig != null) {
            fluidConfig.addSlotInfo(AMEDataType.FLUID_COOLANT, new FluidSlotInfo(true, false, coolantFluidTank));
            fluidConfig.setCanEject(false);
        }
        AMESideConfig.setupIOConfig(configComponent, TransmissionType.HEAT, heatCapacitor, RelativeSide.RIGHT);
        ejectorComponent = new ExtendedComponentEjector(this, () -> Long.MAX_VALUE)
                .setOutputData(configComponent, TransmissionType.CHEMICAL)
                .setCanChemicalTankEject((tank, type) -> tank != fissionFuelTank && tank != coolantGasTank);
        lastEnvironmentLoss = 0d;
        lastTransferLoss = 0d;
        efficiency = 0l;
    }

    @Override
    protected void presetVariables() {
        super.presetVariables();
        tier = Attribute.getTier(getBlockHolder().value(), AMETier.class);
    }

    @NotNull
    @Override
    protected IHeatCapacitorHolder getInitialHeatCapacitors(IContentsListener listener,
            CachedAmbientTemperature ambientTemperature) {
        HeatCapacitorHelper builder = HeatCapacitorHelper.forSideWithConfig(this);
        builder.addCapacitor(
                heatCapacitor = BasicHeatCapacitor.create(1000000d, 20d, 10d, ambientTemperature, listener));
        return builder.build();
    }

    @NotNull
    @Override
    public IChemicalTankHolder getInitialChemicalTanks(IContentsListener listener) {
        ChemicalTankHelper builder = ChemicalTankHelper
                .forSideWithConfig(this);
        builder.addTank(fissionFuelTank = BasicChemicalTank.inputModern(tier.longValue,
                fuel -> fuel.is(MekanismChemicals.FISSILE_FUEL), listener));
        builder.addTank(nuclearWasteTank = BasicChemicalTank.output(tier.longValue, listener));
        builder.addTank(coolantGasTank = BasicChemicalTank.inputModern(tier.longValue,
                coolant -> getCooledCoolant(coolant) != null, listener));
        builder.addTank(heatedFluidCoolantGasTank = BasicChemicalTank.output(tier.longValue, listener));
        builder.addTank(heatedGasCoolantGasTank = BasicChemicalTank.output(tier.longValue, listener));
        return builder.build();
    }

    @NotNull
    @Override
    protected IFluidTankHolder getInitialFluidTanks(IContentsListener listener) {
        FluidTankHelper builder = FluidTankHelper.forSideWithConfig(this);
        builder.addTank(coolantFluidTank = BasicFluidTank.input(tier.intValue,
                fluid -> fluid.is(Fluids.WATER), listener));
        return builder.build();
    }

    @NotNull
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        builder.addSlot(fissionFuelSlot = ChemicalInventorySlot.fill(fissionFuelTank, listener, 8, 64));
        builder.addSlot(nuclearWasteSlot = ChemicalInventorySlot.drain(nuclearWasteTank, listener, 152, 64));
        builder.addSlot(fluidCoolantSlot = FluidInventorySlot.fill(coolantFluidTank, listener, 26, 64));
        builder.addSlot(gasCoolantSlot = ChemicalInventorySlot.fill(coolantGasTank, listener, 44, 64));
        builder.addSlot(heatedFluidSlot = ChemicalInventorySlot.drain(heatedFluidCoolantGasTank, listener, 134, 64));
        builder.addSlot(heatedGasSlot = ChemicalInventorySlot.drain(heatedGasCoolantGasTank, listener, 116, 64));
        fissionFuelSlot.setSlotOverlay(SlotOverlay.MINUS);
        nuclearWasteSlot.setSlotOverlay(SlotOverlay.PLUS);
        fluidCoolantSlot.setSlotOverlay(SlotOverlay.MINUS);
        gasCoolantSlot.setSlotOverlay(SlotOverlay.MINUS);
        heatedFluidSlot.setSlotOverlay(SlotOverlay.PLUS);
        heatedGasSlot.setSlotOverlay(SlotOverlay.PLUS);
        return builder.build();
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdate = super.onUpdateServer();
        fissionFuelSlot.fillTank();
        nuclearWasteSlot.drainTank();
        fluidCoolantSlot.fillTank();
        gasCoolantSlot.fillTank();
        heatedFluidSlot.drainTank();
        heatedGasSlot.drainTank();
        HeatTransfer loss = simulate();
        lastEnvironmentLoss = loss.environmentTransfer();
        lastTransferLoss = loss.adjacentTransfer();
        if (canFunction()) {
            if (heatCapacitor.getTemperature() < Double.MAX_VALUE / 4) {
                fission();
            }
        }
        heatFluid();
        heatGas();
        return sendUpdate;
    }

    private void fission() {
        if (!fissionFuelTank.isTypeEqual(MekanismChemicals.FISSILE_FUEL)) {
            return;
        }
        if (!nuclearWasteTank.isEmpty() && !nuclearWasteTank.isTypeEqual(MekanismChemicals.NUCLEAR_WASTE)) {
            return;
        }
        long fuelCanUse = Math.min(efficiency, nuclearWasteTank.getNeeded());
        fuelCanUse = Math.min(fuelCanUse, fissionFuelTank.getStored());
        if (fuelCanUse <= 0) {
            return;
        }
        heatCapacitor.handleHeat((double) fuelCanUse * MekanismGeneratorsConfig.generators.energyPerFissionFuel.get());
        fissionFuelTank.extract(fuelCanUse, Action.EXECUTE, AutomationType.INTERNAL);
        nuclearWasteTank.insert(new ChemicalStack(MekanismChemicals.NUCLEAR_WASTE, fuelCanUse), Action.EXECUTE,
                AutomationType.INTERNAL);
    }

    private void heatFluid() {
        if (!coolantFluidTank.getFluid().is(Fluids.WATER)) {
            return;
        }
        if (!heatedFluidCoolantGasTank.isEmpty() && !heatedFluidCoolantGasTank.isTypeEqual(MekanismChemicals.STEAM)) {
            return;
        }
        int waterCanUse = Math.min(coolantFluidTank.getFluidAmount(),
                (int) Math.min(heatedFluidCoolantGasTank.getNeeded(), Integer.MAX_VALUE));
        waterCanUse = Math.min(waterCanUse,
                (int) Math.min(
                        (heatCapacitor.getTemperature() - 300) / HeatUtils.getWaterThermalEnthalpy()
                                * heatCapacitor.getHeatCapacity(),
                        Integer.MAX_VALUE));
        if (waterCanUse <= 0) {
            return;
        }
        heatCapacitor.handleHeat(-waterCanUse * HeatUtils.getWaterThermalEnthalpy());
        coolantFluidTank.extract(waterCanUse, Action.EXECUTE, AutomationType.INTERNAL);
        heatedFluidCoolantGasTank.insert(new ChemicalStack(MekanismChemicals.STEAM, waterCanUse), Action.EXECUTE,
                AutomationType.INTERNAL);
    }

    private void heatGas() {
        CooledCoolant coolant = getCooledCoolant(coolantGasTank.getStack());
        if (coolant == null || (!heatedGasCoolantGasTank.isEmpty() && !heatedGasCoolantGasTank.isTypeEqual(coolant.otherVariant()))) {
            return;
        }
        long coolantCanUse = Math.min(coolantGasTank.getStored(), heatedGasCoolantGasTank.getNeeded());
        coolantCanUse = Math.min(coolantCanUse,
                (long) ((heatCapacitor.getTemperature() - 300) * heatCapacitor.getHeatCapacity() / coolant.thermalEnthalpy()));
        if (coolantCanUse <= 0) {
            return;
        }
        heatCapacitor.handleHeat(-coolantCanUse * coolant.thermalEnthalpy());
        coolantGasTank.extract(coolantCanUse, Action.EXECUTE, AutomationType.INTERNAL);
        heatedGasCoolantGasTank.insert(coolant.heat(coolantCanUse), Action.EXECUTE, AutomationType.INTERNAL);
    }

    @Nullable
    @SuppressWarnings("removal")
    public static CooledCoolant getCooledCoolant(ChemicalStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        CooledCoolant coolant = stack.getData(IMekanismDataMapTypes.INSTANCE.cooledChemicalCoolant());
        if (coolant != null) {
            return coolant;
        }
        ChemicalAttributes.CooledCoolant legacyCoolant = stack.getLegacy(ChemicalAttributes.CooledCoolant.class);
        return legacyCoolant == null ? null : legacyCoolant.asModern();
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

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableLong.create(this::getEfficiency, value -> efficiency = value));
        container.track(SyncableDouble.create(this::getLastTransferLoss, value -> lastTransferLoss = value));
        container.track(SyncableDouble.create(this::getLastEnvironmentLoss, value -> lastEnvironmentLoss = value));
    }

    public BasicHeatCapacitor getHeatCapacitor() {
        return heatCapacitor;
    }

    public IChemicalTank getFuelTank() {
        return this.fissionFuelTank;
    }

    public IChemicalTank getWasteTank() {
        return this.nuclearWasteTank;
    }

    public BasicFluidTank getFluidCoolantTank() {
        return this.coolantFluidTank;
    }

    public IChemicalTank getGasCoolantTank() {
        return this.coolantGasTank;
    }

    public IChemicalTank getHeatedFluidTank() {
        return this.heatedFluidCoolantGasTank;
    }

    public IChemicalTank getHeatedGasTank() {
        return this.heatedGasCoolantGasTank;
    }

    public List<IChemicalTank> getGasTanks() {
        return List.of(fissionFuelTank, nuclearWasteTank, coolantGasTank, heatedFluidCoolantGasTank,
                heatedGasCoolantGasTank);
    }

    @Override
    public void receive(int num, long value) {
        efficiency = Math.clamp(value, 0, tier.longValue);
        markForSave();
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag nbt, HolderLookup.Provider registries) {
        super.loadAdditional(nbt, registries);
        NBTUtils.setLongIfPresent(nbt, "efficiency", value -> efficiency = Math.clamp(value, 0, tier.longValue));
    }

    @Override
    public void saveAdditional(@NotNull CompoundTag nbtTags, HolderLookup.Provider registries) {
        super.saveAdditional(nbtTags, registries);
        nbtTags.putLong("efficiency", efficiency);
    }
}
