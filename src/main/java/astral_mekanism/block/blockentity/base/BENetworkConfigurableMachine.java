package astral_mekanism.block.blockentity.base;

import net.minecraft.core.Holder;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.interfaces.ISideConfiguration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class BENetworkConfigurableMachine extends BENetworkMekanismMachine implements ISideConfiguration {

    public TileComponentEjector ejectorComponent;
    public TileComponentConfig configComponent;

    public BENetworkConfigurableMachine(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);
    }

    @Override
    public TileComponentConfig getConfig() {
        return configComponent;
    }

    @Override
    public TileComponentEjector getEjector() {
        return ejectorComponent;
    }

    @Override
    public CompoundTag getConfigurationData(HolderLookup.Provider registries, Player player) {
        CompoundTag data = super.getConfigurationData(registries, player);
        getConfig().write(data, registries);
        getEjector().write(data, registries);
        return data;
    }

    @Override
    public void setConfigurationData(HolderLookup.Provider registries, Player player, CompoundTag data) {
        super.setConfigurationData(registries, player, data);
        getConfig().read(data, registries);
        getEjector().read(data, registries);
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdate = super.onUpdateServer();
        if (ejectorComponent != null) {
            ejectorComponent.tickServer();
        }
        return sendUpdate;
    }
}
