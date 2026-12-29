package ame_the_valine;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import astral_mekanism.block.blockentity.elements.ExtendedComponentEjector;
import astral_mekanism.util.AMESideConfig;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.chemical.attribute.ChemicalAttributeValidator;
import mekanism.api.math.MathUtils;
import mekanism.api.recipes.cache.CachedRecipe;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.api.recipes.inputs.IInputHandler;
import mekanism.api.recipes.inputs.InputHelper;
import mekanism.api.recipes.outputs.IOutputHandler;
import mekanism.api.recipes.outputs.OutputHelper;
import mekanism.api.recipes.vanilla_input.BiChemicalRecipeInput;
import mekanism.common.capabilities.energy.BasicEnergyContainer;
import mekanism.common.capabilities.holder.chemical.ChemicalTankHelper;
import mekanism.common.capabilities.holder.chemical.IChemicalTankHolder;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.recipe.lookup.IEitherSideRecipeLookupHandler;
import mekanism.common.registration.impl.RecipeTypeRegistryObject;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.ChemicalSlotInfo;
import mekanism.common.tile.machine.TileEntityElectrolyticSeparator;
import mekanism.common.tile.prefab.TileEntityRecipeMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class ValineReactor extends TileEntityRecipeMachine<ValineRecipe>
        implements IEitherSideRecipeLookupHandler<ChemicalStack, ValineRecipe, ValineRecipe.InputCache> {
    private static final RecipeError LEFT_FULL = TileEntityElectrolyticSeparator.NOT_ENOUGH_SPACE_LEFT_OUTPUT_ERROR;
    private static final RecipeError RIGHT_FULL = TileEntityElectrolyticSeparator.NOT_ENOUGH_SPACE_RIGHT_OUTPUT_ERROR;
    private static final List<RecipeError> ERRORS = List.of(RecipeError.NOT_ENOUGH_LEFT_INPUT,
            RecipeError.NOT_ENOUGH_RIGHT_INPUT, LEFT_FULL, RIGHT_FULL, RecipeError.NOT_ENOUGH_OUTPUT_SPACE);

    private IChemicalTank inputA;
    private IChemicalTank inputB;
    private IChemicalTank outputA;
    private IChemicalTank outputB;
    private BasicEnergyContainer energy;
    private long generated;

    private final IInputHandler<ChemicalStack> leftInput;
    private final IInputHandler<ChemicalStack> rightInput;
    private final IOutputHandler<ChemicalStack> leftOutput;
    private final IOutputHandler<ChemicalStack> rightOutput;

    public ValineReactor(Holder<Block> block, BlockPos pos, BlockState state) {
        super(block, pos, state, ERRORS);
        AMESideConfig.setupOutputConfig(configComponent, TransmissionType.ENERGY, energy, RelativeSide.RIGHT);
        ConfigInfo config = configComponent.getConfig(TransmissionType.CHEMICAL);
        config.addSlotInfo(DataType.INPUT_1, new ChemicalSlotInfo(true, false, inputA));
        config.addSlotInfo(DataType.INPUT_2, new ChemicalSlotInfo(true, false, inputB));
        config.addSlotInfo(DataType.OUTPUT_1, new ChemicalSlotInfo(false, true, outputA));
        config.addSlotInfo(DataType.OUTPUT_2, new ChemicalSlotInfo(false, true, outputB));
        config.addSlotInfo(DataType.INPUT_OUTPUT, new ChemicalSlotInfo(true, true, inputA, inputB, outputA, outputB));
        config.setDataType(DataType.INPUT_1, RelativeSide.LEFT);
        config.setDataType(DataType.INPUT_2, RelativeSide.TOP);
        config.setDataType(DataType.OUTPUT_1, RelativeSide.RIGHT);
        config.setDataType(DataType.OUTPUT_2, RelativeSide.BOTTOM);
        config.setCanEject(true);
        ejectorComponent = new ExtendedComponentEjector(this, () -> Long.MAX_VALUE, () -> 0, () -> Long.MAX_VALUE)
                .setOutputData(configComponent, TransmissionType.ENERGY, TransmissionType.CHEMICAL)
                .setCanChemicalTankEject((tank, type) -> tank == outputA || tank == outputB);
        leftInput = InputHelper.getInputHandler(inputA, RecipeError.NOT_ENOUGH_LEFT_INPUT);
        rightInput = InputHelper.getInputHandler(inputB, RecipeError.NOT_ENOUGH_RIGHT_INPUT);
        leftOutput = OutputHelper.getOutputHandler(outputA, LEFT_FULL);
        rightOutput = OutputHelper.getOutputHandler(outputB, RIGHT_FULL);
    }

    @Override
    protected IEnergyContainerHolder getInitialEnergyContainers(IContentsListener listener,
            IContentsListener recipeListener, IContentsListener unpauseListener) {
        EnergyContainerHelper builder = EnergyContainerHelper.forSideWithConfig(this);
        builder.addContainer(energy = BasicEnergyContainer.output(Long.MAX_VALUE, unpauseListener));
        return builder.build();
    }

    @Override
    protected IChemicalTankHolder getInitialChemicalTanks(IContentsListener listener,
            IContentsListener recipeListener, IContentsListener unpauseListener) {
        ChemicalTankHelper builder = ChemicalTankHelper.forSideWithConfig(this);
        builder.addTank(inputA = BasicChemicalTank.createModern(Long.MAX_VALUE,
                (stack, type) -> type == AutomationType.MANUAL,
                (stack, type) -> containsRecipe(stack, inputB.getStack()), this::containsRecipe,
                ChemicalAttributeValidator.ALWAYS_ALLOW, recipeListener));
        builder.addTank(inputB = BasicChemicalTank.createModern(Long.MAX_VALUE,
                (stack, type) -> type == AutomationType.MANUAL,
                (stack, type) -> containsRecipe(stack, inputA.getStack()), this::containsRecipe,
                ChemicalAttributeValidator.ALWAYS_ALLOW, recipeListener));
        builder.addTank(outputA = BasicChemicalTank.output(Long.MAX_VALUE, unpauseListener));
        builder.addTank(outputB = BasicChemicalTank.output(Long.MAX_VALUE, unpauseListener));
        return builder.build();
    }

    @Override
    public RecipeTypeRegistryObject<BiChemicalRecipeInput, ValineRecipe, ValineRecipe.InputCache> getRecipeType() {
        return AMETheValine.RECIPES;
    }

    @Override
    public @Nullable ValineRecipe getRecipe(int cacheIndex) {
        return findFirstRecipe(leftInput, rightInput);
    }

    @Override
    public CachedRecipe<ValineRecipe> createNewCachedRecipe(ValineRecipe recipe, int cacheIndex) {
        return new Reaction(recipe)
                .setErrorsChanged(this::onErrorsChanged)
                .setCanHolderFunction(this::canFunction)
                .setActive(this::setActive)
                .setBaselineMaxOperations(() -> Integer.MAX_VALUE)
                .setOnFinish(this::markForSave);
    }

    @Override
    protected boolean onUpdateServer() {
        boolean update = super.onUpdateServer();
        generated = 0;
        recipeCacheLookupMonitor.updateAndProcess();
        return update;
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableLong.create(this::generated, value -> generated = value));
    }

    public BasicEnergyContainer energy() {
        return energy;
    }

    public long generated() {
        return generated;
    }

    private final class Reaction extends CachedRecipe<ValineRecipe> {
        private final ChemicalStack firstProduct;
        private final ChemicalStack secondProduct;
        private ChemicalStack firstFuel;
        private ChemicalStack secondFuel;

        Reaction(ValineRecipe recipe) {
            super(recipe, recheckAllRecipeErrors);
            firstProduct = recipe.leftOutput();
            secondProduct = recipe.rightOutput();
        }

        @Override
        public boolean isInputValid() {
            return recipe.test(leftInput.getInput(), rightInput.getInput());
        }

        @Override
        protected void calculateOperationsThisTick(OperationTracker tracker) {
            if (!isInputValid()) {
                tracker.mismatchedRecipe();
                return;
            }
            boolean direct = recipe.leftInput().test(leftInput.getInput()) && recipe.rightInput().test(rightInput.getInput());
            firstFuel = leftInput.getRecipeInput(direct ? recipe.leftInput() : recipe.rightInput());
            secondFuel = rightInput.getRecipeInput(direct ? recipe.rightInput() : recipe.leftInput());
            leftInput.calculateOperationsCanSupport(tracker, firstFuel);
            rightInput.calculateOperationsCanSupport(tracker, secondFuel);
            leftOutput.calculateOperationsCanSupport(tracker, firstProduct);
            rightOutput.calculateOperationsCanSupport(tracker, secondProduct);
            // Limit the batch before multiplying, even with Long.MAX_VALUE storage.
            int capacity = MathUtils.clampToInt(energy.getNeeded() / recipe.energy());
            if (capacity == 0) {
                tracker.resetProgress(RecipeError.NOT_ENOUGH_OUTPUT_SPACE);
            } else {
                tracker.updateOperations(capacity);
            }
        }

        @Override
        protected void finishProcessing(int operations) {
            leftInput.use(firstFuel, operations);
            rightInput.use(secondFuel, operations);
            leftOutput.handleOutput(firstProduct, operations);
            rightOutput.handleOutput(secondProduct, operations);
            generated = recipe.energy() * operations;
            energy.insert(generated, Action.EXECUTE, AutomationType.INTERNAL);
        }
    }
}
