package astral_mekanism.block.blockentity.normalmachine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.jerry.mekextras.api.ExtraUpgrade;

import astral_mekanism.block.blockentity.interf.IAMEFormulaicAssemblicator;
import astral_mekanism.block.blockentity.interf.IHasCustomSizeContainer;
import astral_mekanism.integration.AMEEmpowered;
import astral_mekanism.util.AMESideConfig;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.SerializationConstants;
import mekanism.api.Upgrade;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.math.MathUtils;
import net.minecraft.core.Holder;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.config.MekanismConfig;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.container.sync.list.SyncableResourceKeyList;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.UpgradeUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class BEEssentialFormulaicAssemblicator extends TileEntityConfigurableMachine
        implements IAMEFormulaicAssemblicator, IHasCustomSizeContainer {

    private int operatingTicks;
    protected final int baseTicksRequired;
    public int ticksRequired;
    protected int baselineMaxOperations = 1;

    private static final String NBT_SAVED_RECIPE_NAMESPACE = "saved_recipe_namespace";
    private static final String NBT_SAVED_RECIPE_PATH = "saved_recipe_path";
    private static final String NBT_RECIPE_ISNULL = "saved_recipe_isnull";
    public static final List<RecipeError> TRACKED_ERROR_TYPES = List.of(
            RecipeError.NOT_ENOUGH_ENERGY,
            RecipeError.NOT_ENOUGH_INPUT,
            RecipeError.NOT_ENOUGH_OUTPUT_SPACE,
            RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT);

    private IInventorySlot[] inputSlots;
    private OutputInventorySlot outputSlot;
    private IInventorySlot[] secondaryOutputSlots;
    private MachineEnergyContainer<BEEssentialFormulaicAssemblicator> energyContainer

    ;
    private EnergyInventorySlot energySlot;

    @Nullable
    private CraftingRecipe savedRecipe;
    private final Ingredient[] savedIngredients;
    private ItemStack savedOutputItem;
    private final ItemStack[] savedRemainingItems;
    private final boolean[] marksRemainingItemChange;
    private final boolean[] marksNeedSorting;
    private long lastEnergyUsed;
    private ResourceLocation savedRecipeId;
    private boolean tryingLoadRecipe;

    protected final long energyPerCraft = MekanismConfig.usage.formulaicAssemblicator.getOrDefault();

    public BEEssentialFormulaicAssemblicator(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);
        List<IInventorySlot> outputSlots = new ArrayList<>();
        outputSlots.add(outputSlot);
        outputSlots.addAll(Arrays.asList(secondaryOutputSlots));

        AMESideConfig.setupItemIOConfig(configComponent, List.<IInventorySlot>of(inputSlots),
                outputSlots, energySlot, false);
        AMESideConfig.setupInputConfig(configComponent, TransmissionType.ENERGY, energyContainer);
        ejectorComponent = new TileComponentEjector(this).setOutputData(configComponent, TransmissionType.ITEM);
        savedRecipe = null;
        savedIngredients = new Ingredient[9];
        Arrays.fill(savedIngredients, Ingredient.EMPTY);
        savedOutputItem = ItemStack.EMPTY;
        savedRemainingItems = new ItemStack[9];
        Arrays.fill(savedRemainingItems, ItemStack.EMPTY);
        marksRemainingItemChange = new boolean[9];
        Arrays.fill(marksRemainingItemChange, false);
        marksNeedSorting = new boolean[9];
        Arrays.fill(marksNeedSorting, false);
        lastEnergyUsed = 0L;
        tryingLoadRecipe = false;
        baseTicksRequired = 200;
        ticksRequired = this.baseTicksRequired;
        baselineMaxOperations = 1;
    }

    @NotNull
    @Override
    protected IEnergyContainerHolder getInitialEnergyContainers(IContentsListener listener) {
        EnergyContainerHelper builder = EnergyContainerHelper.forSideWithConfig(this);
        builder.addContainer(energyContainer = MachineEnergyContainer.input(this, listener));
        return builder.build();
    }

    @NotNull
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        inputSlots = new IInventorySlot[9];
        secondaryOutputSlots = new IInventorySlot[9];
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                builder.addSlot(inputSlots[x + y * 3] = createInputSlot(x, y));
            }
        }
        builder.addSlot(outputSlot = OutputInventorySlot.at(listener, 116, 35));
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                builder.addSlot(
                        secondaryOutputSlots[x + y * 3] = OutputInventorySlot.at(listener, x * 18 + 140, y * 18 + 17));
            }
        }
        builder.addSlot(
                energySlot = EnergyInventorySlot.fillOrConvert(energyContainer, this::getLevel, listener, 201, 17));
        return builder.build();
    }

    private IInventorySlot createInputSlot(int x, int y) {
        return InputInventorySlot.at(stack -> {
            int index = x + y * 3;
            return savedIngredients[index].isEmpty() ? false : savedIngredients[index].test(stack);
        }, stack -> !stack.isEmpty(),
                () -> {
                    marksRemainingItemChange[x + y * 3] = true;
                    markForSave();
                }, x * 18 + 28, y * 18 + 17);
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdate = super.onUpdateServer();
        if (tryingLoadRecipe) {
            tryLoadRecipe();
        }
        energySlot.fillContainerOrConvert();
        if (canFunction()) {
            runSort();
            setRemainingItems();
            setActive(runCraft());
        } else {
            setActive(false);
        }
        return sendUpdate;
    }

    private void runSort() {
        for (int p = 0; p < 9; p++) {
            marksNeedSorting[p] = savedIngredients[p].isEmpty();
        }
        for (int i = 0; i < 9; i++) {
            if (marksNeedSorting[i]) {
                continue;
            }
            ItemStack stack = inputSlots[i].getStack();
            if (stack.isEmpty()) {
                continue;
            }
            marksNeedSorting[i] = true;
            if (stack.getMaxStackSize() < 2) {
                continue;
            }
            List<IInventorySlot> targetSlots = new ArrayList<>();
            targetSlots.add(inputSlots[i]);
            long totalAmount = stack.getCount();
            for (int j = 0; j < 9; j++) {
                if (i != j && !marksNeedSorting[j] && savedIngredients[j].test(stack)) {
                    if (inputSlots[j].isEmpty() || ItemStack.isSameItemSameComponents(stack, inputSlots[j].getStack())) {
                        targetSlots.add(inputSlots[j]);
                        marksNeedSorting[j] = true;
                        totalAmount += inputSlots[j].getCount();
                    }
                }
            }
            int size = targetSlots.size();
            int amountPerStack = (int) (totalAmount / size);
            int left = (int) (totalAmount % size);
            for (int k = 0; k < size; k++) {
                targetSlots.get(k).setStack(stack.copyWithCount(k < left ? amountPerStack + 1 : amountPerStack));
            }
        }
    }

    private void setRemainingItems() {
        for (int i = 0; i < 9; i++) {
            if (marksRemainingItemChange[i]) {
                savedRemainingItems[i] = inputSlots[i].isEmpty() ? ItemStack.EMPTY
                        : inputSlots[i].getStack().getCraftingRemainingItem();
                marksRemainingItemChange[i] = false;
            }
        }
    }

    protected boolean runCraft() {
        if (savedRecipe == null) {
            return false;
        }
        int operations = getBaselineMaxOperations();
        if (outputSlot.isEmpty() || ItemStack.isSameItemSameComponents(savedOutputItem, outputSlot.getStack())) {
            operations = Math.min(operations,
                    (savedOutputItem.getMaxStackSize() - outputSlot.getCount()) / savedOutputItem.getCount());
        } else {
            return false;
        }
        if (energyPerCraft > 0L) {
            operations = (int) Math.min(operations, energyContainer.getEnergy() / energyPerCraft);
        }
        for (int i = 0; i < 9; i++) {
            if (savedIngredients[i].isEmpty()) {
                if (!inputSlots[i].isEmpty()) {
                    return false;
                }
            } else if (inputSlots[i].isEmpty() || !savedIngredients[i].test(inputSlots[i].getStack())) {
                return false;
            } else {
                operations = Math.min(operations, inputSlots[i].getCount());
            }
            if (!savedRemainingItems[i].isEmpty()) {
                if (secondaryOutputSlots[i].isEmpty()
                        || ItemStack.isSameItemSameComponents(secondaryOutputSlots[i].getStack(), savedRemainingItems[i])) {
                    operations = Math.min(operations,
                            (savedRemainingItems[i].getMaxStackSize() - secondaryOutputSlots[i].getCount())
                                    / savedRemainingItems[i].getCount());
                } else {
                    return false;
                }
            }
        }
        if (operations < 1) {
            return false;
        }
        lastEnergyUsed = MathUtils.multiplyClamped(energyPerCraft, operations);
        energyContainer.extract(lastEnergyUsed, Action.EXECUTE, AutomationType.INTERNAL);
        if (operatingTicks < ticksRequired - 1) {
            operatingTicks++;
            return true;
        }
        outputSlot.insertItem(savedOutputItem.copyWithCount(operations * savedOutputItem.getCount()), Action.EXECUTE,
                AutomationType.INTERNAL);
        for (int j = 0; j < 9; j++) {
            inputSlots[j].shrinkStack(operations, Action.EXECUTE);
            if (!savedRemainingItems[j].isEmpty()) {
                secondaryOutputSlots[j].insertItem(
                        savedRemainingItems[j].copyWithCount(operations * savedRemainingItems[j].getCount()),
                        Action.EXECUTE, AutomationType.INTERNAL);
            }
        }
        operatingTicks = 0;
        return true;
    }

    public double getScaledProgress() {
        return getOperatingTicks() / (double) ticksRequired;
    }

    protected void setOperatingTicks(int ticks) {
        this.operatingTicks = ticks;
    }

    public int getOperatingTicks() {
        return operatingTicks;
    }

    public int getTicksRequired() {
        return ticksRequired;
    }

    protected int getBaselineMaxOperations() {
        return baselineMaxOperations;
    }

    @Override
    public void recalculateUpgrades(Upgrade upgrade) {
        super.recalculateUpgrades(upgrade);
        if (upgrade == ExtraUpgrade.STACK) {
            baselineMaxOperations = 1 << upgradeComponent.getUpgrades(ExtraUpgrade.STACK);
        } else if (AMEEmpowered.empoweredIsLoaded()) {
            AMEEmpowered.recalculateUpgrades(this, upgrade, baseTicksRequired, v -> ticksRequired = v);
        } else if (upgrade == Upgrade.SPEED) {
            ticksRequired = MekanismUtils.getTicks(this, baseTicksRequired);
        }
    }

    @Override
    public void saveAdditional(@NotNull CompoundTag nbtTags, HolderLookup.Provider registries) {
        super.saveAdditional(nbtTags, registries);
        nbtTags.putInt(SerializationConstants.PROGRESS, getOperatingTicks());
        nbtTags.putBoolean(NBT_RECIPE_ISNULL, savedRecipeId == null);
        if (savedRecipeId != null) {
            nbtTags.putString(NBT_SAVED_RECIPE_NAMESPACE, savedRecipeId.getNamespace());
            nbtTags.putString(NBT_SAVED_RECIPE_PATH, savedRecipeId.getPath());
        }

    }

    @Override
    public void loadAdditional(@NotNull CompoundTag nbt, HolderLookup.Provider registries) {
        super.loadAdditional(nbt, registries);
        operatingTicks = nbt.getInt(SerializationConstants.PROGRESS);
        if (nbt.contains(NBT_RECIPE_ISNULL)) {
            if (nbt.getBoolean(NBT_RECIPE_ISNULL)) {
                setSavedRecipe(null);
            } else if (nbt.contains(NBT_SAVED_RECIPE_NAMESPACE) && nbt.contains(NBT_SAVED_RECIPE_PATH)) {
                tryingLoadRecipe = true;
                savedRecipeId = ResourceLocation.tryBuild(nbt.getString(NBT_SAVED_RECIPE_NAMESPACE),
                        nbt.getString(NBT_SAVED_RECIPE_PATH));
            } else {
                setSavedRecipe(null);
            }
        }
    }

    private void tryLoadRecipe() {
        if (!level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).isEmpty()) {
            tryingLoadRecipe = false;
            setSavedRecipe(savedRecipeId);
        }
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableInt.create(this::getOperatingTicks, this::setOperatingTicks));
        container.track(SyncableInt.create(this::getTicksRequired, value -> ticksRequired = value));
        container.track(SyncableInt.create(this::getBaselineMaxOperations, v -> baselineMaxOperations = v));
        container.track(SyncableResourceKeyList.create(Registries.RECIPE,
                () -> savedRecipeId == null ? List.of() : List.of(ResourceKey.create(Registries.RECIPE, savedRecipeId)),
                recipes -> setSavedRecipe(recipes.isEmpty() ? null : recipes.getFirst().location())));
    }

    public long getEnergyUsage() {
        return getActive() ? lastEnergyUsed : 0L;
    }

    public MachineEnergyContainer<BEEssentialFormulaicAssemblicator> getEnergyContainer() {
        return energyContainer;
    }

    @Override
    public void setSavedRecipe(@Nullable ResourceLocation recipeId) {
        savedRecipeId = recipeId;
        savedRecipe = recipeId == null || level == null ? null : level.getRecipeManager().byKey(recipeId)
                .map(RecipeHolder::value)
                .filter(CraftingRecipe.class::isInstance)
                .map(CraftingRecipe.class::cast)
                .orElse(null);
        if (savedRecipe == null) {
            Arrays.fill(savedIngredients, Ingredient.EMPTY);
            savedOutputItem = ItemStack.EMPTY;
        } else if (savedRecipe instanceof ShapedRecipe shapedRecipe) {
            int width = shapedRecipe.getWidth();
            int height = shapedRecipe.getHeight();
            for (int y = 0; y < 3; y++) {
                for (int x = 0; x < 3; x++) {
                    savedIngredients[x + y * 3] = x < width && y < height
                            ? shapedRecipe.getIngredients().get(x + y * width)
                            : Ingredient.EMPTY;
                }
            }
            savedOutputItem = savedRecipe.getResultItem(getLevel().registryAccess());
        } else {
            int size = savedRecipe.getIngredients().size();
            for (int i = 0; i < 9; i++) {
                savedIngredients[i] = i < size ? savedRecipe.getIngredients().get(i) : Ingredient.EMPTY;
            }
            savedOutputItem = savedRecipe.getResultItem(getLevel().registryAccess());
        }
        if (level != null && !level.isClientSide) {
            setChanged();
        }
    }

    @Override
    public int getInventoryXOffset() {
        return IHasCustomSizeContainer.super.getInventoryXOffset() + 30;
    }

    @Nullable
    public CraftingRecipe getSavedRecipe() {
        return savedRecipe;
    }

    public ItemStack getSavedOutputItem() {
        return savedOutputItem.copy();
    }

    @NotNull
    @Override
    public List<Component> getInfo(@NotNull Upgrade upgrade) {
        return UpgradeUtils.getMultScaledInfo(this, upgrade);
    }

}