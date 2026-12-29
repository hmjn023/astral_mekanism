package ame_cognition;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;

import com.jerry.mekextras.api.ExtraUpgrade;

import astral_mekanism.enums.AMEUpgrade;
import astral_mekanism.registration.MachineDeferredRegister;
import astral_mekanism.registration.MachineRegistryObject;
import mekanism.api.Upgrade;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registration.impl.CreativeTabDeferredRegister;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(AMECognition.MOD_ID)
public final class AMECognition {
    public static final String MOD_ID = "ame_cognition";
    public static final MachineDeferredRegister MACHINES = new MachineDeferredRegister(MOD_ID);
    public static final EnumMap<Tier, MachineRegistryObject<Metamorpher, ?, MekanismTileContainer<Metamorpher>, ?>>
            METAMORPHERS = new EnumMap<>(Tier.class);

    public AMECognition(IEventBus bus) {
        for (Tier tier : Tier.values()) {
            EnumSet<Upgrade> upgrades = EnumSet.of(AMEUpgrade.COBBLESTONE_SUPPLY.getValue());
            if (tier != Tier.ASTRAL) {
                upgrades.add(Upgrade.SPEED);
                upgrades.add(ExtraUpgrade.STACK);
            }
            METAMORPHERS.put(tier, MACHINES.registerSimple(tier.name().toLowerCase(Locale.ROOT) + "_molecular_metamorpher",
                    (block, pos, state) -> new Metamorpher(block, pos, state, tier), Metamorpher.class,
                    () -> "description.ame_cognition.machine",
                    builder -> builder.withSideConfig(TransmissionType.ITEM, TransmissionType.FLUID)
                            .changeAttributeUpgrade(upgrades)));
        }
        MACHINES.register(bus);
        CreativeTabDeferredRegister tabs = new CreativeTabDeferredRegister(MOD_ID);
        tabs.register("ame_cognition_tab", () -> "tab.ame_cognition.tab_name",
                METAMORPHERS.get(Tier.ASTRAL).getBlockObject().getItemHolder(),
                builder -> builder.displayItems((parameters, output) ->
                        CreativeTabDeferredRegister.addToDisplay(MACHINES.blockRegister, output)));
        tabs.register(bus);
    }

    public enum Tier {
        ESSENTIAL, ENCHANTED, ASTRAL
    }
}
