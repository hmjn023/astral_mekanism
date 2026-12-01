package astral_mekanism.block.blockentity.elements;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;

import astral_mekanism.block.blockentity.core.BlockEntityUtils;
import mekanism.api.chemical.IChemicalHandler;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.capabilities.IMultiTypeCapability;
import mekanism.common.config.MekanismConfig;
import mekanism.common.integration.energy.BlockEnergyCapabilityCache;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.ChemicalSlotInfo;
import mekanism.common.tile.component.config.slot.EnergySlotInfo;
import mekanism.common.tile.component.config.slot.FluidSlotInfo;
import mekanism.common.tile.component.config.slot.ISlotInfo;
import mekanism.common.tile.component.config.slot.InventorySlotInfo;
import mekanism.common.util.CableUtils;
import mekanism.common.util.ChemicalUtil;
import mekanism.common.util.FluidUtils;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

public class ExtendedComponentEjector extends TileComponentEjector {

    private final TileEntityMekanism tile;
    private final Map<TransmissionType, ConfigInfo> configInfo = new EnumMap<>(TransmissionType.class);
    private final Map<Direction, BlockCapabilityCache<IChemicalHandler, Direction>> chemicalNeighbors =
            new EnumMap<>(Direction.class);
    private final Map<Direction, BlockCapabilityCache<IFluidHandler, Direction>> fluidNeighbors =
            new EnumMap<>(Direction.class);
    private final Map<Direction, BlockEnergyCapabilityCache> energyNeighbors = new EnumMap<>(Direction.class);
    private final LongSupplier chemicalEjectRate;
    private final IntSupplier fluidEjectRate;
    @Nullable
    private final LongSupplier energyEjectRate;
    @Nullable
    private BiPredicate<IChemicalTank, DataType> canChemicalTankEject;
    @Nullable
    private BiPredicate<IExtendedFluidTank, DataType> canFluidTankEject;
    @Nullable
    private BiPredicate<IInventorySlot, DataType> canInventorySlotEject;
    @Nullable
    private BiPredicate<TransmissionType, DataType> canTypeEject;

    public ExtendedComponentEjector(TileEntityMekanism tile) {
        this(tile, MekanismConfig.general.chemicalAutoEjectRate);
    }

    public ExtendedComponentEjector(TileEntityMekanism tile, LongSupplier chemicalEjectRate) {
        this(tile, chemicalEjectRate, MekanismConfig.general.fluidAutoEjectRate);
    }

    public ExtendedComponentEjector(TileEntityMekanism tile, IntSupplier fluidEjectRate) {
        this(tile, MekanismConfig.general.chemicalAutoEjectRate, fluidEjectRate, null);
    }

    public ExtendedComponentEjector(TileEntityMekanism tile, LongSupplier chemicalEjectRate,
            IntSupplier fluidEjectRate) {
        this(tile, chemicalEjectRate, fluidEjectRate, null);
    }

    public ExtendedComponentEjector(TileEntityMekanism tile, LongSupplier chemicalEjectRate, IntSupplier fluidEjectRate,
            @Nullable LongSupplier energyEjectRate) {
        super(tile, chemicalEjectRate, fluidEjectRate, energyEjectRate);
        this.tile = tile;
        this.chemicalEjectRate = chemicalEjectRate;
        this.fluidEjectRate = fluidEjectRate;
        this.energyEjectRate = energyEjectRate;
    }

    @Override
    public ExtendedComponentEjector setOutputData(TileComponentConfig config, TransmissionType... types) {
        super.setOutputData(config, types);
        for (TransmissionType type : types) {
            ConfigInfo info = config.getConfig(type);
            if (info != null) {
                configInfo.put(type, info);
            }
        }
        return this;
    }

    @Override
    public ExtendedComponentEjector setCanEject(Predicate<TransmissionType> canEject) {
        super.setCanEject(canEject);
        return this;
    }

    public ExtendedComponentEjector setCanTypeEject(BiPredicate<TransmissionType, DataType> canTypeEject) {
        this.canTypeEject = canTypeEject;
        return this;
    }

    public ExtendedComponentEjector setCanFluidTankEject(BiPredicate<IExtendedFluidTank, DataType> canFluidTankEject) {
        this.canFluidTankEject = canFluidTankEject;
        return this;
    }

    public ExtendedComponentEjector setCanChemicalTankEject(
            BiPredicate<IChemicalTank, DataType> canChemicalTankEject) {
        this.canChemicalTankEject = canChemicalTankEject;
        return this;
    }

    public ExtendedComponentEjector setCanInventorySlotEject(
            BiPredicate<IInventorySlot, DataType> canInventorySlotEject) {
        this.canInventorySlotEject = canInventorySlotEject;
        return this;
    }

    @Override
    public void tickServer() {
        if (!(tile.getLevel() instanceof ServerLevel level)) {
            return;
        }
        for (Map.Entry<TransmissionType, ConfigInfo> entry : configInfo.entrySet()) {
            TransmissionType type = entry.getKey();
            ConfigInfo info = entry.getValue();
            if (isEjecting(info, type)) {
                if (type == TransmissionType.ITEM) {
                    outputItems(info);
                } else if (type != TransmissionType.HEAT) {
                    eject(level, type, info);
                }
            }
        }
    }

