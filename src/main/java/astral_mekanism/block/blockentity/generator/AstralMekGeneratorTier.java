package astral_mekanism.block.blockentity.generator;

import mekanism.api.tier.BaseTier;
import mekanism.api.tier.ITier;

public enum AstralMekGeneratorTier implements ITier {
    ESSENTIAL("essential", 200_000),
    COSMIC("cosmic", 2_000_000_000_000L),
    ASTRAL("astral", Long.MAX_VALUE);

    AstralMekGeneratorTier(String name, long energyCapacity) {
        this.name = name;
        this.energyCapacity = energyCapacity;
    }

    public final String name;
    public final long energyCapacity;
    public long getGastankCapacity() {
        if (this == ASTRAL) {
            return Long.MAX_VALUE;
        } else if (this == COSMIC) {
            return 500_000_000_000L;
        } else {
            return 20_000L;
        }
    }

    @Override
    public BaseTier getBaseTier() {
        return BaseTier.ULTIMATE;
    }
}
