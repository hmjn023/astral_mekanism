package astral_mekanism.block.blockentity.elements.aekey;

import java.util.function.LongSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.storage.MEStorage;
import astral_mekanism.longRecipe.LongOperationTracker;
import astral_mekanism.longRecipe.handler.ILongInputHandler;
import astral_mekanism.longRecipe.handler.ILongOutputHandler;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import mekanism.api.IContentsListener;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.math.MathUtils;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.api.recipes.ingredients.InputIngredient;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.chemical.SyncableChemicalStack;

public class MekanismKeySlot extends AEKeySlot<MekanismKey> {

    public MekanismKeySlot(Supplier<MEStorage> storageSupplier, Predicate<? super MekanismKey> keyPredicate,
            IContentsListener listener, int slotIndex) {
        super(storageSupplier, keyPredicate, listener, MekanismKey::fromTag, MekanismKey::toTag,
                key -> key instanceof MekanismKey chemicalKey ? chemicalKey : null, slotIndex);
    }

    public MekanismKeySlot(Supplier<MEStorage> storageSupplier, IContentsListener listener, int slotIndex) {
        this(storageSupplier, alwaysTrue, listener, slotIndex);
    }

    public ILongInputHandler<ChemicalStack> getChemicalInputHandler(LongSupplier reservedAmount,
            @Nullable IActionSource actionSource, RecipeError notEnoughError) {
        return new ILongInputHandler<>() {
            @Override
            public ChemicalStack getInput() {
                return getChemicalStack();
            }

            @Override
            public ChemicalStack getRecipeInput(InputIngredient<ChemicalStack> ingredient) {
                return ingredient.getMatchingInstance(getInput());
            }

            @Override
            public void use(ChemicalStack recipeInput, long operations) {
                MEStorage storage = storageSupplier.get();
                if (key != null && storage != null && ChemicalStack.isSameChemical(recipeInput, getInput())) {
                    storage.extract(key, MathUtils.multiplyClamped(recipeInput.getAmount(), operations),
                            Actionable.MODULATE, actionSource);
                }
            }

            @Override
            public void calculateOperationsCanSupport(LongOperationTracker tracker, ChemicalStack recipeInput,
                    int usageMultiplier) {
                if (recipeInput.isEmpty() || !ChemicalStack.isSameChemical(recipeInput, getInput())) {
                    tracker.mismatchedRecipe();
                    return;
                }
                long required = MathUtils.multiplyClamped(recipeInput.getAmount(), usageMultiplier);
                long available = Math.max(0, getAmount() - Math.max(0, reservedAmount.getAsLong()));
                if (required > 0) {
                    tracker.updateOperations(available / required);
                    if (available < required) {
                        tracker.addError(notEnoughError);
                    }
                }
            }
        };
    }

    public ILongOutputHandler<ChemicalStack> getChemicalOutputHandler(LongSupplier maxStoredAmount,
            @Nullable IActionSource actionSource, RecipeError notEnoughSpaceError) {
        return new ILongOutputHandler<>() {
            @Override
            public void handleOutput(ChemicalStack output, long operations) {
                if (!output.isEmpty()) {
                    MekanismKey outputKey = MekanismKey.of(output);
                    MEStorage storage = storageSupplier.get();
                    if (outputKey.equals(key) && storage != null) {
                        storage.insert(outputKey, MathUtils.multiplyClamped(output.getAmount(), operations),
                                Actionable.MODULATE, actionSource);
                    }
                }
            }

            @Override
            public void calculateOperationsCanSupport(LongOperationTracker tracker, ChemicalStack output) {
                if (output.isEmpty()) {
                    return;
                }
                MekanismKey outputKey = MekanismKey.of(output);
                if (key == null && accept(outputKey)) {
                    setKey(outputKey);
                }
                MEStorage storage = storageSupplier.get();
                long limit = Math.max(0, maxStoredAmount.getAsLong()) - getAmount();
                long insertable = outputKey.equals(key) && storage != null && limit > 0
                        ? storage.insert(outputKey, limit, Actionable.SIMULATE, actionSource)
                        : 0;
                tracker.updateOperations(insertable / output.getAmount());
                if (insertable < output.getAmount()) {
                    tracker.addError(notEnoughSpaceError);
                }
            }
        };
    }

    private ChemicalStack getChemicalStack() {
        return key == null ? ChemicalStack.EMPTY : key.getStack();
    }

    @Override
    public void trackContainer(MekanismContainer container) {
        container.track(SyncableChemicalStack.create(this::getChemicalStack,
                stack -> setKey(stack.isEmpty() ? null : MekanismKey.of(stack))));
    }
}
