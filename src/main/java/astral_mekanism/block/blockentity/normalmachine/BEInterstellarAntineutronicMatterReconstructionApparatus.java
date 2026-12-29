package astral_mekanism.block.blockentity.normalmachine;

import java.util.List;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import astral_mekanism.block.blockentity.interf.IHasCustomSizeContainer;
import astral_mekanism.enums.AMEUpgrade;
import astral_mekanism.recipes.cachedRecipe.ReconstructionCachedRecipe;
import astral_mekanism.recipes.recipe.ReconstructionRecipe;
import astral_mekanism.registries.AMERecipeTypes;
import astral_mekanism.util.AMESideConfig;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.Upgrade;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.api.chemical.attribute.ChemicalAttributeValidator;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.math.MathUtils;
import net.minecraft.core.Holder;
import mekanism.api.recipes.PressurizedReactionRecipe.PressurizedReactionRecipeOutput;
import mekanism.api.recipes.cache.CachedRecipe;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.api.recipes.inputs.IInputHandler;
import mekanism.api.recipes.inputs.InputHelper;
import mekanism.api.recipes.outputs.IOutputHandler;
import mekanism.api.recipes.outputs.OutputHelper;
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
import mekanism.common.inventory.container.sync.SyncableBoolean;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.inventory.warning.WarningTracker.WarningType;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.recipe.IMekanismRecipeTypeProvider;
import mekanism.common.recipe.lookup.ITripleRecipeLookupHandler.ItemFluidChemicalRecipeLookupHandler;
import mekanism.common.recipe.lookup.cache.InputRecipeCache.ItemFluidChemical;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.prefab.TileEntityProgressMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import mekanism.api.recipes.vanilla_input.ReactionRecipeInput;

