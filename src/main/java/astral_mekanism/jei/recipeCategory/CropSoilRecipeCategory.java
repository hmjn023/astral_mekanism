package astral_mekanism.jei.recipeCategory;

import java.util.List;

import astral_mekanism.generalrecipe.recipe.CropSoilRecipe;
import mekanism.client.SpecialColors;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiFluidGauge;
import mekanism.client.gui.element.gauge.GuiGauge;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.slot.GuiSlot;
import mekanism.client.gui.element.slot.SlotType;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mekanism.common.inventory.container.slot.SlotOverlay;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class CropSoilRecipeCategory extends AMEFakeRecipeCategory<CropSoilRecipe> {

    private final GuiSlot cropSlot;
    private final GuiSlot soilSlot;
    private final GuiGauge<?> fluidGauge;
    private final GuiSlot[] outputSlots;

    public CropSoilRecipeCategory(IGuiHelper helper, IRecipeViewerRecipeType<CropSoilRecipe> recipeType) {
        super(helper, recipeType, CropSoilRecipe::getId);
        this.cropSlot = addSlot(SlotType.INPUT, 46, 26);
        this.soilSlot = addSlot(SlotType.INPUT, 46, 44);
        this.fluidGauge = addElement(GuiFluidGauge.getDummy(GaugeType.STANDARD, this, 27, 12));
        this.outputSlots = new GuiSlot[12];
        for (int i = 0; i < 12; i++) {
            outputSlots[i] = addSlot(SlotType.OUTPUT, i % 4 * 18 + 98, i / 4 * 18 + 17);
        }
        addSlot(SlotType.POWER, 10, 17);
        addSlot(SlotType.NORMAL, 10, 53).with(SlotOverlay.MINUS);
        addElement(new GuiVerticalPowerBar(this, () -> 1, 170, 16));
        addSimpleProgress(ProgressType.BAR, 68, 38);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, CropSoilRecipe recipe, IFocusGroup focusGroup) {
        initItem(builder, RecipeIngredientRole.CATALYST, cropSlot, recipe.getCrop().getRepresentations())
                .addRichTooltipCallback((recipeSlotView, tooltip) -> {
                    tooltip.add(Component.literal("Non consume."));
                });
        initItem(builder, RecipeIngredientRole.CATALYST, soilSlot, recipe.getSoil().getRepresentations())
                .addRichTooltipCallback((recipeSlotView, tooltip) -> {
                    tooltip.add(Component.literal("Non consume."));
                });
        initFluid(builder, RecipeIngredientRole.INPUT, fluidGauge, recipe.getWater().getRepresentations());
        List<ItemStack> outputs = recipe.getOutput();
        for (int index = 0; index < Math.min(outputSlots.length, outputs.size()); index++) {
            initItem(builder, RecipeIngredientRole.OUTPUT, outputSlots[index], List.of(outputs.get(index)));
        }
    }

    @Override
    protected void renderElements(CropSoilRecipe recipe, IRecipeSlotsView recipeSlotsView,
            GuiGraphics guiGraphics, int mouseX, int mouseY) {
        super.renderElements(recipe, recipeSlotsView, guiGraphics, mouseX, mouseY);
        guiGraphics.drawString(Minecraft.getInstance().font, Component.literal("Required ticks:" + recipe.requiredTicks),
                10, 76, SpecialColors.TEXT_TITLE.argb(), false);
    }

}
