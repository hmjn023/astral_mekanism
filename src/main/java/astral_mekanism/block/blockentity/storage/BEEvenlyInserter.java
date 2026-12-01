package astral_mekanism.block.blockentity.storage;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

import org.jetbrains.annotations.NotNull;

import astral_mekanism.util.AMESideConfig;
import mekanism.api.Action;
import mekanism.api.IContentsListener;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.fluid.IExtendedFluidHandler;
import net.minecraft.core.Holder;
import mekanism.common.capabilities.fluid.BasicFluidTank;
import mekanism.common.capabilities.holder.chemical.ChemicalTankHelper;
import mekanism.common.capabilities.holder.chemical.IChemicalTankHolder;
import mekanism.common.capabilities.holder.fluid.FluidTankHelper;
import mekanism.common.capabilities.holder.fluid.IFluidTankHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.slot.BasicInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.ChemicalSlotInfo;
import mekanism.common.tile.component.config.slot.FluidSlotInfo;
import mekanism.common.tile.component.config.slot.InventorySlotInfo;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import mekanism.common.util.WorldUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;

public class BEEvenlyInserter extends TileEntityConfigurableMachine {

    private final LegacyChemicalStorage legacyChemicals = new LegacyChemicalStorage();
    private BasicInventorySlot inventorySlot;
    public BasicFluidTank fluidTank;
    public IChemicalTank chemicalTank;

    public BEEvenlyInserter(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);

