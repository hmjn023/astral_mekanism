package astral_mekanism.recipes.serializer;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import astral_mekanism.recipes.recipe.TripleItemToItemRecipe;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;

public class TripleItemToItemRecipeSerializer<RECIPE extends TripleItemToItemRecipe>
        implements RecipeSerializer<RECIPE> {

    private final MapCodec<RECIPE> codec;
    private final StreamCodec<RegistryFriendlyByteBuf, RECIPE> streamCodec;

    public TripleItemToItemRecipeSerializer(Ifactory<RECIPE> factory) {
        codec = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ItemStackIngredient.CODEC.fieldOf("itemInputA").forGetter(TripleItemToItemRecipe::getInputItemA),
                ItemStackIngredient.CODEC.fieldOf("itemInputB").forGetter(TripleItemToItemRecipe::getInputItemB),
                ItemStackIngredient.CODEC.fieldOf("itemInputC").forGetter(TripleItemToItemRecipe::getInputItemC),
                ItemStack.CODEC.fieldOf("output").forGetter(recipe -> recipe.getOutputDefinition().getFirst())
        ).apply(instance, factory::create));
        streamCodec = StreamCodec.composite(
                ItemStackIngredient.STREAM_CODEC, TripleItemToItemRecipe::getInputItemA,
                ItemStackIngredient.STREAM_CODEC, TripleItemToItemRecipe::getInputItemB,
                ItemStackIngredient.STREAM_CODEC, TripleItemToItemRecipe::getInputItemC,
                ItemStack.STREAM_CODEC, recipe -> recipe.getOutputDefinition().getFirst(),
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
    public interface Ifactory<RECIPE extends TripleItemToItemRecipe> {
        RECIPE create(ItemStackIngredient inputItemA, ItemStackIngredient inputItemB,
                ItemStackIngredient inputItemC, ItemStack output);
    }
}
