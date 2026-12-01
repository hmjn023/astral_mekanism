package astral_mekanism.block.blockentity.basemachine;

import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import astral_mekanism.recipes.output.IncomparableReactionOutputHandler;
import astral_mekanism.util.AMESideConfig;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.api.chemical.attribute.ChemicalAttributeValidator;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.math.MathUtils;
import net.minecraft.core.Holder;
import mekanism.api.recipes.PressurizedReactionRecipe;
import mekanism.api.recipes.PressurizedReactionRecipe.PressurizedReactionRecipeOutput;
import mekanism.api.recipes.cache.CachedRecipe;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.api.recipes.cache.PressurizedReactionCachedRecipe;
import mekanism.api.recipes.inputs.IInputHandler;
import mekanism.api.recipes.inputs.InputHelper;
import mekanism.api.recipes.outputs.IOutputHandler;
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
import mekanism.common.config.MekanismConfig;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.inventory.warning.WarningTracker.WarningType;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.recipe.IMekanismRecipeTypeProvider;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.recipe.lookup.ITripleRecipeLookupHandler.ItemFluidChemicalRecipeLookupHandler;
import mekanism.common.recipe.lookup.cache.InputRecipeCache.ItemFluidChemical;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.machine.TileEntityPressurizedReactionChamber;
import mekanism.common.tile.prefab.TileEntityRecipeMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import mekanism.api.recipes.vanilla_input.ReactionRecipeInput;

