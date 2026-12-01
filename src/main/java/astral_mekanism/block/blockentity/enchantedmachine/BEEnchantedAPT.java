package astral_mekanism.block.blockentity.enchantedmachine;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import astral_mekanism.block.blockentity.interf.IItemGasToItemMachine;
import astral_mekanism.enums.AMEUpgrade;
import astral_mekanism.util.AMESideConfig;
import fr.iglee42.evolvedmekanism.config.EMConfig;
import fr.iglee42.evolvedmekanism.registries.EMRecipeType;
import mekanism.api.IContentsListener;
import mekanism.api.Upgrade;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.api.chemical.attribute.ChemicalAttributeValidator;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.math.MathUtils;
import net.minecraft.core.Holder;
import mekanism.api.recipes.ItemStackChemicalToItemStackRecipe;
import mekanism.api.recipes.cache.CachedRecipe;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.api.recipes.cache.TwoInputCachedRecipe;
import mekanism.api.recipes.inputs.IInputHandler;
import mekanism.api.recipes.inputs.InputHelper;
import mekanism.api.recipes.outputs.IOutputHandler;
import mekanism.api.recipes.outputs.OutputHelper;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.capabilities.holder.chemical.ChemicalTankHelper;
import mekanism.common.capabilities.holder.chemical.IChemicalTankHolder;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.config.MekanismConfig;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.recipe.IMekanismRecipeTypeProvider;
import mekanism.common.recipe.lookup.cache.InputRecipeCache.ItemChemical;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.prefab.TileEntityProgressMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import mekanism.api.recipes.vanilla_input.SingleItemChemicalRecipeInput;

