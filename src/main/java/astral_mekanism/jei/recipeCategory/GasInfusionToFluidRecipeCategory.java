package astral_mekanism.jei.recipeCategory;

import astral_mekanism.recipes.recipe.GasInfusionToFluidRecipe;
import mekanism.client.gui.element.bar.GuiBar;
import mekanism.client.gui.element.bar.GuiEmptyBar;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiFluidGauge;
import mekanism.client.gui.element.gauge.GuiChemicalGauge;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.slot.SlotType;
import mekanism.client.recipe_viewer.jei.HolderRecipeCategory;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mekanism.common.inventory.container.slot.SlotOverlay;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.world.item.crafting.RecipeHolder;

public class GasInfusionToFluidRecipeCategory extends HolderRecipeCategory<GasInfusionToFluidRecipe> {
    private final GuiChemicalGauge gasGauge;
    private final GuiBar<?> infusionBar;
    private final GuiFluidGauge outputGauge;

    public GasInfusionToFluidRecipeCategory(IGuiHelper helper,
            IRecipeViewerRecipeType<GasInfusionToFluidRecipe> recipeType) {
        super(helper, recipeType);
        gasGauge = addElement(GuiChemicalGauge.getDummy(GaugeType.STANDARD, this, 50, 12));
        infusionBar = addElement(new GuiEmptyBar(this, 7, 15, 4, 52));
        outputGauge = addElement(GuiFluidGauge.getDummy(GaugeType.STANDARD, this, 108, 12));
        addSlot(SlotType.INPUT, 33, 53).with(SlotOverlay.MINUS);
        addSlot(SlotType.INPUT_2, 17, 35).with(SlotOverlay.MINUS);
        addSlot(SlotType.POWER, 143, 35).with(SlotOverlay.POWER);
        addElement(new GuiVerticalPowerBar(this, () -> 1, 164, 15));
        addSimpleProgress(ProgressType.RIGHT, 72, 47);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<GasInfusionToFluidRecipe> holder, IFocusGroup focusGroup) {
        GasInfusionToFluidRecipe recipe = holder.value();
        initChemical(builder, RecipeIngredientRole.INPUT, gasGauge,
                recipe.getGasInput().getRepresentations());
        initChemical(builder, RecipeIngredientRole.INPUT, infusionBar,
                recipe.getInfusionInput().getRepresentations());
        initFluid(builder, RecipeIngredientRole.OUTPUT, outputGauge, recipe.getOutputDefinition());
    }

}
