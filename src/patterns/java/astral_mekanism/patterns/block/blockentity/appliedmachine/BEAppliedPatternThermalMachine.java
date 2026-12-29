package astral_mekanism.patterns.block.blockentity.appliedmachine;

import java.util.Set;

import astral_mekanism.patterns.block.blockentity.appliedmachine.prefab.BEAppliedPatternMachine;
import astral_mekanism.patterns.registries.PatternMachines;
import astral_mekanism.util.AMESideConfig;
import mekanism.api.IContentsListener;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.capabilities.heat.BasicHeatCapacitor;
import mekanism.common.capabilities.heat.CachedAmbientTemperature;
import mekanism.common.capabilities.holder.heat.HeatCapacitorHelper;
import mekanism.common.capabilities.holder.heat.IHeatCapacitorHolder;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableDouble;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.interfaces.ISideConfiguration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

public abstract class BEAppliedPatternThermalMachine extends BEAppliedPatternMachine implements ISideConfiguration {
    private BasicHeatCapacitor heatCapacitor;
    private final TileComponentConfig config;
    private final TileComponentEjector ejector;

    protected BEAppliedPatternThermalMachine(Holder<Block> block, BlockPos pos, BlockState state, boolean heatInput) {
        super(block, pos, state, 0);
        config = new TileComponentConfig(this, Set.of(TransmissionType.HEAT));
        if (heatInput) {
            AMESideConfig.setupInputConfig(config, TransmissionType.HEAT, heatCapacitor);
        } else {
            AMESideConfig.setupOutputConfig(config, TransmissionType.HEAT, heatCapacitor);
        }
        ejector = new TileComponentEjector(this);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        // The shared menu is registered against the pattern machine base class.
        event.registerBlockEntity(Capabilities.CONFIG_CARD, PatternMachines.APPLIED_PATTERN_TEP.getTile().get(),
                (machine, side) -> machine);
        event.registerBlockEntity(Capabilities.CONFIG_CARD, PatternMachines.APPLIED_PATTERN_THERMALIZER.getTile().get(),
                (machine, side) -> machine);
    }

    @Override
    public final int getInputSlotCount() {
        return 1;
    }

    @Override
    protected final boolean usesProcessingEnergy() {
        return false;
    }

    protected abstract BasicHeatCapacitor createHeatCapacitor(IContentsListener listener,
            CachedAmbientTemperature ambientTemperature);

    @Override
    protected final IHeatCapacitorHolder getInitialHeatCapacitors(IContentsListener listener,
            CachedAmbientTemperature ambientTemperature) {
        var builder = HeatCapacitorHelper.forSide(this::getDirection);
        heatCapacitor = createHeatCapacitor(listener, ambientTemperature);
        builder.addCapacitor(heatCapacitor);
        return builder.build();
    }

    public final BasicHeatCapacitor getHeatCapacitor() {
        return heatCapacitor;
    }

    @Override
    public final TileComponentConfig getConfig() {
        return config;
    }

    @Override
    public final TileComponentEjector getEjector() {
        return ejector;
    }

    @Override
    public CompoundTag getConfigurationData(HolderLookup.Provider registries, Player player) {
        var data = super.getConfigurationData(registries, player);
        config.write(data, registries);
        ejector.write(data, registries);
        return data;
    }

    @Override
    public void setConfigurationData(HolderLookup.Provider registries, Player player, CompoundTag data) {
        super.setConfigurationData(registries, player, data);
        config.read(data, registries);
        ejector.read(data, registries);
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableDouble.create(heatCapacitor::getHeat, heatCapacitor::setHeat));
    }
}
