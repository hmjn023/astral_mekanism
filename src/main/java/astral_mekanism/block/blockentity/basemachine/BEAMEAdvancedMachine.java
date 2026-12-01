package astral_mekanism.block.blockentity.basemachine;

import java.util.List;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import astral_mekanism.block.blockentity.interf.IEnergizedMachine;
import astral_mekanism.recipes.cachedRecipe.FormulizedItemGasToItemCachedRecipe;
import astral_mekanism.recipes.output.IncomparableItemOutputHandler;
import astral_mekanism.util.AMESideConfig;
import mekanism.api.IContentsListener;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import net.minecraft.core.Holder;
import mekanism.api.recipes.ItemStackChemicalToItemStackRecipe;
import mekanism.api.recipes.cache.CachedRecipe;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.api.recipes.inputs.IInputHandler;
import mekanism.api.recipes.inputs.ILongInputHandler;
import mekanism.api.recipes.inputs.InputHelper;
import mekanism.api.recipes.outputs.IOutputHandler;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.capabilities.holder.chemical.ChemicalTankHelper;
import mekanism.common.capabilities.holder.chemical.IChemicalTankHolder;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.inventory.slot.chemical.ChemicalInventorySlot;
import mekanism.common.inventory.warning.WarningTracker.WarningType;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.recipe.lookup.IDoubleRecipeLookupHandler.ItemChemicalRecipeLookupHandler;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.prefab.TileEntityRecipeMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public abstract class BEAMEAdvancedMachine
        extends TileEntityRecipeMachine<ItemStackChemicalToItemStackRecipe>
        implements ItemChemicalRecipeLookupHandler<ItemStackChemicalToItemStackRecipe>, IEnergizedMachine {

    protected static final List<RecipeError> TRACKED_ERROR_TYPES = List.of(
            RecipeError.NOT_ENOUGH_ENERGY,
            RecipeError.NOT_ENOUGH_INPUT,
            RecipeError.NOT_ENOUGH_SECONDARY_INPUT,
            RecipeError.NOT_ENOUGH_OUTPUT_SPACE,
            RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT);

    protected InputInventorySlot inputInventorySlot;
    protected OutputInventorySlot outputInventorySlot;
    protected ChemicalInventorySlot gasInventorySlot;
    protected EnergyInventorySlot energyInventorySlot;
    public IChemicalTank gasTank;
    protected MachineEnergyContainer<BEAMEAdvancedMachine> energyContainer;

    protected final IInputHandler<ItemStack> inputHandler;
    protected final IOutputHandler<ItemStack> outputHandler;
    protected final ILongInputHandler<ChemicalStack> gasInputHandler;

    private final int multiply;

    private final String jeiRecipeType;

    private long lastEnergyUsage = 0L;

    protected BEAMEAdvancedMachine(Holder<Block> blockProvider, BlockPos pos, BlockState state,
            String jeiRecipeType, int multiply) {
        super(blockProvider, pos, state, TRACKED_ERROR_TYPES);
        AMESideConfig.setupItemIOExtraConfig(configComponent, inputInventorySlot, outputInventorySlot, gasInventorySlot,
                energyInventorySlot);
        AMESideConfig.setupInputConfig(configComponent, TransmissionType.CHEMICAL, gasTank);
        AMESideConfig.setupInputConfig(configComponent, TransmissionType.ENERGY, energyContainer);
        this.ejectorComponent = new TileComponentEjector(this);
        ejectorComponent.setOutputData(configComponent, TransmissionType.ITEM);

        inputHandler = InputHelper.getInputHandler(inputInventorySlot, RecipeError.NOT_ENOUGH_INPUT);
        outputHandler = new IncomparableItemOutputHandler(outputInventorySlot, RecipeError.NOT_ENOUGH_OUTPUT_SPACE);
        gasInputHandler = InputHelper.getInputHandler(gasTank, RecipeError.NOT_ENOUGH_SECONDARY_INPUT);
        this.multiply = multiply;
        this.jeiRecipeType = jeiRecipeType;
    }

    @NotNull
    @Override
    public IInventorySlotHolder getInitialInventory(IContentsListener listener,
            IContentsListener recipeCacheListener, IContentsListener recipeCacheUnpauseListener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        builder.addSlot(inputInventorySlot = InputInventorySlot.at(
                item -> containsRecipeAB(item, gasTank.getStack()),
                this::containsRecipeA, recipeCacheListener, 64, 17))
                .tracksWarnings(slot -> slot.warning(WarningType.NO_MATCHING_RECIPE,
                        getWarningCheck(RecipeError.NOT_ENOUGH_INPUT)));
        builder.addSlot(gasInventorySlot = ChemicalInventorySlot.fillOrConvert(gasTank, this::getLevel, listener, 64,
                53));
        builder.addSlot(outputInventorySlot = OutputInventorySlot.at(recipeCacheUnpauseListener, 116, 35))
                .tracksWarnings(slot -> slot.warning(WarningType.NO_SPACE_IN_OUTPUT,
                        getWarningCheck(RecipeError.NOT_ENOUGH_OUTPUT_SPACE)));
        builder.addSlot(energyInventorySlot = EnergyInventorySlot.fillOrConvert(energyContainer, this::getLevel,
                listener, 39, 35));
        return builder.build();
    }

    @NotNull
    @Override
    public IChemicalTankHolder getInitialChemicalTanks(IContentsListener listener,
            IContentsListener recipeCacheListener, IContentsListener recipeCacheUnpauseListener) {
        ChemicalTankHelper builder = ChemicalTankHelper
                .forSideWithConfig(this);
        builder.addTank(gasTank = createGasTank(recipeCacheListener));
        return builder.build();
    }

    protected abstract IChemicalTank createGasTank(IContentsListener recipeCacheListener);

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
        this.energyInventorySlot.fillContainerOrConvert();
        this.gasInventorySlot.fillTankOrConvert();
        lastEnergyUsage = this.recipeCacheLookupMonitor.updateAndProcess(energyContainer);
        return sendUpdate;
    }

    @Override
    public CachedRecipe<ItemStackChemicalToItemStackRecipe> createNewCachedRecipe(
            @NotNull ItemStackChemicalToItemStackRecipe recipe, int index) {

        CachedRecipe<ItemStackChemicalToItemStackRecipe> cachedRecipe = new FormulizedItemGasToItemCachedRecipe(recipe,
                recheckAllRecipeErrors, inputHandler, gasInputHandler, outputHandler, multiply)
                .setErrorsChanged(this::onErrorsChanged)
                .setCanHolderFunction(this::canFunction)
                .setActive(this::setActive)
                .setEnergyRequirements(energyContainer::getEnergyPerTick, energyContainer)
                .setRequiredTicks(() -> 1)
                .setBaselineMaxOperations(this::getBaselineMaxOperations)
                .setOnFinish(this::markForSave);
        return cachedRecipe;
    }

    protected abstract int getBaselineMaxOperations();

    @Override
    public @Nullable ItemStackChemicalToItemStackRecipe getRecipe(int arg0) {
        return (ItemStackChemicalToItemStackRecipe) this.findFirstRecipe(inputHandler, gasInputHandler);
    }

    public long getEnergyUsage() {
        return getActive() ? lastEnergyUsage : 0L;
    }

    public String getJEI() {
        return this.jeiRecipeType;
    }

    public MachineEnergyContainer<?> getEnergyContainer() {
        return this.energyContainer;
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableLong.create(this::getEnergyUsage, v -> lastEnergyUsage = v));
    }

    @Override
    public double getProgressScaled() {
        return getActive() ? 1 : 0;
    }

}
