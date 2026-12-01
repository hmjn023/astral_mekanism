package astral_mekanism.block.gui.generator;

import astral_mekanism.block.gui.element.AMEGuiText;
import java.util.List;

import org.jetbrains.annotations.NotNull;

import astral_mekanism.block.blockentity.generator.BEGasBurningGenerator;
import astral_mekanism.block.gui.element.GuiRecipeAreaChemicalGauge;
import astral_mekanism.jei.AMEJEIRecipeType;
import mekanism.client.gui.GuiConfigurableTile;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.common.MekanismLang;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.util.text.EnergyDisplay;
import mekanism.generators.common.GeneratorsLang;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class GuiGasBurningGenerator
        extends GuiConfigurableTile<BEGasBurningGenerator, MekanismTileContainer<BEGasBurningGenerator>> {

    public GuiGasBurningGenerator(MekanismTileContainer<BEGasBurningGenerator> container, Inventory inv,
            Component title) {
        super(container, inv, title);
        dynamicSlots = true;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        addRenderableWidget(new GuiEnergyTab(this, () -> List.of(
                GeneratorsLang.PRODUCING_AMOUNT.translate(EnergyDisplay.of(tile.getProduced())),
                MekanismLang.MAX_OUTPUT.translate(EnergyDisplay.of(tile.getTier().energyCapacity)))));
        addRenderableWidget(new GuiRecipeAreaChemicalGauge(tile::getFuelTank, () -> tile.getChemicalTanks(null),
                GaugeType.WIDE, this, 55, 18)).recipeViewerCategories(AMEJEIRecipeType.GAS_BURNING);
        addRenderableWidget(new GuiVerticalPowerBar(this, tile.getEnergyContainer(), 164, 15));
    }

    @Override
    protected void drawForegroundText(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY) {
        renderTitleText(guiGraphics);
        renderInventoryText(guiGraphics);
        Component component = GeneratorsLang.GAS_BURN_RATE.translate(tile.getBurnRate());
        int left = inventoryLabelX + font().width(playerInventoryTitle) + 4;
        int end = imageWidth - 8;
        left = Math.max(left, end - font().width(component));
        AMEGuiText.drawFitted(this, guiGraphics, component, left, inventoryLabelY, titleTextColor(), end - left);
        super.drawForegroundText(guiGraphics, mouseX, mouseY);
    }

}