    private void eject(ServerLevel level, TransmissionType type, ConfigInfo info) {
        Map<Object, Set<Direction>> outputData = null;
        for (DataType dataType : info.getSupportedDataTypes()) {
            if (canTypeEject != null && !canTypeEject.test(type, dataType)) {
                continue;
            }
            ISlotInfo slotInfo = info.getSlotInfo(dataType);
            if (slotInfo != null) {
                Set<Direction> outputSides = BlockEntityUtils.getSidesForData(info, tile.getDirection(), dataType);
                if (!outputSides.isEmpty()) {
                    if (outputData == null) {
                        outputData = new HashMap<>();
                    }
                    if (type == TransmissionType.CHEMICAL && slotInfo instanceof ChemicalSlotInfo chemicalSlotInfo) {
                        for (IChemicalTank tank : chemicalSlotInfo.getTanks()) {
                            if (!tank.isEmpty() && (canChemicalTankEject == null
                                    || canChemicalTankEject.test(tank, dataType))) {
                                outputData.computeIfAbsent(tank, t -> EnumSet.noneOf(Direction.class))
                                        .addAll(outputSides);
                            }
                        }
                    } else if (type == TransmissionType.FLUID && slotInfo instanceof FluidSlotInfo fluidSlotInfo) {
                        for (IExtendedFluidTank tank : fluidSlotInfo.getTanks()) {
                            if (!tank.isEmpty()
                                    && (canFluidTankEject == null || canFluidTankEject.test(tank, dataType))) {
                                outputData.computeIfAbsent(tank, t -> EnumSet.noneOf(Direction.class))
                                        .addAll(outputSides);
                            }
                        }
                    } else if (type == TransmissionType.ENERGY
                            && slotInfo instanceof EnergySlotInfo energySlotInfo) {
                        for (IEnergyContainer container : energySlotInfo.getContainers()) {
                            if (!container.isEmpty()) {
                                outputData.computeIfAbsent(container, t -> EnumSet.noneOf(Direction.class))
                                        .addAll(outputSides);
                            }
                        }
                    }
                }
            }
        }
        if (outputData != null && !outputData.isEmpty()) {
            for (Map.Entry<Object, Set<Direction>> entry : outputData.entrySet()) {
                Set<Direction> directions = entry.getValue();
                if (entry.getKey() instanceof IChemicalTank tank) {
                    ChemicalUtil.emit(getNeighborCaches(level, chemicalNeighbors, Capabilities.CHEMICAL, directions),
                            tank, chemicalEjectRate.getAsLong());
                } else if (entry.getKey() instanceof IExtendedFluidTank tank) {
                    FluidUtils.emit(getNeighborCaches(level, fluidNeighbors, Capabilities.FLUID, directions),
                            tank, fluidEjectRate.getAsInt());
                } else if (entry.getKey() instanceof IEnergyContainer container) {
                    List<BlockEnergyCapabilityCache> neighbors = new ArrayList<>(directions.size());
                    for (Direction direction : directions) {
                        neighbors.add(energyNeighbors.computeIfAbsent(direction,
                                side -> BlockEnergyCapabilityCache.create(level, tile.getBlockPos().relative(side),
                                        side.getOpposite())));
                    }
                    CableUtils.emit(neighbors, container,
                            energyEjectRate == null ? container.getMaxEnergy() : energyEjectRate.getAsLong());
                }
            }
        }
    }

    private <H> List<BlockCapabilityCache<H, Direction>> getNeighborCaches(ServerLevel level,
            Map<Direction, BlockCapabilityCache<H, Direction>> cache, IMultiTypeCapability<H, ?> capability,
            Set<Direction> directions) {
        List<BlockCapabilityCache<H, Direction>> neighbors = new ArrayList<>(directions.size());
        for (Direction direction : directions) {
            neighbors.add(cache.computeIfAbsent(direction,
                    side -> capability.createCache(level, tile.getBlockPos().relative(side), side.getOpposite())));
        }
        return neighbors;
    }

    private void outputItems(ConfigInfo info) {
        for (DataType dataType : info.getSupportedDataTypes()) {
            if (!dataType.canOutput() || canTypeEject != null && !canTypeEject.test(TransmissionType.ITEM, dataType)) {
                continue;
            }
            if (info.getSlotInfo(dataType) instanceof InventorySlotInfo inventory && !inventory.isEmpty()) {
                Set<Direction> directions = BlockEntityUtils.getSidesForData(info, tile.getDirection(), dataType);
                List<IInventorySlot> slots = inventory.getSlots();
                if (canInventorySlotEject != null) {
                    slots = slots.stream().filter(slot -> canInventorySlotEject.test(slot, dataType)).toList();
                }
                BlockEntityUtils.ejectItems(tile, slots, directions, getOutputColor());
            }
        }
    }
}
