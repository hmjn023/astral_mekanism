package astral_mekanism.patterns;

import astral_mekanism.patterns.block.blockentity.appliedmachine.BEAppliedPatternProcessor.Kind;
import astral_mekanism.patterns.block.blockentity.appliedmachine.BEAppliedPatternThermalMachine;
import astral_mekanism.patterns.registries.PatternDataComponents;
import astral_mekanism.patterns.registries.PatternMachines;
import astral_mekanism.registries.AMECreativeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

@Mod(PatternAddon.MOD_ID)
public final class PatternAddon {
    public static final String MOD_ID = "astral_mekanism_patterns";

    public PatternAddon(IEventBus eventBus) {
        PatternMachines.MACHINES.register(eventBus);
        PatternDataComponents.COMPONENTS.register(eventBus);
        eventBus.addListener(BEAppliedPatternThermalMachine::registerCapabilities);
        eventBus.addListener(PatternAddon::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (!AMECreativeTab.ASTRAL_MEKANISM_TAB.is(event.getTabKey())) {
            return;
        }
        var dissolutionChamber = PatternMachines.PATTERN_PROCESSORS.get(Kind.IF_DISSOLUTION_CHAMBER);
        boolean hasIndustrialForegoing = Kind.IF_DISSOLUTION_CHAMBER.isAvailable();
        for (var machine : PatternMachines.MACHINES.getAllMachines()) {
            if (machine != dissolutionChamber || hasIndustrialForegoing) {
                event.accept(machine);
            }
        }
    }
}
