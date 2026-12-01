package astral_mekanism.util;

import org.jetbrains.annotations.Nullable;

import astral_mekanism.enums.AMEUpgrade;
import astral_mekanism.registries.AMEItems;
import mekanism.api.Upgrade;
import mekanism.common.item.ItemUpgrade;
import mekanism.common.registration.impl.ItemRegistryObject;

public class AMEUpgradeUtils {

    @Nullable
    public static ItemRegistryObject<ItemUpgrade> getUpgradeIRO(Upgrade upgrade) {
        return switch (AMEUpgrade.getAMEUpgrade(upgrade)) {
            case COBBLESTONE_SUPPLY -> AMEItems.COBBLESTONE_SUPPLY_UPGRADE;
            case WATER_SUPPLY -> AMEItems.WATER_SUPPLY_UPGRADE;
            case XP -> AMEItems.XP_UPGRADE;
            case RADIOACTIVE_SEALING -> AMEItems.RADIOACTIVE_SEALING_UPGRADE;
            case AIR_INTAKE -> AMEItems.AIR_INTAKE_UPGRADE;
            case HYPER_SPEED -> AMEItems.HYPER_SPEED_UPGRADE;
            case STARDUST_SPEED -> AMEItems.STARDUST_SPEED_UPGRADE;
            case ADVANCED_STONE_GENERATOR -> AMEItems.ADVANCED_STONE_GENERATOR_UPGRADE;
            case TANK_CAPACITY -> AMEItems.TANK_CAPACITY_UPGRADE;
            case ADVANCED_TANK_CAPACITY -> AMEItems.ADVANCED_TANK_CAPACITY_UPGRADE;
            case null -> null;
        };
    }
}
