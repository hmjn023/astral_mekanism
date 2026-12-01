package astral_mekanism.recipes.output;

import java.util.Objects;

import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.annotations.NothingNullByDefault;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.math.MathUtils;
import mekanism.api.recipes.cache.CachedRecipe;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.api.recipes.outputs.IOutputHandler;
import mekanism.common.capabilities.fluid.BasicFluidTank;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

@NothingNullByDefault
public class AMOutputHelper {
    public static IOutputHandler<DoubleItemOutput> getOutputHandler(IInventorySlot slotA,
            RecipeError errorA, IInventorySlot slotB,
            RecipeError errorB) {
        Objects.requireNonNull(slotA);
        Objects.requireNonNull(slotB);
        Objects.requireNonNull(errorA);
        Objects.requireNonNull(errorB);
        return new IOutputHandler<DoubleItemOutput>() {
            @Override
            public void handleOutput(DoubleItemOutput output, int operations) {
                AMOutputHelper.handleOutput(slotA, output.itemA(), operations);
                AMOutputHelper.handleOutput(slotB, output.itemB(), operations);
            };

            @Override
            public void calculateOperationsCanSupport(OperationTracker arg0, DoubleItemOutput arg1) {
                AMOutputHelper.calculateOperationsCanSupport(arg0, errorA, slotA, arg1.itemA());
                AMOutputHelper.calculateOperationsCanSupport(arg0, errorB, slotB, arg1.itemB());
            };
        };
    }

    public static IOutputHandler<TripleItemOutput> getOutputhandler(
            IInventorySlot slotA, RecipeError errorA,
            IInventorySlot slotB, RecipeError errorB,
            IInventorySlot slotC, RecipeError errorC) {
        return new IOutputHandler<TripleItemOutput>() {

            @Override
            public void calculateOperationsCanSupport(OperationTracker tracker, TripleItemOutput output) {
                AMOutputHelper.calculateOperationsCanSupport(tracker, errorA, slotA, output.itemA());
                AMOutputHelper.calculateOperationsCanSupport(tracker, errorB, slotB, output.itemB());
                AMOutputHelper.calculateOperationsCanSupport(tracker, errorC, slotC, output.itemC());
            }

            @Override
            public void handleOutput(TripleItemOutput output, int operations) {
                AMOutputHelper.handleOutput(slotA, output.itemA(), operations);
                AMOutputHelper.handleOutput(slotB, output.itemB(), operations);
                AMOutputHelper.handleOutput(slotC, output.itemC(), operations);
            }

        };
    }

    public static IOutputHandler<ItemFluidOutput> getOutputHandler(
            IInventorySlot slot, RecipeError errorA,
            BasicFluidTank tank, RecipeError errorB) {
        return new IOutputHandler<ItemFluidOutput>() {

            @Override
            public void calculateOperationsCanSupport(OperationTracker tracker, ItemFluidOutput output) {
                AMOutputHelper.calculateOperationsCanSupport(tracker, errorA, slot, output.item());
                AMOutputHelper.calculateOperationsCanSupport(tracker, errorB, tank, output.fluid());
            }

            @Override
            public void handleOutput(ItemFluidOutput output, int operations) {
                AMOutputHelper.handleOutput(slot, output.item(), operations);
                AMOutputHelper.handleOutput(tank, output.fluid(), operations);
            }

        };
    }

    public static IOutputHandler<ChemicalStack> getOutputHandler(IChemicalTank tank,
            RecipeError notEnoughSpaceError) {
        return new IOutputHandler<ChemicalStack>() {
            @Override
            public void handleOutput(ChemicalStack toOutput, int operations) {
                AMOutputHelper.handleOutput(tank, toOutput, operations);
            }

            @Override
            public void calculateOperationsCanSupport(OperationTracker tracker, ChemicalStack toOutput) {
                AMOutputHelper.calculateOperationsCanSupport(tracker, notEnoughSpaceError, tank, toOutput);
            }
        };
    }

