package ame_dynamics;

import java.util.List;

import astral_mekanism.jei.AMEJEIPlugin;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.client.gui.GuiConfigurableTile;
import mekanism.client.gui.element.GuiUpArrow;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.button.MekanismImageButton;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiFluidGauge;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.inventory.warning.WarningTracker.WarningType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@Mod(value = AMEDynamics.MOD_ID, dist = Dist.CLIENT)
public final class DynamicsClient {
    public DynamicsClient(IEventBus bus) {
        bus.addListener((RegisterMenuScreensEvent event) -> {
            AMEDynamics.SQUEEZERS.values().forEach(machine ->
                    event.register(machine.getContainer().get(), MachineScreen<Squeezer>::new));
            AMEDynamics.BASINS.values().forEach(machine ->
                    event.register(machine.getContainer().get(), MachineScreen<DryingBasin>::new));
        });
    }

    private static final class MachineScreen<T extends DynamicsMachine<?>>
            extends GuiConfigurableTile<T, MekanismTileContainer<T>> {
        MachineScreen(MekanismTileContainer<T> container, Inventory inventory, Component title) {
            super(container, inventory, title);
            dynamicSlots = true;
        }

        @Override
        protected void addGuiElements() {
            super.addGuiElements();
            addRenderableWidget(new GuiUpArrow(this, 68, 38));
            addRenderableWidget(new GuiVerticalPowerBar(this, tile.energy(), 164, 15))
                    .warning(WarningType.NOT_ENOUGH_ENERGY, tile.getWarningCheck(RecipeError.NOT_ENOUGH_ENERGY));
            addRenderableWidget(new GuiEnergyTab(this, tile.energy(), tile::usage));
            if (tile instanceof DryingBasin basin) {
                addRenderableWidget(new GuiFluidGauge(basin::inputTank, () -> tile.getFluidTanks(null),
                        GaugeType.SMALL_MED, this, 44, 19));
            }
            addRenderableWidget(new GuiFluidGauge(tile::outputTank, () -> tile.getFluidTanks(null),
                    GaugeType.SMALL_MED, this, 137, 19));
            addRenderableWidget(new GuiProgress(tile::getScaledProgress, ProgressType.BAR, this, 82, 38))
                    .warning(WarningType.INPUT_DOESNT_PRODUCE_OUTPUT, tile.getWarningCheck(RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT));
            addRenderableWidget(new MekanismImageButton(this, 90, 53, 18, 18, 16, 16,
                    ResourceLocation.withDefaultNamespace("textures/item/knowledge_book.png"), (button, x, y) -> {
                        var gui = AMEJEIPlugin.getRecipesGui();
                        if (gui != null) {
                            gui.showTypes(List.of(tile instanceof DryingBasin ? DynamicsJEI.BASIN : DynamicsJEI.SQUEEZER));
                        }
                        return gui != null;
                    }));
        }

        @Override
        protected void drawForegroundText(GuiGraphics graphics, int mouseX, int mouseY) {
            renderTitleText(graphics);
            renderInventoryText(graphics);
            super.drawForegroundText(graphics, mouseX, mouseY);
        }
    }
}
