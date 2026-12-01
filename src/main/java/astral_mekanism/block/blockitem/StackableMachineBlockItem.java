package astral_mekanism.block.blockitem;

import mekanism.common.block.prefab.BlockTile;
import mekanism.common.item.block.ItemBlockTooltip;
import net.minecraft.world.item.Item;

public class StackableMachineBlockItem extends ItemBlockTooltip<BlockTile<?, ?>> {
    public StackableMachineBlockItem(BlockTile<?, ?> block) {
        super(block, true, new Item.Properties());
    }
}
