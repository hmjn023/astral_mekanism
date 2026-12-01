package astral_mekanism.block.blockentity.appliedmachine;

import java.util.Set;
import org.jetbrains.annotations.NotNull;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEKey;
import appeng.api.storage.MEStorage;
import appeng.util.ConfigInventory;
import astral_mekanism.block.blockentity.base.BENetworkConfigurableMachine;
import astral_mekanism.block.blockentity.compact.BECompactFissionReactor;
import astral_mekanism.block.blockentity.interf.IPacketReceiverSetLong;
import astral_mekanism.item.recipecard.CoolantCardItem;
import astral_mekanism.util.AMESideConfig;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import mekanism.api.IContentsListener;
import mekanism.api.datamaps.chemical.attribute.CooledCoolant;
import mekanism.api.heat.HeatAPI.HeatTransfer;
import net.minecraft.core.Holder;
import mekanism.common.CommonWorldTickHandler;
import mekanism.common.capabilities.heat.BasicHeatCapacitor;
import mekanism.common.capabilities.heat.CachedAmbientTemperature;
import mekanism.common.capabilities.holder.heat.HeatCapacitorHelper;
import mekanism.common.capabilities.holder.heat.IHeatCapacitorHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableDouble;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.util.HeatUtils;
import mekanism.common.util.NBTUtils;
import mekanism.generators.common.config.MekanismGeneratorsConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

public class BEAppliedFissionReactor extends BENetworkConfigurableMachine implements IPacketReceiverSetLong {

    private BasicHeatCapacitor heatCapacitor;
    private double lastEnvironmentLoss;
    private double lastTransferLoss;
    private long efficiency;
    private AEKey cooledCoolantKey;
    private AEKey heatedCoolantKey;
    private double thermalEnthalpy;
    private InputInventorySlot slot;
    private final MekanismKey fuel;
    private final MekanismKey waste;