public class BEInterstellarAntineutronicMatterReconstructionApparatus
        extends TileEntityProgressMachine<ReconstructionRecipe> implements
        ItemFluidChemicalRecipeLookupHandler<ReconstructionRecipe>,
        IHasCustomSizeContainer {

    public static final long BASE_ENERGY_PER_TICK = 2_000_000_000L;

    public static final RecipeError NOT_ENOUGH_ITEM_INPUT_ERROR = RecipeError.create();
    public static final RecipeError NOT_ENOUGH_FLUID_INPUT_ERROR = RecipeError.create();
    public static final RecipeError NOT_ENOUGH_GAS_INPUT_ERROR = RecipeError.create();
    public static final RecipeError NOT_ENOUGH_SPACE_ITEM_OUTPUT_ERROR = RecipeError.create();
    public static final RecipeError NOT_ENOUGH_SPACE_GAS_OUTPUT_ERROR = RecipeError.create();
    private static final List<RecipeError> TRACKED_ERROR_TYPES = List.of(
            RecipeError.NOT_ENOUGH_ENERGY,
            NOT_ENOUGH_ITEM_INPUT_ERROR,
            NOT_ENOUGH_FLUID_INPUT_ERROR,
            NOT_ENOUGH_GAS_INPUT_ERROR,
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
    private int recipeTicksRequired = 1000;
    private int baselineMaxOperations = 1;
    private boolean itemNotComsumed = false;
    InputInventorySlot inputSlot;
    OutputInventorySlot outputSlot;
    MachineEnergyContainer<BEInterstellarAntineutronicMatterReconstructionApparatus> energyContainer;
    private long lastEnergyUsage = 0L;

    public BEInterstellarAntineutronicMatterReconstructionApparatus(Holder<Block> blockProvider, BlockPos pos,
            BlockState state) {
        super(blockProvider, pos, state, TRACKED_ERROR_TYPES, 1000);

        AMESideConfig.setupIOConfig(configComponent, TransmissionType.ITEM, inputSlot, outputSlot, RelativeSide.RIGHT);
        AMESideConfig.setupInputConfig(configComponent, TransmissionType.FLUID, inputFluidTank);
        AMESideConfig.setupIOConfig(configComponent, TransmissionType.CHEMICAL, inputGasTank, outputGasTank,
                RelativeSide.RIGHT, false, true)
                .setEjecting(true);
        AMESideConfig.setupInputConfig(configComponent, TransmissionType.ENERGY, energyContainer);

        ejectorComponent = new TileComponentEjector(this, () -> Long.MAX_VALUE);
        ejectorComponent.setOutputData(configComponent, TransmissionType.ITEM, TransmissionType.CHEMICAL)
                .setCanTankEject(tank -> tank != inputGasTank);

        itemInputHandler = InputHelper.getInputHandler(inputSlot, NOT_ENOUGH_ITEM_INPUT_ERROR);
        fluidInputHandler = InputHelper.getInputHandler(inputFluidTank, NOT_ENOUGH_FLUID_INPUT_ERROR);
        gasInputHandler = InputHelper.getInputHandler(inputGasTank, NOT_ENOUGH_GAS_INPUT_ERROR);
        outputHandler = OutputHelper.getOutputHandler(outputSlot, NOT_ENOUGH_SPACE_ITEM_OUTPUT_ERROR, outputGasTank,
                NOT_ENOUGH_SPACE_GAS_OUTPUT_ERROR);
    }

    @NotNull
    @Override
    public IChemicalTankHolder getInitialChemicalTanks(IContentsListener listener,
            IContentsListener recipeCacheListener, IContentsListener recipeCacheUnpauseListener) {
        ChemicalTankHelper builder = ChemicalTankHelper
                .forSideWithConfig(this);
        builder.addTank(inputGasTank = BasicChemicalTank.createModern(Long.MAX_VALUE,
                ChemicalTankHelper.radioactiveInputTankPredicate(() -> outputGasTank),
                (gas, automationType) -> containsRecipeCAB(inputSlot.getStack(), inputFluidTank.getFluid(), gas),
                this::containsRecipeC,
                ChemicalAttributeValidator.ALWAYS_ALLOW, recipeCacheListener));
        builder.addTank(outputGasTank = BasicChemicalTank.output(Long.MAX_VALUE, recipeCacheUnpauseListener));
        return builder.build();
    }

    @NotNull
    @Override
    protected IFluidTankHolder getInitialFluidTanks(IContentsListener listener, IContentsListener recipeCacheListener, IContentsListener recipeCacheUnpauseListener) {
        FluidTankHelper builder = FluidTankHelper.forSideWithConfig(this);
        builder.addTank(inputFluidTank = BasicFluidTank.input(Integer.MAX_VALUE,
                fluid -> containsRecipeBAC(inputSlot.getStack(), fluid, inputGasTank.getStack()),
                this::containsRecipeB, recipeCacheListener));
        return builder.build();
    }

    @NotNull
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener,
            IContentsListener recipeCacheListener, IContentsListener recipeCacheUnpauseListener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        builder.addSlot(inputSlot = InputInventorySlot.at(
                item -> containsRecipeABC(item, inputFluidTank.getFluid(), inputGasTank.getStack()),
                this::containsRecipeA,
                recipeCacheListener, 51, 40))
                .tracksWarnings(slot -> slot.warning(WarningType.NO_MATCHING_RECIPE,
                        getWarningCheck(NOT_ENOUGH_ITEM_INPUT_ERROR)));
        builder.addSlot(outputSlot = OutputInventorySlot.at(recipeCacheUnpauseListener, 155, 40))
                .tracksWarnings(slot -> slot.warning(WarningType.NO_SPACE_IN_OUTPUT,
                        getWarningCheck(NOT_ENOUGH_SPACE_ITEM_OUTPUT_ERROR)));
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
        lastEnergyUsage = recipeCacheLookupMonitor.updateAndProcess(energyContainer);
        return sendUpdate;
    }

    @Override
    public @NotNull IMekanismRecipeTypeProvider<ReactionRecipeInput, ReconstructionRecipe, ItemFluidChemical<ReconstructionRecipe>> getRecipeType() {
        return AMERecipeTypes.RECONSTRUCTION;
    }

    @Override
    public @Nullable ReconstructionRecipe getRecipe(int cacheIndex) {
        return findFirstRecipe(itemInputHandler, fluidInputHandler, gasInputHandler);
    }

    @Override
    public @NotNull CachedRecipe<ReconstructionRecipe> createNewCachedRecipe(@NotNull ReconstructionRecipe recipe,
            int cacheIndex) {
        return new ReconstructionCachedRecipe(recipe, recheckAllRecipeErrors, itemInputHandler, fluidInputHandler,
                gasInputHandler, outputHandler)
                .setErrorsChanged(this::onErrorsChanged)
                .setCanHolderFunction(this::canFunction)
                .setActive(this::setActive)
                .setEnergyRequirements(energyContainer::getEnergyPerTick, energyContainer)
                .setRequiredTicks(this::getTicksRequired)
                .setBaselineMaxOperations(this::getBaselineMaxOperations)
                .setOnFinish(this::markForSave)
                .setOperatingTicksChanged(this::setOperatingTicks);
    }

    @Override
    public void onCachedRecipeChanged(@Nullable CachedRecipe<ReconstructionRecipe> cachedRecipe, int cacheIndex) {
        super.onCachedRecipeChanged(cachedRecipe, cacheIndex);
        ReconstructionRecipe recipe = cachedRecipe == null ? null : cachedRecipe.getRecipe();
        recipeEnergyRequired = recipe == null ? 0L : recipe.getEnergyRequired();
        recipeTicksRequired = recipe == null ? 1_000 : Math.max(1, recipe.getDuration());
        itemNotComsumed = recipe != null && recipe.getItemNotConsumed();
        energyContainer.setEnergyPerTick(MathUtils.addClamped(recipeEnergyRequired, BASE_ENERGY_PER_TICK));
        recalculateSpeed();
    }

    @Override
    public void recalculateUpgrades(Upgrade upgrade) {
        super.recalculateUpgrades(upgrade);
        if (upgrade == AMEUpgrade.STARDUST_SPEED.getValue()) {
            recalculateSpeed();
        }
    }

    private void recalculateSpeed() {
        int st = upgradeComponent.getUpgrades(AMEUpgrade.STARDUST_SPEED.getValue());
        ticksRequired = Math.max(1, recipeTicksRequired / (1 << st));
        baselineMaxOperations = Math.max(1, (1 << st) / recipeTicksRequired);
    }

    private int getBaselineMaxOperations() {
        return baselineMaxOperations;
    }

    public double getProcessingSpeed() {
        if (!getActive()) {
            return 0;
        }
        return ticksRequired > 1 ? 1 / (double) ticksRequired : baselineMaxOperations;
    }

    public long getEnergyUsage() {
        return lastEnergyUsage;
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableLong.create(this::getEnergyUsage, v -> lastEnergyUsage = v));
        container.track(SyncableInt.create(this::getBaselineMaxOperations, v -> baselineMaxOperations = v));
        container.track(SyncableInt.create(() -> recipeTicksRequired, v -> recipeTicksRequired = v));
        container.track(SyncableBoolean.create(() -> itemNotComsumed, v -> itemNotComsumed = v));
    }

    public boolean getItemNotConsumed() {
        return itemNotComsumed;
    }

    public int getInventoryXOffset() {
        return IHasCustomSizeContainer.super.getInventoryXOffset() + 23;
    }

    public int getInventoryYOffset() {
        return IHasCustomSizeContainer.super.getInventoryYOffset() + 16;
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

    public MachineEnergyContainer<BEInterstellarAntineutronicMatterReconstructionApparatus> getEnergyContainer() {
        return energyContainer;
    }

}
