package ame_the_valine;

import java.util.List;

import mekanism.client.gui.GuiConfigurableTile;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiChemicalGauge;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.common.MekanismLang;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.util.text.EnergyDisplay;
import mekanism.generators.common.GeneratorsLang;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = AMETheValine.MOD_ID, dist = Dist.CLIENT)
public final class ValineClient {
    public ValineClient(IEventBus bus) {
        bus.addListener((RegisterMenuScreensEvent event) ->
                event.register(AMETheValine.REACTOR.getContainer().get(), ReactorScreen::new));
        NeoForge.EVENT_BUS.addListener((RecipesUpdatedEvent event) -> AMETheValine.clearRecipes());
    }

    private static final class ReactorScreen extends GuiConfigurableTile<ValineReactor, MekanismTileContainer<ValineReactor>> {
        ReactorScreen(MekanismTileContainer<ValineReactor> container, Inventory inventory, Component title) {
            super(container, inventory, title);
            dynamicSlots = true;
        }

        @Override
        protected void addGuiElements() {
            super.addGuiElements();
            addRenderableWidget(new GuiEnergyTab(this, () -> List.of(
                    GeneratorsLang.PRODUCING_AMOUNT.translate(EnergyDisplay.of(tile.generated())),
                    MekanismLang.MAX_OUTPUT.translate(EnergyDisplay.of(tile.energy().getMaxEnergy())))));
            addRenderableWidget(new GuiVerticalPowerBar(this, tile.energy(), 164, 15));
            addTank(0, DataType.INPUT_1, 7);
            addTank(1, DataType.INPUT_2, 29);
            addTank(2, DataType.OUTPUT_1, 111);
            addTank(3, DataType.OUTPUT_2, 133);
            addRenderableWidget(new GuiProgress(tile::getActive, ProgressType.SMALL_RIGHT, this, 69, 38))
                    .recipeViewerCategories(ValineJEI.View.TYPE);
        }

        private void addTank(int index, DataType type, int x) {
            addRenderableWidget(new GuiChemicalGauge(() -> tile.getChemicalTanks(null).get(index),
                    () -> tile.getChemicalTanks(null), GaugeType.SMALL_MED.with(type), this, x, 19));
        }

        @Override
        protected void drawForegroundText(GuiGraphics graphics, int mouseX, int mouseY) {
            renderTitleText(graphics);
            renderInventoryText(graphics);
            super.drawForegroundText(graphics, mouseX, mouseY);
        }
    }
}
