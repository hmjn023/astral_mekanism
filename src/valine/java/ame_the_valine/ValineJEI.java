package ame_the_valine;

import java.util.List;

import mekanism.client.SpecialColors;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiChemicalGauge;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.recipe_viewer.jei.HolderRecipeCategory;
import mekanism.client.recipe_viewer.jei.MekanismJEI;
import mekanism.client.recipe_viewer.jei.RecipeRegistryHelper;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mekanism.client.recipe_viewer.type.RVRecipeTypeWrapper;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.util.text.EnergyDisplay;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;

@JeiPlugin
public final class ValineJEI implements IModPlugin {
    // JEI discovers plugins before the recipe type registry is bound.
    public static final class View {
        public static final IRecipeViewerRecipeType<ValineRecipe> TYPE = new RVRecipeTypeWrapper<>(AMETheValine.RECIPES,
                ValineRecipe.class, -4, -10, 170, 78, AMETheValine.REACTOR);
    }

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(AMETheValine.MOD_ID, "jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new Category(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        RecipeRegistryHelper.register(registration, View.TYPE, AMETheValine.RECIPES);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalysts(MekanismJEI.holderRecipeType(View.TYPE), AMETheValine.REACTOR);
    }

    private static final class Category extends HolderRecipeCategory<ValineRecipe> {
        private final GuiChemicalGauge inputA = gauge(DataType.INPUT_1, 7);
        private final GuiChemicalGauge inputB = gauge(DataType.INPUT_2, 29);
        private final GuiChemicalGauge outputA = gauge(DataType.OUTPUT_1, 111);
        private final GuiChemicalGauge outputB = gauge(DataType.OUTPUT_2, 133);

        Category(IGuiHelper helper) {
            super(helper, View.TYPE);
            addElement(new GuiVerticalPowerBar(this, () -> 1, 164, 15));
            addConstantProgress(ProgressType.SMALL_RIGHT, 69, 38);
        }

        private GuiChemicalGauge gauge(DataType type, int x) {
            return addElement(GuiChemicalGauge.getDummy(GaugeType.STANDARD.with(type), this, x, 13));
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<ValineRecipe> holder, IFocusGroup focus) {
            ValineRecipe recipe = holder.value();
            initChemical(builder, RecipeIngredientRole.INPUT, inputA, recipe.leftInput().getRepresentations());
            initChemical(builder, RecipeIngredientRole.INPUT, inputB, recipe.rightInput().getRepresentations());
            initChemical(builder, RecipeIngredientRole.OUTPUT, outputA, List.of(recipe.leftOutput()));
            initChemical(builder, RecipeIngredientRole.OUTPUT, outputB, List.of(recipe.rightOutput()));
            builder.setShapeless(72, 9);
        }

        @Override
        protected void renderElements(RecipeHolder<ValineRecipe> holder, IRecipeSlotsView slots,
                GuiGraphics graphics, int mouseX, int mouseY) {
            super.renderElements(holder, slots, graphics, mouseX, mouseY);
            graphics.drawString(Minecraft.getInstance().font, EnergyDisplay.of(holder.value().energy()).getTextComponent(),
                    7, 76, SpecialColors.TEXT_TITLE.argb(), false);
        }
    }
}
