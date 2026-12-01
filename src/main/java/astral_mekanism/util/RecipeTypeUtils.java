package astral_mekanism.util;

import java.util.function.Function;

import org.jetbrains.annotations.Nullable;

import astral_mekanism.mixin.mekanism.recipe.MekanismRecipeTypeMixin;
import mekanism.api.chemical.ChemicalBuilder;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.ItemStackToChemicalRecipe;
import mekanism.api.recipes.MekanismRecipe;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.recipe.lookup.cache.IInputRecipeCache;
import mekanism.common.registration.impl.RecipeTypeDeferredRegister;
import mekanism.common.registration.impl.RecipeTypeRegistryObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.Level;

public class RecipeTypeUtils {
    private static final ResourceLocation INFUSION_TEXTURE = ChemicalBuilder.infuseType().getTexture();

    public static <INPUT extends RecipeInput, RECIPE extends MekanismRecipe<INPUT>, CACHE extends IInputRecipeCache>
            RecipeTypeRegistryObject<INPUT, RECIPE, CACHE> registerRecipeType(RecipeTypeDeferredRegister deferredRegister,
                    String name, Function<MekanismRecipeType<INPUT, RECIPE, CACHE>, CACHE> inputCacheCreator) {
        return deferredRegister.registerMek(name, id -> MekanismRecipeTypeMixin.astral_mekanism$invokeNew(id, inputCacheCreator));
    }

    public static @Nullable ItemStackToChemicalRecipe findChemicalConversion(@Nullable Level level, ItemStack stack,
            boolean infusion, boolean matchAmount) {
        return MekanismRecipeType.CHEMICAL_CONVERSION.getInputCache().findTypeBasedRecipe(level, stack, matchAmount,
                (recipe, input, exactAmount) -> {
                    if (exactAmount) {
                        return recipe.test(input) && matchesConversionOutput(recipe.getOutput(input), infusion);
                    }
                    return recipe.getOutputDefinition().stream().anyMatch(output -> matchesConversionOutput(output, infusion));
                });
    }

    private static boolean matchesConversionOutput(ChemicalStack output, boolean infusion) {
        // The unified registry retains the default infusion texture assigned by registerInfuse.
        return !output.isEmpty() && INFUSION_TEXTURE.equals(output.getChemical().getIcon()) == infusion;
    }
}
