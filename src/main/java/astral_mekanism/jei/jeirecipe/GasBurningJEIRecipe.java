package astral_mekanism.jei.jeirecipe;

import java.util.ArrayList;
import java.util.List;

import astral_mekanism.block.blockentity.generator.BEGasBurningGenerator;
import mekanism.api.MekanismAPI;
import mekanism.api.chemical.ChemicalStack;

public record GasBurningJEIRecipe(ChemicalStack gasStack, long value) {
    public static List<GasBurningJEIRecipe> getRecipes() {
        List<GasBurningJEIRecipe> recipes = new ArrayList<>();
        MekanismAPI.CHEMICAL_REGISTRY.holders().forEach(chemical -> {
            ChemicalStack stack = new ChemicalStack(chemical, 1);
            long energy = BEGasBurningGenerator.getFuelEnergyDensity(stack);
            if (energy > 0) {
                recipes.add(new GasBurningJEIRecipe(stack, energy));
            }
        });
        return List.copyOf(recipes);
    }
}
