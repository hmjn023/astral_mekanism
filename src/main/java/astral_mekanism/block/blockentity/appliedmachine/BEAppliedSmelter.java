package astral_mekanism.block.blockentity.appliedmachine;

import org.jetbrains.annotations.NotNull;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.MEStorage;
import astral_mekanism.block.blockentity.appliedmachine.prefab.BEAppliedEnergizedMachine;
import astral_mekanism.block.blockentity.interf.applied.IAppliedSingleToSingleMachine;
import astral_mekanism.item.recipecard.ItemIngredientCardItem;
import astral_mekanism.registries.AMEInfuseTypes;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import mekanism.api.IContentsListener;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.api.chemical.IChemicalTank;
import mekanism.common.CommonWorldTickHandler;
import mekanism.common.capabilities.holder.chemical.ChemicalTankHelper;
import mekanism.common.capabilities.holder.chemical.IChemicalTankHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.config.MekanismConfig;
import mekanism.common.inventory.slot.BasicInventorySlot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class BEAppliedSmelter extends BEAppliedEnergizedMachine implements IAppliedSingleToSingleMachine {

    private AEItemKey inputKey;
    private AEItemKey outputKey;
    private int outputAmount;
    private long xpAmount;
    public final MekanismKey xpKey;

    private BasicInventorySlot cardSlot;
    private IChemicalTank pendingXp;

    public BEAppliedSmelter(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state, forgeEnergy(MekanismConfig.usage.energizedSmelter.get()));
        xpKey = MekanismKey.of(AMEInfuseTypes.XP.asStack(1));
    }

    @NotNull
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = InventorySlotHelper.forSide(this::getDirection);
        builder.addSlot(
                cardSlot = BasicInventorySlot.at(stack -> stack.getItem() instanceof ItemIngredientCardItem, () -> {
                    listener.onContentsChanged();
                    recalculateRecipeInfo();
                }, 64, 53));
        return builder.build();
    }

    @NotNull
    @Override
    public IChemicalTankHolder getInitialChemicalTanks(IContentsListener listener) {
        ChemicalTankHelper builder = ChemicalTankHelper.forSide(this::getDirection);
        builder.addTank(pendingXp = BasicChemicalTank.output(Long.MAX_VALUE, listener));
        return builder.build();
    }

    private void removeRecipeInfo() {
        inputKey = null;
        outputKey = null;
        outputAmount = 0;
        xpAmount = 0;
    }

    @Override
    protected void recalculateRecipeInfo() {
        if (cardSlot.isEmpty()) {
            removeRecipeInfo();
            return;
        }
        ItemStack is = cardSlot.getStack();
        if (is.getItem() instanceof ItemIngredientCardItem cardItem) {
            AEItemKey key = cardItem.getKey(is);
            if (key != null && hasLevel()) {
                ItemStack stack = key.toStack();
                level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack), level)
                        .ifPresentOrElse(holder -> {
                            var recipe = holder.value();
                            ItemStack output = recipe.getResultItem(level.registryAccess());
                            inputKey = key;
                            outputKey = AEItemKey.of(output);
                            outputAmount = output.getCount();
                            xpAmount = (long) (recipe.getExperience() * 100);
                        }, this::removeRecipeInfo);
                return;
            }
        }
        removeRecipeInfo();
        return;
    }

    public AEItemKey getInputKey() {
        return inputKey;
    }

    public AEItemKey getOutputKey() {
        return outputKey;
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdate = super.onUpdateServer();
        MEStorage storage = getMeStorage();
        if (CommonWorldTickHandler.flushTagAndRecipeCaches) {
            recalculateRecipeInfo();
        }
        setActive(canFunction() && storage != null && smelt(storage));
        return sendUpdate;
    }

    private boolean smelt(MEStorage storage) {
        IActionSource source = IActionSource.ofMachine(this);
        flushChemicalOutput(storage, pendingXp, source);
        if (inputKey == null || outputKey == null || outputAmount <= 0 || !pendingXp.isEmpty()) {
            return false;
        }

        long operations = getSupportableOperations(storage, source);
        operations = Math.min(operations, storage.extract(inputKey, Long.MAX_VALUE, Actionable.SIMULATE, source));
        operations = Math.min(operations,
                storage.insert(outputKey, Long.MAX_VALUE, Actionable.SIMULATE, source) / outputAmount);
        if (xpAmount > 0) {
            operations = Math.min(operations,
                    storage.insert(xpKey, Long.MAX_VALUE, Actionable.SIMULATE, source) / xpAmount);
        }
        if (operations == 0) {
            return false;
        }

        storage.extract(inputKey, operations, Actionable.MODULATE, source);
        storage.insert(outputKey, operations * outputAmount, Actionable.MODULATE, source);
        consumeEnergy(storage, source, operations);
        if (xpAmount > 0) {
            pendingXp.setStack(xpKey.withAmount(operations * xpAmount));
            flushChemicalOutput(storage, pendingXp, source);
        }
        return true;
    }

}
