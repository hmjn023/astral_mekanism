package ame_the_valine;

import java.util.function.BiPredicate;

import com.mojang.serialization.codecs.RecordCodecBuilder;

import mekanism.api.SerializerHelper;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.MekanismRecipe;
import mekanism.api.recipes.ingredients.ChemicalStackIngredient;
import mekanism.api.recipes.vanilla_input.BiChemicalRecipeInput;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.recipe.lookup.cache.EitherSideInputRecipeCache;
import mekanism.common.recipe.lookup.cache.type.ChemicalInputCache;
import mekanism.common.recipe.serializer.MekanismRecipeSerializer;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

public final class ValineRecipe extends MekanismRecipe<BiChemicalRecipeInput>
        implements BiPredicate<ChemicalStack, ChemicalStack> {
    private final ChemicalStackIngredient leftInput;
    private final ChemicalStackIngredient rightInput;
    private final long energy;
    private final ChemicalStack leftOutput;
    private final ChemicalStack rightOutput;

    private ValineRecipe(ChemicalStackIngredient leftInput, ChemicalStackIngredient rightInput, long energy,
            ChemicalStack leftOutput, ChemicalStack rightOutput) {
        this.leftInput = leftInput;
        this.rightInput = rightInput;
        this.energy = energy;
        this.leftOutput = leftOutput;
        this.rightOutput = rightOutput;
    }

    static RecipeSerializer<ValineRecipe> serializer() {
        return new MekanismRecipeSerializer<>(RecordCodecBuilder.mapCodec(instance -> instance.group(
                ChemicalStackIngredient.CODEC.fieldOf("leftInput").forGetter(ValineRecipe::leftInput),
                ChemicalStackIngredient.CODEC.fieldOf("rightInput").forGetter(ValineRecipe::rightInput),
                SerializerHelper.POSITIVE_LONG_CODEC.fieldOf("energy_generation").forGetter(ValineRecipe::energy),
                ChemicalStack.CODEC.fieldOf("leftGasOutput").forGetter(ValineRecipe::leftOutput),
                ChemicalStack.CODEC.fieldOf("rightGasOutput").forGetter(ValineRecipe::rightOutput)
        ).apply(instance, ValineRecipe::new)), StreamCodec.composite(
                ChemicalStackIngredient.STREAM_CODEC, ValineRecipe::leftInput,
                ChemicalStackIngredient.STREAM_CODEC, ValineRecipe::rightInput,
                ByteBufCodecs.VAR_LONG, ValineRecipe::energy,
                ChemicalStack.STREAM_CODEC, ValineRecipe::leftOutput,
                ChemicalStack.STREAM_CODEC, ValineRecipe::rightOutput,
                ValineRecipe::new));
    }

    public ChemicalStackIngredient leftInput() {
        return leftInput;
    }

    public ChemicalStackIngredient rightInput() {
        return rightInput;
    }

    public long energy() {
        return energy;
    }

    public ChemicalStack leftOutput() {
        return leftOutput.copy();
    }

    public ChemicalStack rightOutput() {
        return rightOutput.copy();
    }

    @Override
    public boolean test(ChemicalStack first, ChemicalStack second) {
        return leftInput.test(first) && rightInput.test(second) || leftInput.test(second) && rightInput.test(first);
    }

    @Override
    public boolean matches(BiChemicalRecipeInput input, Level level) {
        return test(input.left(), input.right());
    }

    @Override
    public boolean isIncomplete() {
        return leftInput.hasNoMatchingInstances() || rightInput.hasNoMatchingInstances();
    }

    @Override
    public void logMissingTags() {
        leftInput.logMissingTags();
        rightInput.logMissingTags();
    }

    @Override
    public RecipeSerializer<ValineRecipe> getSerializer() {
        return AMETheValine.SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return AMETheValine.RECIPES.get();
    }

    public static final class InputCache extends EitherSideInputRecipeCache<ChemicalStack, ChemicalStackIngredient,
            ValineRecipe, ChemicalInputCache<ValineRecipe>> {
        InputCache(MekanismRecipeType<?, ValineRecipe, ?> type) {
            super(type, ValineRecipe::leftInput, ValineRecipe::rightInput, new ChemicalInputCache<>());
        }
    }
}
