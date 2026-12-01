package astral_mekanism.jei.recipeCategory;

import astral_mekanism.recipes.recipe.FluidFluidToFluidRecipe;
import mekanism.client.gui.element.bar.GuiHorizontalPowerBar;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiFluidGauge;
import mekanism.client.gui.element.gauge.GuiGauge;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.slot.SlotType;
import mekanism.client.recipe_viewer.jei.HolderRecipeCategory;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mekanism.common.inventory.container.slot.SlotOverlay;
import mekanism.common.tile.component.config.DataType;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.fluids.FluidStack;

public class FluidInfuserRecipeCategory extends HolderRecipeCategory<FluidFluidToFluidRecipe> {

	private final GuiGauge<FluidStack> inputGaugeA;
	private final GuiGauge<FluidStack> inputGaugeB;
	private final GuiGauge<FluidStack> outputGauge;
	protected final GuiProgress rightArrow;
	protected final GuiProgress leftArrow;

	public FluidInfuserRecipeCategory(IGuiHelper helper, IRecipeViewerRecipeType<FluidFluidToFluidRecipe> recipeType) {
		super(helper, recipeType);
		this.inputGaugeA = this.addElement(GuiFluidGauge.getDummy(GaugeType.STANDARD.with(DataType.INPUT_1), this, 25,
				13));
		this.inputGaugeB = this.addElement(GuiFluidGauge.getDummy(GaugeType.STANDARD.with(DataType.INPUT_2), this, 133,
				13));
		this.outputGauge = this.addElement(GuiFluidGauge.getDummy(GaugeType.STANDARD.with(DataType.OUTPUT), this, 79,
				4));
        addSlot(SlotType.INPUT, 6, 56).with(SlotOverlay.MINUS);
        addSlot(SlotType.INPUT_2, 154, 56).with(SlotOverlay.MINUS);
        addSlot(SlotType.OUTPUT, 80, 65).with(SlotOverlay.PLUS);
        addSlot(SlotType.POWER, 154, 14).with(SlotOverlay.POWER);
        rightArrow = addConstantProgress(ProgressType.SMALL_RIGHT, 47, 39);
        leftArrow = addConstantProgress(ProgressType.SMALL_LEFT, 101, 39);
        addElement(new GuiHorizontalPowerBar(this, () -> 1, 115, 75));
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<FluidFluidToFluidRecipe> holder, IFocusGroup focusGroup) {
        FluidFluidToFluidRecipe recipe = holder.value();
		initFluid(builder, RecipeIngredientRole.INPUT, inputGaugeA, recipe.getInputA().getRepresentations());
		initFluid(builder, RecipeIngredientRole.INPUT, inputGaugeB, recipe.getInputB().getRepresentations());
		initFluid(builder, RecipeIngredientRole.OUTPUT, outputGauge, recipe.getOutputDefinition());
        builder.setShapeless();
	}

}
