package astral_mekanism.block.blockentity.normalmachine;

import java.util.Arrays;
import java.util.List;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import astral_mekanism.AMEConstants;
import astral_mekanism.recipes.cachedRecipe.AstralCraftingCachedRecipe;
import astral_mekanism.recipes.inputRecipeCache.AstralCraftingRecipeCache;
import astral_mekanism.recipes.lookup.AstralCraftingRecipeLookUpHandler;
import astral_mekanism.recipes.recipe.AstralCraftingRecipe;
import astral_mekanism.registries.AMERecipeTypes;
import astral_mekanism.util.AMESideConfig;
import mekanism.api.IContentsListener;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.inventory.IInventorySlot;
import net.minecraft.core.Holder;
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
import mekanism.common.inventory.container.slot.SlotOverlay;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.FluidInventorySlot;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.inventory.slot.chemical.ChemicalInventorySlot;
import mekanism.common.inventory.warning.WarningTracker.WarningType;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.recipe.IMekanismRecipeTypeProvider;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.prefab.TileEntityProgressMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

public class BEAstralCrafter extends TileEntityProgressMachine<AstralCraftingRecipe>
        implements AstralCraftingRecipeLookUpHandler {

    public static final RecipeError[] NOT_ENOUGH_ITEMS = new RecipeError[] {
            RecipeError.create(), RecipeError.create(), RecipeError.create(), RecipeError.create(),
            RecipeError.create(),
            RecipeError.create(), RecipeError.create(), RecipeError.create(), RecipeError.create(),
            RecipeError.create(),
            RecipeError.create(), RecipeError.create(), RecipeError.create(), RecipeError.create(),
            RecipeError.create(),
            RecipeError.create(), RecipeError.create(), RecipeError.create(), RecipeError.create(),
            RecipeError.create(),
            RecipeError.create(), RecipeError.create(), RecipeError.create(), RecipeError.create(), RecipeError.create()
    };
    public static final RecipeError NOT_ENOUGH_FLUID = RecipeError.create();
    public static final RecipeError NOT_ENOUGH_GAS = RecipeError.create();

    public static final List<RecipeError> TRACKED_ERROR_TYPES = List.of(
            RecipeError.NOT_ENOUGH_ENERGY,
            NOT_ENOUGH_ITEMS[0],
            NOT_ENOUGH_ITEMS[1],
            NOT_ENOUGH_ITEMS[2],
            NOT_ENOUGH_ITEMS[3],
            NOT_ENOUGH_ITEMS[4],
            NOT_ENOUGH_ITEMS[5],
            NOT_ENOUGH_ITEMS[6],
            NOT_ENOUGH_ITEMS[7],
            NOT_ENOUGH_ITEMS[8],
            NOT_ENOUGH_ITEMS[9],
            NOT_ENOUGH_ITEMS[10],
            NOT_ENOUGH_ITEMS[11],
            NOT_ENOUGH_ITEMS[12],
            NOT_ENOUGH_ITEMS[13],
            NOT_ENOUGH_ITEMS[14],
            NOT_ENOUGH_ITEMS[15],
            NOT_ENOUGH_ITEMS[16],
            NOT_ENOUGH_ITEMS[17],
            NOT_ENOUGH_ITEMS[18],
            NOT_ENOUGH_ITEMS[19],
            NOT_ENOUGH_ITEMS[20],
            NOT_ENOUGH_ITEMS[21],
            NOT_ENOUGH_ITEMS[22],
            NOT_ENOUGH_ITEMS[23],
            NOT_ENOUGH_ITEMS[24],
            NOT_ENOUGH_FLUID,
            NOT_ENOUGH_GAS,
            RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT,
            RecipeError.NOT_ENOUGH_OUTPUT_SPACE);
    private InputInventorySlot[] inputSlots;
    private BasicFluidTank fluidTank;
    private IChemicalTank gasTank;
    private OutputInventorySlot outputSlot;
    private MachineEnergyContainer<BEAstralCrafter> energyContainer;
    private FluidInventorySlot fluidSlot;
    private ChemicalInventorySlot gasSlot;
    private EnergyInventorySlot energySlot;
    private final IInputHandler<ItemStack>[] itemInputHandlers;
    private final IInputHandler<FluidStack> fluidInputHandler;
    private final IInputHandler<ChemicalStack> gasInputHandler;
    private final IOutputHandler<ItemStack> outputHandler;

    public static final int CRAFTING_TICKS = 100;

    @SuppressWarnings("unchecked")
    public BEAstralCrafter(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state, TRACKED_ERROR_TYPES, CRAFTING_TICKS);

        AMESideConfig.setupInputConfig(configComponent, TransmissionType.ENERGY, energyContainer);
        AMESideConfig.setupItemIOConfig(configComponent, List.<IInventorySlot>of(inputSlots),
                List.<IInventorySlot>of(outputSlot),
                energySlot, false);
        AMESideConfig.setupInputConfig(configComponent, TransmissionType.FLUID, fluidTank);
        AMESideConfig.setupInputConfig(configComponent, TransmissionType.CHEMICAL, gasTank);
        ejectorComponent = new TileComponentEjector(this);
        ejectorComponent.setOutputData(configComponent, TransmissionType.ITEM);
        this.itemInputHandlers = new IInputHandler[25];
        for (int i = 0; i < 25; i++) {
            this.itemInputHandlers[i] = InputHelper.getInputHandler(inputSlots[i], NOT_ENOUGH_ITEMS[i]);
        }
        this.fluidInputHandler = InputHelper.getInputHandler(fluidTank, NOT_ENOUGH_FLUID);
        this.gasInputHandler = InputHelper.getInputHandler(gasTank, NOT_ENOUGH_GAS);
        this.outputHandler = OutputHelper.getOutputHandler(outputSlot, RecipeError.NOT_ENOUGH_OUTPUT_SPACE);
    }

    @NotNull
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener,
            IContentsListener recipeCacheListener, IContentsListener recipeCacheUnpauseListener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        builder.addSlot(fluidSlot = FluidInventorySlot.fill(fluidTank, recipeCacheListener, 8, 90))
                .setSlotOverlay(SlotOverlay.MINUS);
        builder.addSlot(gasSlot = ChemicalInventorySlot.fill(gasTank, recipeCacheListener, 26, 90))
                .setSlotOverlay(SlotOverlay.MINUS);
        builder.addSlot(energySlot = EnergyInventorySlot.fill(energyContainer, recipeCacheListener, 170, 18));
        inputSlots = new InputInventorySlot[25];
        for (int i : AMEConstants.ZERO_24) {
            builder.addSlot(inputSlots[i] = InputInventorySlot.at(
                    stack -> containsInputItemOther(stack, i,
                            Arrays.stream(inputSlots).map(IInventorySlot::getStack).toArray(ItemStack[]::new),
                            fluidTank.getFluid(), gasTank.getStack()),
                    stack -> containsInputItem(stack, i),
                    recipeCacheListener,
                    44 + (i % 5) * 18, 18 + (i / 5) * 18))
                    .tracksWarnings(
                            slot -> slot.warning(WarningType.NO_MATCHING_RECIPE, getWarningCheck(NOT_ENOUGH_ITEMS[i])));
        }
        builder.addSlot(outputSlot = OutputInventorySlot.at(recipeCacheListener, 170, 54))
                .tracksWarnings(slot -> slot.warning(
                        WarningType.NO_SPACE_IN_OUTPUT, getWarningCheck(RecipeError.NOT_ENOUGH_OUTPUT_SPACE)));
        return builder.build();
    }

    @NotNull
    @Override
    protected IFluidTankHolder getInitialFluidTanks(IContentsListener listener,
            IContentsListener recipeCacheListener, IContentsListener recipeCacheUnpauseListener) {
        FluidTankHelper builder = FluidTankHelper.forSideWithConfig(this);
        builder.addTank(fluidTank = BasicFluidTank.input(10000,
                stack -> containsInputFluidOther(stack,
                        Arrays.stream(inputSlots).map(IInventorySlot::getStack).toArray(ItemStack[]::new),
                        gasTank.getStack()),
                this::containsInputFluid, recipeCacheListener));
        return builder.build();
    }

    @NotNull
    @Override
    protected IChemicalTankHolder getInitialChemicalTanks(IContentsListener listener,
            IContentsListener recipeCacheListener, IContentsListener recipeCacheUnpauseListener) {
        ChemicalTankHelper builder = ChemicalTankHelper
                .forSideWithConfig(this);
        builder.addTank(gasTank = BasicChemicalTank.input(10000,
                gas -> containsInputGasOther(gas,
                        Arrays.stream(inputSlots).map(IInventorySlot::getStack).toArray(ItemStack[]::new),
                        fluidTank.getFluid()),
                this::containsInputGas, recipeCacheListener));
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
        fluidSlot.fillTank();
        gasSlot.fillTankOrConvert();
        recipeCacheLookupMonitor.updateAndProcess();
        return sendUpdate;
    }

    @Override
    public @NotNull CachedRecipe<AstralCraftingRecipe> createNewCachedRecipe(@NotNull AstralCraftingRecipe recipe,
            int cacheIndex) {
        return new AstralCraftingCachedRecipe(recipe, recheckAllRecipeErrors, itemInputHandlers, fluidInputHandler,
                gasInputHandler, outputHandler)
                .setErrorsChanged(this::onErrorsChanged)
                .setCanHolderFunction(this::canFunction)
                .setActive(this::setActive)
                .setEnergyRequirements(energyContainer::getEnergyPerTick, energyContainer)
                .setRequiredTicks(this::getTicksRequired)
                .setOnFinish(this::markForSave)
                .setOperatingTicksChanged(this::setOperatingTicks);
    }

    @Override
    public @Nullable AstralCraftingRecipe getRecipe(int arg0) {
        return this.findFirstRecipe(itemInputHandlers, fluidInputHandler, gasInputHandler);
    }

    @Override
    public @NotNull IMekanismRecipeTypeProvider<AstralCraftingRecipe.Input, AstralCraftingRecipe, AstralCraftingRecipeCache> getRecipeType() {
        return AMERecipeTypes.ASTRAL_CRAFTING;
    }

    public MachineEnergyContainer<BEAstralCrafter> getEnergyContainer() {
        return energyContainer;
    }

    public BasicFluidTank getFluidTank() {
        return fluidTank;
    }

    public IChemicalTank getGasTank() {
        return gasTank;
    }

    public long getEnergyUsage() {
        return getActive() ? energyContainer.getEnergyPerTick() : 0L;
    }

}
