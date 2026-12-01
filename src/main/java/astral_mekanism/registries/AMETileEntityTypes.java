package astral_mekanism.registries;

import astral_mekanism.AMEConstants;
import mekanism.api.functions.ConstantPredicates;
import mekanism.common.Mekanism;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.integration.computer.ComputerCapabilityHelper;
import mekanism.common.integration.energy.EnergyCompatUtils;
import mekanism.common.registration.impl.TileEntityTypeDeferredRegister.BlockEntityTypeBuilder;
import mekanism.common.registration.impl.TileEntityTypeDeferredRegister;
import mekanism.common.registration.impl.TileEntityTypeRegistryObject;
import mekanism.common.tile.transmitter.TileEntityTransmitter;
import mekanism.common.tile.transmitter.TileEntityUniversalCable;

public class AMETileEntityTypes {
    private AMETileEntityTypes() {
    }

    public static final TileEntityTypeDeferredRegister TILE_ENTITY_TYPES = new TileEntityTypeDeferredRegister(
            AMEConstants.MODID);

    public static final TileEntityTypeRegistryObject<TileEntityUniversalCable> ASTRAL_UNIVERSAL_CABLE = registerCable();

    private static TileEntityTypeRegistryObject<TileEntityUniversalCable> registerCable() {
        BlockEntityTypeBuilder<TileEntityUniversalCable> builder = TILE_ENTITY_TYPES
                .builder(AMEBlocks.ASTRAL_UNIVERSAL_CABLE,
                        (pos, state) -> new TileEntityUniversalCable(AMEBlocks.ASTRAL_UNIVERSAL_CABLE, pos, state))
                .serverTicker(TileEntityTransmitter::tickServer)
                .withSimple(Capabilities.ALLOY_INTERACTION)
                .with(Capabilities.CONFIGURABLE, TileEntityTransmitter.CONFIGURABLE_PROVIDER);
        EnergyCompatUtils.addBlockCapabilities(builder);
        if (Mekanism.hooks.computerCompatEnabled()) {
            ComputerCapabilityHelper.addComputerCapabilities(builder, ConstantPredicates.ALWAYS_TRUE);
        }
        return builder.build();
    }
}
