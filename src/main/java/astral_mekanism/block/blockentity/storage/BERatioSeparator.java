package astral_mekanism.block.blockentity.storage;

import org.jetbrains.annotations.NotNull;

import astral_mekanism.block.blockentity.elements.slot.paged.PagedInputInventorySlot;
import astral_mekanism.block.blockentity.elements.slot.paged.PagedOutputInventorySlot;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.api.chemical.IChemicalTank;
import net.minecraft.core.Holder;
import mekanism.common.capabilities.fluid.BasicFluidTank;
import mekanism.common.capabilities.holder.chemical.ChemicalTankHelper;
import mekanism.common.capabilities.holder.chemical.IChemicalTankHolder;
import mekanism.common.capabilities.holder.fluid.FluidTankHelper;
import mekanism.common.capabilities.holder.fluid.IFluidTankHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.ChemicalSlotInfo;
import mekanism.common.tile.component.config.slot.FluidSlotInfo;
import mekanism.common.tile.component.config.slot.InventorySlotInfo;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

public class BERatioSeparator extends TileEntityConfigurableMachine {

    private final LegacyChemicalStorage legacyChemicals = new LegacyChemicalStorage();
    private PagedInputInventorySlot inputSlot;
    private PagedOutputInventorySlot outputSlotA;
    private PagedOutputInventorySlot outputSlotB;

    public int itemAValue;
    public int itemBValue;

    public BasicFluidTank inputFluidTank;
    public BasicFluidTank outputFluidTankA;
    public BasicFluidTank outputFluidTankB;

    public int fluidAValue;
    public int fluidBValue;

    public IChemicalTank inputChemicalTank;
    public IChemicalTank outputChemicalTankA;
    public IChemicalTank outputChemicalTankB;

    public long chemicalAValue;
    public long chemicalBValue;

    public BERatioSeparator(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);

