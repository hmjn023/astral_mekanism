package astral_mekanism.block.block;

import astral_mekanism.registries.AMETileEntityTypes;
import mekanism.common.MekanismLang;
import mekanism.common.block.attribute.AttributeTier;
import mekanism.common.block.transmitter.BlockSmallTransmitter;
import mekanism.common.content.blocktype.BlockTypeTile.BlockTileBuilder;
import mekanism.common.tier.CableTier;
import mekanism.common.tile.transmitter.TileEntityUniversalCable;

public class BlockAstralUniversalcable extends BlockSmallTransmitter<TileEntityUniversalCable> {

    public BlockAstralUniversalcable(CableTier tier) {
        super(BlockTileBuilder.createBlock(() -> AMETileEntityTypes.ASTRAL_UNIVERSAL_CABLE,
                MekanismLang.DESCRIPTION_CABLE)
                .with(new AttributeTier<>(tier))
                .build());
    }
}
