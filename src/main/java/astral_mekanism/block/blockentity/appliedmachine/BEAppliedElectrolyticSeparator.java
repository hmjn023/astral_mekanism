package astral_mekanism.block.blockentity.appliedmachine;

import org.jetbrains.annotations.NotNull;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEKey;
import appeng.api.storage.MEStorage;
import astral_mekanism.block.blockentity.appliedmachine.prefab.BEAppliedEnergizedMachine;
import astral_mekanism.item.recipecard.FluidIngredientCardItem;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import mekanism.api.IContentsListener;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.math.MathUtils;
import mekanism.api.recipes.ElectrolysisRecipe.ElectrolysisRecipeOutput;
import mekanism.common.CommonWorldTickHandler;
import mekanism.common.capabilities.holder.chemical.ChemicalTankHelper;
import mekanism.common.capabilities.holder.chemical.IChemicalTankHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.slot.BasicInventorySlot;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.util.ChemicalUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

public class BEAppliedElectrolyticSeparator extends BEAppliedEnergizedMachine {
    private BasicInventorySlot cardSlot;
    private IChemicalTank firstPendingOutput;
    private IChemicalTank secondPendingOutput;
    private AEFluidKey inputKey;
    private MekanismKey firstOutputKey;
    private MekanismKey secondOutputKey;
    private long inputAmount;
    private long firstOutputAmount;
    private long secondOutputAmount;

    public BEAppliedElectrolyticSeparator(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state, forgeEnergy(MathUtils.multiplyClamped(ChemicalUtil.hydrogenEnergyDensity(), 2)));
    }

    @NotNull
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = InventorySlotHelper.forSide(this::getDirection);
        builder.addSlot(
                cardSlot = BasicInventorySlot.at(stack -> stack.getItem() instanceof FluidIngredientCardItem, () -> {
                    listener.onContentsChanged();
                    recalculateRecipeInfo();
                }, 64, 53));
        return builder.build();
    }

    @NotNull
    @Override
    public IChemicalTankHolder getInitialChemicalTanks(IContentsListener listener) {
        ChemicalTankHelper builder = ChemicalTankHelper.forSide(this::getDirection);
        builder.addTank(firstPendingOutput = BasicChemicalTank.output(Long.MAX_VALUE, listener));
        builder.addTank(secondPendingOutput = BasicChemicalTank.output(Long.MAX_VALUE, listener));
        return builder.build();
    }

    private void removeRecipeInfo() {
        inputKey = null;
        firstOutputKey = null;
        secondOutputKey = null;
        inputAmount = 0;
        firstOutputAmount = 0;
        secondOutputAmount = 0;
    }

    @Override
    protected void recalculateRecipeInfo() {
        if (cardSlot.isEmpty()) {
            removeRecipeInfo();
            return;
        }
        ItemStack is = cardSlot.getStack();
        if (is.getItem() instanceof FluidIngredientCardItem fluidCard) {
            AEFluidKey key = fluidCard.getKey(is);
            if (key != null && hasLevel()) {
                FluidStack fluidStack = key.toStack(0x7fffffff);
                level.getRecipeManager().getAllRecipesFor(MekanismRecipeType.SEPARATING.get())
                        .stream().map(RecipeHolder::value).filter(r -> r.test(fluidStack)).findFirst()
                        .ifPresentOrElse(r -> {
                            inputKey = key;
                            inputAmount = r.getInput().getNeededAmount(fluidStack);
                            ElectrolysisRecipeOutput output = r.getOutput(fluidStack);
                            firstOutputKey = MekanismKey.of(output.left());
                            secondOutputKey = MekanismKey.of(output.right());
                            firstOutputAmount = output.left().getAmount();
                            secondOutputAmount = output.right().getAmount();
                        }, this::removeRecipeInfo);
                return;
            }
        }
        removeRecipeInfo();
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdate = super.onUpdateServer();
        if (CommonWorldTickHandler.flushTagAndRecipeCaches) {
            recalculateRecipeInfo();
        }
        MEStorage storage = getMeStorage();
        setActive(canFunction() && storage != null && processRecipe(storage));
        return sendUpdate;
    }

    private boolean processRecipe(MEStorage storage) {
        IActionSource source = IActionSource.ofMachine(this);
        flushChemicalOutput(storage, firstPendingOutput, source);
        flushChemicalOutput(storage, secondPendingOutput, source);
        if (inputKey == null || !firstPendingOutput.isEmpty() || !secondPendingOutput.isEmpty()) {
            return false;
        }

        long operations = Math.min(
                storage.insert(firstOutputKey, Long.MAX_VALUE, Actionable.SIMULATE, source) / firstOutputAmount,
                storage.insert(secondOutputKey, Long.MAX_VALUE, Actionable.SIMULATE, source) / secondOutputAmount);
        operations = Math.min(operations,
                storage.extract(inputKey, Long.MAX_VALUE, Actionable.SIMULATE, source) / inputAmount);
        operations = Math.min(operations, getSupportableOperations(storage, source));
        if (operations == 0) {
            return false;
        }

        storage.extract(inputKey, operations * inputAmount, Actionable.MODULATE, source);
        consumeEnergy(storage, source, operations);
        // Both simulations can count the same free space. Save both products before attempting to export.
        firstPendingOutput.setStack(firstOutputKey.withAmount(operations * firstOutputAmount));
        secondPendingOutput.setStack(secondOutputKey.withAmount(operations * secondOutputAmount));
        flushChemicalOutput(storage, firstPendingOutput, source);
        flushChemicalOutput(storage, secondPendingOutput, source);
        return true;
    }

    public AEKey getInputKey() {
        return inputKey;
    }

    public AEKey getFirstOutputKey() {
        return firstOutputKey;
    }

    public AEKey getSecondOutputKey() {
        return secondOutputKey;
    }

}
