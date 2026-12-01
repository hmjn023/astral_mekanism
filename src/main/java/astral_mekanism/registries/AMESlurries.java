package astral_mekanism.registries;

import java.util.EnumMap;
import astral_mekanism.AMEConstants;
import astral_mekanism.registryenum.AMEProcessableMaterialType;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalBuilder;
import mekanism.common.registration.impl.ChemicalDeferredRegister;
import mekanism.common.registration.impl.DeferredChemical;

public class AMESlurries {
    public static final ChemicalDeferredRegister SLURRIES = new ChemicalDeferredRegister(
            AMEConstants.MODID);

    public static final EnumMap<AMEProcessableMaterialType, DeferredChemical<Chemical>> SPECIFIC_SLURRIES = createUniqueSlurries(
            "specific");
    public static final EnumMap<AMEProcessableMaterialType, DeferredChemical<Chemical>> SHINING_SLURRIES = createUniqueSlurries(
            "shining");

    private static EnumMap<AMEProcessableMaterialType, DeferredChemical<Chemical>> createUniqueSlurries(
            String additionalName) {
        EnumMap<AMEProcessableMaterialType, DeferredChemical<Chemical>> result = new EnumMap<>(
                AMEProcessableMaterialType.class);
        for (AMEProcessableMaterialType type : AMEProcessableMaterialType.values()) {
            result.put(type, SLURRIES.register(additionalName + "_" + type.name + "_slurry",
                    () -> new Chemical(ChemicalBuilder.cleanSlurry()
                            .ore(AMEConstants.rl("feedstocks/" + type.name)).tint(type.tint))));
        }
        return result;
    }
}
