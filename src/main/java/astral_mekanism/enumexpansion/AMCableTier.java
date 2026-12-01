package astral_mekanism.enumexpansion;

import mekanism.common.tier.CableTier;

public class AMCableTier {
    public static CableTier ASTRAL;

    public static CableTier getAstral() {
        if (ASTRAL == null) {
            // Loading CableTier runs the mixin that installs this value.
            CableTier.values();
        }
        return ASTRAL;
    }
}
