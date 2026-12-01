package astral_mekanism.jei.recipeCategory;

import java.util.function.Function;

import com.mojang.serialization.Codec;

import mekanism.client.recipe_viewer.jei.BaseRecipeCategory;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mezz.jei.api.helpers.ICodecHelper;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IRecipeManager;
import net.minecraft.resources.ResourceLocation;

abstract class AMEFakeRecipeCategory<RECIPE> extends BaseRecipeCategory<RECIPE> {

    private final Function<RECIPE, ResourceLocation> id;

    protected AMEFakeRecipeCategory(IGuiHelper helper, IRecipeViewerRecipeType<RECIPE> recipeType,
            Function<RECIPE, ResourceLocation> id) {
        super(helper, recipeType);
        this.id = id;
    }

    @Override
    public ResourceLocation getRegistryName(RECIPE recipe) {
        return id.apply(recipe);
    }

    @Override
    public Codec<RECIPE> getCodec(ICodecHelper codecHelper, IRecipeManager recipeManager) {
        return codecHelper.getSlowRecipeCategoryCodec(this, recipeManager);
    }
}
