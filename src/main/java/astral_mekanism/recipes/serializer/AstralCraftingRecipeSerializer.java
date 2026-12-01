package astral_mekanism.recipes.serializer;

import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import astral_mekanism.recipes.recipe.AstralCraftingRecipe;
import mekanism.api.recipes.ingredients.ChemicalStackIngredient;
import mekanism.api.recipes.ingredients.FluidStackIngredient;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;

public class AstralCraftingRecipeSerializer<RECIPE extends AstralCraftingRecipe> implements RecipeSerializer<RECIPE> {

    private static final int ROW_SIZE = 5;
    private static final StreamCodec<RegistryFriendlyByteBuf, ItemStackIngredient[]> ITEM_INPUTS = StreamCodec.of(
            (buffer, inputs) -> {
                for (ItemStackIngredient input : inputs) {
                    ItemStackIngredient.STREAM_CODEC.encode(buffer, input);
                }
            },
            buffer -> {
                ItemStackIngredient[] inputs = new ItemStackIngredient[AstralCraftingRecipe.SLOT_COUNT];
                for (int index = 0; index < inputs.length; index++) {
                    inputs[index] = ItemStackIngredient.STREAM_CODEC.decode(buffer);
                }
                return inputs;
            });

    private final MapCodec<RECIPE> codec;
    private final StreamCodec<RegistryFriendlyByteBuf, RECIPE> streamCodec;

    public AstralCraftingRecipeSerializer(IFactory<RECIPE> factory) {
        var chemicalIngredient = IngredientCreatorAccess.chemicalStack();
        codec = RecordCodecBuilder.mapCodec(instance -> instance.group(
                rowCodec('A').forGetter(recipe -> row(recipe, 0)),
                rowCodec('B').forGetter(recipe -> row(recipe, 1)),
                rowCodec('C').forGetter(recipe -> row(recipe, 2)),
                rowCodec('D').forGetter(recipe -> row(recipe, 3)),
                rowCodec('E').forGetter(recipe -> row(recipe, 4)),
                FluidStackIngredient.CODEC.fieldOf("fluidInput").forGetter(AstralCraftingRecipe::getInputFluid),
                chemicalIngredient.codec().fieldOf("gasInput").forGetter(AstralCraftingRecipe::getInputGas),
                ItemStack.CODEC.fieldOf("output").forGetter(AstralCraftingRecipe::getOutput)
        ).apply(instance, (rowA, rowB, rowC, rowD, rowE, fluid, chemical, output) -> {
            ItemStackIngredient[] inputs = new ItemStackIngredient[AstralCraftingRecipe.SLOT_COUNT];
            int index = 0;
            for (List<ItemStackIngredient> row : List.of(rowA, rowB, rowC, rowD, rowE)) {
                for (ItemStackIngredient ingredient : row) {
                    inputs[index++] = ingredient;
                }
            }
            return factory.create(inputs, fluid, chemical, output);
        }));
        streamCodec = StreamCodec.composite(
                ITEM_INPUTS, AstralCraftingRecipe::getInputItems,
                FluidStackIngredient.STREAM_CODEC, AstralCraftingRecipe::getInputFluid,
                chemicalIngredient.streamCodec(), AstralCraftingRecipe::getInputGas,
                ItemStack.STREAM_CODEC, AstralCraftingRecipe::getOutput,
                factory::create);
    }

    private static MapCodec<List<ItemStackIngredient>> rowCodec(char row) {
        String prefix = "itemInput" + row;
        return RecordCodecBuilder.mapCodec(instance -> instance.group(
                ItemStackIngredient.CODEC.fieldOf(prefix + "1").forGetter(items -> items.get(0)),
                ItemStackIngredient.CODEC.fieldOf(prefix + "2").forGetter(items -> items.get(1)),
                ItemStackIngredient.CODEC.fieldOf(prefix + "3").forGetter(items -> items.get(2)),
                ItemStackIngredient.CODEC.fieldOf(prefix + "4").forGetter(items -> items.get(3)),
                ItemStackIngredient.CODEC.fieldOf(prefix + "5").forGetter(items -> items.get(4))
        ).apply(instance, List::of));
    }

    private static List<ItemStackIngredient> row(AstralCraftingRecipe recipe, int row) {
        int offset = row * ROW_SIZE;
        return List.of(recipe.getInputItem(offset), recipe.getInputItem(offset + 1), recipe.getInputItem(offset + 2),
                recipe.getInputItem(offset + 3), recipe.getInputItem(offset + 4));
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
    public interface IFactory<RECIPE extends AstralCraftingRecipe> {
        RECIPE create(ItemStackIngredient[] inputItems, FluidStackIngredient inputFluid,
                ChemicalStackIngredient inputGas, ItemStack output);
    }
}
