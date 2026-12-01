package astral_mekanism;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(AMEConstants.MODID)
public class AMEBootstrap {
    public AMEBootstrap(IEventBus modEventBus, ModContainer modContainer) {
        new AstralMekanism(modEventBus, modContainer);
    }
}