        ConfigInfo itemInfo = configComponent.getConfig(TransmissionType.ITEM);
        itemInfo.addSlotInfo(DataType.INPUT, new InventorySlotInfo(true, false, inputSlot));
        itemInfo.addSlotInfo(DataType.OUTPUT_1, new InventorySlotInfo(false, true, outputSlotA));
        itemInfo.addSlotInfo(DataType.OUTPUT_2, new InventorySlotInfo(false, true, outputSlotB));
        itemInfo.setCanEject(true);
        ConfigInfo fluidInfo = configComponent.getConfig(TransmissionType.FLUID);
        fluidInfo.addSlotInfo(DataType.INPUT, new FluidSlotInfo(true, false, inputFluidTank));
        fluidInfo.addSlotInfo(DataType.OUTPUT_1, new FluidSlotInfo(false, true, outputFluidTankA));
        fluidInfo.addSlotInfo(DataType.OUTPUT_2, new FluidSlotInfo(false, true, outputFluidTankB));
        fluidInfo.setCanEject(true);
        ConfigInfo chemicalInfo = configComponent.getConfig(TransmissionType.CHEMICAL);
        chemicalInfo.addSlotInfo(DataType.INPUT, new ChemicalSlotInfo(true, false, inputChemicalTank));
        chemicalInfo.addSlotInfo(DataType.OUTPUT_1, new ChemicalSlotInfo(false, true, outputChemicalTankA));
        chemicalInfo.addSlotInfo(DataType.OUTPUT_2, new ChemicalSlotInfo(false, true, outputChemicalTankB));
        chemicalInfo.setCanEject(true);
        ejectorComponent = new TileComponentEjector(this, () -> Long.MAX_VALUE, () -> Integer.MAX_VALUE)
                .setOutputData(configComponent, TransmissionType.ITEM, TransmissionType.FLUID, TransmissionType.CHEMICAL);
    }

    @NotNull
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        builder.addSlot(inputSlot = PagedInputInventorySlot.at(this::canItemInsert, listener, 8, 35, 0));
        builder.addSlot(outputSlotA = PagedOutputInventorySlot.at(listener, 89, 17, 0));
        builder.addSlot(outputSlotB = PagedOutputInventorySlot.at(listener, 89, 53, 0));
        return builder.build();
    }

    @NotNull
    @Override
    protected IFluidTankHolder getInitialFluidTanks(IContentsListener listener) {
        FluidTankHelper builder = FluidTankHelper.forSideWithConfig(this);
        builder.addTank(inputFluidTank = BasicFluidTank.input(0x7fffffff, f -> true, listener));
        builder.addTank(outputFluidTankA = BasicFluidTank.output(0x7fffffff, listener));
        builder.addTank(outputFluidTankB = BasicFluidTank.output(0x7fffffff, listener));
        return builder.build();
    }

    @NotNull
    @Override
    public IChemicalTankHolder getInitialChemicalTanks(IContentsListener listener) {
        ChemicalTankHelper builder = ChemicalTankHelper.forSideWithConfig(this);
        builder.addTank(inputChemicalTank = BasicChemicalTank.input(Long.MAX_VALUE, chemical -> true, listener));
        builder.addTank(outputChemicalTankA = BasicChemicalTank.output(Long.MAX_VALUE, listener));
        builder.addTank(outputChemicalTankB = BasicChemicalTank.output(Long.MAX_VALUE, listener));
        return builder.build();
    }

    private boolean canItemInsert(ItemStack stack) {
        return stack.getMaxStackSize() >= itemAValue + itemBValue;
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdate = super.onUpdateServer();
        separateItem();
        separateFluid();
        CompoundTag restored = legacyChemicals.restoreNext(level.registryAccess(), getChemicalTanks(null));
        if (restored != null) {
            loadChemicalRatio(restored);
            markForSave();
        }
        separateChemical();
        return sendUpdate;
    }

    private void separateItem() {
        if (inputSlot.isEmpty()) {
            return;
        }
        if (itemAValue < 1) {
            moveItemToSlot(outputSlotB, itemBValue);
        } else if (itemBValue < 1) {
            moveItemToSlot(outputSlotA, itemAValue);
        } else {
            ItemStack separating = inputSlot.getStack();
            if (outputSlotA.insertItem(separating.copyWithCount(1), Action.SIMULATE, AutomationType.INTERNAL).isEmpty()
                    && outputSlotB.insertItem(separating.copyWithCount(1), Action.SIMULATE, AutomationType.INTERNAL)
                            .isEmpty()) {
                int total = itemAValue + itemBValue;
                int p = Math.min((separating.getMaxStackSize() - outputSlotA.getCount()) / itemAValue,
                        (separating.getMaxStackSize() - outputSlotB.getCount()) / itemBValue);
                p = Math.min(p, inputSlot.getCount() / total);
                if (p < 1) {
                    return;
                }
                outputSlotA.insertItem(separating.copyWithCount(p * itemAValue), Action.EXECUTE,
                        AutomationType.INTERNAL);
                outputSlotB.insertItem(separating.copyWithCount(p * itemBValue), Action.EXECUTE,
                        AutomationType.INTERNAL);
                inputSlot.shrinkStack(p * total, Action.EXECUTE);
            }
        }
    }

    private void moveItemToSlot(PagedOutputInventorySlot toMove, int value) {
        ItemStack separating = inputSlot.getStack();
        if (value < 1 || !toMove.insertItem(separating.copyWithCount(1), Action.SIMULATE, AutomationType.INTERNAL)
                .isEmpty()) {
            return;
        }
        int p = Math.min(inputSlot.getCount() / value, (separating.getMaxStackSize() - toMove.getCount()) / value);
        if (p < 1) {
            return;
        }
        toMove.insertItem(separating.copyWithCount(p * value), Action.EXECUTE, AutomationType.INTERNAL);
        inputSlot.shrinkStack(p * value, Action.EXECUTE);
    }

    private void separateFluid() {
        if (inputFluidTank.isEmpty()) {
            return;
        }
        if (fluidAValue < 1) {
            moveFluidToTank(outputFluidTankB, fluidBValue);
        } else if (fluidBValue < 1) {
            moveFluidToTank(outputFluidTankA, fluidAValue);
        } else {
            FluidStack separating = inputFluidTank.getFluid().copy();
            separating.setAmount(1);
            if (outputFluidTankA.insert(separating, Action.SIMULATE, AutomationType.INTERNAL).isEmpty()
                    && outputFluidTankB.insert(separating, Action.SIMULATE, AutomationType.INTERNAL).isEmpty()) {
                int total = fluidAValue + fluidBValue;
                int p = Math.min(inputFluidTank.getFluidAmount() / total, outputFluidTankA.getNeeded() / fluidAValue);
                p = Math.min(p, outputFluidTankB.getNeeded() / fluidBValue);
                if (p < 1) {
                    return;
                }
                outputFluidTankA.insert(separating.copyWithAmount(p * fluidAValue), Action.EXECUTE,
                        AutomationType.INTERNAL);
                outputFluidTankB.insert(separating.copyWithAmount(p * fluidBValue), Action.EXECUTE,
                        AutomationType.INTERNAL);
                inputFluidTank.shrinkStack(p * total, Action.EXECUTE);
            }
        }
    }

    private void moveFluidToTank(BasicFluidTank toMove, int value) {
        FluidStack separating = inputFluidTank.getFluid().copy();
        separating.setAmount(1);
        if (value < 1 || !toMove.insert(separating, Action.SIMULATE, AutomationType.INTERNAL).isEmpty()) {
            return;
        }
        int p = Math.min(inputFluidTank.getFluidAmount() / value, toMove.getNeeded() / value);
        if (p < 1) {
            return;
        }
        toMove.insert(separating.copyWithAmount(p * value), Action.EXECUTE, AutomationType.INTERNAL);
        inputFluidTank.shrinkStack(p * value, Action.EXECUTE);
    }

    private void separateChemical() {
        if (inputChemicalTank.isEmpty()) {
            return;
        }
        if (chemicalAValue < 1) {
            moveChemicalToTank(outputChemicalTankB, chemicalBValue);
        } else if (chemicalBValue < 1) {
            moveChemicalToTank(outputChemicalTankA, chemicalAValue);
        } else {
            ChemicalStack separating = inputChemicalTank.getStack().copyWithAmount(1);
            if (outputChemicalTankA.insert(separating, Action.SIMULATE, AutomationType.INTERNAL).isEmpty()
                    && outputChemicalTankB.insert(separating, Action.SIMULATE, AutomationType.INTERNAL).isEmpty()) {
                long total = chemicalAValue + chemicalBValue;
                long batches = Math.min(inputChemicalTank.getStored() / total,
                        outputChemicalTankA.getNeeded() / chemicalAValue);
                batches = Math.min(batches, outputChemicalTankB.getNeeded() / chemicalBValue);
                if (batches < 1) {
                    return;
                }
                outputChemicalTankA.insert(separating.copyWithAmount(batches * chemicalAValue),
                        Action.EXECUTE, AutomationType.INTERNAL);
                outputChemicalTankB.insert(separating.copyWithAmount(batches * chemicalBValue),
                        Action.EXECUTE, AutomationType.INTERNAL);
                inputChemicalTank.shrinkStack(batches * total, Action.EXECUTE);
            }
        }
    }

    private void moveChemicalToTank(IChemicalTank outputTank, long value) {
        if (value < 1) {
            return;
        }
        ChemicalStack separating = inputChemicalTank.getStack().copyWithAmount(1);
        if (!outputTank.insert(separating, Action.SIMULATE, AutomationType.INTERNAL).isEmpty()) {
            return;
        }
        long batches = Math.min(inputChemicalTank.getStored() / value, outputTank.getNeeded() / value);
        if (batches < 1) {
            return;
        }
        long amount = batches * value;
        outputTank.insert(separating.copyWithAmount(amount), Action.EXECUTE, AutomationType.INTERNAL);
        inputChemicalTank.shrinkStack(amount, Action.EXECUTE);
    }

    private int getMaxStackSize() {
        return inputSlot.isEmpty() ? 0x7fffffff : inputSlot.getStack().getMaxStackSize();
    }

    public void setValue(TransmissionType type, boolean isA, long value) {
        value = Math.max(0, value);
        switch (type) {
            case ITEM:
                if (isA) {
                    itemAValue = (int) Math.min(value, getMaxStackSize() - itemBValue);
                } else {
                    itemBValue = (int) Math.min(value, getMaxStackSize() - itemAValue);
                }
                break;
            case FLUID:
                if (isA) {
                    fluidAValue = (int) Math.min(value, 0x7fffffff - fluidBValue);
                } else {
                    fluidBValue = (int) Math.min(value, 0x7fffffff - fluidAValue);
                }
                break;
            case CHEMICAL:
                if (isA) {
                    chemicalAValue = Math.min(value, Long.MAX_VALUE - chemicalBValue);
                } else {
                    chemicalBValue = Math.min(value, Long.MAX_VALUE - chemicalAValue);
                }
                break;
            default:
                return;
        }
        markForSave();
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableInt.create(() -> itemAValue, v -> itemAValue = v));
        container.track(SyncableInt.create(() -> itemBValue, v -> itemBValue = v));
        container.track(SyncableInt.create(() -> fluidAValue, v -> fluidAValue = v));
        container.track(SyncableInt.create(() -> fluidBValue, v -> fluidBValue = v));
        container.track(SyncableLong.create(() -> chemicalAValue, v -> chemicalAValue = v));
        container.track(SyncableLong.create(() -> chemicalBValue, v -> chemicalBValue = v));
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag nbt, HolderLookup.Provider registries) {
        nbt = legacyChemicals.load(nbt);
        super.loadAdditional(nbt, registries);
        itemAValue = nbt.getInt("itemAValue");
        itemBValue = nbt.getInt("itemBValue");
        fluidAValue = nbt.getInt("fluidAValue");
        fluidBValue = nbt.getInt("fluidBValue");
        loadChemicalRatio(nbt);
    }

    private void loadChemicalRatio(CompoundTag nbt) {
        String prefix = nbt.contains("chemicalAValue", Tag.TAG_ANY_NUMERIC) ? "chemical" : LegacyChemicalStorage.getRatioPrefix(nbt);
        chemicalAValue = Math.max(0, nbt.getLong(prefix + "AValue"));
        chemicalBValue = Math.clamp(nbt.getLong(prefix + "BValue"), 0, Long.MAX_VALUE - chemicalAValue);
    }

    @Override
    public void saveAdditional(@NotNull CompoundTag nbt, HolderLookup.Provider registries) {
        super.saveAdditional(nbt, registries);
        legacyChemicals.save(nbt);
        nbt.putInt("itemAValue", itemAValue);
        nbt.putInt("itemBValue", itemBValue);
        nbt.putInt("fluidAValue", fluidAValue);
        nbt.putInt("fluidBValue", fluidBValue);
        nbt.putLong("chemicalAValue", chemicalAValue);
        nbt.putLong("chemicalBValue", chemicalBValue);
    }
}
