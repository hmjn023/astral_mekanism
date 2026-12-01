package astral_mekanism.block.blockentity.base;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.IntConsumer;

import org.jetbrains.annotations.NotNull;

import com.jerry.mekextras.api.ExtraUpgrade;

import astral_mekanism.generalrecipe.lookup.monitor.UnifiedFactoryRecipeCacheLookupMonitor;
import astral_mekanism.generalrecipe.lookup.monitor.UnifiedRecipeCacheLookupMonitor;
import astral_mekanism.integration.AMEEmpowered;
import mekanism.api.IContentsListener;
import mekanism.api.SerializationConstants;
import mekanism.api.Upgrade;
import net.minecraft.core.Holder;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.common.CommonWorldTickHandler;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableBoolean;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.NBTUtils;
import mekanism.common.registries.MekanismDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public abstract class BlockEntityProgressFactory<RECIPE extends Recipe<?>, BE extends BlockEntityProgressFactory<RECIPE, BE>>
        extends BlockEntityRecipeFactory<RECIPE, BE> {

    protected final int baseTicksRequired;
    public final int[] progress;
    private int ticksRequired;
    private boolean sorting;
    private boolean sortingNeeded = true;
    protected int baselineMaxOperations = 1;

    protected BlockEntityProgressFactory(Holder<Block> blockProvider, BlockPos pos, BlockState state,
            int baseTicksRequired, List<RecipeError> errorTypes, Set<RecipeError> globalErrorTypes) {
        super(blockProvider, pos, state, errorTypes, globalErrorTypes);
        this.baseTicksRequired = baseTicksRequired;
        this.progress = new int[tier.processes];
        Arrays.fill(progress, 0);
        this.ticksRequired = this.baseTicksRequired;
        baselineMaxOperations = 1;
    }

    @Override
    protected UnifiedRecipeCacheLookupMonitor<RECIPE> createRecipeCacheLookupMonitor(int cacheIndex) {
        return new UnifiedFactoryRecipeCacheLookupMonitor<>(this, cacheIndex, () -> sortingNeeded = true);
    }

    @Override
    protected IContentsListener getSecondLister(IContentsListener listener) {
        return () -> {
            listener.onContentsChanged();
            sortingNeeded = true;
        };
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdate = super.onUpdateServer();
        if (sortingNeeded && isSorting()) {
            sortingNeeded = false;
            sort();
        } else if (!sortingNeeded && CommonWorldTickHandler.flushTagAndRecipeCaches) {
            sortingNeeded = true;
        }
        return sendUpdate;
    }

    public void toggleSorting() {
        sorting = !isSorting();
        markForSave();
    }

    public boolean isSorting() {
        return sorting;
    }

    protected abstract void sort();

    protected int getTicksRequired() {
        return ticksRequired;
    }

    @Override
    public int getSavedOperatingTicks(int cacheIndex) {
        return progress[cacheIndex];
    }

    public IntConsumer getProgressSetter(int cacheIndex) {
        return p -> progress[cacheIndex] = p;
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag nbt, HolderLookup.Provider registries) {
        super.loadAdditional(nbt, registries);
        if (nbt.contains(SerializationConstants.PROGRESS, Tag.TAG_INT_ARRAY)) {
            int[] savedProgress = nbt.getIntArray(SerializationConstants.PROGRESS);
            if (tier.processes != savedProgress.length) {
                Arrays.fill(progress, 0);
            }
            for (int i = 0; i < tier.processes && i < savedProgress.length; i++) {
                progress[i] = savedProgress[i];
            }
        }
    }

    @Override
    public void saveAdditional(@NotNull CompoundTag nbtTags, HolderLookup.Provider registries) {
        super.saveAdditional(nbtTags, registries);
        nbtTags.put(SerializationConstants.PROGRESS, new IntArrayTag(Arrays.copyOf(progress, progress.length)));
    }

    @Override
    public void writeSustainedData(HolderLookup.Provider registries, CompoundTag data) {
        super.writeSustainedData(registries, data);
        data.putBoolean(SerializationConstants.SORTING, isSorting());
    }

    @Override
    public void readSustainedData(HolderLookup.Provider registries, CompoundTag data) {
        super.readSustainedData(registries, data);
        NBTUtils.setBooleanIfPresent(data, SerializationConstants.SORTING, value -> sorting = value);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(MekanismDataComponents.SORTING, sorting);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        sorting = components.getOrDefault(MekanismDataComponents.SORTING, sorting);
    }

    @Override
    public void recalculateUpgrades(Upgrade upgrade) {
        super.recalculateUpgrades(upgrade);
        if (upgrade == ExtraUpgrade.STACK) {
            baselineMaxOperations = 1 << upgradeComponent.getUpgrades(ExtraUpgrade.STACK);
        } else if (AMEEmpowered.empoweredIsLoaded()) {
            AMEEmpowered.recalculateUpgrades(getSelf(), upgrade, baseTicksRequired, v -> ticksRequired = v);
        } else if (upgrade == Upgrade.SPEED) {
            ticksRequired = MekanismUtils.getTicks(this, baseTicksRequired);
        }
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableBoolean.create(this::isSorting, v -> sorting = v));
        container.track(SyncableInt.create(this::getTicksRequired, v -> ticksRequired = v));
        container.track(SyncableInt.create(this::getBaselineMaxOperations, v -> baselineMaxOperations = v));
        container.trackArray(progress);
    }

    @Override
    public double getProgressScaled(int index) {
        return ((double) progress[index]) / ((double) ticksRequired);
    }

    protected int getBaselineMaxOperations() {
        return baselineMaxOperations;
    }
}