    public BEAppliedFissionReactor(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);
        configComponent = new TileComponentConfig(this, Set.of(TransmissionType.HEAT));
        AMESideConfig.setupOutputConfig(configComponent, TransmissionType.HEAT, heatCapacitor);
        ejectorComponent = new TileComponentEjector(this);
        lastEnvironmentLoss = 0d;
        lastTransferLoss = 0d;
        efficiency = 0l;
        this.fuel = MekanismKey.of(MekanismChemicals.FISSILE_FUEL.asStack(1));
        this.waste = MekanismKey.of(MekanismChemicals.NUCLEAR_WASTE.asStack(1));
    }

    @NotNull
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        builder.addSlot(slot = InputInventorySlot.at(stack -> stack.getItem() instanceof CoolantCardItem, () -> {
            listener.onContentsChanged();
            recalculateCoolant();
        }, 131, 54));
        return builder.build();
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

    @Override
    public void onReady() {
        super.onReady();
        recalculateCoolant();
    }

    private void recalculateCoolant() {
        if (slot.isEmpty() || !(slot.getStack().getItem() instanceof CoolantCardItem cardItem)) {
            cooledCoolantKey = null;
            heatedCoolantKey = null;
            thermalEnthalpy = 0;
            return;
        }
        ConfigInventory inv = cardItem.getConfigInventory(slot.getStack());
        if (inv == null || inv.isEmpty()) {
            cooledCoolantKey = null;
            heatedCoolantKey = null;
            thermalEnthalpy = 0;
            return;
        }
        AEKey key = inv.getKey(0);
        if (key instanceof MekanismKey mekanismKey) {
            CooledCoolant coolant = BECompactFissionReactor.getCooledCoolant(mekanismKey.getStack());
            if (coolant != null) {
                cooledCoolantKey = mekanismKey;
                heatedCoolantKey = MekanismKey.of(coolant.heat(1));
                thermalEnthalpy = coolant.thermalEnthalpy();
                return;
            }
        } else if (key instanceof AEFluidKey fluidKey) {
            if (fluidKey.getFluid().equals(Fluids.WATER)) {
                cooledCoolantKey = fluidKey;
                heatedCoolantKey = MekanismKey.of(MekanismChemicals.STEAM.asStack(1));
                thermalEnthalpy = HeatUtils.getWaterThermalEnthalpy();
                return;
            }
        }
        cooledCoolantKey = null;
        heatedCoolantKey = null;
        thermalEnthalpy = 0;
        return;
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdate = super.onUpdateServer();
        if (CommonWorldTickHandler.flushTagAndRecipeCaches) {
            recalculateCoolant();
        }
        HeatTransfer loss = simulate();
        lastEnvironmentLoss = loss.environmentTransfer();
        lastTransferLoss = loss.adjacentTransfer();
        if (canFunction()) {
            fission();
            heatCoolant();
        }
        return sendUpdate;
    }

    private void fission() {
        MEStorage meStorage = getMeStorage();
        if (meStorage == null || efficiency == 0) {
            return;
        }
        long toUse = efficiency;
        toUse = meStorage.extract(fuel, toUse, Actionable.SIMULATE, IActionSource.ofMachine(this));
        toUse = meStorage.insert(waste, toUse, Actionable.SIMULATE, IActionSource.ofMachine(this));
        if (toUse > 0) {
            heatCapacitor
                    .handleHeat((double) toUse * MekanismGeneratorsConfig.generators.energyPerFissionFuel.get());
            meStorage.extract(fuel, toUse, Actionable.MODULATE, IActionSource.ofMachine(this));
            meStorage.insert(waste, toUse, Actionable.MODULATE, IActionSource.ofMachine(this));
        }
    }

    private void heatCoolant() {
        MEStorage meStorage = getMeStorage();
        if (meStorage == null || cooledCoolantKey == null || heatedCoolantKey == null || thermalEnthalpy == 0) {
            return;
        }
        long toHeat = (long) (heatCapacitor.getHeat() / thermalEnthalpy);
        toHeat = meStorage.extract(cooledCoolantKey, toHeat, Actionable.SIMULATE, IActionSource.ofMachine(this));
        toHeat = meStorage.insert(heatedCoolantKey, toHeat, Actionable.SIMULATE, IActionSource.ofMachine(this));
        if (toHeat > 0) {
            heatCapacitor.handleHeat(-toHeat * thermalEnthalpy);
            meStorage.extract(cooledCoolantKey, toHeat, Actionable.MODULATE, IActionSource.ofMachine(this));
            meStorage.insert(heatedCoolantKey, toHeat, Actionable.MODULATE, IActionSource.ofMachine(this));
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

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableLong.create(this::getEfficiency, value -> efficiency = value));
        container.track(SyncableDouble.create(this::getLastTransferLoss, value -> lastTransferLoss = value));
        container.track(SyncableDouble.create(this::getLastEnvironmentLoss, value -> lastEnvironmentLoss = value));
    }

    public BasicHeatCapacitor getHeatCapacitor(){
        return heatCapacitor;
    }

    @Override
    public void receive(int num, long value) {
        if (num == 0 && value >= 0 && value != efficiency) {
            efficiency = value;
            markForSave();
        }
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag nbt, HolderLookup.Provider registries) {
        super.loadAdditional(nbt, registries);
        NBTUtils.setLongIfPresent(nbt, "efficiency", value -> efficiency = Math.max(0L, value));
    }

    @Override
    public void saveAdditional(@NotNull CompoundTag nbtTags, HolderLookup.Provider registries) {
        super.saveAdditional(nbtTags, registries);
        nbtTags.putLong("efficiency", efficiency);
    }

    public AEKey getFuelkey(){
        return fuel;
    }

    public AEKey getWastekey(){
        return waste;
    }

    public AEKey getCooledCoolantKey(){
        return cooledCoolantKey;
    }

    public AEKey getHeatedCoolantKey(){
        return heatedCoolantKey;
    }
}
