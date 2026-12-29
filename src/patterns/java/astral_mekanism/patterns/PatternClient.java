package astral_mekanism.patterns;

import astral_mekanism.patterns.block.container.prefab.ContainerAppliedPatternMachine;
import astral_mekanism.patterns.block.gui.appliedmachine.GuiAppliedPatternMachine;
import astral_mekanism.patterns.block.gui.appliedmachine.GuiAppliedPatternPRC;
import astral_mekanism.patterns.block.gui.appliedmachine.GuiAppliedPatternProcessor;
import astral_mekanism.patterns.block.gui.appliedmachine.GuiAppliedPatternSlots;
import astral_mekanism.patterns.block.gui.appliedmachine.GuiAppliedPatternThermalMachine;
import astral_mekanism.patterns.registries.PatternMachines;
import mekanism.client.recipe_viewer.type.RecipeViewerRecipeType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@Mod(value = PatternAddon.MOD_ID, dist = Dist.CLIENT)
public final class PatternClient {
    public PatternClient(IEventBus eventBus) {
        eventBus.addListener(PatternClient::registerScreens);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.<ContainerAppliedPatternMachine, GuiAppliedPatternMachine>register(PatternMachines.APPLIED_PATTERN_CRUSHER.getContainer().get(),
                (menu, inv, title) -> new GuiAppliedPatternMachine(menu, inv, title, RecipeViewerRecipeType.CRUSHING));
        event.<ContainerAppliedPatternMachine, GuiAppliedPatternMachine>register(PatternMachines.APPLIED_PATTERN_COMBINER.getContainer().get(),
                (menu, inv, title) -> new GuiAppliedPatternMachine(menu, inv, title, RecipeViewerRecipeType.COMBINING));
        event.<ContainerAppliedPatternMachine, GuiAppliedPatternPRC>register(PatternMachines.APPLIED_PATTERN_PRC.getContainer().get(),
                GuiAppliedPatternPRC::new);
        event.<ContainerAppliedPatternMachine, GuiAppliedPatternThermalMachine>register(PatternMachines.APPLIED_PATTERN_TEP.getContainer().get(),
                (menu, inventory, title) -> new GuiAppliedPatternThermalMachine(menu, inventory, title, false));
        event.<ContainerAppliedPatternMachine, GuiAppliedPatternThermalMachine>register(PatternMachines.APPLIED_PATTERN_THERMALIZER.getContainer().get(),
                (menu, inventory, title) -> new GuiAppliedPatternThermalMachine(menu, inventory, title, true));
        PatternMachines.PATTERN_PROCESSORS.forEach((kind, machine) ->
                event.<ContainerAppliedPatternMachine, GuiAppliedPatternProcessor>register(machine.getContainer().get(),
                        (menu, inventory, title) -> new GuiAppliedPatternProcessor(menu, inventory, title, kind)));
        event.register(PatternMachines.APPLIED_PATTERN_MACHINE_PATTERNS.get(), GuiAppliedPatternSlots::new);
    }
}
