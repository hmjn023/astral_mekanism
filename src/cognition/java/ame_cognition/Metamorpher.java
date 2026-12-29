package ame_cognition;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.cyanogen.cognition.recipe.MolecularMetamorpherRecipe;
import com.cyanogen.cognition.registries.RegisterFluids;
import com.cyanogen.cognition.registries.RegisterItems;
import com.cyanogen.cognition.registries.RegisterRecipes;
import com.cyanogen.cognition.utils.EnchantmentUtils;
import com.jerry.mekextras.api.ExtraUpgrade;

import ame_cognition.AMECognition.Tier;
import astral_mekanism.block.blockentity.base.BlockEntityProgressMachine;
import astral_mekanism.block.blockentity.elements.ExtendedComponentEjector;
import astral_mekanism.generalrecipe.GeneralRecipeType;
import astral_mekanism.generalrecipe.cachedrecipe.GeneralCachedRecipe;
import astral_mekanism.generalrecipe.cachedrecipe.ICachedRecipe;
import astral_mekanism.generalrecipe.lookup.cache.recipe.SingleInputGeneralRecipeCache.GeneralSingleItem;
import astral_mekanism.integration.AMEEmpowered;
import astral_mekanism.util.AMESideConfig;
import mekanism.api.Action;
import mekanism.api.IContentsListener;
import mekanism.api.Upgrade;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.math.MathUtils;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess;
import mekanism.api.recipes.outputs.IOutputHandler;
import mekanism.api.recipes.outputs.OutputHelper;
import mekanism.common.capabilities.fluid.BasicFluidTank;
import mekanism.common.capabilities.fluid.VariableCapacityFluidTank;
import mekanism.common.capabilities.holder.fluid.FluidTankHelper;
import mekanism.common.capabilities.holder.fluid.IFluidTankHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.InventorySlotInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class Metamorpher extends BlockEntityProgressMachine<MolecularMetamorpherRecipe> {
    private static final List<RecipeError> ERRORS = List.of(RecipeError.NOT_ENOUGH_INPUT,
            RecipeError.NOT_ENOUGH_SECONDARY_INPUT, RecipeError.NOT_ENOUGH_OUTPUT_SPACE, RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT);
    public static final int COGNITIUM_PER_XP = 20;
    private static final GeneralRecipeType<RecipeInput, MolecularMetamorpherRecipe, GeneralSingleItem<MolecularMetamorpherRecipe>>
            RECIPES = new GeneralRecipeType<>(RegisterRecipes.MOLECULAR_METAMORPHER_TYPE.get(),
                    RegisterRecipes.MOLECULAR_METAMORPHER_TYPE.getId(),
                    type -> new GeneralSingleItem<>(type, recipe -> IngredientCreatorAccess.item().from(recipe.ingredient1),
                            (stack, recipe) -> recipe.ingredient1.test(stack))) {
                @Override
                protected boolean isNotRecipeIncomplete(MolecularMetamorpherRecipe recipe) {
                    return isValidRecipe(recipe);
                }
            };

    private final Tier tier;
    private List<IInventorySlot> inputs;
    private List<IInventorySlot> outputs;
    private BasicFluidTank tank;

    Metamorpher(Holder<Block> block, BlockPos pos, BlockState state, Tier tier) {
        super(block, pos, state, ERRORS, 1);
        this.tier = tier;
        baselineMaxOperations = switch (tier) {
            case ESSENTIAL -> 1;
            case ENCHANTED -> 2;
            case ASTRAL -> Integer.MAX_VALUE;
        };
        ConfigInfo itemConfig = configComponent.getConfig(TransmissionType.ITEM);
        itemConfig.addSlotInfo(DataType.INPUT, new InventorySlotInfo(true, false, inputs));
        itemConfig.addSlotInfo(DataType.OUTPUT, new InventorySlotInfo(false, true, outputs));
        itemConfig.addSlotInfo(DataType.INPUT_OUTPUT, new InventorySlotInfo(true, true, getInventorySlots(null)));
        itemConfig.setCanEject(true);
        AMESideConfig.setItemDefaults(itemConfig);
        AMESideConfig.setupInputConfig(configComponent, TransmissionType.FLUID, tank);
        ejectorComponent = new ExtendedComponentEjector(this, () -> Integer.MAX_VALUE)
                .setOutputData(configComponent, TransmissionType.ITEM)
                .setCanInventorySlotEject((slot, type) -> outputs.contains(slot) && type.canOutput());
    }

    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener, IContentsListener recipeListener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        inputs = List.of(input(0, recipeListener, 64, 35), input(1, recipeListener, 46, 53), input(2, recipeListener, 46, 17));
        outputs = List.of(OutputInventorySlot.at(listener, 116, 35), OutputInventorySlot.at(listener, 134, 35),
                OutputInventorySlot.at(listener, 134, 53), OutputInventorySlot.at(listener, 134, 17));
        inputs.forEach(builder::addSlot);
        outputs.forEach(builder::addSlot);
        return builder.build();
    }

    private InputInventorySlot input(int index, IContentsListener listener, int x, int y) {
        return InputInventorySlot.at(stack -> RECIPES.contains(level, recipe -> matches(recipe, index, stack)),
                stack -> RECIPES.contains(level, recipe -> recipe.getIngredients(false).get(index + 1).getA().test(stack)),
                listener, x, y);
    }

    // The three AME slots map to indices 1..3 in Cognition. During insertion the remaining slots can still be empty.
    private boolean matches(MolecularMetamorpherRecipe recipe, int inserting, ItemStack candidate) {
        for (int i = 0; i < inputs.size(); i++) {
            ItemStack stack = i == inserting ? candidate : inputs.get(i).getStack();
            if (inserting >= 0 && stack.isEmpty()) {
                continue;
            }
            if (!recipe.getIngredients(false).get(i + 1).getA().test(stack)) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected IFluidTankHolder getInitialFluidTanks(IContentsListener listener, IContentsListener recipeListener) {
        FluidTankHelper builder = FluidTankHelper.forSideWithConfig(this);
        builder.addTank(tank = VariableCapacityFluidTank.input(() -> tier == Tier.ESSENTIAL ? 2_000_000 : Integer.MAX_VALUE,
                stack -> stack.is(RegisterFluids.COGNITIUM_SOURCE.get()), recipeListener));
        return builder.build();
    }

    public BasicFluidTank tank() {
        return tank;
    }

    @Override
    public GeneralRecipeType<RecipeInput, MolecularMetamorpherRecipe, GeneralSingleItem<MolecularMetamorpherRecipe>> getRecipeType() {
        return RECIPES;
    }

    @Override
    public @Nullable MolecularMetamorpherRecipe getRecipe(int cacheIndex) {
        return RECIPES.getInputCache().findTypeBasedRecipe(level, inputs.getFirst().getStack(),
                recipe -> matches(recipe, -1, ItemStack.EMPTY));
    }

    @Override
    protected boolean onUpdateServer() {
        boolean update = super.onUpdateServer();
        recipeCacheLookupMonitor.updateAndProcess();
        return update;
    }

    @Override
    public void recalculateUpgrades(Upgrade upgrade) {
        super.recalculateUpgrades(upgrade);
        if (tier == Tier.ESSENTIAL) {
            ticksRequired = Math.max(1, AMEEmpowered.getTicks(baseTicksRequired, this));
        } else if (tier == Tier.ENCHANTED
                && (upgrade == Upgrade.SPEED || AMEEmpowered.isEmpoweredSpeed(upgrade) || upgrade == ExtraUpgrade.STACK)) {
            int speed = upgradeComponent.getUpgrades(Upgrade.SPEED);
            int stack = upgradeComponent.getUpgrades(ExtraUpgrade.STACK);
            int empowered = AMEEmpowered.getEmpoweredSpeeds(this);
            long multiplier = 1L << speed;
            if (AMEEmpowered.empoweredIsLoaded() && speed + stack + empowered > 0) {
                multiplier += 2L << empowered;
            }
            baselineMaxOperations = MathUtils.clampToInt(multiplier << (stack + 1));
            ticksRequired = 1;
        }
    }

    @Override
    public double getScaledProgress() {
        return ticksRequired == 1 ? (getActive() ? 1 : 0) : super.getScaledProgress();
    }

    @Override
    public ICachedRecipe<MolecularMetamorpherRecipe> createNewCachedRecipe(MolecularMetamorpherRecipe recipe, int cacheIndex) {
        if (tier == Tier.ESSENTIAL) {
            baseTicksRequired = recipe.getProcessTime();
            ticksRequired = Math.max(1, AMEEmpowered.getTicks(baseTicksRequired, this));
        }
        return new Metamorphosis(recipe)
                .setErrorsChanged(this::onErrorsChanged)
                .setCanHolderFunction(this::canFunction)
                .setActive(this::setActive)
                .setRequiredTicks(this::getTicksRequired)
                .setBaselineMaxOperations(this::getBaselineMaxOperations)
                .setOnFinish(this::markForSave)
                .setOperatingTicksChanged(this::setOperatingTicks);
    }

    public static boolean isValidRecipe(MolecularMetamorpherRecipe recipe) {
        // Cognition uses an empty ingredient for each unused slot.
        return !recipe.ingredient1.isEmpty() && recipe.count1 > 0
                && recipe.ingredient2.isEmpty() == (recipe.count2 == 0) && recipe.count2 >= 0
                && recipe.ingredient3.isEmpty() == (recipe.count3 == 0) && recipe.count3 >= 0
                && recipe.getCost() >= 0 && recipe.getCost() <= Integer.MAX_VALUE / COGNITIUM_PER_XP;
    }

    public static boolean isReusableFocus(ItemStack focus) {
        return !focus.isDamageableItem() || EnchantmentUtils.getEnchantmentLevel(focus, Enchantments.MENDING) > 0;
    }

    private final class Metamorphosis extends GeneralCachedRecipe<MolecularMetamorpherRecipe> {
        private final List<IOutputHandler<ItemStack>> handlers = outputs.stream()
                .map(slot -> OutputHelper.getOutputHandler(slot, RecipeError.NOT_ENOUGH_OUTPUT_SPACE)).toList();
        private final int fluidCost;
        private final ItemStack result;

        Metamorphosis(MolecularMetamorpherRecipe recipe) {
            super(recipe, recheckAllRecipeErrors);
            fluidCost = recipe.getCost() * COGNITIUM_PER_XP;
            result = recipe.getResultItem(level.registryAccess());
        }

        @Override
        public boolean isInputValid() {
            return matches(recipe, -1, ItemStack.EMPTY);
        }

        @Override
        protected void calculateOperationsThisTick(OperationTracker tracker) {
            super.calculateOperationsThisTick(tracker);
            if (!isInputValid()) {
                tracker.mismatchedRecipe();
                return;
            }
            if (result.isEmpty()) {
                tracker.resetProgress(RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT);
                return;
            }
            if (fluidCost > 0) {
                if (tank.getFluidAmount() < fluidCost) {
                    tracker.resetProgress(RecipeError.NOT_ENOUGH_SECONDARY_INPUT);
                } else {
                    tracker.updateOperations(tank.getFluidAmount() / fluidCost);
                }
            }
            for (int i = 0; i < inputs.size(); i++) {
                ItemStack stack = inputs.get(i).getStack();
                if (stack.isEmpty()) {
                    continue;
                }
                int required = recipe.getIngredients(false).get(i + 1).getB();
                int available = stack.getCount();
                if (stack.is(RegisterItems.TRANSFORMING_FOCUS.get())) {
                    if (isReusableFocus(stack)) {
                        continue;
                    }
                    available = stack.getMaxDamage() - stack.getDamageValue();
                } else if (stack.hasCraftingRemainingItem()) {
                    ItemStack remainder = stack.getCraftingRemainingItem();
                    handlers.get(i + 1).calculateOperationsCanSupport(tracker, remainder.copyWithCount(remainder.getCount() * required));
                }
                if (available < required) {
                    tracker.resetProgress(RecipeError.NOT_ENOUGH_INPUT);
                } else {
                    tracker.updateOperations(available / required);
                }
            }
            handlers.getFirst().calculateOperationsCanSupport(tracker, result);
        }

        @Override
        protected void finishProcessing(int operations) {
            for (int i = 0; i < inputs.size(); i++) {
                IInventorySlot slot = inputs.get(i);
                ItemStack stack = slot.getStack();
                if (stack.isEmpty()) {
                    continue;
                }
                int amount = recipe.getIngredients(false).get(i + 1).getB() * operations;
                if (stack.is(RegisterItems.TRANSFORMING_FOCUS.get())) {
                    if (!isReusableFocus(stack)) {
                        ItemStack focus = stack.copy();
                        focus.hurtAndBreak(amount, (ServerLevel) level, null, ignored -> {});
                        slot.setStack(focus);
                    }
                } else {
                    if (stack.hasCraftingRemainingItem()) {
                        handlers.get(i + 1).handleOutput(stack.getCraftingRemainingItem(), amount);
                    }
                    slot.shrinkStack(amount, Action.EXECUTE);
                }
            }
            if (fluidCost > 0) {
                tank.shrinkStack(fluidCost * operations, Action.EXECUTE);
            }
            handlers.getFirst().handleOutput(result, operations);
        }
    }
}
