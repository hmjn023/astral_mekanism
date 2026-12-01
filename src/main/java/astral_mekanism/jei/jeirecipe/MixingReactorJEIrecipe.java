package astral_mekanism.jei.jeirecipe;

import java.util.List;

import com.jerry.genextras.common.registries.GenExtraChemicals;
import com.jerry.mekextras.common.registries.ExtraChemicals;

import mekanism.api.chemical.ChemicalStack;
import mekanism.common.registries.MekanismChemicals;
import mekanism.generators.common.registries.GeneratorsChemicals;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

public record MixingReactorJEIrecipe(ChemicalStack leftFuel, ChemicalStack rightFuel, ChemicalStack mixedFuel,
        FluidStack water, ChemicalStack steam, String requiredTemp) {

    public static final List<MixingReactorJEIrecipe> fusionRecipes = List.of(
            new MixingReactorJEIrecipe(
                    GeneratorsChemicals.DEUTERIUM.asStack(1),
                    GeneratorsChemicals.TRITIUM.asStack(1),
                    GeneratorsChemicals.FUSION_FUEL.asStack(2),
                    new FluidStack(Fluids.WATER, 2),
                    MekanismChemicals.STEAM.asStack(2),
                    "100MK"));

    public static final List<MixingReactorJEIrecipe> naquadahRecipes = List.of(
            new MixingReactorJEIrecipe(
                    ExtraChemicals.RICH_NAQUADAH_FUEL.asStack(1),
                    ExtraChemicals.RICH_URANIUM_FUEL.asStack(1),
                    ExtraChemicals.NAQUADAH_URANIUM_FUEL.asStack(2),
                    new FluidStack(Fluids.WATER, 2),
                    GenExtraChemicals.POLONIUM_CONTAINING_STEAM.asStack(2),
                    "400MK"));
}
