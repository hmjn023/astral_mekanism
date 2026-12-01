package astral_mekanism.registries;

import java.util.function.Function;

import astral_mekanism.AMEConstants;
import astral_mekanism.generalrecipe.GeneralRecipeType;
import astral_mekanism.mixin.mekanism.recipe.MekanismRecipeTypeMixin;
import astral_mekanism.recipes.inputRecipeCache.AMInputRecipeCache;
import astral_mekanism.recipes.inputRecipeCache.AstralCraftingRecipeCache;
import astral_mekanism.recipes.inputRecipeCache.MekanicalTransformRecipeCache;
import astral_mekanism.recipes.inputRecipeCache.AMInputRecipeCache.FluidFluid;
import astral_mekanism.recipes.inputRecipeCache.AMInputRecipeCache.GasInfusion;
import astral_mekanism.recipes.recipe.AstralCraftingRecipe;
import astral_mekanism.recipes.recipe.FluidFluidToFluidRecipe;
import astral_mekanism.recipes.recipe.GasInfusionToFluidRecipe;
import astral_mekanism.recipes.recipe.MekanicalTransformRecipe;
import astral_mekanism.recipes.recipe.ReconstructionRecipe;
import astral_mekanism.util.RecipeTypeUtils;
import mekanism.api.recipes.ChemicalToChemicalRecipe;
import mekanism.api.recipes.ItemStackToItemStackRecipe;
import mekanism.api.recipes.MekanismRecipe;
import mekanism.api.recipes.vanilla_input.BiChemicalRecipeInput;
import mekanism.api.recipes.vanilla_input.FluidRecipeInput;
import mekanism.api.recipes.vanilla_input.ReactionRecipeInput;
import mekanism.api.recipes.vanilla_input.SingleChemicalRecipeInput;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.recipe.lookup.cache.IInputRecipeCache;
import mekanism.common.recipe.lookup.cache.InputRecipeCache;
import mekanism.common.recipe.lookup.cache.InputRecipeCache.ItemFluidChemical;
import mekanism.common.recipe.lookup.cache.InputRecipeCache.SingleChemical;
import mekanism.common.recipe.lookup.cache.InputRecipeCache.SingleItem;
import mekanism.common.registration.impl.RecipeTypeDeferredRegister;
import mekanism.common.registration.impl.RecipeTypeRegistryObject;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;

@EventBusSubscriber(modid = AMEConstants.MODID)
public class AMERecipeTypes {

    public static final RecipeTypeDeferredRegister RECIPE_TYPES = new RecipeTypeDeferredRegister(
            AMEConstants.MODID);

    private static <INPUT extends RecipeInput, RECIPE extends MekanismRecipe<INPUT>, CACHE extends IInputRecipeCache>
            RecipeTypeRegistryObject<INPUT, RECIPE, CACHE> register(String name,
                    Function<MekanismRecipeType<INPUT, RECIPE, CACHE>, CACHE> inputCacheCreator) {
        return RecipeTypeUtils.registerRecipeType(RECIPE_TYPES, name, inputCacheCreator);
    }

    public static final RecipeTypeRegistryObject<FluidRecipeInput, FluidFluidToFluidRecipe, FluidFluid<FluidFluidToFluidRecipe>> FLUID_INFUSER_RECIPE = register(
            "fluid_infuser",
            recipeType -> new AMInputRecipeCache.FluidFluid<>(recipeType, FluidFluidToFluidRecipe::getInputA,
                    FluidFluidToFluidRecipe::getInputB));

    public static final RecipeTypeRegistryObject<SingleChemicalRecipeInput, ChemicalToChemicalRecipe, SingleChemical<ChemicalToChemicalRecipe>> SPS_RECIPE = register(
            "sps", rt -> new InputRecipeCache.SingleChemical<>(rt, ChemicalToChemicalRecipe::getInput));

    public static final RecipeTypeRegistryObject<AstralCraftingRecipe.Input, AstralCraftingRecipe, AstralCraftingRecipeCache> ASTRAL_CRAFTING = register(
            "astral_crafting", AstralCraftingRecipeCache::new);

    public static final RecipeTypeRegistryObject<MekanicalTransformRecipe.Input, MekanicalTransformRecipe, MekanicalTransformRecipeCache> MEKANICAL_TRAMSFORM = register(
            "mekanical_transform", MekanicalTransformRecipeCache::new);

    public static final RecipeTypeRegistryObject<SingleRecipeInput, ItemStackToItemStackRecipe, SingleItem<ItemStackToItemStackRecipe>> ITEM_COMPRESSING = register(
            "item_compressing", rt -> new SingleItem<>(rt, ItemStackToItemStackRecipe::getInput));

    public static final RecipeTypeRegistryObject<SingleRecipeInput, ItemStackToItemStackRecipe, SingleItem<ItemStackToItemStackRecipe>> ITEM_UNZIPPING = register(
            "item_unzipping", rt -> new SingleItem<>(rt, ItemStackToItemStackRecipe::getInput));

    public static final RecipeTypeRegistryObject<BiChemicalRecipeInput, GasInfusionToFluidRecipe, GasInfusion<GasInfusionToFluidRecipe>> INFUSING_CONDENSE = register(
            "infusing_condense", rt -> new GasInfusion<>(rt, GasInfusionToFluidRecipe::getGasInput,
                    GasInfusionToFluidRecipe::getInfusionInput));

    public static final RecipeTypeRegistryObject<SingleChemicalRecipeInput, ChemicalToChemicalRecipe, SingleChemical<ChemicalToChemicalRecipe>> GAS_CONVERSION = register(
            "ame_gas_conversion", rt -> new InputRecipeCache.SingleChemical<>(rt, ChemicalToChemicalRecipe::getInput));

    public static final RecipeTypeRegistryObject<ReactionRecipeInput, ReconstructionRecipe, ItemFluidChemical<ReconstructionRecipe>> RECONSTRUCTION = register(
            "reconstruction", recipeType -> new ItemFluidChemical<>(recipeType,
                    ReconstructionRecipe::getInputSolid,
                    ReconstructionRecipe::getInputFluid,
                    ReconstructionRecipe::getInputGas));

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() == null) {
            clearRecipeCaches();
        }
    }

    private static void clearRecipeCaches() {
        for (var recipeType : RECIPE_TYPES.getEntries()) {
            ((MekanismRecipeTypeMixin) recipeType.value()).astral_mekanism$clearCaches();
        }
        GeneralRecipeType.clearAllCaches();
    }

    @EventBusSubscriber(modid = AMEConstants.MODID, value = Dist.CLIENT)
    public static class ClientEvents {
        @SubscribeEvent
        public static void onRecipesUpdated(RecipesUpdatedEvent event) {
            clearRecipeCaches();
        }
    }
}
