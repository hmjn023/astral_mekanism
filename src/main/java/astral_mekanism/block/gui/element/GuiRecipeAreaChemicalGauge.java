package astral_mekanism.block.gui.element;

import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import java.util.List;
import java.util.function.Supplier;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import mekanism.api.chemical.IChemicalTank;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiChemicalGauge;
import mekanism.client.recipe_viewer.interfaces.IRecipeViewerRecipeArea;

public class GuiRecipeAreaChemicalGauge extends GuiChemicalGauge implements IRecipeViewerRecipeArea<GuiRecipeAreaChemicalGauge> {

    private IRecipeViewerRecipeType<?>[] recipeCategories;
    public GuiRecipeAreaChemicalGauge(Supplier<IChemicalTank> tankSupplier, Supplier<List<IChemicalTank>> tanksSupplier,
            GaugeType type, IGuiWrapper gui, int x, int y) {
        super(tankSupplier, tanksSupplier, type, gui, x, y);
    }

    @Override
    public @Nullable IRecipeViewerRecipeType<?>[] getRecipeCategories() {
        return recipeCategories;
    }

    @Override
    public GuiRecipeAreaChemicalGauge recipeViewerCategories(@NotNull IRecipeViewerRecipeType<?>... recipeCategories) {
        this.recipeCategories = recipeCategories;
        return this;
    }
}
