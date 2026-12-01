package astral_mekanism.jei.recipeCategory;

import java.util.List;

import astral_mekanism.recipes.recipe.ReconstructionRecipe;
import fr.iglee42.evolvedmekanism.client.bars.GuiCustomDynamicHorizontalRateBar;
import mekanism.api.math.MathUtils;
import mekanism.common.util.text.EnergyDisplay;
import mekanism.client.SpecialColors;
import mekanism.client.gui.element.GuiInnerScreen;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiEnergyGauge;
import mekanism.client.gui.element.gauge.GuiFluidGauge;
import mekanism.client.gui.element.gauge.GuiChemicalGauge;
import mekanism.client.gui.element.slot.GuiSlot;
import mekanism.client.gui.element.slot.SlotType;
import mekanism.client.recipe_viewer.jei.HolderRecipeCategory;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mekanism.common.lib.Color;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class ReconstructionRecipeCategory extends HolderRecipeCategory<ReconstructionRecipe> {

    private final GuiFluidGauge fluidGauge;
    private final GuiChemicalGauge inputGasGauge;
    private final GuiChemicalGauge outputGasGauge;
    private final GuiEnergyGauge energyGauge;
    private final GuiSlot inputSlot;
    private final GuiSlot outputSlot;
    private final GuiInnerScreen innerScreen;
    private final GuiCustomDynamicHorizontalRateBar bar;
    private Color chemicalColor = Color.WHITE;

    public ReconstructionRecipeCategory(IGuiHelper helper, IRecipeViewerRecipeType<ReconstructionRecipe> recipeType) {
        super(helper, recipeType);
        fluidGauge = addElement(GuiFluidGauge.getDummy(GaugeType.STANDARD, this, 7, 17));
        inputGasGauge = addElement(GuiChemicalGauge.getDummy(GaugeType.STANDARD, this, 30, 17));
        outputGasGauge = addElement(GuiChemicalGauge.getDummy(GaugeType.STANDARD, this, 174, 17));
        energyGauge = addElement(GuiEnergyGauge.getDummy(GaugeType.STANDARD, this, 197, 17));
        inputSlot = addSlot(SlotType.INPUT, 51, 40);
        outputSlot = addSlot(SlotType.OUTPUT, 155, 40);
        innerScreen = addElement(new GuiInnerScreen(this, 70, 17, 82, 60));
        bar = addElement(new GuiCustomDynamicHorizontalRateBar(this, getBarProgressTimer(), 30, 79, 160));
        bar.setColorFunction(this::getColor);
    }

    private Color getColor(float value) {
        return chemicalColor.blend(Color.WHITE, value);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<ReconstructionRecipe> holder, IFocusGroup group) {
        ReconstructionRecipe recipe = holder.value();
        initFluid(builder, RecipeIngredientRole.INPUT, fluidGauge, recipe.getInputFluid().getRepresentations());
        initChemical(builder, RecipeIngredientRole.INPUT, inputGasGauge,
                recipe.getInputGas().getRepresentations());
        initItem(builder, recipe.getItemNotConsumed() ? RecipeIngredientRole.CATALYST : RecipeIngredientRole.INPUT,
                inputSlot, recipe.getInputSolid().getRepresentations());
        if (!recipe.getOutputItem().isEmpty()) {
            initItem(builder, RecipeIngredientRole.OUTPUT, outputSlot, List.of(recipe.getOutputItem()));
        }
        if (!recipe.getOutputGas().isEmpty()) {
            initChemical(builder, RecipeIngredientRole.OUTPUT, outputGasGauge, List.of(recipe.getOutputGas()));
        }
        chemicalColor = recipe.getInputGas().getRepresentations().stream().findFirst()
                .map(stack -> Color.rgb(stack.getChemicalTint())).orElse(Color.WHITE);
    }

    @Override
    protected void renderElements(RecipeHolder<ReconstructionRecipe> holder, IRecipeSlotsView recipeSlotView, GuiGraphics guiGraphics,
            int x, int y) {
        super.renderElements(holder, recipeSlotView, guiGraphics, x, y);
        energyGauge.renderContents(guiGraphics);
        ReconstructionRecipe recipe = holder.value();
        float scale = 0.8F;
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(scale, scale, 1.0F);
        guiGraphics.drawString(
                Minecraft.getInstance().font,
                recipe.getItemNotConsumed() ? "Item won't be consumed." : "Item will be consumed.",
                (int) (70 / scale),
                (int) (30 / scale),
                SpecialColors.TEXT_SCREEN.argb());
        guiGraphics.drawString(
                Minecraft.getInstance().font,
                recipe.getDuration() + " Ticks Required.",
                (int) (70 / scale),
                (int) (40 / scale),
                SpecialColors.TEXT_SCREEN.argb());
        guiGraphics.pose().popPose();
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, RecipeHolder<ReconstructionRecipe> holder,
            IRecipeSlotsView recipeSlots, double mouseX, double mouseY) {
        if (energyGauge.isMouseOver(mouseX, mouseY)) {
            long energy = MathUtils.addClamped(holder.value().getEnergyRequired(), 2_000_000_000L);
            tooltip.add(Component.literal("Energy per tick: ").append(EnergyDisplay.of(energy).getTextComponent()));
        }
    }

}