    public static IOutputHandler<ItemInfuseOutput> getOutputHandler(IInventorySlot slot, RecipeError notEnoughItemSpace,
            IChemicalTank tank, RecipeError notEnoughInfusionSpace) {
        return new IOutputHandler<ItemInfuseOutput>() {

            @Override
            public void handleOutput(ItemInfuseOutput toOutput, int operations) {
                AMOutputHelper.handleOutput(slot, toOutput.itemStack(), operations);
                AMOutputHelper.handleOutput(tank, toOutput.infusionStack(), operations);
            }

            @Override
            public void calculateOperationsCanSupport(OperationTracker tracker, ItemInfuseOutput toOutput) {
                AMOutputHelper.calculateOperationsCanSupport(tracker, notEnoughInfusionSpace, tank,
                        toOutput.infusionStack());
                AMOutputHelper.calculateOperationsCanSupport(tracker, notEnoughItemSpace, slot, toOutput.itemStack());
            }

        };
    }

    private static void handleOutput(IInventorySlot inventorySlot, ItemStack toOutput, int operations) {
        if (operations != 0 && !toOutput.isEmpty()) {
            ItemStack output = toOutput.copy();
            if (operations > 1) {
                output.setCount(output.getCount() * operations);
            }

            inventorySlot.insertItem(output, Action.EXECUTE, AutomationType.INTERNAL);
        }
    }

    private static void handleOutput(IExtendedFluidTank fluidTank, FluidStack toOutput, int operations) {
        if (operations == 0) {
            // This should not happen
            return;
        }
        fluidTank.insert(toOutput.copyWithAmount(toOutput.getAmount() * operations), Action.EXECUTE,
                AutomationType.INTERNAL);
    }

    private static void handleOutput(IChemicalTank tank, ChemicalStack toOutput,
            int operations) {
        if (operations == 0) {
            // This should not happen
            return;
        }
        ChemicalStack output = toOutput.copyWithAmount(toOutput.getAmount() * operations);
        tank.insert(output, Action.EXECUTE, AutomationType.INTERNAL);
    }

    private static void calculateOperationsCanSupport(CachedRecipe.OperationTracker tracker,
            RecipeError notEnoughSpace, IInventorySlot slot, ItemStack toOutput) {
        if (!toOutput.isEmpty()) {
            ItemStack output = toOutput.copyWithCount(slot.getLimit(toOutput));
            ItemStack remainder = slot.insertItem(output, Action.SIMULATE, AutomationType.INTERNAL);
            int amountUsed = output.getCount() - remainder.getCount();
            int operations = amountUsed / toOutput.getCount();
            tracker.updateOperations(operations);
            if (operations == 0) {
                if (amountUsed == 0 && slot.getLimit(slot.getStack()) - slot.getCount() > 0) {
                    tracker.addError(RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT);
                } else {
                    tracker.addError(notEnoughSpace);
                }
            }
        }

    }

    private static void calculateOperationsCanSupport(OperationTracker tracker, RecipeError notEnoughSpace,
            IExtendedFluidTank tank, FluidStack toOutput) {
        if (!toOutput.isEmpty()) {
            FluidStack maxOutput = toOutput.copyWithAmount(Integer.MAX_VALUE);
            FluidStack remainder = tank.insert(maxOutput, Action.SIMULATE, AutomationType.INTERNAL);
            int amountUsed = maxOutput.getAmount() - remainder.getAmount();
            int operations = amountUsed / toOutput.getAmount();
            tracker.updateOperations(operations);
            if (operations == 0) {
                if (amountUsed == 0 && tank.getNeeded() > 0) {
                    tracker.addError(RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT);
                } else {
                    tracker.addError(notEnoughSpace);
                }
            }
        }
    }

    static void calculateOperationsCanSupport(OperationTracker tracker,
            RecipeError notEnoughSpace, IChemicalTank tank,
            ChemicalStack toOutput) {
        // If our output is empty, we have nothing to add, so we treat it as being able
        // to fit all
        if (!toOutput.isEmpty()) {
            // Copy the stack and make it be max size
            ChemicalStack maxOutput = toOutput.copyWithAmount(Long.MAX_VALUE);
            // Divide the amount we can actually use by the amount one output operation is
            // equal to, capping it at the max we were told about
            ChemicalStack remainder = tank.insert(maxOutput, Action.SIMULATE, AutomationType.INTERNAL);
            long amountUsed = maxOutput.getAmount() - remainder.getAmount();
            // Divide the amount we can actually use by the amount one output operation is
            // equal to, capping it at the max we were told about
            int operations = MathUtils.clampToInt(amountUsed / toOutput.getAmount());
            tracker.updateOperations(operations);
            if (operations == 0) {
                if (amountUsed == 0 && tank.getNeeded() > 0) {
                    tracker.addError(RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT);
                } else {
                    tracker.addError(notEnoughSpace);
                }
            }
        }
    }

}
