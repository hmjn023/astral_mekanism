package astral_mekanism.jei.recipeCategory;

import astral_mekanism.recipes.recipe.TripleItemToItemRecipe;
import mekanism.client.gui.element.bar.GuiHorizontalPowerBar;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.slot.GuiSlot;
import mekanism.client.gui.element.slot.SlotType;
import mekanism.client.recipe_viewer.jei.HolderRecipeCategory;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.world.item.crafting.RecipeHolder;

public class TripleItemToItemRecipeCategory extends HolderRecipeCategory<TripleItemToItemRecipe> {
    private final GuiSlot inputItemA;
    private final GuiSlot inputItemB;
    private final GuiSlot inputItemC;
    private final GuiSlot outputItem;

    public TripleItemToItemRecipeCategory(IGuiHelper helper,
            IRecipeViewerRecipeType<TripleItemToItemRecipe> recipeType) {
        super(helper, recipeType);
        inputItemA = addSlot(SlotType.INPUT, 28, 35);
        inputItemB = addSlot(SlotType.INPUT, 46, 35);
        inputItemC = addSlot(SlotType.INPUT, 64, 35);
        outputItem = addSlot(SlotType.OUTPUT, 134, 35);
        addSlot(SlotType.POWER, 155, 14);
        addElement(new GuiHorizontalPowerBar(this, () -> 1, 115, 57));
        this.addSimpleProgress(ProgressType.LARGE_RIGHT, 82, 39);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<TripleItemToItemRecipe> holder, IFocusGroup focusGroup) {
        TripleItemToItemRecipe recipe = holder.value();
        initItem(builder, RecipeIngredientRole.INPUT, inputItemA, recipe.getInputItemA().getRepresentations());
        initItem(builder, RecipeIngredientRole.INPUT, inputItemB, recipe.getInputItemB().getRepresentations());
        initItem(builder, RecipeIngredientRole.INPUT, inputItemC, recipe.getInputItemC().getRepresentations());
        initItem(builder, RecipeIngredientRole.OUTPUT, outputItem, recipe.getOutputDefinition());
    }

}
