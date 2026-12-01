package astral_mekanism.recipes.serializer;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import astral_mekanism.recipes.recipe.FluidFluidToFluidRecipe;
import mekanism.api.recipes.ingredients.FluidStackIngredient;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.fluids.FluidStack;

public class FluidFluidToFluidRecipeSerializer<RECIPE extends FluidFluidToFluidRecipe>
        implements RecipeSerializer<RECIPE> {

    private final MapCodec<RECIPE> codec;
    private final StreamCodec<RegistryFriendlyByteBuf, RECIPE> streamCodec;

    public FluidFluidToFluidRecipeSerializer(IFactory<RECIPE> factory) {
        codec = RecordCodecBuilder.mapCodec(instance -> instance.group(
                FluidStackIngredient.CODEC.fieldOf("fluidInputA").forGetter(FluidFluidToFluidRecipe::getInputA),
                FluidStackIngredient.CODEC.fieldOf("fluidInputB").forGetter(FluidFluidToFluidRecipe::getInputB),
                FluidStack.CODEC.fieldOf("fluidOutput").forGetter(FluidFluidToFluidRecipe::getOutput)
        ).apply(instance, factory::create));
        streamCodec = StreamCodec.composite(
                FluidStackIngredient.STREAM_CODEC, FluidFluidToFluidRecipe::getInputA,
                FluidStackIngredient.STREAM_CODEC, FluidFluidToFluidRecipe::getInputB,
                FluidStack.STREAM_CODEC, FluidFluidToFluidRecipe::getOutput,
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
    public interface IFactory<RECIPE extends FluidFluidToFluidRecipe> {
        RECIPE create(FluidStackIngredient inputFluidA, FluidStackIngredient inputFluidB, FluidStack outputFluid);
    }
}
