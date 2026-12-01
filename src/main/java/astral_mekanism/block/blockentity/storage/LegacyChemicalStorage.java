package astral_mekanism.block.blockentity.storage;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import mekanism.api.chemical.IChemicalTank;
import mekanism.common.attachments.containers.ContainerType;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

final class LegacyChemicalStorage {

    private static final String PENDING_KEY = "pending_legacy_chemicals";
    private static final List<String> LEGACY_TYPES = List.of("gas", "infusion", "pigment", "slurry");

    private ListTag pending = new ListTag();

    CompoundTag load(CompoundTag nbt) {
        nbt = normalize(nbt);
        pending = nbt.getList(PENDING_KEY, Tag.TAG_COMPOUND).copy();
        if (nbt.contains(ContainerType.CHEMICAL.getTag(), Tag.TAG_LIST)) {
            return nbt;
        }
        CompoundTag active = nbt;
        boolean foundActive = false;
        // One set of unified tanks can hold one legacy group. Stage other groups in the save.
        for (String type : LEGACY_TYPES) {
            String key = type + "_tanks";
            ListTag tanks = nbt.getList(key, Tag.TAG_COMPOUND);
            if (tanks.isEmpty()) {
                continue;
            }
            if (!foundActive) {
                foundActive = true;
                continue;
            }
            if (active == nbt) {
                active = nbt.copy();
            }
            active.remove(key);
            CompoundTag batch = new CompoundTag();
            batch.put(key, tanks.copy());
            batch.putLong(type + "AValue", nbt.getLong(type + "AValue"));
            batch.putLong(type + "BValue", nbt.getLong(type + "BValue"));
            pending.add(batch);
        }
        return active;
    }

    void save(CompoundTag nbt) {
        if (!pending.isEmpty()) {
            nbt.put(PENDING_KEY, pending.copy());
        }
    }

    @Nullable
    CompoundTag restoreNext(HolderLookup.Provider registries, List<IChemicalTank> tanks) {
        if (pending.isEmpty() || tanks.stream().anyMatch(tank -> !tank.isEmpty())) {
            return null;
        }
        CompoundTag next = pending.getCompound(0);
        ContainerType.CHEMICAL.readFrom(registries, next, tanks);
        pending.remove(0);
        return next;
    }

    static CompoundTag normalize(CompoundTag nbt) {
        CompoundTag normalized = nbt;
        if (!nbt.contains(ContainerType.CHEMICAL.getTag(), Tag.TAG_LIST)) {
            for (String type : LEGACY_TYPES) {
                String oldKey = Character.toUpperCase(type.charAt(0)) + type.substring(1) + "Tanks";
                String key = type + "_tanks";
                if (!nbt.contains(key, Tag.TAG_LIST) && nbt.contains(oldKey, Tag.TAG_LIST)) {
                    if (normalized == nbt) {
                        normalized = nbt.copy();
                    }
                    ListTag tanks = normalized.getList(oldKey, Tag.TAG_COMPOUND);
                    String oldNameKey = type.equals("infusion") ? "infuseTypeName" : type + "Name";
                    for (int index = 0; index < tanks.size(); index++) {
                        CompoundTag tank = tanks.getCompound(index);
                        tank.putByte("tank", tank.getByte("Tank"));
                        CompoundTag stored = tank.getCompound("stored");
                        if (stored.contains(oldNameKey, Tag.TAG_STRING)) {
                            stored.putString("id", stored.getString(oldNameKey));
                        }
                    }
                    normalized.put(key, tanks);
                }
            }
        }
        if (!nbt.contains(ContainerType.ENERGY.getTag(), Tag.TAG_LIST) && nbt.contains("EnergyContainers", Tag.TAG_LIST)) {
            if (normalized == nbt) {
                normalized = nbt.copy();
            }
            ListTag containers = normalized.getList("EnergyContainers", Tag.TAG_COMPOUND);
            for (int index = 0; index < containers.size(); index++) {
                CompoundTag container = containers.getCompound(index);
                container.putByte("container", container.getByte("Container"));
            }
            normalized.put(ContainerType.ENERGY.getTag(), containers);
        }
        if (!nbt.contains("component_upgrade", Tag.TAG_COMPOUND) && nbt.contains("componentUpgrade", Tag.TAG_COMPOUND)) {
            if (normalized == nbt) {
                normalized = nbt.copy();
            }
            normalized.put("component_upgrade", normalized.getCompound("componentUpgrade"));
        }
        return normalized;
    }

    static String getRatioPrefix(CompoundTag nbt) {
        for (String type : LEGACY_TYPES) {
            if (!nbt.getList(type + "_tanks", Tag.TAG_COMPOUND).isEmpty()) {
                return type;
            }
        }
        for (String type : LEGACY_TYPES) {
            if (nbt.getLong(type + "AValue") != 0 || nbt.getLong(type + "BValue") != 0) {
                return type;
            }
        }
        return "chemical";
    }
}
