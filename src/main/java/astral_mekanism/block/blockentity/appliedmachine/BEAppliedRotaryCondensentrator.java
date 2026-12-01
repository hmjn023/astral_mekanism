package astral_mekanism.block.blockentity.appliedmachine;

import org.jetbrains.annotations.NotNull;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEKey;
import appeng.api.storage.MEStorage;
import astral_mekanism.block.blockentity.appliedmachine.prefab.BEAppliedEnergizedMachine;
import astral_mekanism.block.blockentity.interf.applied.IAppliedSingleToSingleMachine;
import astral_mekanism.item.recipecard.ChemicalIngredientCardItem;
import astral_mekanism.item.recipecard.FluidIngredientCardItem;
import astral_mekanism.util.AMEKeyUtils;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import mekanism.api.IContentsListener;
import mekanism.api.chemical.ChemicalStack;
import net.minecraft.core.Holder;
import mekanism.common.CommonWorldTickHandler;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.config.MekanismConfig;
import mekanism.common.inventory.slot.BasicInventorySlot;
import mekanism.common.recipe.MekanismRecipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

public class BEAppliedRotaryCondensentrator extends BEAppliedEnergizedMachine implements IAppliedSingleToSingleMachine {

    private BasicInventorySlot cardSlot;
    private AEKey inputKey;
    private AEKey outputKey;
    private long inputAmount;
    private long outputAmount;

    public BEAppliedRotaryCondensentrator(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state, forgeEnergy(MekanismConfig.usage.rotaryCondensentrator.get()));
    }

    @NotNull
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = InventorySlotHelper.forSide(this::getDirection);
        builder.addSlot(
                cardSlot = BasicInventorySlot.at(stack -> {
                    Item item = stack.getItem();
                    return item instanceof FluidIngredientCardItem || item instanceof ChemicalIngredientCardItem;
                }, () -> {
                    listener.onContentsChanged();
                    recalculateRecipeInfo();
                }, 64, 53));
        return builder.build();
    }

    private void removeRecipeInfo() {
        inputKey = null;
        outputKey = null;
        inputAmount = 0;
        outputAmount = 0;
    }

    @Override
    protected void recalculateRecipeInfo() {
        if (cardSlot.isEmpty()) {
            removeRecipeInfo();
            return;
        }
        ItemStack is = cardSlot.getStack();
        if (is.getItem() instanceof ChemicalIngredientCardItem gasCard) {
            MekanismKey key = gasCard.getKey(is);
            if (key != null && hasLevel()) {
                ChemicalStack gasStack = AMEKeyUtils.getGas(key);
                gasStack.setAmount(Long.MAX_VALUE);
                level.getRecipeManager().getAllRecipesFor(MekanismRecipeType.ROTARY.get())
                        .stream().map(RecipeHolder::value).filter(r -> r.test(gasStack)).findFirst().ifPresentOrElse(recipe -> {
                            inputKey = key;
                            FluidStack fluidStack = recipe.getFluidOutput(gasStack);
                            outputKey = AEFluidKey.of(fluidStack);
                            inputAmount = recipe.getChemicalInput().getNeededAmount(gasStack);
                            outputAmount = fluidStack.getAmount();
                        }, this::removeRecipeInfo);
                return;
            }
        } else if (is.getItem() instanceof FluidIngredientCardItem fluidCard) {
            AEFluidKey key = fluidCard.getKey(is);
            if (key != null && hasLevel()) {
                FluidStack fluidStack = key.toStack(0x7fffffff);
                level.getRecipeManager().getAllRecipesFor(MekanismRecipeType.ROTARY.get())
                        .stream().map(RecipeHolder::value).filter(r -> r.test(fluidStack)).findFirst().ifPresentOrElse(
                                recipe -> {
                                    inputKey = key;
                                    ChemicalStack gasStack = recipe.getChemicalOutput(fluidStack);
                                    outputKey = MekanismKey.of(gasStack);
                                    inputAmount = recipe.getFluidInput().getNeededAmount(fluidStack);
                                    outputAmount = gasStack.getAmount();
                                }, this::removeRecipeInfo);
                return;
            }
        }
        removeRecipeInfo();
        return;
    }

    protected boolean onUpdateServer() {
        boolean sendUpdate = super.onUpdateServer();
        if (CommonWorldTickHandler.flushTagAndRecipeCaches) {
            recalculateRecipeInfo();
        }
        MEStorage storage = getMeStorage();
        if (canFunction() && inputKey != null && storage != null) {
            IActionSource source = IActionSource.ofMachine(this);
            long operations = Math.min(
                    storage.extract(inputKey, Long.MAX_VALUE, Actionable.SIMULATE, source) / inputAmount,
                    storage.insert(outputKey, Long.MAX_VALUE, Actionable.SIMULATE, source) / outputAmount);
            operations = Math.min(operations, getSupportableOperations(storage, source));
            if (operations > 0) {
                storage.extract(inputKey, operations * inputAmount, Actionable.MODULATE, source);
                storage.insert(outputKey, operations * outputAmount, Actionable.MODULATE, source);
                consumeEnergy(storage, source, operations);
                setActive(true);
                return sendUpdate;
            }
        }
        setActive(false);
        return sendUpdate;
    }

    public AEKey getInputKey() {
        return inputKey;
    }

    public AEKey getOutputKey() {
        return outputKey;
    }

}
