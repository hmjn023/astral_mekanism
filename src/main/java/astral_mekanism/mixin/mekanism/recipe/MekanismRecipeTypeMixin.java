package astral_mekanism.mixin.mekanism.recipe;

import java.util.function.Function;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import mekanism.api.recipes.MekanismRecipe;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.recipe.lookup.cache.IInputRecipeCache;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeInput;

@Mixin(value = MekanismRecipeType.class, remap = false)
public interface MekanismRecipeTypeMixin {

    @Invoker("clearCaches")
    void astral_mekanism$clearCaches();

    @Invoker("<init>")
    static <INPUT extends RecipeInput, RECIPE extends MekanismRecipe<INPUT>, CACHE extends IInputRecipeCache>
            MekanismRecipeType<INPUT, RECIPE, CACHE> astral_mekanism$invokeNew(ResourceLocation name,
                    Function<MekanismRecipeType<INPUT, RECIPE, CACHE>, CACHE> inputCacheCreator) {
        throw new AssertionError();
    }
}
