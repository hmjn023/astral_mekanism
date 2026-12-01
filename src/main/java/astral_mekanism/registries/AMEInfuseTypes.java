package astral_mekanism.registries;

import astral_mekanism.AMEConstants;
import mekanism.api.chemical.Chemical;
import mekanism.common.registration.impl.ChemicalDeferredRegister;
import mekanism.common.registration.impl.DeferredChemical;

public class AMEInfuseTypes {

    public static final ChemicalDeferredRegister INFUSE_TYPES = new ChemicalDeferredRegister(
            AMEConstants.MODID);

    public static final DeferredChemical<Chemical> UTILITY_INFUSE = INFUSE_TYPES
            .registerInfuse("utility_infuse", 0xA54080);
    public static final DeferredChemical<Chemical> SINGULARITY = INFUSE_TYPES
            .registerInfuse("singularity", 0x1800a8);
    public static final DeferredChemical<Chemical> NETHER_STAR = INFUSE_TYPES
            .registerInfuse("nether_star", 0xeef0e4);
    public static final DeferredChemical<Chemical> XP = INFUSE_TYPES
            .registerInfuse("xp", 0x53ff00);
}
