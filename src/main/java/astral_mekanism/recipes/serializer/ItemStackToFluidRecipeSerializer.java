package astral_mekanism.recipes.serializer;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import mekanism.api.recipes.ItemStackToFluidRecipe;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.fluids.FluidStack;

public class ItemStackToFluidRecipeSerializer<RECIPE extends ItemStackToFluidRecipe>
        implements RecipeSerializer<RECIPE> {

    private final MapCodec<RECIPE> codec;
    private final StreamCodec<RegistryFriendlyByteBuf, RECIPE> streamCodec;

    public ItemStackToFluidRecipeSerializer(Ifactory<RECIPE> factory) {
        codec = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ItemStackIngredient.CODEC.fieldOf("itemInput").forGetter(ItemStackToFluidRecipe::getInput),
                FluidStack.CODEC.fieldOf("fluidOutput").forGetter(recipe -> recipe.getOutputDefinition().getFirst())
        ).apply(instance, factory::create));
        streamCodec = StreamCodec.composite(
                ItemStackIngredient.STREAM_CODEC, ItemStackToFluidRecipe::getInput,
                FluidStack.STREAM_CODEC, recipe -> recipe.getOutputDefinition().getFirst(),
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
    public interface Ifactory<RECIPE extends ItemStackToFluidRecipe> {
        RECIPE create(ItemStackIngredient itemInput, FluidStack fluidOutput);
    }
}
