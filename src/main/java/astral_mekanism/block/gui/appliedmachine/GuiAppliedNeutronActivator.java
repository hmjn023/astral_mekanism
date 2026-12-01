package astral_mekanism.block.gui.appliedmachine;

import mekanism.client.recipe_viewer.type.RecipeViewerRecipeType;
import org.jetbrains.annotations.NotNull;

import astral_mekanism.block.blockentity.appliedmachine.BEAppliedNeutronActivator;
import astral_mekanism.block.gui.element.GuiMEKeySlot;
import mekanism.client.gui.GuiMekanismTile;
import mekanism.client.gui.element.GuiUpArrow;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class GuiAppliedNeutronActivator
        extends GuiMekanismTile<BEAppliedNeutronActivator, MekanismTileContainer<BEAppliedNeutronActivator>> {

    public GuiAppliedNeutronActivator(MekanismTileContainer<BEAppliedNeutronActivator> container, Inventory inv,
            Component title) {
        super(container, inv, title);
        dynamicSlots = true;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        addRenderableWidget(new GuiMEKeySlot(this, 63, 16, tile::getMeStorage, tile::getInputKey));
        addRenderableWidget(new GuiMEKeySlot(this, 115, 34, tile::getMeStorage, tile::getOutputKey));
        addRenderableWidget(new GuiUpArrow(this, 68, 38));
        addRenderableWidget(new GuiProgress(tile::getActive, ProgressType.BAR, this, 86, 38))
                .recipeViewerCategories(RecipeViewerRecipeType.ACTIVATING);
    }

    @Override
    protected void drawForegroundText(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(font(), title, titleLabelX, titleLabelY, titleTextColor(), false);
        renderInventoryText(guiGraphics);
        super.drawForegroundText(guiGraphics, mouseX, mouseY);
    }

}
