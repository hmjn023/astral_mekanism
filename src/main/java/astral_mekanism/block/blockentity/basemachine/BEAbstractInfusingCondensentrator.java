package astral_mekanism.block.blockentity.basemachine;

import java.util.List;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import astral_mekanism.recipes.cachedRecipe.GasInfusionToFluidCachedRecipe;
import astral_mekanism.recipes.inputRecipeCache.AMInputRecipeCache.GasInfusion;
import astral_mekanism.recipes.lookup.AMIRecipeLookUpHandler.GasInfusionRecipeLookUpHandler;
import astral_mekanism.recipes.recipe.GasInfusionToFluidRecipe;
import astral_mekanism.registries.AMERecipeTypes;
import astral_mekanism.util.AMESideConfig;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.api.chemical.attribute.ChemicalAttributeValidator;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import net.minecraft.core.Holder;
import mekanism.api.recipes.cache.CachedRecipe;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.api.recipes.inputs.IInputHandler;
import mekanism.api.recipes.inputs.InputHelper;
import mekanism.api.recipes.outputs.IOutputHandler;
import mekanism.api.recipes.outputs.OutputHelper;
import mekanism.api.functions.ConstantPredicates;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.capabilities.fluid.BasicFluidTank;
import mekanism.common.capabilities.holder.chemical.ChemicalTankHelper;
import mekanism.common.capabilities.holder.chemical.IChemicalTankHolder;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.fluid.FluidTankHelper;
import mekanism.common.capabilities.holder.fluid.IFluidTankHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.chemical.ChemicalInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.recipe.IMekanismRecipeTypeProvider;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.ChemicalSlotInfo;
import mekanism.common.tile.component.config.slot.InventorySlotInfo;
import mekanism.common.tile.interfaces.IHasDumpButton;
import mekanism.common.tile.prefab.TileEntityRecipeMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import mekanism.api.recipes.vanilla_input.BiChemicalRecipeInput;