public class BEEnchantedAPT extends TileEntityProgressMachine<ItemStackChemicalToItemStackRecipe>
        implements IItemGasToItemMachine<BEEnchantedAPT, ItemStackChemicalToItemStackRecipe> {
    private InputInventorySlot inputSlot;
    private IChemicalTank inputTank;
    private OutputInventorySlot outputSlot;
    private MachineEnergyContainer<BEEnchantedAPT> energyContainer;
    private EnergyInventorySlot energySlot;
    private long lastEnergyUsed = 0L;
    private int recipeTicksRequired = 400;
    private int processPerTick = 1;

    private final IInputHandler<ItemStack> itemInputHandler;
    private final IInputHandler<ChemicalStack> gasInputHandler;
    private final IOutputHandler<ItemStack> outputHandler;

    public BEEnchantedAPT(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state, TRACKED_ERROR_TYPES, EMConfig.general.aptDefaultDuration.getOrDefault());

        AMESideConfig.setupItemIOConfig(configComponent, inputSlot, outputSlot, energySlot);
        AMESideConfig.setupInputConfig(configComponent, TransmissionType.CHEMICAL, inputTank);
        AMESideConfig.setupInputConfig(configComponent, TransmissionType.ENERGY, energyContainer);
        ejectorComponent = new TileComponentEjector(this).setOutputData(configComponent, TransmissionType.ITEM);
        recipeTicksRequired = baseTicksRequired;
        itemInputHandler = InputHelper.getInputHandler(inputSlot, RecipeError.NOT_ENOUGH_INPUT);
        gasInputHandler = InputHelper.getInputHandler(inputTank, RecipeError.NOT_ENOUGH_SECONDARY_INPUT);
        outputHandler = OutputHelper.getOutputHandler(outputSlot, RecipeError.NOT_ENOUGH_OUTPUT_SPACE);
    }

    @NotNull
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener,
            IContentsListener recipeCacheListener, IContentsListener recipeCacheUnpauseListener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        builder.addSlot(inputSlot = InputInventorySlot.at(stack -> containsRecipeAB(stack, inputTank.getStack()),
                this::containsRecipeA, recipeCacheListener, 28, 40));
        builder.addSlot(outputSlot = OutputInventorySlot.at(recipeCacheUnpauseListener, 132, 40));
        builder.addSlot(energySlot = EnergyInventorySlot.fill(energyContainer, listener, 132, 18));
        return builder.build();
    }

    @NotNull
    @Override
    protected IChemicalTankHolder getInitialChemicalTanks(IContentsListener listener,
            IContentsListener recipeCacheListener, IContentsListener recipeCacheUnpauseListener) {
        ChemicalTankHelper builder = ChemicalTankHelper
                .forSideWithConfig(this);
        builder.addTank(inputTank = BasicChemicalTank.createModern(256000000,
                (gas, a) -> false,
                (gas, a) -> containsRecipeBA(inputSlot.getStack(), gas),
                this::containsRecipeB,
                ChemicalAttributeValidator.ALWAYS_ALLOW, recipeCacheListener));
        return builder.build();
    }

    @NotNull
    @Override
    protected IEnergyContainerHolder getInitialEnergyContainers(IContentsListener listener,
            IContentsListener recipeCacheListener, IContentsListener recipeCacheUnpauseListener) {
        EnergyContainerHelper builder = EnergyContainerHelper.forSideWithConfig(this);
        builder.addContainer(energyContainer = MachineEnergyContainer.input(this, recipeCacheUnpauseListener));
        return builder.build();
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdate = super.onUpdateServer();
        energySlot.fillContainerOrConvert();
        lastEnergyUsed = recipeCacheLookupMonitor.updateAndProcess(energyContainer);
        return sendUpdate;
    }

    @Override
    public @NotNull IMekanismRecipeTypeProvider<SingleItemChemicalRecipeInput, ItemStackChemicalToItemStackRecipe, ItemChemical<ItemStackChemicalToItemStackRecipe>> getRecipeType() {
        return EMRecipeType.APT;
    }

    @Override
    public @Nullable ItemStackChemicalToItemStackRecipe getRecipe(int cacheIndex) {
        return findFirstRecipe(itemInputHandler, gasInputHandler);
    }

    @Override
    public @NotNull CachedRecipe<ItemStackChemicalToItemStackRecipe> createNewCachedRecipe(
            @NotNull ItemStackChemicalToItemStackRecipe recipe, int cacheIndex) {
        return TwoInputCachedRecipe
                .itemChemicalToItem(recipe, recheckAllRecipeErrors, itemInputHandler, gasInputHandler, outputHandler)
                .setErrorsChanged(this::onErrorsChanged)
                .setCanHolderFunction(this::canFunction)
                .setActive(this::setActive)
                .setOnFinish(this::markForSave)
                .setEnergyRequirements(energyContainer::getEnergyPerTick, energyContainer)
                .setOperatingTicksChanged(this::setOperatingTicks)
                .setBaselineMaxOperations(this::getBaselineMaxOperations)
                .setRequiredTicks(this::getTicksRequired);
    }

    @Override
    public void onCachedRecipeChanged(@Nullable CachedRecipe<ItemStackChemicalToItemStackRecipe> cachedRecipe, int cacheIndex) {
        super.onCachedRecipeChanged(cachedRecipe, cacheIndex);
        recipeTicksRequired = cachedRecipe == null ? baseTicksRequired
                : (int) (EMConfig.general.aptDefaultDuration.getOrDefault()
                        * (cachedRecipe.getRecipe().getChemicalInput().getNeededAmount(inputTank.getStack()) / 100));
        recaluculateTicksRequired();
    }

    @Override
    public void recalculateUpgrades(Upgrade upgrade) {
        super.recalculateUpgrades(upgrade);
        if (upgrade == AMEUpgrade.HYPER_SPEED.getValue()) {
            recaluculateTicksRequired();
        }
    }

    private void recaluculateTicksRequired() {
        int hyperSpeed = upgradeComponent.getUpgrades(AMEUpgrade.HYPER_SPEED.getValue());
        double speedFactor = Math.pow(MekanismConfig.general.maxUpgradeMultiplier.getAsInt(), hyperSpeed / 8d) * 400;
        if (speedFactor > recipeTicksRequired) {
            ticksRequired = 1;
            processPerTick = MathUtils.clampToInt(speedFactor / recipeTicksRequired);
        } else {
            ticksRequired = MathUtils.clampToInt(recipeTicksRequired / speedFactor);
            processPerTick = 1;
        }
    }

    @Override
    public MachineEnergyContainer<BEEnchantedAPT> getEnergyContainer() {
        return energyContainer;
    }

    @Override
    public double getProgressScaled() {
        return getScaledProgress();
    }

    @Override
    public IChemicalTank getInputTank() {
        return inputTank;
    }

    @Override
    public long getEnergyUsage() {
        return getActive() ? lastEnergyUsed : 0L;
    }

    private int getBaselineMaxOperations() {
        return processPerTick;
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableLong.create(() -> lastEnergyUsed, v -> lastEnergyUsed = v));
        container.track(SyncableInt.create(() -> recipeTicksRequired, v -> recipeTicksRequired = v));
        container.track(SyncableInt.create(this::getBaselineMaxOperations, v -> processPerTick = v));
    }
}