public abstract class BEAMEPressurizedReactionChamber extends TileEntityRecipeMachine<PressurizedReactionRecipe>
        implements ItemFluidChemicalRecipeLookupHandler<PressurizedReactionRecipe> {
    public static final RecipeError NOT_ENOUGH_ITEM_INPUT_ERROR =
            TileEntityPressurizedReactionChamber.NOT_ENOUGH_ITEM_INPUT_ERROR;
    public static final RecipeError NOT_ENOUGH_FLUID_INPUT_ERROR =
            TileEntityPressurizedReactionChamber.NOT_ENOUGH_FLUID_INPUT_ERROR;
    public static final RecipeError NOT_ENOUGH_CHEMICAL_INPUT_ERROR =
            TileEntityPressurizedReactionChamber.NOT_ENOUGH_CHEMICAL_INPUT_ERROR;
    public static final RecipeError NOT_ENOUGH_SPACE_ITEM_OUTPUT_ERROR =
            TileEntityPressurizedReactionChamber.NOT_ENOUGH_SPACE_ITEM_OUTPUT_ERROR;
    public static final RecipeError NOT_ENOUGH_SPACE_GAS_OUTPUT_ERROR =
            TileEntityPressurizedReactionChamber.NOT_ENOUGH_SPACE_GAS_OUTPUT_ERROR;
    private static final List<RecipeError> TRACKED_ERROR_TYPES = List.of(
            RecipeError.NOT_ENOUGH_ENERGY,
            NOT_ENOUGH_ITEM_INPUT_ERROR,
            NOT_ENOUGH_FLUID_INPUT_ERROR,
            NOT_ENOUGH_CHEMICAL_INPUT_ERROR,
            NOT_ENOUGH_SPACE_ITEM_OUTPUT_ERROR,
            NOT_ENOUGH_SPACE_GAS_OUTPUT_ERROR,
            RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT);

    private BasicFluidTank inputFluidTank;
    private IChemicalTank inputGasTank;
    private IChemicalTank outputGasTank;

    private long recipeEnergyRequired = 0L;
    private final IOutputHandler<@NotNull PressurizedReactionRecipeOutput> outputHandler;
    private final IInputHandler<@NotNull ItemStack> itemInputHandler;
    private final IInputHandler<@NotNull FluidStack> fluidInputHandler;
    private final IInputHandler<@NotNull ChemicalStack> gasInputHandler;
    InputInventorySlot inputSlot;
    OutputInventorySlot outputSlot;
    EnergyInventorySlot energySlot;
    private MachineEnergyContainer<BEAMEPressurizedReactionChamber> energyContainer;
    private long lastEnergyUsage = 0L;

    public BEAMEPressurizedReactionChamber(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state, TRACKED_ERROR_TYPES);

        AMESideConfig.setupInputConfig(configComponent, TransmissionType.ENERGY, energyContainer);
        AMESideConfig.setupItemIOConfig(configComponent, inputSlot, outputSlot, energySlot);
        AMESideConfig.setupIOConfig(configComponent, TransmissionType.CHEMICAL, inputGasTank, outputGasTank,
                RelativeSide.RIGHT, false, true)
                .setEjecting(true);
        AMESideConfig.setupInputConfig(configComponent, TransmissionType.FLUID, inputFluidTank);
        ejectorComponent = new TileComponentEjector(this, () -> Long.MAX_VALUE);
        ejectorComponent.setOutputData(configComponent, TransmissionType.ITEM, TransmissionType.CHEMICAL)
                .setCanEject(t -> t == TransmissionType.ITEM || t == TransmissionType.CHEMICAL)
                .setCanTankEject(t -> t == outputGasTank);
        itemInputHandler = InputHelper.getInputHandler(inputSlot, NOT_ENOUGH_ITEM_INPUT_ERROR);
        fluidInputHandler = InputHelper.getInputHandler(inputFluidTank, NOT_ENOUGH_FLUID_INPUT_ERROR);
        gasInputHandler = InputHelper.getInputHandler(inputGasTank, NOT_ENOUGH_CHEMICAL_INPUT_ERROR);
        outputHandler = new IncomparableReactionOutputHandler(outputSlot, NOT_ENOUGH_SPACE_ITEM_OUTPUT_ERROR,
                outputGasTank,
                NOT_ENOUGH_SPACE_GAS_OUTPUT_ERROR);
    }

    @NotNull
    @Override
    public IChemicalTankHolder getInitialChemicalTanks(IContentsListener listener,
            IContentsListener recipeCacheListener, IContentsListener recipeCacheUnpauseListener) {
        ChemicalTankHelper builder = ChemicalTankHelper
                .forSideWithConfig(this);
        builder.addTank(inputGasTank = createInputGasTank(
                ChemicalTankHelper.radioactiveInputTankPredicate(() -> outputGasTank),
                (gas, automationType) -> containsRecipeCAB(inputSlot.getStack(), inputFluidTank.getFluid(), gas),
                this::containsRecipeC,
                ChemicalAttributeValidator.ALWAYS_ALLOW, recipeCacheListener));
        builder.addTank(outputGasTank = BasicChemicalTank.output(Long.MAX_VALUE, recipeCacheUnpauseListener));
        return builder.build();
    }

    protected abstract IChemicalTank createInputGasTank(BiPredicate<ChemicalStack, AutomationType> canExtract,
            BiPredicate<ChemicalStack, AutomationType> canInsert, Predicate<ChemicalStack> validator,
            @Nullable ChemicalAttributeValidator attributeValidator, @Nullable IContentsListener listener);

    @NotNull
    @Override
    protected IFluidTankHolder getInitialFluidTanks(IContentsListener listener, IContentsListener recipeCacheListener, IContentsListener recipeCacheUnpauseListener) {
        FluidTankHelper builder = FluidTankHelper.forSideWithConfig(this);
        builder.addTank(inputFluidTank = createInputFluidTank(
                fluid -> containsRecipeBAC(inputSlot.getStack(), fluid, inputGasTank.getStack()),
                this::containsRecipeB, recipeCacheListener));
        return builder.build();
    }

    protected abstract BasicFluidTank createInputFluidTank(Predicate<FluidStack> canInsert,
            Predicate<FluidStack> validator, @Nullable IContentsListener listener);

    @NotNull
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener,
            IContentsListener recipeCacheListener, IContentsListener recipeCacheUnpauseListener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        builder.addSlot(inputSlot = InputInventorySlot.at(
                item -> containsRecipeABC(item, inputFluidTank.getFluid(), inputGasTank.getStack()),
                this::containsRecipeA,
                recipeCacheListener, 54, 35))
                .tracksWarnings(slot -> slot.warning(WarningType.NO_MATCHING_RECIPE,
                        getWarningCheck(NOT_ENOUGH_ITEM_INPUT_ERROR)));
        builder.addSlot(outputSlot = OutputInventorySlot.at(recipeCacheUnpauseListener, 116, 35))
                .tracksWarnings(slot -> slot.warning(WarningType.NO_SPACE_IN_OUTPUT,
                        getWarningCheck(NOT_ENOUGH_SPACE_ITEM_OUTPUT_ERROR)));
        builder.addSlot(
                energySlot = EnergyInventorySlot.fillOrConvert(energyContainer, this::getLevel, listener, 141, 17));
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
        lastEnergyUsage = recipeCacheLookupMonitor.updateAndProcess(energyContainer);
        return sendUpdate;
    }

    @Override
    public @NotNull CachedRecipe<PressurizedReactionRecipe> createNewCachedRecipe(
            @NotNull PressurizedReactionRecipe recipe, int index) {
        return new PressurizedReactionCachedRecipe(recipe, recheckAllRecipeErrors, itemInputHandler, fluidInputHandler,
                gasInputHandler, outputHandler)
                .setErrorsChanged(this::onErrorsChanged)
                .setCanHolderFunction(this::canFunction)
                .setActive(this::setActive)
                .setEnergyRequirements(this::getRecipeEnergyRequired, energyContainer)
                .setBaselineMaxOperations(this::getBaselineMaxOperations)
                .setOnFinish(this::markForSave);
    }

    protected abstract int getBaselineMaxOperations();

    @Override
    public void onCachedRecipeChanged(@Nullable CachedRecipe<PressurizedReactionRecipe> cachedRecipe, int cacheIndex) {
        super.onCachedRecipeChanged(cachedRecipe, cacheIndex);
        if (cachedRecipe == null) {
            this.recipeEnergyRequired = 0L;
        } else {
            this.recipeEnergyRequired = MathUtils.addClamped(cachedRecipe.getRecipe().getEnergyRequired(),
                    MekanismConfig.usage.pressurizedReactionBase.get());
        }
    }

    public long getRecipeEnergyRequired() {
        return recipeEnergyRequired;
    }

    @Override
    public @NotNull IMekanismRecipeTypeProvider<ReactionRecipeInput, PressurizedReactionRecipe, ItemFluidChemical<PressurizedReactionRecipe>> getRecipeType() {
        return MekanismRecipeType.REACTION;
    }

    @Nullable
    @Override
    public PressurizedReactionRecipe getRecipe(int cacheIndex) {
        return findFirstRecipe(itemInputHandler, fluidInputHandler, gasInputHandler);
    }

    public MachineEnergyContainer<BEAMEPressurizedReactionChamber> getEnergyContainer() {
        return this.energyContainer;
    }

    public long getEnergyUsage() {
        return getActive() ? lastEnergyUsage : 0L;
    }

    public BasicFluidTank getFluidTank() {
        return inputFluidTank;
    }

    public IChemicalTank getInputGasTank() {
        return inputGasTank;
    }

    public IChemicalTank getOutputGasTank() {
        return outputGasTank;
    }

    public double getScaledProgress() {
        return getActive() ? 1 : 0;
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableLong.create(this::getEnergyUsage, v -> lastEnergyUsage = v));
    }

}
