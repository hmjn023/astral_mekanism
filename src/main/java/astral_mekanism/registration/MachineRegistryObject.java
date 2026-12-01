package astral_mekanism.registration;

import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.UnaryOperator;

import appeng.api.AECapabilities;
import appeng.api.networking.IInWorldGridNodeHost;
import astral_mekanism.registration.BlockTypeMachine.BlockMachineBuilder;
import astral_mekanism.registration.RegistrationInterfaces.BlockEntityConstructor;
import astral_mekanism.registration.RegistrationInterfaces.ContainerConstructor;
import mekanism.api.IConfigurable;
import mekanism.api.providers.IBlockProvider;
import mekanism.api.text.ILangEntry;
import mekanism.common.block.prefab.BlockTile.BlockTileModel;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.registration.INamedEntry;
import mekanism.common.registration.impl.BlockDeferredRegister;
import mekanism.common.registration.impl.BlockRegistryObject;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;
import mekanism.common.registration.impl.TileEntityTypeDeferredRegister;
import mekanism.common.registration.impl.TileEntityTypeRegistryObject;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.interfaces.ISideConfiguration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public class MachineRegistryObject<BE extends TileEntityMekanism, BLOCK extends BlockTileModel<BE, BlockTypeMachine<BE>>, CONTAINER extends MekanismTileContainer<BE>, ITEM extends BlockItem>
        implements INamedEntry, IBlockProvider {

    private final BlockRegistryObject<BLOCK, ITEM> blockRegistryObject;
    private final TileEntityTypeRegistryObject<BE> tileRegistryObject;
    private final ContainerTypeRegistryObject<CONTAINER> containerRegistryObject;
    private final BlockTypeMachine<BE> blockType;

    public MachineRegistryObject(
            String name,
            BlockDeferredRegister blockRegister,
            TileEntityTypeDeferredRegister tileRegister,
            ExtendedContainerDeferredRegister containerRegister,
            Function<BlockTypeMachine<BE>, BLOCK> blockCreator,
            BiFunction<BLOCK, Item.Properties, ITEM> itemCreator,
            BlockEntityConstructor<BE, BlockTypeMachine<BE>, BLOCK> beConstructor,
            Class<BE> beClass,
            ContainerConstructor<BE, CONTAINER> contConstructor,
            ILangEntry entry,
            UnaryOperator<BlockMachineBuilder<BlockTypeMachine<BE>, BE>> operator) {
        blockType = operator.apply(BlockMachineBuilder.createMachine(this::getTile, entry))
                .withGui(this::getContainer)
                .build();
        blockRegistryObject = blockRegister.register(name, () -> blockCreator.apply(blockType), itemCreator);
        tileRegistryObject = tileRegister.<BE>mekBuilder(blockRegistryObject,
                (pos, state) -> beConstructor.create(blockRegistryObject, pos, state))
                .serverTicker(BE::tickServer)
                .clientTicker(BE::tickClient)
                .withSimple(Capabilities.CONFIG_CARD, () -> ISideConfiguration.class.isAssignableFrom(beClass))
                .withSimple(Capabilities.CONFIGURABLE, () -> IConfigurable.class.isAssignableFrom(beClass))
                .withSimple(AECapabilities.IN_WORLD_GRID_NODE_HOST,
                        () -> IInWorldGridNodeHost.class.isAssignableFrom(beClass))
                .build();
        containerRegistryObject = containerRegister.register(name, beClass, contConstructor);
    }

    public BlockRegistryObject<BLOCK, ITEM> getBlockObject() {
        return blockRegistryObject;
    }

    public TileEntityTypeRegistryObject<BE> getTile() {
        return tileRegistryObject;
    }

    public ContainerTypeRegistryObject<CONTAINER> getContainer() {
        return containerRegistryObject;
    }

    public BlockTypeMachine<BE> getBlockType(){
        return blockType;
    }

    @Override
    public Item asItem() {
        return blockRegistryObject.asItem();
    }

    @Override
    public Block getBlock() {
        return blockRegistryObject.get();
    }

    @Override
    public ResourceLocation getId() {
        return blockRegistryObject.getId();
    }

    @Override
    public ResourceLocation getRegistryName() {
        return getId();
    }

    @Override
    public String getName() {
        return getId().getPath();
    }
}
