package astral_mekanism.recipes.serializer;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import astral_mekanism.recipes.recipe.ItemToItemItemRecipe;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;

public class ItemToItemItemRecipeSerializer<RECIPE extends ItemToItemItemRecipe> implements RecipeSerializer<RECIPE> {

    private final MapCodec<RECIPE> codec;
    private final StreamCodec<RegistryFriendlyByteBuf, RECIPE> streamCodec;

    public ItemToItemItemRecipeSerializer(IFactory<RECIPE> factory) {
        codec = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ItemStackIngredient.CODEC.fieldOf("input").forGetter(ItemToItemItemRecipe::getInput),
                ItemStack.CODEC.fieldOf("mainOutput").forGetter(recipe -> recipe.getOutputDefinition().getFirst().itemA()),
                ItemStack.CODEC.fieldOf("secondaryOutput").forGetter(recipe -> recipe.getOutputDefinition().getFirst().itemB()),
                Codec.floatRange(Float.MIN_VALUE, 1).fieldOf("secondaryChance").forGetter(recipe -> 1F)
        ).apply(instance, (input, mainOutput, secondaryOutput, chance) -> {
            // The machine uses deterministic batches and stores the scaled inputs and outputs.
            int multiplier = (int) Math.ceil(1 / chance);
            return factory.create(IngredientCreatorAccess.item().from(input.ingredient().ingredient(),
                    Math.multiplyExact(input.ingredient().count(), multiplier)),
                    mainOutput.copyWithCount(Math.multiplyExact(mainOutput.getCount(), multiplier)), secondaryOutput);
        }));
        streamCodec = StreamCodec.composite(
                ItemStackIngredient.STREAM_CODEC, ItemToItemItemRecipe::getInput,
                ItemStack.STREAM_CODEC, recipe -> recipe.getOutputDefinition().getFirst().itemA(),
                ItemStack.STREAM_CODEC, recipe -> recipe.getOutputDefinition().getFirst().itemB(),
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
    public interface IFactory<RECIPE extends ItemToItemItemRecipe> {
        RECIPE create(ItemStackIngredient input, ItemStack outputItemA, ItemStack outputItemB);
    }
}
