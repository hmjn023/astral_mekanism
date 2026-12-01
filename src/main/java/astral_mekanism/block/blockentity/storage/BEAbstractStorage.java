package astral_mekanism.block.blockentity.storage;

import java.util.List;

import org.jetbrains.annotations.NotNull;
import astral_mekanism.block.blockentity.elements.energyContainer.UniversalStorageEnergyContainer;
import astral_mekanism.block.blockentity.elements.slot.paged.PagedEnergyInventorySlot;
import astral_mekanism.block.blockentity.elements.slot.paged.PagedFluidInventorySlot;
import astral_mekanism.block.blockentity.elements.slot.paged.PagedChemicalInventorySlot;
import astral_mekanism.block.blockentity.elements.slot.paged.PagedOutputInventorySlot;
import astral_mekanism.enums.AMEUpgrade;
import astral_mekanism.integration.AMEEmpowered;
import astral_mekanism.util.AMESideConfig;
import mekanism.api.Action;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.Upgrade;
import mekanism.api.chemical.attribute.ChemicalAttributeValidator;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.heat.HeatAPI.HeatTransfer;
import net.minecraft.core.Holder;
import mekanism.common.capabilities.chemical.VariableCapacityChemicalTank;
import mekanism.common.capabilities.fluid.BasicFluidTank;
import mekanism.common.capabilities.fluid.VariableCapacityFluidTank;
import mekanism.common.capabilities.heat.BasicHeatCapacitor;
import mekanism.common.capabilities.heat.CachedAmbientTemperature;
import mekanism.common.capabilities.holder.chemical.ChemicalTankHelper;
import mekanism.common.capabilities.holder.chemical.IChemicalTankHolder;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.fluid.FluidTankHelper;
import mekanism.common.capabilities.holder.fluid.IFluidTankHolder;
import mekanism.common.capabilities.holder.heat.HeatCapacitorHelper;
import mekanism.common.capabilities.holder.heat.IHeatCapacitorHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.slot.SlotOverlay;
import mekanism.common.inventory.container.sync.SyncableBoolean;
import mekanism.common.inventory.container.sync.SyncableDouble;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.ChemicalSlotInfo;
import mekanism.common.tile.component.config.slot.FluidSlotInfo;
import mekanism.common.tile.component.config.slot.HeatSlotInfo;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public abstract class BEAbstractStorage extends TileEntityConfigurableMachine {

    public static final int TANKS = 4;
    private static final int CHEMICAL_PAGES = 4;
    private static final int CHEMICAL_TANKS = TANKS * CHEMICAL_PAGES;

    protected VariableCapacityFluidTank[] fluidTanks;
    protected PagedFluidInventorySlot[] fluidInsertSlots;
    protected PagedFluidInventorySlot[] fluidExtractSlots;
    protected PagedOutputInventorySlot[] fluidReturnSlots;
    protected IChemicalTank[] chemicalTanks;
    protected PagedChemicalInventorySlot[] chemicalInsertSlots;
    protected PagedChemicalInventorySlot[] chemicalExtractSlots;
    protected UniversalStorageEnergyContainer energyContainer;
    protected PagedEnergyInventorySlot energyInsertSlot;
    protected PagedEnergyInventorySlot energyExtractSlot;
    protected double lastEnvironmentLoss;
    protected double lastTransferLoss;
    protected BasicHeatCapacitor heatCapacitor;

    protected int fluidTankCapacity = (1 << 15) - 1;
    protected long chemicalTankCapacity = (1L << 15) - 1;

    public boolean tankCapacityChanged;

    public BEAbstractStorage(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);
        setUpItemConfig(configComponent.getConfig(TransmissionType.ITEM));
        AMESideConfig.setupIOConfig(configComponent, TransmissionType.ENERGY, energyContainer, RelativeSide.RIGHT);
        ConfigInfo fluidConfig = configComponent.getConfig(TransmissionType.FLUID);
        fluidConfig.addSlotInfo(DataType.INPUT, new FluidSlotInfo(true, false, fluidTanks));
        fluidConfig.addSlotInfo(DataType.OUTPUT, new FluidSlotInfo(false, true, fluidTanks));
        fluidConfig.addSlotInfo(DataType.INPUT_OUTPUT, new FluidSlotInfo(true, true, fluidTanks));
        fluidConfig.setCanEject(true);
        ConfigInfo chemicalConfig = configComponent.getConfig(TransmissionType.CHEMICAL);
        chemicalConfig.addSlotInfo(DataType.INPUT, new ChemicalSlotInfo(true, false, chemicalTanks));
        chemicalConfig.addSlotInfo(DataType.OUTPUT, new ChemicalSlotInfo(false, true, chemicalTanks));
        chemicalConfig.addSlotInfo(DataType.INPUT_OUTPUT, new ChemicalSlotInfo(true, true, chemicalTanks));
        chemicalConfig.setCanEject(true);
        ConfigInfo heatConfig = configComponent.getConfig(TransmissionType.HEAT);
        heatConfig.addSlotInfo(DataType.INPUT_OUTPUT, new HeatSlotInfo(true, true, List.of(heatCapacitor)));
        ejectorComponent = new TileComponentEjector(this, () -> Long.MAX_VALUE, () -> Integer.MAX_VALUE,
                () -> Long.MAX_VALUE)
                .setOutputData(configComponent, TransmissionType.values());
    }

    protected abstract void setUpItemConfig(ConfigInfo itemConfig);

    @Override
    protected final @NotNull IEnergyContainerHolder getInitialEnergyContainers(IContentsListener listener) {
        EnergyContainerHelper builder = EnergyContainerHelper.forSideWithConfig(this);
        builder.addContainer(
                energyContainer = new UniversalStorageEnergyContainer(getInitialBaseEnergyCapacity(), listener));
        return builder.build();
    }

    protected abstract long getInitialBaseEnergyCapacity();

    @Override
    protected final @NotNull IFluidTankHolder getInitialFluidTanks(IContentsListener listener) {
        FluidTankHelper builder = FluidTankHelper.forSideWithConfig(this);
        fluidTanks = new VariableCapacityFluidTank[TANKS];
        for (int index = 0; index < TANKS; index++) {
            builder.addTank(fluidTanks[index] = VariableCapacityFluidTank.create(this::getFluidTankCapacity,
                    (stack, type) -> true,
                    (stack, type) -> true,
                    stack -> true, listener));
        }
        return builder.build();
    }

    protected int getFluidTankCapacity() {
        return fluidTankCapacity;
    }

    @Override
    public final @NotNull IChemicalTankHolder getInitialChemicalTanks(IContentsListener listener) {
        ChemicalTankHelper builder = ChemicalTankHelper.forSideWithConfig(this);
        chemicalTanks = new IChemicalTank[CHEMICAL_TANKS];
        for (int index = 0; index < CHEMICAL_TANKS; index++) {
            builder.addTank(chemicalTanks[index] = VariableCapacityChemicalTank.create(
                    this::getChemicalTankCapacity, (stack, type) -> true, (stack, type) -> true,
                    stack -> true, ChemicalAttributeValidator.ALWAYS_ALLOW, listener));
        }
        return builder.build();
    }

    @Override
    public void loadAdditional(CompoundTag nbt, HolderLookup.Provider registries) {
        super.loadAdditional(LegacyChemicalStorage.normalize(nbt), registries);
    }

    @Override
    public List<IChemicalTank> getLegacyGasTanks() {
        return getLegacyChemicalPage(0);
    }

    @Override
    public List<IChemicalTank> getLegacyInfuseTanks() {
        return getLegacyChemicalPage(1);
    }

    @Override
    public List<IChemicalTank> getLegacyPigmentTanks() {
        return getLegacyChemicalPage(2);
    }

    @Override
    public List<IChemicalTank> getLegacySlurryTanks() {
        return getLegacyChemicalPage(3);
    }

    private List<IChemicalTank> getLegacyChemicalPage(int page) {
        int start = page * TANKS;
        return List.of(chemicalTanks).subList(start, start + TANKS);
    }

    protected long getChemicalTankCapacity() {
        return chemicalTankCapacity;
    }

    @Override
    protected final @NotNull IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        addSlots(builder, listener);
        int page = getPagesForItem();
        fluidInsertSlots = new PagedFluidInventorySlot[TANKS];
        fluidExtractSlots = new PagedFluidInventorySlot[TANKS];
        fluidReturnSlots = new PagedOutputInventorySlot[TANKS];
        for (int fluidIndex = 0; fluidIndex < TANKS; fluidIndex++) {
            builder.addSlot(fluidInsertSlots[fluidIndex] = PagedFluidInventorySlot.fill(
                    fluidTanks[fluidIndex], listener, 32 + 36 * fluidIndex, 15, page))
                    .setSlotOverlay(SlotOverlay.MINUS);
        }
        for (int fluidIndex = 0; fluidIndex < TANKS; fluidIndex++) {
            builder.addSlot(fluidExtractSlots[fluidIndex] = PagedFluidInventorySlot.drain(
                    fluidTanks[fluidIndex], listener, 32 + 36 * fluidIndex, 51, page));
        }
        for (int fluidIndex = 0; fluidIndex < TANKS; fluidIndex++) {
            builder.addSlot(fluidReturnSlots[fluidIndex] = PagedOutputInventorySlot.at(
                    listener, 32 + 36 * fluidIndex, 33, page))
                    .setSlotOverlay(SlotOverlay.PLUS);
        }
        chemicalInsertSlots = new PagedChemicalInventorySlot[CHEMICAL_TANKS];
        chemicalExtractSlots = new PagedChemicalInventorySlot[CHEMICAL_TANKS];
        for (int chemicalPage = 0; chemicalPage < CHEMICAL_PAGES; chemicalPage++) {
            page++;
            int start = chemicalPage * TANKS;
            for (int column = 0; column < TANKS; column++) {
                int index = start + column;
                builder.addSlot(chemicalInsertSlots[index] = PagedChemicalInventorySlot.fillOrConvert(
                        chemicalTanks[index], this::getLevel, listener, 32 + 36 * column, 18, page))
                        .setSlotOverlay(SlotOverlay.MINUS);
            }
            for (int column = 0; column < TANKS; column++) {
                int index = start + column;
                builder.addSlot(chemicalExtractSlots[index] = PagedChemicalInventorySlot.drain(
                        chemicalTanks[index], listener, 32 + 36 * column, 36, page))
                        .setSlotOverlay(SlotOverlay.PLUS);
            }
        }
        page++;
        builder.addSlot(energyInsertSlot = PagedEnergyInventorySlot.fillOrConvert(energyContainer, this::getLevel,
                listener, 17, 35, page))
                .setSlotOverlay(SlotOverlay.POWER);
        builder.addSlot(energyExtractSlot = PagedEnergyInventorySlot.drain(energyContainer,
                listener, 143, 35, page))
                .setSlotOverlay(SlotOverlay.POWER);
        return builder.build();
    }

    protected abstract void addSlots(InventorySlotHelper builder, IContentsListener listener);

    public abstract int getPagesForItem();

    @NotNull
    @Override
    protected IHeatCapacitorHolder getInitialHeatCapacitors(IContentsListener listener,
            CachedAmbientTemperature ambientTemperature) {
        HeatCapacitorHelper builder = HeatCapacitorHelper.forSide(this::getDirection);
        builder.addCapacitor(
                heatCapacitor = BasicHeatCapacitor.create(100, 5, 10, ambientTemperature, listener));
        return builder.build();
    }

    @Override
    protected boolean onUpdateServer() {
        if (tankCapacityChanged) {
            for (VariableCapacityFluidTank tank : fluidTanks) {
                if (tank.getFluidAmount() > fluidTankCapacity) {
                    tank.setStackSize(fluidTankCapacity, Action.EXECUTE);
                }
            }
            for (IChemicalTank tank : chemicalTanks) {
                if (tank.getStored() > chemicalTankCapacity) {
                    tank.setStackSize(chemicalTankCapacity, Action.EXECUTE);
                }
            }
            tankCapacityChanged = false;
        }
        boolean sendUpdate = super.onUpdateServer();
        for (int index = 0; index < TANKS; index++) {
            fluidInsertSlots[index].fillTank(fluidReturnSlots[index]);
            fluidExtractSlots[index].drainTank(fluidReturnSlots[index]);
        }
        for (int index = 0; index < CHEMICAL_TANKS; index++) {
            chemicalInsertSlots[index].fillTankOrConvert();
            chemicalExtractSlots[index].drainTank();
        }
        energyInsertSlot.fillContainerOrConvert();
        energyExtractSlot.drainContainer();
        HeatTransfer loss = simulate();
        lastEnvironmentLoss = loss.environmentTransfer();
        lastTransferLoss = loss.adjacentTransfer();
        return sendUpdate;
    }

    @Override
    public void recalculateUpgrades(Upgrade upgrade) {
        super.recalculateUpgrades(upgrade);
        if (upgrade == Upgrade.ENERGY || AMEEmpowered.isEmpoweredEnergy(upgrade)) {
            energyContainer.recalculateEnergyUpgrade(
                    upgradeComponent.getUpgrades(Upgrade.ENERGY) + AMEEmpowered.getEmpoweredEnergies(this));
        } else if (upgrade == AMEUpgrade.TANK_CAPACITY.getValue()
                || upgrade == AMEUpgrade.ADVANCED_TANK_CAPACITY.getValue()) {
            int standard = upgradeComponent.getUpgrades(AMEUpgrade.TANK_CAPACITY.getValue());
            int advanced = upgradeComponent.getUpgrades(AMEUpgrade.ADVANCED_TANK_CAPACITY.getValue());
            fluidTankCapacity = (int) ((1L << Math.min(31, 15 + standard + advanced)) - 1);
            int chemicalExponent = 15 + 2 * standard + 4 * advanced;
            chemicalTankCapacity = chemicalExponent >= 63 ? Long.MAX_VALUE : (1L << chemicalExponent) - 1;
            tankCapacityChanged = true;
        }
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
        container.track(SyncableDouble.create(this::getLastTransferLoss, value -> lastTransferLoss = value));
        container.track(SyncableDouble.create(this::getLastEnvironmentLoss, value -> lastEnvironmentLoss = value));
        container.track(SyncableInt.create(this::getFluidTankCapacity, value -> fluidTankCapacity = value));
        container.track(SyncableLong.create(this::getChemicalTankCapacity, value -> chemicalTankCapacity = value));
        container.track(SyncableBoolean.create(() -> tankCapacityChanged, value -> tankCapacityChanged = value));
    }

    public UniversalStorageEnergyContainer getEnergyContainer() {
        return energyContainer;
    }

    public BasicFluidTank getFluidTank(int index) {
        return fluidTanks[index % TANKS];
    }

    public IChemicalTank getChemicalTank(int index) {
        return chemicalTanks[index];
    }

    public BasicHeatCapacitor getHeatCapacitor() {
        return this.heatCapacitor;
    }

}
