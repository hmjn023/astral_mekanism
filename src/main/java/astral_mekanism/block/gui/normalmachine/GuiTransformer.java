package astral_mekanism.block.gui.normalmachine;

import org.jetbrains.annotations.NotNull;

import astral_mekanism.block.blockentity.basemachine.BEAbstractTransformer;
import astral_mekanism.block.container.normalmachine.ContainerTransformer;
import astral_mekanism.jei.AMEJEIRecipeType;
import astral_mekanism.network.to_server.PacketGuiTransformerMode;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.client.gui.GuiConfigurableTile;
import mekanism.client.gui.element.GuiDownArrow;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.button.MekanismImageButton;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiFluidGauge;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.common.inventory.warning.WarningTracker.WarningType;
import mekanism.common.network.PacketUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class GuiTransformer<BE extends BEAbstractTransformer>
        extends GuiConfigurableTile<BE, ContainerTransformer<BE>> {

    public GuiTransformer(ContainerTransformer<BE> container, Inventory inv, Component title) {
        super(container, inv, title);
        dynamicSlots = true;
        imageWidth += 36;
        inventoryLabelX += 18;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        addRenderableWidget(new GuiFluidGauge(tile::getInputTankA, tile::getFluidTanks,
                GaugeType.STANDARD, this, 27, 10))
                .warning(WarningType.NO_MATCHING_RECIPE,
                        tile.getWarningCheck(BEAbstractTransformer.NOT_ENOUGH_INPUT_FA));
        addRenderableWidget(new GuiFluidGauge(tile::getInputTankB, tile::getFluidTanks,
                GaugeType.STANDARD, this, 63, 10))
                .warning(WarningType.NO_MATCHING_RECIPE,
                        tile.getWarningCheck(BEAbstractTransformer.NOT_ENOUGH_INPUT_FB));
        addRenderableWidget(new GuiFluidGauge(tile::getOutputTank, tile::getFluidTanks,
                GaugeType.STANDARD, this, 150, 10))
                .warning(WarningType.NO_MATCHING_RECIPE,
                        tile.getWarningCheck(RecipeError.NOT_ENOUGH_OUTPUT_SPACE));
        addRenderableWidget(new GuiProgress(tile::getScaledProgress, ProgressType.BAR, this, 100, 38))
                .warning(WarningType.INPUT_DOESNT_PRODUCE_OUTPUT,
                        tile.getWarningCheck(RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT))
                .recipeViewerCategories(AMEJEIRecipeType.TRANSFORM, AMEJEIRecipeType.MEKANICAL_TRANSFORM);
        addRenderableWidget(new GuiVerticalPowerBar(this, tile.energyContainer, 200, 25))
                .warning(WarningType.NOT_ENOUGH_ENERGY, tile.getWarningCheck(RecipeError.NOT_ENOUGH_ENERGY));
        addRenderableWidget(new MekanismImageButton(this, 100, 16, 18, 18, 16, 16,
                ResourceLocation.withDefaultNamespace("textures/block/lever.png"),
                (element, mouseX, mouseY) -> PacketUtils.sendToServer(new PacketGuiTransformerMode(tile.getBlockPos()))));
        addRenderableWidget(new GuiDownArrow(this, 14, 39));
        addRenderableWidget(new GuiDownArrow(this, 86, 39));
        addRenderableWidget(new GuiDownArrow(this, 173, 39));
        addRenderableWidget(new GuiEnergyTab(this, tile.getEnergyContainer(), tile::getEnergyUsage));
    }

    @Override
    protected void drawForegroundText(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY) {
        renderTitleText(guiGraphics);
        renderInventoryText(guiGraphics);
        guiGraphics.drawString(font(), Component.literal("Mode:" + (tile.getMode() ? "Mekanical Transform" : "AE2 Transform")),
                imageWidth / 2, inventoryLabelY, titleTextColor(), false);
        super.drawForegroundText(guiGraphics, mouseX, mouseY);
    }

}
