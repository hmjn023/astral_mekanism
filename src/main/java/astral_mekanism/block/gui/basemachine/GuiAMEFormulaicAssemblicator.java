package astral_mekanism.block.gui.basemachine;

import mekanism.client.recipe_viewer.type.RecipeViewerRecipeType;
import java.util.List;
import org.jetbrains.annotations.NotNull;
import astral_mekanism.AMELang;
import astral_mekanism.block.blockentity.interf.IAMEFormulaicAssemblicator;
import astral_mekanism.block.blockentity.interf.IHasCustomSizeContainer;
import astral_mekanism.block.container.prefab.ContainerMachineCustomSize;
import astral_mekanism.jei.AMEJEIPlugin;
import mekanism.client.gui.GuiConfigurableTile;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.button.MekanismImageButton;
import mekanism.client.gui.element.button.ToggleButton;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.crafting.RecipeType;

public class GuiAMEFormulaicAssemblicator<BE extends TileEntityConfigurableMachine & IAMEFormulaicAssemblicator & IHasCustomSizeContainer> extends
        GuiConfigurableTile<BE, ContainerMachineCustomSize<BE>> {

    public GuiAMEFormulaicAssemblicator(ContainerMachineCustomSize<BE> container,
            Inventory inv, Component title) {
        super(container, inv, title);
        dynamicSlots = true;
        imageWidth += 60;
        inventoryLabelX += 30;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        addRenderableWidget(new GuiProgress(tile::getScaledProgress, ProgressType.BAR, this, 86, 38))
                .recipeViewerCategories(RecipeViewerRecipeType.VANILLA_CRAFTING);
        addRenderableWidget(new GuiVerticalPowerBar(this, tile.getEnergyContainer(), 224, 15));
        addRenderableWidget(new GuiEnergyTab(this, tile.getEnergyContainer(), tile::getEnergyUsage));
        Component torchTooltip = AMELang.EXPLAIN_ASSEMBLICATOR_TORCHBUTTON.translate();
        addRenderableWidget(new ToggleButton(this, 86, 17, 18, 16,
                ResourceLocation.withDefaultNamespace("textures/block/redstone_torch_off.png"),
                ResourceLocation.withDefaultNamespace("textures/block/redstone_torch.png"),
                () -> tile.getSavedRecipe() != null, (element, mouseX, mouseY) -> false,
                torchTooltip, torchTooltip));
        addRenderableWidget(new MekanismImageButton(this, 86, 53,
                18, 18, 16, 16,
                ResourceLocation.withDefaultNamespace("textures/item/knowledge_book.png"),
                (element, mouseX, mouseY) -> viewSavedRecipeInJEI()))
                .setTooltip(AMELang.EXPLAIN_ASSEMBLICATOR_BOOKBUTTON);
    }

    @Override
    protected void drawForegroundText(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY) {
        renderTitleText(guiGraphics);
        renderInventoryText(guiGraphics);
        super.drawForegroundText(guiGraphics, mouseX, mouseY);
    }

    private boolean viewSavedRecipeInJEI() {
        IJeiRuntime jeiRuntime = AMEJEIPlugin.getRuntime();
        var recipe = tile.getSavedRecipe();
        var level = tile.getLevel();
        if (jeiRuntime == null || recipe == null || level == null) {
            return false;
        }
        var entry = level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                .filter(holder -> holder.value() == recipe)
                .findFirst().orElse(null);
        if (entry == null) {
            return false;
        }
        jeiRuntime.getRecipesGui().showRecipes(
                jeiRuntime.getRecipeManager().getRecipeCategory(RecipeTypes.CRAFTING),
                List.of(entry), List.of());
        return true;
    }

}
