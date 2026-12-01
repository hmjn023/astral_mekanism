package astral_mekanism.recipes.serializer;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import astral_mekanism.recipes.recipe.GasInfusionToFluidRecipe;
import mekanism.api.recipes.ingredients.ChemicalStackIngredient;
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.fluids.FluidStack;

public class GasInfusionToFluidRecipeSerializer<RECIPE extends GasInfusionToFluidRecipe>
        implements RecipeSerializer<RECIPE> {

    private final MapCodec<RECIPE> codec;
    private final StreamCodec<RegistryFriendlyByteBuf, RECIPE> streamCodec;

    public GasInfusionToFluidRecipeSerializer(IGasInfusionToFluidRecipeFactory<RECIPE> factory) {
        var ingredientCodec = IngredientCreatorAccess.chemicalStack().codec();
        var ingredientStreamCodec = IngredientCreatorAccess.chemicalStack().streamCodec();
        codec = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ingredientCodec.fieldOf("inputGas").forGetter(GasInfusionToFluidRecipe::getGasInput),
                ingredientCodec.fieldOf("inputInfusion").forGetter(GasInfusionToFluidRecipe::getInfusionInput),
                FluidStack.CODEC.fieldOf("output").forGetter(GasInfusionToFluidRecipe::getOutput)
        ).apply(instance, factory::create));
        streamCodec = StreamCodec.composite(
                ingredientStreamCodec, GasInfusionToFluidRecipe::getGasInput,
                ingredientStreamCodec, GasInfusionToFluidRecipe::getInfusionInput,
                FluidStack.STREAM_CODEC, GasInfusionToFluidRecipe::getOutput,
                factory::create);
    }

    @Override
    public MapCodec<RECIPE> codec() {
        return codec;
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, RECIPE> streamCodec() {
        return streamCodec;
    }

    @FunctionalInterface
    public interface IGasInfusionToFluidRecipeFactory<RECIPE extends GasInfusionToFluidRecipe> {
        RECIPE create(ChemicalStackIngredient inputGas, ChemicalStackIngredient inputInfusion, FluidStack output);
    }
}
