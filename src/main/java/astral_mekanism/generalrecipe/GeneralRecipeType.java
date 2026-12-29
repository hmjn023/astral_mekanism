package astral_mekanism.generalrecipe;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiFunction;
import java.util.function.Function;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import appeng.recipes.AERecipeTypes;
import appeng.recipes.handlers.ChargerRecipe;
import appeng.recipes.handlers.InscriberRecipe;
import appeng.recipes.transform.TransformRecipe;
import astral_mekanism.generalrecipe.lookup.cache.recipe.AAEReactionRecipeCache;
import astral_mekanism.generalrecipe.lookup.cache.recipe.CropSoilInputRecipeCache;
import astral_mekanism.generalrecipe.lookup.cache.recipe.InscriberRecipeInputRecipeCache;
import astral_mekanism.generalrecipe.lookup.cache.recipe.TransformRecipeInputRecipeCache;
import astral_mekanism.generalrecipe.lookup.cache.recipe.SingleInputGeneralRecipeCache.GeneralSingleItem;
import astral_mekanism.generalrecipe.recipe.CropSoilRecipe;
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess;
import mekanism.client.MekanismClient;
import mekanism.common.recipe.lookup.cache.IInputRecipeCache;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import appeng.recipes.transform.TransformRecipeInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.pedroksl.advanced_ae.recipes.ReactionChamberRecipe;

