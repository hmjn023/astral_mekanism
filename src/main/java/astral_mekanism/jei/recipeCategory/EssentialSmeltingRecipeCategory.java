package astral_mekanism.jei.recipeCategory;

import java.util.Arrays;
import java.util.List;

import astral_mekanism.registries.AMEInfuseTypes;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiGauge;
import mekanism.client.gui.element.gauge.GuiChemicalGauge;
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
import net.minecraft.world.item.crafting.SmeltingRecipe;

public class EssentialSmeltingRecipeCategory extends HolderRecipeCategory<SmeltingRecipe>{
    private final GuiGauge<?> xpGauge;
    private final GuiSlot output;
    private final GuiSlot input;

    public EssentialSmeltingRecipeCategory(IGuiHelper helper, IRecipeViewerRecipeType<SmeltingRecipe> recipeType) {
        super(helper, recipeType);
        this.xpGauge = this
                .addElement(GuiChemicalGauge.getDummy(GaugeType.STANDARD.with(DataType.OUTPUT), this, 137, 13));
        this.output = this.addSlot(SlotType.OUTPUT, 116, 35);
        this.input = this.addSlot(SlotType.INPUT, 64, 17);
        addSlot(SlotType.POWER, 64, 53).with(SlotOverlay.POWER);
        addSlot(SlotType.NORMAL, 116, 53).with(SlotOverlay.PLUS);
        addElement(new GuiVerticalPowerBar(this, () -> 1, 164, 15));
        addSimpleProgress(ProgressType.BAR, 86, 38);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<SmeltingRecipe> holder, IFocusGroup focusGroup) {
        SmeltingRecipe recipe = holder.value();
        initItem(builder, RecipeIngredientRole.INPUT, input, recipe.getIngredients().stream()
                .flatMap(ingredient -> Arrays.stream(ingredient.getItems()))
                .toList());
        initItem(builder, RecipeIngredientRole.OUTPUT, output, List.of(recipe.getResultItem(null)));
        float xp = recipe.getExperience();
        if (xp != 0) {
            initChemical(builder, RecipeIngredientRole.OUTPUT, xpGauge,
                    List.of(AMEInfuseTypes.XP.asStack((long) (xp * 100))));
        }
    }

}
