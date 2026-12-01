package astral_mekanism.registries;

import astral_mekanism.AMEConstants;
import astral_mekanism.recipes.irecipe.AstralCraftingIRecipe;
import astral_mekanism.recipes.irecipe.FluidInfuserIRecipe;
import astral_mekanism.recipes.irecipe.AMEGasConversionIRecipe;
import astral_mekanism.recipes.irecipe.InfusingCondenseIRecipe;
import astral_mekanism.recipes.irecipe.ItemCompressingIRecipe;
import astral_mekanism.recipes.irecipe.ItemUnzippingIRecipe;
import astral_mekanism.recipes.irecipe.MekanicalTransformIRecipe;
import astral_mekanism.recipes.irecipe.ReconstructionIRecipe;
import astral_mekanism.recipes.irecipe.SPSIRecipe;
import astral_mekanism.recipes.recipe.AstralCraftingRecipe;
import astral_mekanism.recipes.recipe.FluidFluidToFluidRecipe;
import astral_mekanism.recipes.recipe.GasInfusionToFluidRecipe;
import astral_mekanism.recipes.recipe.MekanicalTransformRecipe;
import astral_mekanism.recipes.recipe.ReconstructionRecipe;
import astral_mekanism.recipes.serializer.AstralCraftingRecipeSerializer;
import astral_mekanism.recipes.serializer.FluidFluidToFluidRecipeSerializer;
import astral_mekanism.recipes.serializer.GasInfusionToFluidRecipeSerializer;
import astral_mekanism.recipes.serializer.MekanicalTransformRecipeSerializer;
import astral_mekanism.recipes.serializer.ReconstructionRecipeSerializer;
import mekanism.common.recipe.serializer.MekanismRecipeSerializer;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class AMERecipeSerializers {

    private AMERecipeSerializers() {
    }

    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(
            Registries.RECIPE_SERIALIZER, AMEConstants.MODID);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<FluidFluidToFluidRecipe>> FLUID_INFUSER_RECIPE = RECIPE_SERIALIZERS
            .register("fluid_infuser",
                    () -> new FluidFluidToFluidRecipeSerializer<>(FluidInfuserIRecipe::new));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SPSIRecipe>> SPS_RECIPE = RECIPE_SERIALIZERS
            .register("sps", () -> MekanismRecipeSerializer.chemicalToChemical(SPSIRecipe::new));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AstralCraftingRecipe>> ASTRAL_CRAFTING = RECIPE_SERIALIZERS
            .register("astral_crafting", () -> new AstralCraftingRecipeSerializer<>(AstralCraftingIRecipe::new));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<MekanicalTransformRecipe>> MEKANICAL_TRANSFORM = RECIPE_SERIALIZERS
            .register("mekanical_transform",
                    () -> new MekanicalTransformRecipeSerializer<>(MekanicalTransformIRecipe::new));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ItemCompressingIRecipe>> ITEM_COMPRESSING = RECIPE_SERIALIZERS
            .register("item_compressing",
                    () -> MekanismRecipeSerializer.itemToItem(ItemCompressingIRecipe::new));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ItemUnzippingIRecipe>> ITEM_UNZIPPING = RECIPE_SERIALIZERS
            .register("item_unzipping",
                    () -> MekanismRecipeSerializer.itemToItem(ItemUnzippingIRecipe::new));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<GasInfusionToFluidRecipe>> INFUSING_CONDENSE = RECIPE_SERIALIZERS
            .register("infusing_condense",
                    () -> new GasInfusionToFluidRecipeSerializer<>(InfusingCondenseIRecipe::new));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AMEGasConversionIRecipe>> GAS_CONVERSION = RECIPE_SERIALIZERS
            .register("ame_gas_conversion", () -> MekanismRecipeSerializer.chemicalToChemical(AMEGasConversionIRecipe::new));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ReconstructionRecipe>> RECONSTRUCTION = RECIPE_SERIALIZERS
            .register("reconstruction", () -> new ReconstructionRecipeSerializer<>(ReconstructionIRecipe::new));
}
