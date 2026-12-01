package astral_mekanism.block.gui.basemachine;

import astral_mekanism.block.gui.element.AMEGuiText;
import mekanism.client.recipe_viewer.type.RecipeViewerRecipeType;
import org.jetbrains.annotations.NotNull;

import astral_mekanism.block.blockentity.basemachine.BEAMEPressurizedReactionChamber;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.client.gui.GuiConfigurableTile;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiFluidGauge;
import mekanism.client.gui.element.gauge.GuiChemicalGauge;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.inventory.warning.WarningTracker.WarningType;
import mekanism.common.tile.machine.TileEntityPressurizedReactionChamber;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class GuiAMEPRC<BE extends BEAMEPressurizedReactionChamber> extends GuiConfigurableTile<BE, MekanismTileContainer<BE>> {

    public GuiAMEPRC(MekanismTileContainer<BE> container, Inventory inv, Component title) {
        super(container, inv, title);
        dynamicSlots = true;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        addRenderableWidget(new GuiEnergyTab(this, tile.getEnergyContainer(), tile::getEnergyUsage));
        addRenderableWidget(new GuiFluidGauge(() -> tile.getFluidTank(), () -> tile.getFluidTanks(null),
                GaugeType.STANDARD, this, 5, 10)
                .warning(WarningType.NO_MATCHING_RECIPE,
                        tile.getWarningCheck(TileEntityPressurizedReactionChamber.NOT_ENOUGH_FLUID_INPUT_ERROR)));
        addRenderableWidget(new GuiChemicalGauge(() -> tile.getInputGasTank(), () -> tile.getChemicalTanks(null),
                GaugeType.STANDARD, this, 28, 10)
                .warning(WarningType.NO_MATCHING_RECIPE,
                        tile.getWarningCheck(TileEntityPressurizedReactionChamber.NOT_ENOUGH_CHEMICAL_INPUT_ERROR)));
        addRenderableWidget(new GuiChemicalGauge(() -> tile.getOutputGasTank(), () -> tile.getChemicalTanks(null),
                GaugeType.SMALL, this, 140, 40)
                .warning(WarningType.NO_SPACE_IN_OUTPUT,
                        tile.getWarningCheck(TileEntityPressurizedReactionChamber.NOT_ENOUGH_SPACE_GAS_OUTPUT_ERROR)));
        addRenderableWidget(new GuiVerticalPowerBar(this, tile.getEnergyContainer(), 163, 16)
                .warning(WarningType.NOT_ENOUGH_ENERGY, tile.getWarningCheck(RecipeError.NOT_ENOUGH_ENERGY)));
        addRenderableWidget(new GuiProgress(tile::getScaledProgress, ProgressType.RIGHT, this, 77, 38).recipeViewerCategories(RecipeViewerRecipeType.REACTION))
                .warning(WarningType.INPUT_DOESNT_PRODUCE_OUTPUT,
                        tile.getWarningCheck(RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT));
    }

    @Override
    protected void drawForegroundText(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY) {
        float widthThird = imageWidth / 3F;
        AMEGuiText.drawFitted(this, guiGraphics, title, widthThird - 7, titleLabelY, titleTextColor(), 2 * widthThird);
        renderInventoryText(guiGraphics);
        super.drawForegroundText(guiGraphics, mouseX, mouseY);
    }

}