public abstract class BEAbstractInfusingCondensentrator extends TileEntityRecipeMachine<GasInfusionToFluidRecipe>
        implements GasInfusionRecipeLookUpHandler<GasInfusionToFluidRecipe>, IHasDumpButton {

    public static final List<RecipeError> TRACKED_ERROR_TYPES = List.of(
            RecipeError.NOT_ENOUGH_ENERGY,
            RecipeError.NOT_ENOUGH_INPUT,
            RecipeError.NOT_ENOUGH_SECONDARY_INPUT,
            RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT,
            RecipeError.NOT_ENOUGH_OUTPUT_SPACE);

    private IChemicalTank gasTank;
    private IChemicalTank infusionTank;
    private BasicFluidTank outputTank;
    private MachineEnergyContainer<BEAbstractInfusingCondensentrator> energyContainer;

    private ChemicalInventorySlot gasSlot;
    private ChemicalInventorySlot infusionSlot;
    private EnergyInventorySlot energySlot;
    private long lastEnergyUsage = 0L;

    private final IInputHandler<ChemicalStack> gasInputHandler;
    private final IInputHandler<ChemicalStack> infusionInputHandler;
    private final IOutputHandler<FluidStack> outputHandler;

    protected BEAbstractInfusingCondensentrator(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state, TRACKED_ERROR_TYPES);

        ConfigInfo itemConfig = configComponent.getConfig(TransmissionType.ITEM);
        itemConfig.addSlotInfo(DataType.INPUT_1, new InventorySlotInfo(true, false, gasSlot));
        itemConfig.addSlotInfo(DataType.INPUT_2, new InventorySlotInfo(true, false, infusionSlot));
        itemConfig.addSlotInfo(DataType.ENERGY, new InventorySlotInfo(true, true, energySlot));
        ConfigInfo chemicalConfig = AMESideConfig.setupInputConfig(configComponent, TransmissionType.CHEMICAL, gasTank);
        chemicalConfig.addSlotInfo(DataType.INPUT, new ChemicalSlotInfo(true, false, gasTank, infusionTank));
        chemicalConfig.addSlotInfo(DataType.INPUT_1, new ChemicalSlotInfo(true, false, gasTank));
        chemicalConfig.addSlotInfo(DataType.INPUT_2, new ChemicalSlotInfo(true, false, infusionTank));
        AMESideConfig.setupOutputConfig(configComponent, TransmissionType.FLUID, outputTank, RelativeSide.values());
        AMESideConfig.setupInputConfig(configComponent, TransmissionType.ENERGY, energyContainer);
        ejectorComponent = new TileComponentEjector(this, () -> 0l, this::initFluidTankCapacity)
                .setOutputData(configComponent, TransmissionType.FLUID, TransmissionType.ITEM);
        gasInputHandler = InputHelper.getInputHandler(gasTank, RecipeError.NOT_ENOUGH_INPUT);
        infusionInputHandler = InputHelper.getInputHandler(infusionTank, RecipeError.NOT_ENOUGH_SECONDARY_INPUT);
        outputHandler = OutputHelper.getOutputHandler(outputTank, RecipeError.NOT_ENOUGH_OUTPUT_SPACE);
    }

    @NotNull
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener,
            IContentsListener recipeCacheListener, IContentsListener recipeCacheUnpauseListener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        builder.addSlot(gasSlot = ChemicalInventorySlot.fillOrConvert(gasTank, this::getLevel, listener, 69, 55));
        builder.addSlot(infusionSlot = ChemicalInventorySlot.fillOrConvert(infusionTank, this::getLevel, listener,
                17, 35));
        builder.addSlot(energySlot = EnergyInventorySlot.fillOrConvert(energyContainer, this::getLevel,
                listener, 143, 35));
        return builder.build();
    }

    @NotNull
    @Override
    protected IFluidTankHolder getInitialFluidTanks(IContentsListener listener,
            IContentsListener recipeCacheListener, IContentsListener recipeCacheUnpauseListener) {
        FluidTankHelper builder = FluidTankHelper.forSideWithConfig(this);
        builder.addTank(outputTank = BasicFluidTank.output(initFluidTankCapacity(), recipeCacheListener));
        return builder.build();
    }

    @NotNull
    @Override
    protected IChemicalTankHolder getInitialChemicalTanks(IContentsListener listener,
            IContentsListener recipeCacheListener, IContentsListener recipeCacheUnpauseListener) {
        ChemicalTankHelper builder = ChemicalTankHelper.forSideWithConfig(this);
        builder.addTank(gasTank = BasicChemicalTank.createModern(getChemicalTankCapacity(),
                ConstantPredicates.notExternal(),
                (gas, automationType) -> containsRecipeAB(gas, infusionTank.getStack()),
                this::containsRecipeA,
                ChemicalAttributeValidator.ALWAYS_ALLOW, recipeCacheListener));
        builder.addTank(infusionTank = BasicChemicalTank.createModern(getChemicalTankCapacity(),
                ConstantPredicates.alwaysTrueBi(),
                (infusion, automationType) -> containsRecipeBA(gasTank.getStack(), infusion),
                this::containsRecipeB, recipeCacheListener));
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

    protected boolean onUpdateServer() {
        boolean sendUpdate = super.onUpdateServer();
        gasSlot.fillTankOrConvert();
        infusionSlot.fillTankOrConvert();
        energySlot.fillContainerOrConvert();
        lastEnergyUsage = recipeCacheLookupMonitor.updateAndProcess(energyContainer);
        return sendUpdate;
    }

    @Override
    public void dump() {
        infusionTank.setEmpty();
    }

    @Override
    public @NotNull IMekanismRecipeTypeProvider<BiChemicalRecipeInput, GasInfusionToFluidRecipe, GasInfusion<GasInfusionToFluidRecipe>> getRecipeType() {
        return AMERecipeTypes.INFUSING_CONDENSE;
    }

    @Override
    public @Nullable GasInfusionToFluidRecipe getRecipe(int cacheIndex) {
        return findFirstRecipe(gasInputHandler, infusionInputHandler);
    }

    @Override
    public @NotNull CachedRecipe<GasInfusionToFluidRecipe> createNewCachedRecipe(
            @NotNull GasInfusionToFluidRecipe recipe, int cacheIndex) {
        return new GasInfusionToFluidCachedRecipe(recipe, recheckAllRecipeErrors, gasInputHandler, infusionInputHandler,
                outputHandler)
                .setErrorsChanged(this::onErrorsChanged)
                .setCanHolderFunction(this::canFunction)
                .setActive(this::setActive)
                .setEnergyRequirements(energyContainer::getEnergyPerTick, energyContainer)
                .setOnFinish(this::markForSave)
                .setBaselineMaxOperations(this::getBaselineMaxOperations);
    }

    protected abstract int getBaselineMaxOperations();

    protected abstract int initFluidTankCapacity();

    protected abstract long getChemicalTankCapacity();

    public BasicFluidTank getOutputTank() {
        return outputTank;
    }

    public IChemicalTank getGasTank() {
        return gasTank;
    }

    public IChemicalTank getInfusionTank() {
        return infusionTank;
    }

    public MachineEnergyContainer<BEAbstractInfusingCondensentrator> getEnergyContainer() {
        return energyContainer;
    }

    public long getEnergyUsage() {
        return lastEnergyUsage;
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableLong.create(this::getEnergyUsage, v -> lastEnergyUsage = v));
    }

}
