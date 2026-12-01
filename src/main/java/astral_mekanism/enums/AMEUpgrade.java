package astral_mekanism.enums;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import mekanism.api.SerializationConstants;
import mekanism.api.Upgrade;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

public enum AMEUpgrade {
    COBBLESTONE_SUPPLY,
    WATER_SUPPLY,
    XP,
    RADIOACTIVE_SEALING,
    AIR_INTAKE,
    HYPER_SPEED,
    STARDUST_SPEED,
    ADVANCED_STONE_GENERATOR,
    TANK_CAPACITY,
    ADVANCED_TANK_CAPACITY,
    ;

    private static final Map<Upgrade, AMEUpgrade> map = new HashMap<>();
    public static final String AME_UPGRADE_NBT = "ame_upgrades";

    private Upgrade upgrade;

    public void setValue(Upgrade upgrade) {
        if (this.upgrade == null) {
            this.upgrade = upgrade;
        }
    }

    public static void initializeMap() {
        for (AMEUpgrade ameUpgrade : values()) {
            map.put(ameUpgrade.upgrade, ameUpgrade);
        }
    }

    public Upgrade getValue() {
        if (upgrade == null) {
            // Loading Upgrade runs the mixin that installs the custom values.
            Upgrade.values();
        }
        return this.upgrade;
    }

    @Nullable
    public static AMEUpgrade getAMEUpgrade(Upgrade upgrade) {
        return map.get(upgrade);
    }

    public static boolean isAMEUpgrade(Upgrade upgrade) {
        return map.containsKey(upgrade);
    }

    // be called from mixin to separate NBT saving of AME's Upgrade.
    public static Set<Map.Entry<Upgrade, Integer>> saveMap(Set<Map.Entry<Upgrade, Integer>> upgrades,
            CompoundTag nbtTags) {
        ListTag list = new ListTag();
        Set<Map.Entry<Upgrade, Integer>> normalUpgrades = new HashSet<>();
        for (Map.Entry<Upgrade, Integer> entry : upgrades) {
            AMEUpgrade customUpgrade = getAMEUpgrade(entry.getKey());
            if (customUpgrade == null) {
                normalUpgrades.add(entry);
            } else {
                list.add(customUpgrade.getTag(entry.getValue()));
            }
        }
        nbtTags.put(AME_UPGRADE_NBT, list);
        return normalUpgrades;
    }

    // be called from mixin to read separated savedata nbt of AME's Upgrade.
    public static Map<Upgrade, Integer> buildMap(Map<Upgrade, Integer> upgrades, @Nullable CompoundTag nbtTags) {
        if (nbtTags == null || !nbtTags.contains(AME_UPGRADE_NBT, Tag.TAG_LIST)) {
            return upgrades;
        }
        Map<Upgrade, Integer> combined = new HashMap<>(upgrades);
        ListTag list = nbtTags.getList(AME_UPGRADE_NBT, Tag.TAG_COMPOUND);
        for (int index = 0; index < list.size(); index++) {
            CompoundTag tag = list.getCompound(index);
            int amount = tag.getInt(SerializationConstants.AMOUNT);
            if (amount > 0) {
                try {
                    AMEUpgrade customUpgrade = valueOf(tag.getString(SerializationConstants.TYPE));
                    combined.put(customUpgrade.getValue(), amount);
                } catch (IllegalArgumentException ignored) {
                    // A removed upgrade should not prevent the other upgrades from loading.
                }
            }
        }
        return combined;
    }

    public CompoundTag getTag(int amount) {
        CompoundTag result = new CompoundTag();
        result.putString(SerializationConstants.TYPE, name());
        result.putInt(SerializationConstants.AMOUNT, amount);
        return result;
    }
}
