package astral_mekanism.recipes.serializer;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import astral_mekanism.recipes.output.ItemFluidOutput;
import astral_mekanism.recipes.recipe.MekanicalTransformRecipe;
import mekanism.api.recipes.ingredients.FluidStackIngredient;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.fluids.FluidStack;

public class MekanicalTransformRecipeSerializer<RECIPE extends MekanicalTransformRecipe>
        implements RecipeSerializer<RECIPE> {

    private static final MapCodec<ItemFluidOutput> OUTPUT_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ItemStack.CODEC.optionalFieldOf("outputItem", ItemStack.EMPTY).forGetter(ItemFluidOutput::item),
            FluidStack.CODEC.optionalFieldOf("outputFluid", FluidStack.EMPTY).forGetter(ItemFluidOutput::fluid)
    ).apply(instance, ItemFluidOutput::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, ItemFluidOutput> OUTPUT_STREAM_CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_STREAM_CODEC, ItemFluidOutput::item,
            FluidStack.OPTIONAL_STREAM_CODEC, ItemFluidOutput::fluid,
            ItemFluidOutput::new);

    private final MapCodec<RECIPE> codec;
    private final StreamCodec<RegistryFriendlyByteBuf, RECIPE> streamCodec;

    public MekanicalTransformRecipeSerializer(IFactory<RECIPE> factory) {
        codec = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ItemStackIngredient.CODEC.fieldOf("itemInputA").forGetter(MekanicalTransformRecipe::getInputItemA),
                ItemStackIngredient.CODEC.fieldOf("itemInputB").forGetter(MekanicalTransformRecipe::getInputItemB),
                ItemStackIngredient.CODEC.fieldOf("itemInputC").forGetter(MekanicalTransformRecipe::getInputItemC),
                FluidStackIngredient.CODEC.fieldOf("fluidInputA").forGetter(MekanicalTransformRecipe::getInputFluidA),
                FluidStackIngredient.CODEC.fieldOf("fluidInputB").forGetter(MekanicalTransformRecipe::getInputFluidB),
                OUTPUT_CODEC.forGetter(MekanicalTransformRecipe::getOutput),
                Codec.BOOL.fieldOf("itemAIsCatalyst").forGetter(MekanicalTransformRecipe::isItemACatalyst),
                Codec.BOOL.fieldOf("itemBIsCatalyst").forGetter(MekanicalTransformRecipe::isItemBCatalyst),
                Codec.BOOL.fieldOf("itemCIsCatalyst").forGetter(MekanicalTransformRecipe::isItemCCatalyst),
                Codec.BOOL.fieldOf("fluidAIsCatalyst").forGetter(MekanicalTransformRecipe::isFluidACatalyst),
                Codec.BOOL.fieldOf("fluidBIsCatalyst").forGetter(MekanicalTransformRecipe::isFluidBCatalyst)
        ).apply(instance, factory::create));
        streamCodec = StreamCodec.of((buffer, recipe) -> {
            ItemStackIngredient.STREAM_CODEC.encode(buffer, recipe.getInputItemA());
            ItemStackIngredient.STREAM_CODEC.encode(buffer, recipe.getInputItemB());
            ItemStackIngredient.STREAM_CODEC.encode(buffer, recipe.getInputItemC());
            FluidStackIngredient.STREAM_CODEC.encode(buffer, recipe.getInputFluidA());
            FluidStackIngredient.STREAM_CODEC.encode(buffer, recipe.getInputFluidB());
            OUTPUT_STREAM_CODEC.encode(buffer, recipe.getOutput());
            buffer.writeBoolean(recipe.isItemACatalyst());
            buffer.writeBoolean(recipe.isItemBCatalyst());
            buffer.writeBoolean(recipe.isItemCCatalyst());
            buffer.writeBoolean(recipe.isFluidACatalyst());
            buffer.writeBoolean(recipe.isFluidBCatalyst());
        }, buffer -> factory.create(
                ItemStackIngredient.STREAM_CODEC.decode(buffer),
                ItemStackIngredient.STREAM_CODEC.decode(buffer),
                ItemStackIngredient.STREAM_CODEC.decode(buffer),
                FluidStackIngredient.STREAM_CODEC.decode(buffer),
                FluidStackIngredient.STREAM_CODEC.decode(buffer),
                OUTPUT_STREAM_CODEC.decode(buffer),
                buffer.readBoolean(), buffer.readBoolean(), buffer.readBoolean(),
                buffer.readBoolean(), buffer.readBoolean()));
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
    public interface IFactory<RECIPE extends MekanicalTransformRecipe> {
        RECIPE create(ItemStackIngredient inputItemA, ItemStackIngredient inputItemB, ItemStackIngredient inputItemC,
                FluidStackIngredient inputFluidA, FluidStackIngredient inputFluidB, ItemFluidOutput output,
                boolean itemACatalyst, boolean itemBCatalyst, boolean itemCCatalyst,
                boolean fluidACatalyst, boolean fluidBCatalyst);
    }
}
