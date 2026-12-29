package astral_mekanism.block.blockentity.core;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.RelativeSide;
import mekanism.api.inventory.IMekanismInventory;
import mekanism.api.text.EnumColor;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.capabilities.proxy.ProxyItemHandler;
import mekanism.common.inventory.container.slot.InventoryContainerSlot;
import mekanism.common.lib.inventory.HandlerTransitRequest;
import mekanism.common.lib.inventory.TransitRequest.TransitResponse;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.TileEntityBin;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.ISlotInfo;
import mekanism.common.tile.component.config.slot.InventorySlotInfo;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import mekanism.common.util.InventoryUtils;
import mekanism.common.util.WorldUtils;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.neoforged.neoforge.items.IItemHandler;

public class BlockEntityUtils {

    public static void itemEject(TileEntityConfigurableMachine tile, List<DataType> dataTypes, DataType outputData) {
        ConfigInfo itemConfig = tile.configComponent.getConfig(TransmissionType.ITEM);
        if (itemConfig == null || !tile.ejectorComponent.isEjecting(itemConfig, TransmissionType.ITEM)) {
            return;
        }
        if (itemConfig.getSlotInfo(outputData) instanceof InventorySlotInfo inventory) {
            EnumSet<Direction> directions = EnumSet.noneOf(Direction.class);
            for (DataType dataType : dataTypes) {
                directions.addAll(getSidesForData(itemConfig, tile.getDirection(), dataType));
            }
            ejectItems(tile, inventory.getSlots(), directions, tile.ejectorComponent.getOutputColor());
        }
    }

    public static Set<Direction> getSidesForData(ConfigInfo config, Direction facing, DataType dataType) {
        EnumSet<Direction> directions = EnumSet.noneOf(Direction.class);
        for (RelativeSide side : RelativeSide.values()) {
            if (config.isSideEnabled(side) && config.getDataType(side) == dataType) {
                directions.add(side.getDirection(facing));
            }
        }
        return directions;
    }

    public static void ejectItems(TileEntityMekanism tile, List<IInventorySlot> slots, Set<Direction> directions,
            EnumColor color) {
        if (slots.isEmpty() || directions.isEmpty() || tile.getLevel() == null) {
            return;
        }
        IMekanismInventory inventory = new IMekanismInventory() {
            @Override
            public List<IInventorySlot> getInventorySlots(Direction side) {
                return slots;
            }

            @Override
            public void onContentsChanged() {
                tile.onContentsChanged();
            }
        };
        // A null side makes Mekanism's proxy read-only. The request must be able to extract
        // from the same filtered slots it simulated, including when a target accepts only part.
        Direction outputSide = directions.iterator().next();
        HandlerTransitRequest request = InventoryUtils.getEjectItemMap(new ProxyItemHandler(inventory, outputSide, null), slots);
        for (Direction side : directions) {
            if (request.isEmpty()) {
                break;
            }
            IItemHandler target = Capabilities.ITEM.getCapabilityIfLoaded(tile.getLevel(),
                    tile.getBlockPos().relative(side), side.getOpposite());
            if (target != null) {
                TransitResponse response = request.eject(tile, target, 0, transporter -> color);
                if (!response.isEmpty()) {
                    response.useAll();
                }
            }
        }
    }

    public static void removeItem(List<IInventorySlot> slots, ItemStack item, int amount) {
        for (int i = slots.size() - 1; i >= 0; i--) {
            IInventorySlot slot = slots.get(i);
            if (ItemStack.isSameItemSameComponents(slot.getStack(), item)) {
                amount -= slot.shrinkStack(amount, Action.EXECUTE);
                if (amount <= 0) {
                    break;
                }
            }
        }
    }

    public static void itemInsert(TileEntityConfigurableMachine tile,
            List<DataType> dataTypes) {
        ConfigInfo itemConfig = tile.configComponent.getConfig(TransmissionType.ITEM);
        if (itemConfig == null) {
            return;
        }
        for (DataType dataType : dataTypes) {
            ISlotInfo slotInfo = itemConfig.getSlotInfo(dataType);
            if (slotInfo instanceof InventorySlotInfo inventorySlotInfo) {
                List<IInventorySlot> slots = inventorySlotInfo.getSlots();
                Set<Direction> inputDirections = getSidesForData(itemConfig, tile.getDirection(), dataType);
                for (Direction inputDirection : inputDirections) {
                    BlockEntity from = WorldUtils.getTileEntity(tile.getLevel(),
                            tile.getBlockPos().relative(inputDirection));
                    if (from == null) {
                    } else if (from instanceof RandomizableContainerBlockEntity RCBE) {
                        for (int i = 0; i < RCBE.getContainerSize(); i++) {
                            ItemStack moving = RCBE.getItem(i).copy();
                            if (!moving.isEmpty()) {
                                RCBE.setItem(i, insertItem(slots, moving));
                                break;
                            }
                        }
                    } else if (from instanceof AbstractFurnaceBlockEntity AFBE) {
                        ItemStack furnaceOutput = AFBE.getItem(2).copy();
                        AFBE.setItem(2, insertItem(slots, furnaceOutput));
                        ItemStack fuelSlotItem = AFBE.getItem(1);
                        if (!AbstractFurnaceBlockEntity.isFuel(fuelSlotItem)) {
                            AFBE.setItem(1, insertItem(slots, fuelSlotItem));
                        }
                    } else if (from instanceof TileEntityBin bin) {
                        ItemStack extract = bin.extractItem(0, 64, inputDirection.getOpposite(), Action.EXECUTE);
                        bin.insertItem(0, insertItem(slots, extract), inputDirection.getOpposite(), Action.EXECUTE);
                    }
                }
            }
        }
    }

    public static ItemStack insertItem(List<IInventorySlot> slots, ItemStack item) {
        if (item.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack remaining = item.copy();
        for (IInventorySlot slot : slots) {
            if (remaining.isEmpty()) {
                break;
            }
            remaining = slot.insertItem(remaining, Action.EXECUTE, AutomationType.INTERNAL);
        }
        return remaining;
    }

    public static ItemStack insertItem(IInventorySlot[] slots, ItemStack item) {
        if (item.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack remaining = item.copy();
        for (IInventorySlot slot : slots) {
            if (remaining.isEmpty()) {
                break;
            }
            remaining = slot.insertItem(remaining, Action.EXECUTE, AutomationType.INTERNAL);
        }
        return remaining;
    }

    public static Slot getSlotForInventorySlot(AbstractContainerMenu container, IInventorySlot target) {
        for (Slot slot : container.slots) {
            if (slot instanceof InventoryContainerSlot inventoryContainerSlot) {
                if (inventoryContainerSlot.getInventorySlot() == target) {
                    return inventoryContainerSlot;
                }
            }
        }
        return null;
    }

    public static Slot[] getSlotsForInventorySlots(AbstractContainerMenu container, IInventorySlot[] targets){
        Slot[] result = new Slot[targets.length];
        for (int i = 0; i < result.length; i++) {
            result[i] = getSlotForInventorySlot(container, targets[i]);
        }
        return result;
    }

}
