package astral_mekanism.block.blockentity.normalmachine;

import java.util.List;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import astral_mekanism.block.blockentity.base.BlockEntityProgressMachine;
import astral_mekanism.block.blockentity.elements.slot.DrainInfusionSlot;
import astral_mekanism.block.blockentity.interf.IEssentialEnergizedSmelter;
import astral_mekanism.enums.AMEUpgrade;
import astral_mekanism.generalrecipe.GeneralRecipeType;
import astral_mekanism.generalrecipe.IUnifiedRecipeTypeProvider;
import astral_mekanism.generalrecipe.cachedrecipe.EssentialSmeltingCachedRecipe;
import astral_mekanism.generalrecipe.cachedrecipe.GeneralCachedRecipe;
import astral_mekanism.generalrecipe.lookup.cache.recipe.SingleInputGeneralRecipeCache.GeneralSingleItem;
import astral_mekanism.recipes.output.AMOutputHelper;
import astral_mekanism.recipes.output.ItemInfuseOutput;
import astral_mekanism.util.AMESideConfig;
import mekanism.api.IContentsListener;
import mekanism.api.SerializationConstants;
import mekanism.api.RelativeSide;
import mekanism.api.Upgrade;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalStack;
import net.minecraft.core.Holder;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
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
import mekanism.common.inventory.container.sync.SyncableEnum;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.inventory.warning.WarningTracker.WarningType;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.TileEntityChemicalTank.GasMode;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.util.NBTUtils;
import mekanism.common.util.UpgradeUtils;
import mekanism.common.registries.MekanismDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class BEEssentialEnergizedSmelter extends BlockEntityProgressMachine<SmeltingRecipe> implements
        IEssentialEnergizedSmelter<BEEssentialEnergizedSmelter> {

    private MachineEnergyContainer<BEEssentialEnergizedSmelter> energyContainer;
    private InputInventorySlot inputSlot;
    private OutputInventorySlot outputSlot;
    private IChemicalTank infusionTank;
    private DrainInfusionSlot infusionSlot;
    private EnergyInventorySlot energySlot;
    private final IInputHandler<ItemStack> inputHandler;
    private final IOutputHandler<ItemInfuseOutput> outputHandler;
    private GasMode gasMode;
    private long lastEnergyUsage = 0L;

    public BEEssentialEnergizedSmelter(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state, TRACKED_ERROR_TYPES, 200);

        AMESideConfig.setupItemIOExtraConfig(configComponent, inputSlot, outputSlot, infusionSlot, energySlot);
        AMESideConfig.setupOutputConfig(configComponent, TransmissionType.CHEMICAL, infusionTank, RelativeSide.values());
        AMESideConfig.setupInputConfig(configComponent, TransmissionType.ENERGY, energyContainer);
        ejectorComponent = new TileComponentEjector(this, infusionTank::getCapacity);
        ejectorComponent.setOutputData(configComponent, TransmissionType.ITEM, TransmissionType.CHEMICAL);
        this.inputHandler = InputHelper.getInputHandler(inputSlot, RecipeError.NOT_ENOUGH_INPUT);
        this.outputHandler = AMOutputHelper.getOutputHandler(outputSlot, NOT_ENOUGH_ITEM_OUTPUT_SPACE, infusionTank,
                NOT_ENOUGH_INFUSE_OUTPUT_SPACE);
        gasMode = GasMode.IDLE;
    }

    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener,
            IContentsListener recipeCacheListener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        builder.addSlot(inputSlot = InputInventorySlot.at(this::containsRecipe, recipeCacheListener, 64, 17))
                .tracksWarnings(slot -> slot.warning(WarningType.NO_MATCHING_RECIPE,
                        getWarningCheck(RecipeError.NOT_ENOUGH_INPUT)));
        builder.addSlot(outputSlot = OutputInventorySlot.at(listener, 116, 35))
                .tracksWarnings(slot -> slot.warning(WarningType.NO_SPACE_IN_OUTPUT,
                        getWarningCheck(NOT_ENOUGH_ITEM_OUTPUT_SPACE)));
        builder.addSlot(infusionSlot = new DrainInfusionSlot(infusionTank, listener, 116, 53));
        builder.addSlot(
                energySlot = EnergyInventorySlot.fillOrConvert(energyContainer, this::getLevel, listener, 64, 53));
        return builder.build();
    }

    @Override
    protected IChemicalTankHolder getInitialChemicalTanks(
            IContentsListener listener, IContentsListener recipeCacheListener) {
        ChemicalTankHelper builder = ChemicalTankHelper
                .forSideWithConfig(this);
        builder.addTank(infusionTank = BasicChemicalTank.create(Long.MAX_VALUE, listener));
        return builder.build();
    }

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
        lastEnergyUsage = recipeCacheLookupMonitor.updateAndProcess(energyContainer);
        infusionSlot.drainTank();
        energySlot.fillContainerOrConvert();
        return sendUpdate;
    }

    @Override
    public @Nullable SmeltingRecipe getRecipe(int cacheIndex) {
        return findFirstRecipe(inputHandler);
    }

    @Override
    public @NotNull GeneralCachedRecipe<SmeltingRecipe> createNewCachedRecipe(@NotNull SmeltingRecipe recipe,
            int cacheIndex) {
        return new EssentialSmeltingCachedRecipe(recipe, recheckAllRecipeErrors, inputHandler, outputHandler,
                () -> upgradeComponent.getUpgrades(AMEUpgrade.XP.getValue()))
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
    public @NotNull IUnifiedRecipeTypeProvider<SmeltingRecipe, GeneralSingleItem<SmeltingRecipe>> getRecipeType() {
        return GeneralRecipeType.SMELTING;
    }

    @Override
    public IChemicalTank getInfusionTank() {
        return infusionTank;
    }

    @Override
    public MachineEnergyContainer<BEEssentialEnergizedSmelter> getEnergyContainer() {
        return energyContainer;
    }

    @Override
    public double getProgressScaled() {
        return getScaledProgress();
    }

    @Override
    public void nextMode(int tank) {
        gasMode = gasMode.getNext();
        markForSave();
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableEnum.create(GasMode.BY_ID, GasMode.IDLE, this::getGasMode, v -> gasMode = v));
        container.track(SyncableLong.create(this::getEnergyUsage, v -> lastEnergyUsage = v));
    }

    @Override
    public GasMode getGasMode() {
        return gasMode;
    }

    @Override
    public void writeSustainedData(HolderLookup.Provider registries, CompoundTag dataMap) {
        super.writeSustainedData(registries, dataMap);
        NBTUtils.writeEnum(dataMap, SerializationConstants.DUMP_MODE, gasMode);
    }

    @Override
    public void readSustainedData(HolderLookup.Provider registries, CompoundTag dataMap) {
        super.readSustainedData(registries, dataMap);
        NBTUtils.setEnumIfPresent(dataMap, SerializationConstants.DUMP_MODE, GasMode.BY_ID, v -> gasMode = v);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(MekanismDataComponents.DUMP_MODE, gasMode);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        gasMode = components.getOrDefault(MekanismDataComponents.DUMP_MODE, gasMode);
    }

    @NotNull
    @Override
    public List<Component> getInfo(@NotNull Upgrade upgrade) {
        return UpgradeUtils.getMultScaledInfo(this, upgrade);
    }

    @Override
    public long getEnergyUsage() {
        return lastEnergyUsage;
    }

}
