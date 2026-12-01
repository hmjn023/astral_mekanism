package astral_mekanism.jei.recipeCategory;

import java.util.List;

import astral_mekanism.jei.jeirecipe.MekanicalComposterJEIRecipe;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.slot.GuiSlot;
import mekanism.client.gui.element.slot.SlotType;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Items;

public class MekanicalComposterRecipeCategory extends AMEFakeRecipeCategory<MekanicalComposterJEIRecipe> {

    private final GuiSlot input;
    private final GuiSlot output;

    public MekanicalComposterRecipeCategory(IGuiHelper helper,
            IRecipeViewerRecipeType<MekanicalComposterJEIRecipe> recipeType) {
        super(helper, recipeType, recipe -> BuiltInRegistries.ITEM.getKey(recipe.input().getItem()));
        input = addSlot(SlotType.INPUT, 64, 35);
        output = addSlot(SlotType.OUTPUT, 116, 35);
        addSimpleProgress(ProgressType.BAR, 86, 38);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, MekanicalComposterJEIRecipe recipe, IFocusGroup group) {
        initItem(builder, RecipeIngredientRole.INPUT, input, List.of(recipe.input()));
        initItem(builder, RecipeIngredientRole.OUTPUT, output, List.of(Items.BONE_MEAL.getDefaultInstance()));
    }

}
