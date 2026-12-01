package astral_mekanism.block.gui.element;

import java.util.List;
import java.util.Objects;

import astral_mekanism.jei.AMEJEIRecipeType;
import mekanism.client.gui.element.GuiElement;
import mekanism.client.recipe_viewer.interfaces.IRecipeViewerRecipeArea;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import net.minecraft.resources.ResourceLocation;

public final class GuiRecipeCategories {

    private GuiRecipeCategories() {
    }

    public static <ELEMENT extends GuiElement & IRecipeViewerRecipeArea<ELEMENT>> ELEMENT attach(
            ELEMENT element, ResourceLocation id) {
        IRecipeViewerRecipeType<?> category = AMEJEIRecipeType.findType(id);
        if (category != null) {
            element.recipeViewerCategories(category);
        }
        return element;
    }

    public static <ELEMENT extends GuiElement & IRecipeViewerRecipeArea<ELEMENT>> ELEMENT attach(
            ELEMENT element, List<ResourceLocation> ids) {
        IRecipeViewerRecipeType<?>[] categories = ids.stream()
                .map(AMEJEIRecipeType::findType)
                .filter(Objects::nonNull)
                .toArray(IRecipeViewerRecipeType<?>[]::new);
        if (categories.length > 0) {
            element.recipeViewerCategories(categories);
        }
        return element;
    }
}
