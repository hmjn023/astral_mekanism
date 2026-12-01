package astral_mekanism.registration;

import astral_mekanism.registration.RegistrationInterfaces.ContainerConstructor;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.registration.impl.ContainerTypeDeferredRegister;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.resources.ResourceLocation;

public class ExtendedContainerDeferredRegister extends ContainerTypeDeferredRegister {

    public ExtendedContainerDeferredRegister(String modid) {
        super(modid);
    }

    public <TILE extends TileEntityMekanism, CONTAINER extends MekanismTileContainer<TILE>> ContainerTypeRegistryObject<CONTAINER> register(
            String name, Class<TILE> tileClass, ContainerConstructor<TILE, CONTAINER> constructor) {
        ContainerTypeRegistryObject<CONTAINER> holder = new ContainerTypeRegistryObject<>(
                ResourceLocation.fromNamespaceAndPath(getNamespace(), name));
        return register(name, tileClass, (id, inventory, tile) -> constructor.create(holder, id, inventory, tile));
    }
}
