package astral_mekanism.jei.recipeCategory;

import org.jetbrains.annotations.NotNull;

import astral_mekanism.recipes.recipe.AstralCraftingRecipe;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiFluidGauge;
import mekanism.client.gui.element.gauge.GuiChemicalGauge;
import mekanism.client.gui.element.gauge.GuiGauge;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.slot.GuiSlot;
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

public class AstralCraftingRecipeCategory extends HolderRecipeCategory<AstralCraftingRecipe> {

    private final GuiSlot[] inputItems;
    private final GuiGauge<FluidStack> inputFluid;
    private final GuiGauge<?> inputGas;
    private final GuiSlot output;

    public AstralCraftingRecipeCategory(IGuiHelper helper, IRecipeViewerRecipeType<AstralCraftingRecipe> recipeType) {
        super(helper, recipeType);
        inputItems = new GuiSlot[25];
        for (int i = 0; i < 25; i++) {
            inputItems[i] = this.addSlot(SlotType.INPUT, 44 + (i % 5) * 18, 10 + (i / 5) * 18);
        }
        this.inputFluid = this.addElement(GuiFluidGauge.getDummy(GaugeType.STANDARD.with(DataType.INPUT), this, 7, 21));
        this.inputGas = this.addElement(GuiChemicalGauge.getDummy(GaugeType.STANDARD.with(DataType.INPUT), this, 25, 21));
        this.output = this.addSlot(SlotType.OUTPUT, 170, 46);
        this.addSlot(SlotType.INPUT_2, 8, 82).with(SlotOverlay.MINUS);
        this.addSlot(SlotType.INPUT_2, 26, 82).with(SlotOverlay.MINUS);
        this.addSlot(SlotType.POWER, 170, 10).with(SlotOverlay.POWER);
        this.addElement(new GuiVerticalPowerBar(this, () -> 1, 188, 8));
        this.addSimpleProgress(ProgressType.RIGHT, 134, 50);
    }

    @Override
    public void setRecipe(@NotNull IRecipeLayoutBuilder builder, RecipeHolder<AstralCraftingRecipe> holder,
            @NotNull IFocusGroup focusGroup) {
        AstralCraftingRecipe recipe = holder.value();
        for (int i = 0; i < 25; i++) {
            this.initItem(builder, RecipeIngredientRole.INPUT, inputItems[i],
                    recipe.getInputItem(i).getRepresentations());
        }
        this.initFluid(builder, RecipeIngredientRole.INPUT, inputFluid, recipe.getInputFluid().getRepresentations());
        this.initChemical(builder, RecipeIngredientRole.INPUT, inputGas,
                recipe.getInputGas().getRepresentations());
        this.initItem(builder, RecipeIngredientRole.OUTPUT, output, recipe.getOutputDefinition());
    }

}
