package astral_mekanism.block.blockentity.basemachine;

import java.util.List;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import astral_mekanism.block.blockentity.interf.IItemGasToItemMachine;
import astral_mekanism.recipes.output.IncomparableItemOutputHandler;
import astral_mekanism.util.AMESideConfig;
import mekanism.api.IContentsListener;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import net.minecraft.core.Holder;
import mekanism.api.recipes.NucleosynthesizingRecipe;
import mekanism.api.recipes.cache.CachedRecipe;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.api.recipes.cache.TwoInputCachedRecipe;
import mekanism.api.recipes.inputs.IInputHandler;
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
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.recipe.IMekanismRecipeTypeProvider;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.recipe.lookup.cache.InputRecipeCache.ItemChemical;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.prefab.TileEntityRecipeMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import mekanism.api.recipes.vanilla_input.SingleItemChemicalRecipeInput;

public abstract class BEAMEAntiprotonicNucleosynthesizer<BE extends BEAMEAntiprotonicNucleosynthesizer<BE>>
        extends TileEntityRecipeMachine<NucleosynthesizingRecipe>
        implements IItemGasToItemMachine<BE, NucleosynthesizingRecipe> {

    protected InputInventorySlot inputSlot;
    private IChemicalTank inputTank;
    private OutputInventorySlot outputSlot;
    private MachineEnergyContainer<BE> energyContainer;
    private EnergyInventorySlot energySlot;
    private long lastEnergyUsed = 0L;

    private final IInputHandler<ItemStack> itemInputHandler;
    private final IInputHandler<ChemicalStack> gasInputHandler;
    private final IOutputHandler<ItemStack> outputHandler;

    public static final List<RecipeError> TRACKED_ERROR_TYPES = List.of(RecipeError.NOT_ENOUGH_ENERGY,
            RecipeError.NOT_ENOUGH_INPUT,
            RecipeError.NOT_ENOUGH_SECONDARY_INPUT,
            RecipeError.NOT_ENOUGH_OUTPUT_SPACE,
            RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT);

    public BEAMEAntiprotonicNucleosynthesizer(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state, TRACKED_ERROR_TYPES);

        AMESideConfig.setupItemIOConfig(configComponent, inputSlot, outputSlot, energySlot);
        AMESideConfig.setupInputConfig(configComponent, TransmissionType.CHEMICAL, inputTank);
        AMESideConfig.setupInputConfig(configComponent, TransmissionType.ENERGY, energyContainer);
        ejectorComponent = new TileComponentEjector(this).setOutputData(configComponent, TransmissionType.ITEM);
        itemInputHandler = InputHelper.getInputHandler(inputSlot, RecipeError.NOT_ENOUGH_INPUT);
        gasInputHandler = InputHelper.getInputHandler(inputTank, RecipeError.NOT_ENOUGH_SECONDARY_INPUT);
        outputHandler = new IncomparableItemOutputHandler(outputSlot, RecipeError.NOT_ENOUGH_OUTPUT_SPACE);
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
        builder.addTank(inputTank = createInputTank(recipeCacheListener));
        return builder.build();
    }

    protected abstract IChemicalTank createInputTank(IContentsListener recipeCacheListener);

    @SuppressWarnings("unchecked")
    @NotNull
    @Override
    protected IEnergyContainerHolder getInitialEnergyContainers(IContentsListener listener,
            IContentsListener recipeCacheListener, IContentsListener recipeCacheUnpauseListener) {
        EnergyContainerHelper builder = EnergyContainerHelper.forSideWithConfig(this);
        builder.addContainer(energyContainer = MachineEnergyContainer.input((BE) this, recipeCacheUnpauseListener));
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
    public @NotNull IMekanismRecipeTypeProvider<SingleItemChemicalRecipeInput, NucleosynthesizingRecipe, ItemChemical<NucleosynthesizingRecipe>> getRecipeType() {
        return MekanismRecipeType.NUCLEOSYNTHESIZING;
    }

    @Override
    public @Nullable NucleosynthesizingRecipe getRecipe(int cacheIndex) {
        return findFirstRecipe(itemInputHandler, gasInputHandler);
    }

    @Override
    public @NotNull CachedRecipe<NucleosynthesizingRecipe> createNewCachedRecipe(
            @NotNull NucleosynthesizingRecipe recipe, int cacheIndex) {
        return TwoInputCachedRecipe
                .itemChemicalToItem(recipe, recheckAllRecipeErrors, itemInputHandler, gasInputHandler, outputHandler)
                .setErrorsChanged(this::onErrorsChanged)
                .setCanHolderFunction(this::canFunction)
                .setActive(this::setActive)
                .setOnFinish(this::markForSave)
                .setEnergyRequirements(energyContainer::getEnergyPerTick, energyContainer)
                .setBaselineMaxOperations(this::getBaselineMaxOperations);
    }

    @Override
    public MachineEnergyContainer<BE> getEnergyContainer() {
        return energyContainer;
    }

    @Override
    public double getProgressScaled() {
        return getActive() ? 1 : 0;
    }

    @Override
    public IChemicalTank getInputTank() {
        return inputTank;
    }

    @Override
    public long getEnergyUsage() {
        return getActive() ? lastEnergyUsed : 0L;
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableLong.create(() -> lastEnergyUsed, v -> lastEnergyUsed = v));
    }

    protected abstract int getBaselineMaxOperations();

}
