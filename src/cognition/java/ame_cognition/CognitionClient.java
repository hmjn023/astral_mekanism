package ame_cognition;

import java.util.List;

import com.cyanogen.cognition.recipe.jei.MolecularMetamorpherCategory;

import astral_mekanism.jei.AMEJEIPlugin;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.client.gui.GuiConfigurableTile;
import mekanism.client.gui.element.button.MekanismImageButton;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiFluidGauge;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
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

@Mod(value = AMECognition.MOD_ID, dist = Dist.CLIENT)
public final class CognitionClient {
    public CognitionClient(IEventBus bus) {
        bus.addListener((RegisterMenuScreensEvent event) -> AMECognition.METAMORPHERS.values()
                .forEach(machine -> event.register(machine.getContainer().get(), MetamorpherScreen::new)));
    }

    private static final class MetamorpherScreen extends GuiConfigurableTile<Metamorpher, MekanismTileContainer<Metamorpher>> {
        MetamorpherScreen(MekanismTileContainer<Metamorpher> container, Inventory inventory, Component title) {
            super(container, inventory, title);
            dynamicSlots = true;
        }

        @Override
        protected void addGuiElements() {
            super.addGuiElements();
            addRenderableWidget(new GuiFluidGauge(tile::tank, () -> tile.getFluidTanks(null),
                    GaugeType.SMALL_MED, this, 7, 19));
            addRenderableWidget(new GuiProgress(tile::getScaledProgress, ProgressType.BAR, this, 82, 38))
                    .warning(WarningType.INPUT_DOESNT_PRODUCE_OUTPUT, tile.getWarningCheck(RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT));
            addRenderableWidget(new MekanismImageButton(this, 90, 53, 18, 18, 16, 16,
                    ResourceLocation.withDefaultNamespace("textures/item/knowledge_book.png"), (button, x, y) -> {
                        var gui = AMEJEIPlugin.getRecipesGui();
                        if (gui != null) {
                            gui.showTypes(List.of(MolecularMetamorpherCategory.METAMORPHER_TYPE));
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
