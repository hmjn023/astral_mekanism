package astral_mekanism.block.blockentity.generator;

import org.jetbrains.annotations.NotNull;

import astral_mekanism.util.AMESideConfig;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.chemical.attribute.ChemicalAttributes.Fuel;
import mekanism.api.datamaps.IMekanismDataMapTypes;
import mekanism.api.datamaps.chemical.attribute.ChemicalFuel;
import mekanism.api.math.MathUtils;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.capabilities.energy.BasicEnergyContainer;
import mekanism.common.capabilities.holder.chemical.ChemicalTankHelper;
import mekanism.common.capabilities.holder.chemical.IChemicalTankHolder;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.slot.SlotOverlay;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.chemical.ChemicalInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class BEGasBurningGenerator extends TileEntityConfigurableMachine {

    private BasicEnergyContainer energyContainer;
    private IChemicalTank fuelTank;
    private EnergyInventorySlot energySlot;
    private ChemicalInventorySlot gasSlot;
    private long lastProduced;
    private long gasBurnRate;

    public BEGasBurningGenerator(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);

        AMESideConfig.setupOutputConfig(configComponent, TransmissionType.ENERGY, energyContainer, RelativeSide.values());
        AMESideConfig.setupInputConfig(configComponent, TransmissionType.CHEMICAL, fuelTank);
        ejectorComponent = new TileComponentEjector(this, () -> getTier().energyCapacity, true);
        ejectorComponent.setOutputData(configComponent, TransmissionType.ENERGY);
    }

    @NotNull
    @Override
    public IChemicalTankHolder getInitialChemicalTanks(IContentsListener listener) {
        ChemicalTankHelper builder = ChemicalTankHelper
                .forSideWithConfig(this);
        builder.addTank(fuelTank = BasicChemicalTank.createModern(getTier().getGastankCapacity(),
                stack -> getFuelEnergyDensity(stack) > 0, listener));
        return builder.build();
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
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        builder.addSlot(energySlot = EnergyInventorySlot.drain(energyContainer, listener, 143, 35));
        builder.addSlot(gasSlot = ChemicalInventorySlot.fill(fuelTank, listener, 17, 35));
        gasSlot.setSlotOverlay(SlotOverlay.MINUS);
        return builder.build();
    }

    @Override
    protected boolean onUpdateServer() {
        energySlot.drainContainer();
        gasSlot.fillTankOrConvert();
        boolean sendUpdate = super.onUpdateServer();
        burning();
        return sendUpdate;
    }

    private void burning() {
        long energyPerMillibucket = getFuelEnergyDensity(fuelTank.getStack());
        if (energyPerMillibucket <= 0) {
            lastProduced = 0;
            gasBurnRate = 0;
            setActive(false);
            return;
        }
        long energyLimit = energyContainer.getNeeded() / energyPerMillibucket;
        long burnGasAmount = Math.min(energyLimit, fuelTank.getStored());
        gasBurnRate = fuelTank.extract(burnGasAmount, Action.EXECUTE, AutomationType.INTERNAL).getAmount();
        long produced = gasBurnRate * energyPerMillibucket;
        lastProduced = produced - energyContainer.insert(produced, Action.EXECUTE, AutomationType.INTERNAL);
        setActive(gasBurnRate > 0);
    }

    @SuppressWarnings("removal")
    public static long getFuelEnergyDensity(ChemicalStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        ChemicalFuel fuel = stack.getData(IMekanismDataMapTypes.INSTANCE.chemicalFuel());
        if (fuel != null) {
            return MathUtils.multiplyClamped(fuel.energyPerTick(), fuel.burnTicks());
        }
        Fuel legacyFuel = stack.getLegacy(Fuel.class);
        return legacyFuel == null ? 0 : MathUtils.multiplyClamped(legacyFuel.getEnergyPerTick(), legacyFuel.getBurnTicks());
    }

    public EnergyInventorySlot getEnergySlot() {
        return energySlot;
    }

    public ChemicalInventorySlot getGasSlot() {
        return gasSlot;
    }

    public BasicEnergyContainer getEnergyContainer() {
        return energyContainer;
    }

    public IChemicalTank getFuelTank() {
        return fuelTank;
    }

    public long getProduced() {
        return lastProduced;
    }

    public long getBurnRate() {
        return gasBurnRate;
    }

    public AstralMekGeneratorTier getTier() {
        return Attribute.getTier(getBlockHolder().value(), AstralMekGeneratorTier.class);
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableLong.create(this::getProduced, v -> lastProduced = v));
        container.track(SyncableLong.create(this::getBurnRate, v -> gasBurnRate = v));
    }

}
