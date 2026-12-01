package astral_mekanism.jei.recipeCategory;

import java.util.List;

import appeng.core.localization.ItemModText;
import appeng.recipes.transform.TransformRecipe;
import astral_mekanism.AMEConstants;
import mekanism.client.gui.element.GuiDownArrow;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiFluidGauge;
import mekanism.client.gui.element.gauge.GuiGauge;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.slot.GuiSlot;
import mekanism.client.gui.element.slot.SlotType;
import mekanism.client.recipe_viewer.jei.HolderRecipeCategory;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mekanism.common.inventory.container.slot.SlotOverlay;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.fluids.FluidStack;

public class TransformRecipeCategory extends HolderRecipeCategory<TransformRecipe> {

    private final GuiSlot inputSlotA = addSlot(SlotType.INPUT, 46, 17);
    private final GuiSlot inputSlotB = addSlot(SlotType.INPUT, 46, 35);
    private final GuiSlot inputSlotC = addSlot(SlotType.INPUT, 46, 53);
    private final GuiSlot outputSlot = addSlot(SlotType.OUTPUT, 133, 35);
    private final GuiGauge<FluidStack> inputTankA = addElement(
            GuiFluidGauge.getDummy(GaugeType.STANDARD, this, 27, 10));
    private final GuiGauge<FluidStack> inputTankB = addElement(
            GuiFluidGauge.getDummy(GaugeType.STANDARD, this, 63, 10));
    private final GuiGauge<FluidStack> outputTank = addElement(
            GuiFluidGauge.getDummy(GaugeType.STANDARD, this, 150, 10));

    public TransformRecipeCategory(IGuiHelper helper, IRecipeViewerRecipeType<TransformRecipe> recipeType) {
        super(helper, recipeType);
        addSlot(SlotType.NORMAL, 10, 17).with(SlotOverlay.MINUS);
        addSlot(SlotType.NORMAL, 10, 53);
        addSlot(SlotType.NORMAL, 82, 17).with(SlotOverlay.MINUS);
        addSlot(SlotType.NORMAL, 82, 53);
        addSlot(SlotType.NORMAL, 169, 17).with(SlotOverlay.PLUS);
        addSlot(SlotType.NORMAL, 169, 53);
        addSlot(SlotType.POWER, 190, 4).with(SlotOverlay.POWER);
        addSimpleProgress(ProgressType.BAR, 100, 38);
        addElement(new GuiVerticalPowerBar(this, () -> 1, 200, 25));
        addElement(new GuiDownArrow(this, 14, 39));
        addElement(new GuiDownArrow(this, 86, 39));
        addElement(new GuiDownArrow(this, 173, 39));
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<TransformRecipe> holder, IFocusGroup focusGroup) {
        TransformRecipe recipe = holder.value();
        int size = recipe.ingredients.size();
        if (size == 0 || size > 3) {
            return;
        }
        var fluid = AMEConstants.transformFluidExtractor.apply(recipe);
        if (fluid != null) {
            initFluid(builder, RecipeIngredientRole.CATALYST, inputTankA, fluid.getRepresentations())
                    .addRichTooltipCallback((recipeSlotView, tooltip) -> tooltip.add(Component.literal("Non consume.")));
        }
        initItem(builder, RecipeIngredientRole.INPUT, inputSlotA, List.of(recipe.ingredients.get(0).getItems()));
        if (size > 1) {
            initItem(builder, RecipeIngredientRole.INPUT, inputSlotB, List.of(recipe.ingredients.get(1).getItems()));
        }
        if (size > 2) {
            initItem(builder, RecipeIngredientRole.INPUT, inputSlotC, List.of(recipe.ingredients.get(2).getItems()));
        }
        initItem(builder, RecipeIngredientRole.OUTPUT, outputSlot, List.of(recipe.getResultItem()));
    }

    @Override
    public Component getTitle() {
        return ItemModText.TRANSFORM_CATEGORY.text();
    }

}