public class GeneralRecipeType<C extends RecipeInput, RECIPE extends Recipe<C>, INPUT_CACHE extends IInputRecipeCache>
        implements IUnifiedRecipeType<RECIPE, INPUT_CACHE>, IUnifiedRecipeTypeProvider<RECIPE, INPUT_CACHE> {

    // Add-ons define their own recipe types, sometimes after the first world has loaded.
    private static final List<GeneralRecipeType<?, ?, ?>> RECIPE_TYPES = new CopyOnWriteArrayList<>();

    private List<RECIPE> cachedRecipes = Collections.emptyList();
    private RecipeManager cachedRecipeManager;
    private final RecipeType<RECIPE> recipeType;
    private final ResourceLocation registryName;
    private final INPUT_CACHE inputCache;

    public GeneralRecipeType(RecipeType<RECIPE> recipeType,
            Function<GeneralRecipeType<C, RECIPE, INPUT_CACHE>, INPUT_CACHE> function) {
        this(recipeType, ResourceLocation.parse(recipeType.toString()), function);
    }

    public GeneralRecipeType(RecipeType<RECIPE> recipeType, ResourceLocation registryName,
            Function<GeneralRecipeType<C, RECIPE, INPUT_CACHE>, INPUT_CACHE> function) {
        this.recipeType = recipeType;
        this.registryName = registryName;
        this.inputCache = function.apply(this);
        RECIPE_TYPES.add(this);
    }

    @Override
    public String toString() {
        return registryName.toString();
    }

    @Override
    public ResourceLocation getRegistryName() {
        return registryName;
    }

    @Override
    public GeneralRecipeType<C, RECIPE, INPUT_CACHE> getUnifiedRecipeType() {
        return this;
    }

    private void clearCaches() {
        cachedRecipes = Collections.emptyList();
        cachedRecipeManager = null;
        inputCache.clear();
    }

    public static void clearAllCaches() {
        for (GeneralRecipeType<?, ?, ?> recipeType : RECIPE_TYPES) {
            recipeType.clearCaches();
        }
    }

    @Override
    public INPUT_CACHE getInputCache() {
        return inputCache;
    }

    @NotNull
    @Override
    public List<RECIPE> getRecipes(@Nullable Level world) {
        if (world == null) {
            if (FMLEnvironment.dist.isClient()) {
                world = MekanismClient.tryGetClientWorld();
            } else {
                var server = ServerLifecycleHooks.getCurrentServer();
                world = server == null ? null : server.overworld();
            }
            if (world == null) {
                return Collections.emptyList();
            }
        }
        RecipeManager manager = world.getRecipeManager();
        if (cachedRecipeManager != manager) {
            clearCaches();
            cachedRecipes = getRecipesUncached(manager, world.registryAccess()).stream()
                    .filter(this::isNotRecipeIncomplete)
                    .toList();
            cachedRecipeManager = manager;
        }
        return cachedRecipes;
    }

    protected @NotNull List<RECIPE> getRecipesUncached(RecipeManager recipeManager, RegistryAccess registryAccess) {
        return recipeManager.getAllRecipesFor(recipeType).stream().map(RecipeHolder::value).toList();
    }

    protected boolean isNotRecipeIncomplete(RECIPE recipe) {
        return !recipe.isIncomplete();
    }

    private static class BaseIsFake<C extends RecipeInput, RECIPE extends Recipe<C>, INPUT_CACHE extends IInputRecipeCache>
            extends GeneralRecipeType<C, RECIPE, INPUT_CACHE> {

        private final BiFunction<RecipeManager, RegistryAccess, List<RECIPE>> uncachedRecipeGetter;

        public BaseIsFake(RecipeType<RECIPE> recipeType,
                Function<GeneralRecipeType<C, RECIPE, INPUT_CACHE>, INPUT_CACHE> function,
                BiFunction<RecipeManager, RegistryAccess, List<RECIPE>> uncachedRecipeGetter) {
            super(recipeType, function);
            this.uncachedRecipeGetter = uncachedRecipeGetter;
        }

        @Override
        protected @NotNull List<RECIPE> getRecipesUncached(RecipeManager manager, RegistryAccess access) {
            return uncachedRecipeGetter.apply(manager, access);
        }

    }

    public static final GeneralRecipeType<SingleRecipeInput, SmeltingRecipe, GeneralSingleItem<SmeltingRecipe>> SMELTING = new GeneralRecipeType<>(
            RecipeType.SMELTING,
            type -> new GeneralSingleItem<>(type,
                    recipe -> IngredientCreatorAccess.item().from(recipe.getIngredients().getFirst()),
                    (stack, recipe) -> recipe.getIngredients().stream()
                            .anyMatch(ingredient -> ingredient.test(stack))));

    public static final GeneralRecipeType<RecipeInput, ChargerRecipe, GeneralSingleItem<ChargerRecipe>> CHARGING = new GeneralRecipeType<>(
            AERecipeTypes.CHARGER, type -> new GeneralSingleItem<>(type,
                    recipe -> IngredientCreatorAccess.item().from(recipe.getIngredient()),
                    (stack, recipe) -> recipe.getIngredients().stream()
                            .anyMatch(ingredient -> ingredient.test(stack)))) {
        @Override
        protected boolean isNotRecipeIncomplete(ChargerRecipe recipe) {
            return true;
        }
    };

    public static final GeneralRecipeType<RecipeInput, InscriberRecipe, InscriberRecipeInputRecipeCache> INSCRIBE = new GeneralRecipeType<>(
            AERecipeTypes.INSCRIBER, InscriberRecipeInputRecipeCache::new) {
        @Override
        protected boolean isNotRecipeIncomplete(InscriberRecipe recipe) {
            return true;
        }
    };

    public static final GeneralRecipeType<TransformRecipeInput, TransformRecipe, TransformRecipeInputRecipeCache> TRANSFORM = new GeneralRecipeType<>(
            AERecipeTypes.TRANSFORM, TransformRecipeInputRecipeCache::new);

    public static final GeneralRecipeType<CropSoilRecipe.Input, CropSoilRecipe, CropSoilInputRecipeCache> CROP_SOIL = new BaseIsFake<>(
            AMEFakeRecipeType.CROP_SOIL_FLUID, CropSoilInputRecipeCache::new,
            (manager, registryAccess) -> CropSoilRecipe.getAllRecipes(manager));

    public static final GeneralRecipeType<RecipeInput, ReactionChamberRecipe, AAEReactionRecipeCache> AAE_REACTION = new GeneralRecipeType<>(
            ReactionChamberRecipe.TYPE, AAEReactionRecipeCache::new) {
        @Override
        protected boolean isNotRecipeIncomplete(ReactionChamberRecipe recipe) {
            return true;
        }
    };
}
