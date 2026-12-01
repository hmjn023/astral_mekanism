package astral_mekanism.generalrecipe.cachedrecipe;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import org.jetbrains.annotations.Nullable;

import astral_mekanism.generalrecipe.recipe.CropSoilRecipe;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.api.recipes.inputs.IInputHandler;
import mekanism.api.recipes.outputs.IOutputHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;

public class CropSoilCachedRecipe extends GeneralCachedRecipe<CropSoilRecipe> {

    private final IInputHandler<ItemStack> cropHandler;
    private final IInputHandler<ItemStack> soilHandler;
    private final IInputHandler<FluidStack> waterHandler;
    private final HarvestEntriesOutputHandler outputHandler;
    private final BlockEntity greenhouse;

    private FluidStack waterStack = FluidStack.EMPTY;
    @Nullable
    private List<ItemStack> pendingHarvest;

    public CropSoilCachedRecipe(CropSoilRecipe recipe, BooleanSupplier recheckAllErrors,
            IInputHandler<ItemStack> cropHandler, IInputHandler<ItemStack> soilHandler,
            HarvestEntriesOutputHandler outputHandler, IInputHandler<FluidStack> waterHandler, BlockEntity greenhouse) {
        super(recipe, recheckAllErrors);
        this.cropHandler = cropHandler;
        this.soilHandler = soilHandler;
        this.waterHandler = waterHandler;
        this.outputHandler = outputHandler;
        this.greenhouse = greenhouse;
    }

    @Override
    public void calculateOperationsThisTick(OperationTracker tracker) {
        super.calculateOperationsThisTick(tracker);
        if (!tracker.shouldContinueChecking()) {
            return;
        }

        ItemStack cropStack = cropHandler.getRecipeInput(recipe.getCrop());
        ItemStack soilStack = soilHandler.getRecipeInput(recipe.getSoil());
        waterStack = waterHandler.getRecipeInput(recipe.getWater());
        if (cropStack.isEmpty() || soilStack.isEmpty() || waterStack.isEmpty()
                || !(greenhouse.getLevel() instanceof ServerLevel level)) {
            tracker.mismatchedRecipe();
            return;
        }

        cropHandler.calculateOperationsCanSupport(tracker, cropStack);
        soilHandler.calculateOperationsCanSupport(tracker, soilStack);
        waterHandler.calculateOperationsCanSupport(tracker, waterStack);
        if (pendingHarvest == null) {
            pendingHarvest = mergeHarvest(recipe.createHarvest(level, greenhouse, cropStack, soilStack));
        }
        outputHandler.calculateOperationsCanSupport(tracker, pendingHarvest);
    }

    private static List<ItemStack> mergeHarvest(List<ItemStack> harvest) {
        List<ItemStack> merged = new ArrayList<>();
        for (ItemStack output : harvest) {
            ItemStack match = merged.stream().filter(stack -> ItemStack.isSameItemSameComponents(stack, output))
                    .findFirst().orElse(null);
            if (match == null) {
                merged.add(output.copy());
            } else {
                match.setCount((int) Math.min(Integer.MAX_VALUE, (long) match.getCount() + output.getCount()));
            }
        }
        return merged;
    }

    @Override
    protected void finishProcessing(int operations) {
        if (!waterStack.isEmpty() && pendingHarvest != null) {
            waterHandler.use(waterStack, operations);
            outputHandler.handleOutput(pendingHarvest, operations);
        }
    }

    @Override
    protected void resetCache() {
        pendingHarvest = null;
    }

    @Override
    public boolean isInputValid() {
        return recipe.test(cropHandler.getInput(), soilHandler.getInput(), waterHandler.getInput());
    }

    public static class HarvestEntriesOutputHandler implements IOutputHandler<List<ItemStack>> {

        private final RecipeError notEnoughSpaceError;
        private final IInventorySlot[] slots;

        public HarvestEntriesOutputHandler(RecipeError notEnoughSpaceError, IInventorySlot... slots) {
            this.notEnoughSpaceError = notEnoughSpaceError;
            this.slots = slots;
        }

        @Override
        public void handleOutput(List<ItemStack> output, int operations) {
            fitOutput(output, operations, Action.EXECUTE);
        }

        @Override
        public void calculateOperationsCanSupport(OperationTracker tracker, List<ItemStack> output) {
            if (output.isEmpty()) {
                return;
            }
            int low = 0;
            int high = Integer.MAX_VALUE;
            for (ItemStack stack : output) {
                long available = 0;
                for (IInventorySlot slot : slots) {
                    int limit = slot.getLimit(stack);
                    ItemStack probe = stack.copyWithCount(limit);
                    available += limit - slot.insertItem(probe, Action.SIMULATE, AutomationType.INTERNAL).getCount();
                }
                high = (int) Math.min(high, available / stack.getCount());
            }
            // Multiple output types may compete for previously empty slots.
            while (low < high) {
                int operations = low + (int) (((long) high - low + 1) / 2);
                if (fitOutput(output, operations, Action.SIMULATE)) {
                    low = operations;
                } else {
                    high = operations - 1;
                }
            }
            tracker.updateOperations(low);
            if (low == 0) {
                tracker.addError(notEnoughSpaceError);
            }
        }

        private boolean fitOutput(List<ItemStack> output, int operations, Action action) {
            boolean[] assignedSlots = new boolean[slots.length];
            for (ItemStack stack : output) {
                long remaining = (long) stack.getCount() * operations;
                remaining = insertOutput(stack, remaining, assignedSlots, false, action);
                remaining = insertOutput(stack, remaining, assignedSlots, true, action);
                if (remaining > 0) {
                    return false;
                }
            }
            return true;
        }

        private long insertOutput(ItemStack stack, long remaining, boolean[] assignedSlots, boolean empty, Action action) {
            for (int index = 0; index < slots.length && remaining > 0; index++) {
                IInventorySlot slot = slots[index];
                if (assignedSlots[index] || slot.isEmpty() != empty) {
                    continue;
                }
                int amount = (int) Math.min(remaining, slot.getLimit(stack));
                if (amount == 0) {
                    continue;
                }
                ItemStack remainder = slot.insertItem(stack.copyWithCount(amount), action, AutomationType.INTERNAL);
                if (remainder.getCount() < amount) {
                    assignedSlots[index] = true;
                    remaining -= amount - remainder.getCount();
                }
            }
            return remaining;
        }
    }
}
