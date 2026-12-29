package ame_dynamics;

import java.util.List;

import com.jerry.mekextras.api.ExtraUpgrade;

import ame_dynamics.AMEDynamics.Tier;
import astral_mekanism.block.blockentity.base.BlockEntityProgressMachine;
import astral_mekanism.block.blockentity.elements.ExtendedComponentEjector;
import astral_mekanism.generalrecipe.cachedrecipe.GeneralCachedRecipe;
import astral_mekanism.generalrecipe.cachedrecipe.ICachedRecipe;
import astral_mekanism.integration.AMEEmpowered;
import astral_mekanism.util.AMESideConfig;
import mekanism.api.IContentsListener;
import mekanism.api.Upgrade;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.math.MathUtils;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.capabilities.fluid.BasicFluidTank;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public abstract class DynamicsMachine<R extends Recipe<?>> extends BlockEntityProgressMachine<R> {
    private static final List<RecipeError> ERRORS = List.of(RecipeError.NOT_ENOUGH_ENERGY, RecipeError.NOT_ENOUGH_INPUT,
            RecipeError.NOT_ENOUGH_SECONDARY_INPUT, RecipeError.NOT_ENOUGH_OUTPUT_SPACE, RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT);

    protected final Tier tier;
    protected InputInventorySlot input;
    protected List<IInventorySlot> outputs;
    protected BasicFluidTank fluidOutput;
    private EnergyInventorySlot energySlot;
    private MachineEnergyContainer<?> energy;
    private long usage;

    protected DynamicsMachine(Holder<Block> block, BlockPos pos, BlockState state, Tier tier) {
        super(block, pos, state, ERRORS, 1);
        this.tier = tier;
        baselineMaxOperations = tier == Tier.ASTRAL ? Integer.MAX_VALUE : 1;
        AMESideConfig.setupItemIOConfig(configComponent, List.of(input), outputs, energySlot, false);
        AMESideConfig.setupInputConfig(configComponent, TransmissionType.ENERGY, energy);
        ejectorComponent = new ExtendedComponentEjector(this, () -> Integer.MAX_VALUE)
                .setOutputData(configComponent, TransmissionType.ITEM, TransmissionType.FLUID)
                .setCanFluidTankEject((tank, type) -> tank == fluidOutput && type.canOutput())
                .setCanInventorySlotEject((slot, type) -> outputs.contains(slot) && type.canOutput());
    }

    @Override
    protected IEnergyContainerHolder getInitialEnergyContainers(IContentsListener listener, IContentsListener recipeListener) {
        EnergyContainerHelper builder = EnergyContainerHelper.forSideWithConfig(this);
        builder.addContainer(energy = MachineEnergyContainer.input(this, listener));
        return builder.build();
    }

    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener, IContentsListener recipeListener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        builder.addSlot(input = createInput(recipeListener));
        outputs = outputSlots(listener);
        outputs.forEach(builder::addSlot);
        builder.addSlot(energySlot = EnergyInventorySlot.fillOrConvert(energy, this::getLevel, listener, 64, 53));
        return builder.build();
    }

    protected abstract InputInventorySlot createInput(IContentsListener listener);

    protected List<IInventorySlot> outputSlots(IContentsListener listener) {
        return List.of(OutputInventorySlot.at(listener, 116, 35));
    }

    protected abstract int duration(R recipe);

    protected abstract GeneralCachedRecipe<R> processing(R recipe);

    @Override
    public ICachedRecipe<R> createNewCachedRecipe(R recipe, int cacheIndex) {
        baseTicksRequired = tier == Tier.ESSENTIAL ? duration(recipe) : 1;
        updateSpeed();
        return processing(recipe)
                .setErrorsChanged(this::onErrorsChanged)
                .setCanHolderFunction(this::canFunction)
                .setActive(this::setActive)
                .setEnergyRequirements(energy::getEnergyPerTick, energy)
                .setRequiredTicks(this::getTicksRequired)
                .setBaselineMaxOperations(this::getBaselineMaxOperations)
                .setOnFinish(this::markForSave)
                .setOperatingTicksChanged(this::setOperatingTicks);
    }

    @Override
    public void recalculateUpgrades(Upgrade upgrade) {
        super.recalculateUpgrades(upgrade);
        if (upgrade == Upgrade.SPEED || AMEEmpowered.isEmpoweredSpeed(upgrade) || upgrade == ExtraUpgrade.STACK) {
            updateSpeed();
        }
    }

    private void updateSpeed() {
        if (tier == Tier.ESSENTIAL) {
            ticksRequired = Math.max(1, AMEEmpowered.getTicks(baseTicksRequired, this));
        } else if (tier == Tier.ENCHANTED) {
            int speed = upgradeComponent.getUpgrades(Upgrade.SPEED);
            int stack = upgradeComponent.getUpgrades(ExtraUpgrade.STACK);
            int empowered = AMEEmpowered.getEmpoweredSpeeds(this);
            // Dynamics 1.0.3 starts at one operation per tick and adds two before the upgrade multipliers.
            baselineMaxOperations = speed + stack + empowered == 0 ? 1
                    : MathUtils.clampToInt(((1L << speed) + 2) << (empowered + stack));
            ticksRequired = 1;
        }
    }

    @Override
    public double getScaledProgress() {
        return ticksRequired == 1 ? (getActive() ? 1 : 0) : super.getScaledProgress();
    }

    @Override
    protected boolean onUpdateServer() {
        boolean update = super.onUpdateServer();
        energySlot.fillContainerOrConvert();
        usage = recipeCacheLookupMonitor.updateAndProcess(energy);
        return update;
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableLong.create(this::usage, value -> usage = value));
    }

    public MachineEnergyContainer<?> energy() {
        return energy;
    }

    public long usage() {
        return usage;
    }

    public BasicFluidTank outputTank() {
        return fluidOutput;
    }
}
