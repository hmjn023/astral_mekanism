package astral_mekanism.jei.recipeCategory;

import java.util.List;

import astral_mekanism.jei.jeirecipe.MixingReactorJEIrecipe;
import mekanism.client.SpecialColors;
import mekanism.client.gui.element.GuiInnerScreen;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiFluidGauge;
import mekanism.client.gui.element.gauge.GuiChemicalGauge;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mekanism.generators.common.GeneratorsLang;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class MixingReactorRecipeCategory extends
        AMEFakeRecipeCategory<MixingReactorJEIrecipe> {

    private final Component title;
    private final GuiChemicalGauge leftFuelGauge = addElement(GuiChemicalGauge.getDummy(GaugeType.STANDARD, this, 7, 14));
    private final GuiChemicalGauge mixedFuelGauge = addElement(GuiChemicalGauge.getDummy(GaugeType.STANDARD, this, 25, 14));
    private final GuiChemicalGauge rightFuelGauge = addElement(GuiChemicalGauge.getDummy(GaugeType.STANDARD, this, 43, 14));
    private final GuiFluidGauge waterGauge = addElement(GuiFluidGauge.getDummy(GaugeType.SMALL, this, 115, 44));
    private final GuiChemicalGauge steamGauge = addElement(GuiChemicalGauge.getDummy(GaugeType.SMALL, this, 151, 44));

    public MixingReactorRecipeCategory(IGuiHelper helper,
            IRecipeViewerRecipeType<MixingReactorJEIrecipe> recipeType, Component title) {
        super(helper, recipeType, recipe -> recipeType.id());
        this.title = title;
        addElement(new GuiInnerScreen(this, 61, 14, 108, 30, () -> {
            return List.of(title, GeneratorsLang.REACTOR_INJECTION_RATE.translate(2));
        }));
    }

    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, MixingReactorJEIrecipe recipe, IFocusGroup group) {
        initChemical(builder, RecipeIngredientRole.INPUT, leftFuelGauge,
                List.of(recipe.leftFuel()));
        initChemical(builder, RecipeIngredientRole.CATALYST, mixedFuelGauge,
                List.of(recipe.mixedFuel()));
        initChemical(builder, RecipeIngredientRole.INPUT, rightFuelGauge,
                List.of(recipe.rightFuel()));
        initFluid(builder, RecipeIngredientRole.INPUT, waterGauge, List.of(recipe.water()));
        initChemical(builder, RecipeIngredientRole.OUTPUT, steamGauge,
                List.of(recipe.steam()));
    }

    @Override
    protected void renderElements(MixingReactorJEIrecipe recipe, IRecipeSlotsView recipeSlotsView,
            GuiGraphics guiGraphics, int mouseX, int mouseY) {
        super.renderElements(recipe, recipeSlotsView, guiGraphics, mouseX, mouseY);
        guiGraphics.drawString(Minecraft.getInstance().font, Component.literal("Required temperature: " + recipe.requiredTemp()),
                7, 78, SpecialColors.TEXT_TITLE.argb(), false);
    }
}
