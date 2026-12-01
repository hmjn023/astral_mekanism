package astral_mekanism.jei.ae2;

import java.util.List;
import java.util.Locale;

import appeng.api.config.CondenserOutput;
import appeng.core.AppEng;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.recipes.AERecipeTypes;
import appeng.recipes.handlers.ChargerRecipe;
import appeng.recipes.handlers.InscriberRecipe;
import astral_mekanism.jei.AMEJEIRecipeType;
import mekanism.client.recipe_viewer.jei.MekanismJEI;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.placement.VerticalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.ItemLike;

public final class AE2JeiFallback {
    private AE2JeiFallback() {
    }

    public static void registerCategories(IRecipeCategoryRegistration registry, IGuiHelper helper) {
        registry.addRecipeCategories(
                new Category<RecipeHolder<ChargerRecipe>>(helper, MekanismJEI.holderRecipeType(AMEJEIRecipeType.AE_CHARGER),
                        AEBlocks.CHARGER, 106, 24) {
                    @Override
                    public void setRecipe(IRecipeLayoutBuilder slots, RecipeHolder<ChargerRecipe> holder,
                            IFocusGroup focuses) {
                        ChargerRecipe recipe = holder.value();
                        slots.addInputSlot(10, 4).setStandardSlotBackground().addIngredients(recipe.getIngredient());
                        slots.addOutputSlot(80, 4).setOutputSlotBackground().addItemStack(recipe.getResultItem());
                    }

                    @Override
                    public void createRecipeExtras(IRecipeExtrasBuilder extras, RecipeHolder<ChargerRecipe> holder,
                            IFocusGroup focuses) {
                        extras.addRecipeArrow().setPosition(41, 4);
                    }
                },
                new Category<RecipeHolder<InscriberRecipe>>(helper, MekanismJEI.holderRecipeType(AMEJEIRecipeType.INSCRIBE),
                        AEBlocks.INSCRIBER, 114, 60) {
                    @Override
                    public void setRecipe(IRecipeLayoutBuilder slots, RecipeHolder<InscriberRecipe> holder,
                            IFocusGroup focuses) {
                        InscriberRecipe recipe = holder.value();
                        slots.addInputSlot(10, 4).setStandardSlotBackground().addIngredients(recipe.getTopOptional());
                        slots.addInputSlot(32, 22).setStandardSlotBackground().addIngredients(recipe.getMiddleInput());
                        slots.addInputSlot(10, 40).setStandardSlotBackground().addIngredients(recipe.getBottomOptional());
                        slots.addOutputSlot(88, 22).setOutputSlotBackground().addItemStack(recipe.getResultItem());
                    }

                    @Override
                    public void createRecipeExtras(IRecipeExtrasBuilder extras, RecipeHolder<InscriberRecipe> holder,
                            IFocusGroup focuses) {
                        extras.addRecipeArrow().setPosition(57, 22);
                    }
                },
                new Category<CondenserOutput>(helper, MekanismJEI.recipeType(AMEJEIRecipeType.MATTER_CONDENSER),
                        AEBlocks.CONDENSER, 146, 44) {
                    @Override
                    public void setRecipe(IRecipeLayoutBuilder slots, CondenserOutput mode, IFocusGroup focuses) {
                        ItemStack output = mode == CondenserOutput.MATTER_BALLS
                                ? AEItems.MATTER_BALL.stack() : AEItems.SINGULARITY.stack();
                        slots.addOutputSlot(121, 14).setOutputSlotBackground().addItemStack(output);
                    }

                    @Override
                    public void createRecipeExtras(IRecipeExtrasBuilder extras, CondenserOutput mode, IFocusGroup focuses) {
                        String description = mode == CondenserOutput.MATTER_BALLS
                                ? "gui.tooltips.ae2.MatterBalls" : "gui.tooltips.ae2.Singularity";
                        extras.addText(Component.translatable(description, mode.requiredPower), 105, getHeight())
                                .setPosition(5, 0).setTextAlignment(VerticalAlignment.CENTER);
                    }

                    @Override
                    public ResourceLocation getRegistryName(CondenserOutput mode) {
                        return AppEng.makeId(mode.name().toLowerCase(Locale.ROOT));
                    }
                });
    }

    public static void registerRecipes(IRecipeRegistration registry, RecipeManager recipeManager) {
        registry.addRecipes(MekanismJEI.holderRecipeType(AMEJEIRecipeType.AE_CHARGER),
                recipeManager.getAllRecipesFor(AERecipeTypes.CHARGER));
        // AE2 inscriber recipes can leave the top and bottom slots empty.
        registry.addRecipes(MekanismJEI.holderRecipeType(AMEJEIRecipeType.INSCRIBE),
                recipeManager.getAllRecipesFor(AERecipeTypes.INSCRIBER));
        registry.addRecipes(MekanismJEI.recipeType(AMEJEIRecipeType.MATTER_CONDENSER),
                List.of(CondenserOutput.MATTER_BALLS, CondenserOutput.SINGULARITY));
    }

    public static void registerCatalysts(IRecipeCatalystRegistration registry) {
        registry.addRecipeCatalysts(MekanismJEI.holderRecipeType(AMEJEIRecipeType.AE_CHARGER), AEBlocks.CHARGER,
                AEBlocks.CRANK);
        registry.addRecipeCatalysts(MekanismJEI.holderRecipeType(AMEJEIRecipeType.INSCRIBE), AEBlocks.INSCRIBER);
        registry.addRecipeCatalysts(MekanismJEI.recipeType(AMEJEIRecipeType.MATTER_CONDENSER), AEBlocks.CONDENSER);
    }

    private abstract static class Category<RECIPE> implements IRecipeCategory<RECIPE> {
        private final RecipeType<RECIPE> type;
        private final Component title;
        private final IDrawable icon;
        private final int width;
        private final int height;

        Category(IGuiHelper helper, RecipeType<RECIPE> type, ItemLike machine, int width, int height) {
            this.type = type;
            this.title = machine.asItem().getDescription();
            this.icon = helper.createDrawableItemLike(machine);
            this.width = width;
            this.height = height;
        }

        @Override
        public RecipeType<RECIPE> getRecipeType() {
            return type;
        }

        @Override
        public Component getTitle() {
            return title;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public int getWidth() {
            return width;
        }

        @Override
        public int getHeight() {
            return height;
        }
    }
}
