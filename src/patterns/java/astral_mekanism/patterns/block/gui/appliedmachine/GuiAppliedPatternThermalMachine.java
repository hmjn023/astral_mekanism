package astral_mekanism.patterns.block.gui.appliedmachine;

import java.util.List;

import astral_mekanism.patterns.block.blockentity.appliedmachine.BEAppliedPatternThermalMachine;
import astral_mekanism.patterns.block.container.prefab.ContainerAppliedPatternMachine;
import fr.iglee42.evolvedmekanism.jei.JEIRecipeTypes;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.tab.GuiHeatTab;
import mekanism.client.gui.element.tab.window.GuiSideConfigurationTab;
import mekanism.client.recipe_viewer.type.RecipeViewerRecipeType;
import mekanism.common.MekanismLang;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.UnitDisplayUtils.TemperatureUnit;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class GuiAppliedPatternThermalMachine extends GuiAppliedPatternMachine {
    private GuiSideConfigurationTab<BEAppliedPatternThermalMachine> sideConfigTab;
    private final boolean melting;

    public GuiAppliedPatternThermalMachine(ContainerAppliedPatternMachine menu, Inventory inventory, Component title,
            boolean melting) {
        super(menu, inventory, title, melting ? JEIRecipeTypes.MELTING : RecipeViewerRecipeType.EVAPORATING);
        this.melting = melting;
    }

    @Override
    protected void addProcessingElements() {
        var thermal = (BEAppliedPatternThermalMachine) tile;
        if (melting) {
            addDisabledItemSlot(48, 34);
        } else {
            addFluidGauge(48);
        }
        addProgressArrow(ProgressType.BAR, 77, 38);
        addFluidGauge(115);
        addRenderableWidget(new GuiHeatTab(this, () -> List.of(MekanismLang.TEMPERATURE.translate(
                MekanismUtils.getTemperatureDisplay(thermal.getHeatCapacitor().getTemperature(), TemperatureUnit.KELVIN, true)))));
        sideConfigTab = addRenderableWidget(new GuiSideConfigurationTab<>(this, thermal, () -> sideConfigTab));
    }
}
