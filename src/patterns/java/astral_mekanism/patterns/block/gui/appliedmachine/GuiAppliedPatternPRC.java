package astral_mekanism.patterns.block.gui.appliedmachine;

import astral_mekanism.patterns.block.container.prefab.ContainerAppliedPatternMachine;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.recipe_viewer.type.RecipeViewerRecipeType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class GuiAppliedPatternPRC extends GuiAppliedPatternMachine {
    public GuiAppliedPatternPRC(ContainerAppliedPatternMachine menu, Inventory inventory, Component title) {
        super(menu, inventory, title, RecipeViewerRecipeType.REACTION);
    }

    @Override
    protected void addProcessingElements() {
        addFluidGauge(GaugeType.STANDARD, 5, 15);
        addChemicalGauge(GaugeType.STANDARD, 28, 15);
        addDisabledItemSlot(53, 34);
        addProgressArrow(ProgressType.RIGHT, 77, 43);
        addDisabledItemSlot(115, 34);
        addChemicalGauge(GaugeType.SMALL, 140, 45);
    }
}
