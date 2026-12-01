package astral_mekanism.block.blockentity.other;

import java.util.EnumMap;
import java.util.Map;

import org.jetbrains.annotations.NotNull;

import mekanism.api.IContentsListener;
import mekanism.api.Upgrade;
import mekanism.common.attachments.component.UpgradeAware;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.slot.BasicInventorySlot;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismDataComponents;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.InventorySlotInfo;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import mekanism.common.util.UpgradeUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class BEUpgradeExtractor extends TileEntityConfigurableMachine {

    private static final String LEGACY_MEKANISM_DATA = "mekData";
    private static final String LEGACY_UPGRADE_COMPONENT = "componentUpgrade";

    private BasicInventorySlot inputSlot;
    private OutputInventorySlot machineOutputSlot;
    private OutputInventorySlot upgradeOutputSlot;

    public BEUpgradeExtractor(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);

        ConfigInfo itemInfo = configComponent.getConfig(TransmissionType.ITEM);
        itemInfo.addSlotInfo(DataType.INPUT, new InventorySlotInfo(true, false, inputSlot));
        itemInfo.addSlotInfo(DataType.OUTPUT_1, new InventorySlotInfo(false, true, machineOutputSlot));
        itemInfo.addSlotInfo(DataType.OUTPUT_2, new InventorySlotInfo(false, true, upgradeOutputSlot));
        ejectorComponent = new TileComponentEjector(this).setOutputData(configComponent, TransmissionType.ITEM);
    }

    @NotNull
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        builder.addSlot(inputSlot = InputInventorySlot.at(stack -> true, listener, 64, 35));
        builder.addSlot(machineOutputSlot = OutputInventorySlot.at(listener, 116, 17));
        builder.addSlot(upgradeOutputSlot = OutputInventorySlot.at(listener, 116, 53));
        return builder.build();
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdate = super.onUpdateServer();
        if (inputSlot.isEmpty() || !upgradeOutputSlot.isEmpty()) {
            return sendUpdate;
        }
        ItemStack machine = inputSlot.getStack();
        UpgradeAware component = machine.get(MekanismDataComponents.UPGRADES);
        Map<Upgrade, Integer> upgrades;
        if (component == null) {
            CompoundTag legacyData = machine.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()
                    .getCompound(LEGACY_MEKANISM_DATA);
            if (!legacyData.contains(LEGACY_UPGRADE_COMPONENT, Tag.TAG_COMPOUND)) {
                return sendUpdate;
            }
            upgrades = Upgrade.buildMap(legacyData.getCompound(LEGACY_UPGRADE_COMPONENT));
        } else {
            upgrades = component.upgrades();
        }
        if (upgrades.isEmpty()) {
            if (machineOutputSlot.isEmpty()) {
                machineOutputSlot.setStack(machine);
                inputSlot.setEmpty();
            }
            return sendUpdate;
        }

        for (Upgrade upgrade : Upgrade.values()) {
            int installed = upgrades.getOrDefault(upgrade, 0);
            if (installed <= 0) {
                continue;
            }
            ItemStack extracted = UpgradeUtils.getStack(upgrade, 1);
            int perMachine = Math.min(installed, upgradeOutputSlot.getLimit(extracted) / machine.getCount());
            if (perMachine == 0) {
                continue;
            }

            Map<Upgrade, Integer> remaining = new EnumMap<>(Upgrade.class);
            remaining.putAll(upgrades);
            if (perMachine == installed) {
                remaining.remove(upgrade);
            } else {
                remaining.put(upgrade, installed - perMachine);
            }

            ItemStack updated = machine.copy();
            if (component == null) {
                CustomData.update(DataComponents.CUSTOM_DATA, updated, tag -> Upgrade.saveMap(remaining,
                        tag.getCompound(LEGACY_MEKANISM_DATA).getCompound(LEGACY_UPGRADE_COMPONENT)));
            } else {
                updated.set(MekanismDataComponents.UPGRADES,
                        new UpgradeAware(remaining, component.inputSlot(), component.outputSlot()));
            }
            extracted.setCount(perMachine * machine.getCount());
            inputSlot.setStack(updated);
            upgradeOutputSlot.setStack(extracted);
            return sendUpdate;
        }
        return sendUpdate;
    }

}
