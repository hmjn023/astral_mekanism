package astral_mekanism.block.blockentity.basemachine;

import java.util.Set;
import java.util.List;
import java.util.function.Predicate;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import astral_mekanism.block.blockentity.base.BlockEntityRecipeMachine;
import astral_mekanism.block.blockentity.interf.IGreenHouse;
import astral_mekanism.generalrecipe.cachedrecipe.CropSoilCachedRecipe;
import astral_mekanism.generalrecipe.cachedrecipe.CropSoilCachedRecipe.HarvestEntriesOutputHandler;
import astral_mekanism.generalrecipe.cachedrecipe.ICachedRecipe;
import astral_mekanism.generalrecipe.recipe.CropSoilRecipe;
import astral_mekanism.util.AMESideConfig;
import mekanism.api.IContentsListener;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.api.inventory.IInventorySlot;
import net.minecraft.core.Holder;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.api.recipes.inputs.IInputHandler;
import mekanism.api.recipes.inputs.InputHelper;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.capabilities.fluid.BasicFluidTank;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.fluid.FluidTankHelper;
import mekanism.common.capabilities.holder.fluid.IFluidTankHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.slot.SlotOverlay;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.FluidInventorySlot;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.TileComponentEjector;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

public abstract class BETickWorkGreenHouse extends BlockEntityRecipeMachine<CropSoilRecipe>
        implements IGreenHouse {

    private BasicFluidTank fluidTank;
    private MachineEnergyContainer<BETickWorkGreenHouse> energyContainer;

    private InputInventorySlot cropSlot;
    private InputInventorySlot soilSlot;
    private OutputInventorySlot[] outputSlots;
    private FluidInventorySlot fluidSlot;
    private EnergyInventorySlot energySlot;
    private long lastEnergyUsage = 0L;

    private final IInputHandler<ItemStack> cropHandler;
    private final IInputHandler<ItemStack> soilHandler;
    private final IInputHandler<FluidStack> fluidHandler;
    private final HarvestEntriesOutputHandler outputHandler;

    protected BETickWorkGreenHouse(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state, TRACKED_ERROR_TYPES);
        AMESideConfig.setupItemIOConfig(configComponent, List.<IInventorySlot>of(cropSlot, soilSlot),
                List.<IInventorySlot>of(outputSlots), energySlot, false);
        AMESideConfig.setupInputConfig(configComponent, TransmissionType.FLUID, fluidTank);
        AMESideConfig.setupInputConfig(configComponent, TransmissionType.ENERGY, energyContainer);
        ejectorComponent = new TileComponentEjector(this).setOutputData(configComponent, TransmissionType.ITEM);
        cropHandler = InputHelper.getInputHandler(cropSlot, RecipeError.NOT_ENOUGH_INPUT);
        soilHandler = InputHelper.getInputHandler(soilSlot, RecipeError.NOT_ENOUGH_INPUT);
        fluidHandler = InputHelper.getInputHandler(fluidTank, RecipeError.NOT_ENOUGH_INPUT);
        outputHandler = new HarvestEntriesOutputHandler(RecipeError.NOT_ENOUGH_OUTPUT_SPACE, outputSlots);
    }

    @NotNull
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener,
            IContentsListener recipeCacheListener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        builder.addSlot(cropSlot = InputInventorySlot.at(
                stack -> containsRecipeCropOther(stack, soilSlot.getStack(), fluidTank.getFluid()),
                this::containsRecipeCrop, recipeCacheListener, 46, 26));
        builder.addSlot(soilSlot = InputInventorySlot.at(
                stack -> containsRecipeSoilOther(cropSlot.getStack(), stack, fluidTank.getFluid()),
                this::containsRecipeSoil, recipeCacheListener, 46, 44));
        outputSlots = new OutputInventorySlot[12];
        for (int i = 0; i < 12; i++) {
            builder.addSlot(outputSlots[i] = OutputInventorySlot.at(listener, i % 4 * 18 + 98, i / 4 * 18 + 17));
        }
        builder.addSlot(fluidSlot = FluidInventorySlot.fill(fluidTank, listener, 10, 53))
                .setSlotOverlay(SlotOverlay.MINUS);
        builder.addSlot(
                energySlot = EnergyInventorySlot.fillOrConvert(energyContainer, this::getLevel, listener, 10, 17));
        return builder.build();
    }

    @NotNull
    @Override
    protected IFluidTankHolder getInitialFluidTanks(IContentsListener listener,
            IContentsListener recipeCacheListener) {
        FluidTankHelper builder = FluidTankHelper.forSideWithConfig(this);
        builder.addTank(fluidTank = createFluidTank(
                stack -> containsRecipeFluidOther(cropSlot.getStack(), soilSlot.getStack(), stack),
                this::containsRecipeFluid, recipeCacheListener));
        return builder.build();
    }

    protected abstract BasicFluidTank createFluidTank(Predicate<FluidStack> canInsert, Predicate<FluidStack> validator,
            IContentsListener listener);

    @NotNull
    @Override
    protected IEnergyContainerHolder getInitialEnergyContainers(IContentsListener listener,
            IContentsListener recipeCacheListener) {
        EnergyContainerHelper builder = EnergyContainerHelper.forSideWithConfig(this);
        builder.addContainer(energyContainer = MachineEnergyContainer.input(this, listener));
        return builder.build();
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdate = super.onUpdateServer();
        energySlot.fillContainerOrConvert();
        fluidSlot.fillTank();
        lastEnergyUsage = recipeCacheLookupMonitor.updateAndProcess(energyContainer);
        return sendUpdate;
    }

    @Override
    public @Nullable CropSoilRecipe getRecipe(int cacheIndex) {
        return findFirstRecipe(cropHandler, soilHandler, fluidHandler);
    }

    @Override
    public @NotNull ICachedRecipe<CropSoilRecipe> createNewCachedRecipe(@NotNull CropSoilRecipe recipe,
            int cacheIndex) {
        return new CropSoilCachedRecipe(recipe, recheckAllRecipeErrors, cropHandler, soilHandler, outputHandler,
                fluidHandler, this)
                .setErrorsChanged(this::onErrorsChanged)
                .setCanHolderFunction(this::canFunction)
                .setEnergyRequirements(energyContainer::getEnergyPerTick, energyContainer)
                .setActive(this::setActive)
                .setOnFinish(this::markForSave)
                .setBaselineMaxOperations(this::getBaselineMaxOperations);
    }

    protected abstract int getBaselineMaxOperations();

    @Override
    public IExtendedFluidTank getFluidTank() {
        return fluidTank;
    }

    @Override
    public MachineEnergyContainer<BETickWorkGreenHouse> getEnergyContainer() {
        return energyContainer;
    }

    @Override
    public double getScaledProgress() {
        return getActive() ? 1 : 0;
    }

    @Override
    public long getEnergyUsage() {
        return lastEnergyUsage;
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableLong.create(this::getEnergyUsage, v -> lastEnergyUsage = v));
    }
}