        AMESideConfig.setupInputConfig(configComponent, TransmissionType.ITEM, inventorySlot).addSlotInfo(DataType.OUTPUT,
                new InventorySlotInfo(false, true, inventorySlot));
        AMESideConfig.setupInputConfig(configComponent, TransmissionType.FLUID, fluidTank).addSlotInfo(DataType.OUTPUT,
                new FluidSlotInfo(false, true, fluidTank));
        AMESideConfig.setupInputConfig(configComponent, TransmissionType.CHEMICAL, chemicalTank).addSlotInfo(DataType.OUTPUT,
                new ChemicalSlotInfo(false, true, chemicalTank));
        ejectorComponent = new EvenlyInserterEjector(this).setOutputData(configComponent, TransmissionType.ITEM,
                TransmissionType.FLUID, TransmissionType.CHEMICAL);
    }

    @NotNull
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        builder.addSlot(inventorySlot = BasicInventorySlot.at(stack -> stack.getMaxStackSize() > 1, listener, 8, 35));
        return builder.build();
    }

    @NotNull
    @Override
    protected IFluidTankHolder getInitialFluidTanks(IContentsListener listener) {
        FluidTankHelper builder = FluidTankHelper.forSideWithConfig(this);
        builder.addTank(fluidTank = BasicFluidTank.create(0x7fffffff, listener));
        return builder.build();
    }

    @NotNull
    @Override
    public IChemicalTankHolder getInitialChemicalTanks(IContentsListener listener) {
        ChemicalTankHelper builder = ChemicalTankHelper.forSideWithConfig(this);
        builder.addTank(chemicalTank = BasicChemicalTank.createAllValid(Long.MAX_VALUE, listener));
        return builder.build();
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdate = super.onUpdateServer();
        insertItem();
        insertFluid();
        if (legacyChemicals.restoreNext(level.registryAccess(), getChemicalTanks(null)) != null) {
            markForSave();
        }
        insertChemical();
        return sendUpdate;
    }

    private void insertItem() {
        if (inventorySlot.isEmpty()) {
            return;
        }
        ItemStack toInsert = inventorySlot.getStack().copyWithCount(1);
        List<UnaryOperator<ItemStack>> targetSlots = new ArrayList<>();
        getOutputSides(TransmissionType.ITEM).forEach(direction -> {
            var handler = getAdjacentHandler(Capabilities.ItemHandler.BLOCK, direction);
            if (handler != null) {
                for (int slot = 0; slot < handler.getSlots(); slot++) {
                    if (handler.insertItem(slot, toInsert, true).isEmpty()) {
                        int index = slot;
                        targetSlots.add(stack -> handler.insertItem(index, stack, false));
                    }
                }
            }
        });
        int size = targetSlots.size();
        if (size < 1 || inventorySlot.getCount() < size) {
            return;
        }
        int amount = inventorySlot.getCount() / size;
        int transferred = amount * size;
        toInsert.setCount(amount);
        for (var target : targetSlots) {
            transferred -= target.apply(toInsert).getCount();
        }
        inventorySlot.shrinkStack(transferred, Action.EXECUTE);
    }

    private void insertFluid() {
        if (fluidTank.isEmpty()) {
            return;
        }
        FluidStack toInsert = fluidTank.getFluid().copy();
        toInsert.setAmount(1);
        List<UnaryOperator<FluidStack>> targetTanks = new ArrayList<>();
        getOutputSides(TransmissionType.FLUID).forEach(direction -> {
            if (getAdjacentHandler(Capabilities.FluidHandler.BLOCK, direction) instanceof IExtendedFluidHandler handler) {
                for (int tank = 0; tank < handler.getTanks(); tank++) {
                    if (handler.insertFluid(tank, toInsert, Action.SIMULATE).isEmpty()) {
                        int index = tank;
                        targetTanks.add(stack -> handler.insertFluid(index, stack, Action.EXECUTE));
                    }
                }
            }
        });
        int size = targetTanks.size();
        if (size < 1 || fluidTank.getFluidAmount() < size) {
            return;
        }
        int amount = fluidTank.getFluidAmount() / size;
        int transferred = amount * size;
        toInsert.setAmount(amount);
        for (var target : targetTanks) {
            transferred -= target.apply(toInsert).getAmount();
        }
        fluidTank.shrinkStack(transferred, Action.EXECUTE);
    }

    private void insertChemical() {
        if (chemicalTank.isEmpty()) {
            return;
        }
        ChemicalStack toInsert = chemicalTank.getStack().copyWithAmount(1);
        List<UnaryOperator<ChemicalStack>> targetTanks = new ArrayList<>();
        getOutputSides(TransmissionType.CHEMICAL).forEach(direction -> {
            var handler = getAdjacentHandler(mekanism.common.capabilities.Capabilities.CHEMICAL.block(), direction);
            if (handler != null) {
                for (int tank = 0; tank < handler.getChemicalTanks(); tank++) {
                    if (handler.insertChemical(tank, toInsert, Action.SIMULATE).isEmpty()) {
                        int index = tank;
                        targetTanks.add(stack -> handler.insertChemical(index, stack, Action.EXECUTE));
                    }
                }
            }
        });
        int size = targetTanks.size();
        if (size < 1 || chemicalTank.getStored() < size) {
            return;
        }
        long amount = chemicalTank.getStored() / size;
        long transferred = amount * size;
        ChemicalStack transferStack = toInsert.copyWithAmount(amount);
        for (var target : targetTanks) {
            transferred -= target.apply(transferStack).getAmount();
        }
        chemicalTank.shrinkStack(transferred, Action.EXECUTE);
    }

    private <H> H getAdjacentHandler(BlockCapability<H, Direction> capability, Direction direction) {
        BlockPos target = worldPosition.relative(direction);
        return WorldUtils.isBlockLoaded(level, target)
                ? level.getCapability(capability, target, direction.getOpposite()) : null;
    }

    private Stream<Direction> getOutputSides(TransmissionType type) {
        return configComponent.getConfig(type).getSideConfig().stream()
                .filter(entry -> entry.getValue() == DataType.OUTPUT)
                .map(entry -> entry.getKey().getDirection(getDirection()));
    }

    @Override
    public void loadAdditional(CompoundTag nbt, HolderLookup.Provider registries) {
        super.loadAdditional(legacyChemicals.load(nbt), registries);
    }

    @Override
    public void saveAdditional(CompoundTag nbt, HolderLookup.Provider registries) {
        super.saveAdditional(nbt, registries);
        legacyChemicals.save(nbt);
    }

    private static class EvenlyInserterEjector extends TileComponentEjector {

        public EvenlyInserterEjector(BEEvenlyInserter inserter) {
            super(inserter);
        }

        @Override
        public void tickServer() {// Do nothing.
        }

    }
}
