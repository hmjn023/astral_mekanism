package astral_mekanism.jei.recipeCategory;

import java.util.List;

import astral_mekanism.jei.jeirecipe.GasBurningJEIRecipe;
import mekanism.api.MekanismAPI;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiEnergyGauge;
import mekanism.client.gui.element.gauge.GuiChemicalGauge;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.util.text.EnergyDisplay;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.gui.GuiGraphics;

public class GasBurningRecipeCategory extends AMEFakeRecipeCategory<GasBurningJEIRecipe> {

    private final GuiChemicalGauge gasGauge;
    private final GuiEnergyGauge gauge;

    public GasBurningRecipeCategory(IGuiHelper helper, IRecipeViewerRecipeType<GasBurningJEIRecipe> recipeType) {
        super(helper, recipeType, recipe -> MekanismAPI.CHEMICAL_REGISTRY.getKey(recipe.gasStack().getChemical()));
        this.gasGauge = addElement(GuiChemicalGauge.getDummy(GaugeType.STANDARD.with(DataType.INPUT), this, 25, 13));
        this.gauge = addElement(GuiEnergyGauge.getDummy(GaugeType.STANDARD, this, 133, 13));
        addConstantProgress(ProgressType.LARGE_RIGHT, 64, 39);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, GasBurningJEIRecipe recipe, IFocusGroup focusGroup) {
        initChemical(builder, RecipeIngredientRole.INPUT, gasGauge, List.of(recipe.gasStack()));
    }

    @Override
    protected void renderElements(GasBurningJEIRecipe recipe, IRecipeSlotsView recipeSlotView, GuiGraphics guiGraphics, int x, int y) {
        super.renderElements(recipe, recipeSlotView, guiGraphics, x, y);
        if (recipe.value() > 0) {
            gauge.renderContents(guiGraphics);
        }
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, GasBurningJEIRecipe recipe, IRecipeSlotsView recipeSlots,
            double mouseX, double mouseY) {
        if (gauge.isMouseOver(mouseX, mouseY) && recipe.value() > 0) {
            tooltip.add(EnergyDisplay.of(recipe.value()).getTextComponent());
        }
    }

}
