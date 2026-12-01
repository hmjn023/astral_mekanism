package astral_mekanism.recipes.serializer;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import astral_mekanism.recipes.recipe.ReconstructionRecipe;
import mekanism.api.SerializerHelper;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.ingredients.ChemicalStackIngredient;
import mekanism.api.recipes.ingredients.FluidStackIngredient;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;

public class ReconstructionRecipeSerializer<RECIPE extends ReconstructionRecipe> implements RecipeSerializer<RECIPE> {

    private final MapCodec<RECIPE> codec;
    private final StreamCodec<RegistryFriendlyByteBuf, RECIPE> streamCodec;

    public ReconstructionRecipeSerializer(IFactory<RECIPE> factory) {
        var chemicalIngredient = IngredientCreatorAccess.chemicalStack();
        codec = RecordCodecBuilder.<RECIPE>mapCodec(instance -> instance.group(
                ItemStackIngredient.CODEC.fieldOf("itemInput").forGetter(ReconstructionRecipe::getInputSolid),
                FluidStackIngredient.CODEC.fieldOf("fluidInput").forGetter(ReconstructionRecipe::getInputFluid),
                chemicalIngredient.codec().fieldOf("gasInput").forGetter(ReconstructionRecipe::getInputGas),
                SerializerHelper.POSITIVE_LONG_CODEC.optionalFieldOf("energyRequired", 0L).forGetter(ReconstructionRecipe::getEnergyRequired),
                ExtraCodecs.POSITIVE_INT.fieldOf("duration").forGetter(ReconstructionRecipe::getDuration),
                ItemStack.CODEC.optionalFieldOf("itemOutput", ItemStack.EMPTY).forGetter(ReconstructionRecipe::getOutputItem),
                ChemicalStack.CODEC.optionalFieldOf("gasOutput", ChemicalStack.EMPTY).forGetter(ReconstructionRecipe::getOutputGas),
                Codec.BOOL.optionalFieldOf("itemNotConsumed", false).forGetter(ReconstructionRecipe::getItemNotConsumed)
        ).apply(instance, factory::create)).validate(recipe -> {
            if (recipe.getOutputItem().isEmpty() && recipe.getOutputGas().isEmpty()) {
                return DataResult.error(() -> "Reconstruction requires an item or chemical output");
            }
            return DataResult.success(recipe);
        });
        streamCodec = StreamCodec.of((buffer, recipe) -> {
            ItemStackIngredient.STREAM_CODEC.encode(buffer, recipe.getInputSolid());
            FluidStackIngredient.STREAM_CODEC.encode(buffer, recipe.getInputFluid());
            chemicalIngredient.streamCodec().encode(buffer, recipe.getInputGas());
            ByteBufCodecs.VAR_LONG.encode(buffer, recipe.getEnergyRequired());
            ByteBufCodecs.VAR_INT.encode(buffer, recipe.getDuration());
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, recipe.getOutputItem());
            ChemicalStack.OPTIONAL_STREAM_CODEC.encode(buffer, recipe.getOutputGas());
            ByteBufCodecs.BOOL.encode(buffer, recipe.getItemNotConsumed());
        }, buffer -> factory.create(
                ItemStackIngredient.STREAM_CODEC.decode(buffer),
                FluidStackIngredient.STREAM_CODEC.decode(buffer),
                chemicalIngredient.streamCodec().decode(buffer),
                ByteBufCodecs.VAR_LONG.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer),
                ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer),
                ChemicalStack.OPTIONAL_STREAM_CODEC.decode(buffer),
                ByteBufCodecs.BOOL.decode(buffer)));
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
    public interface IFactory<RECIPE extends ReconstructionRecipe> {
        RECIPE create(ItemStackIngredient inputSolid, FluidStackIngredient inputFluid, ChemicalStackIngredient inputGas,
                long energyRequired, int duration, ItemStack outputItem, ChemicalStack outputGas, boolean itemNotConsumed);
    }
}
