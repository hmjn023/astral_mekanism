package astral_mekanism.registries;

import java.util.EnumMap;

import astral_mekanism.AMEConstants;
import astral_mekanism.registryenum.AMEProcessableMaterialType;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalBuilder;
import mekanism.api.chemical.attribute.ChemicalAttributes.Radiation;
import mekanism.common.registration.impl.ChemicalDeferredRegister;
import mekanism.common.registration.impl.DeferredChemical;
import net.minecraft.resources.ResourceLocation;

public class AMEGases {
    public static final ChemicalDeferredRegister GASES = new ChemicalDeferredRegister(AMEConstants.MODID);
    public static final DeferredChemical<Chemical> UTILITY_GAS = GASES.register("utility_gas", 0xFF55FF);
    public static final DeferredChemical<Chemical> POLONIUM_CONTAINING_UTILITY_GAS = GASES
            .register("polonium_containing_utility_gas", 0x8D7ABD);
    public static final DeferredChemical<Chemical> AQUA_REGIA = GASES.register("aqua_regia",
            () -> new Chemical(ChemicalBuilder.builder().tint(0xFF6600).with(new Radiation(0.01))));
    public static final DeferredChemical<Chemical> ASTRAL_ETHER = GASES.register("astral_ether", 0xD4A1FF);
    public static final DeferredChemical<Chemical> NETHERRACK = GASES.register("netherrack",
            () -> new Chemical(ChemicalBuilder.builder(ResourceLocation.withDefaultNamespace("block/netherrack"))));
    public static final DeferredChemical<Chemical> NETHERITE_ETHER = GASES.register("netherite_ether", 0x4A3A33);
    public static final DeferredChemical<Chemical> OLEUM = GASES.register("oleum",
            () -> new Chemical(ChemicalBuilder.builder().tint(0xE6F2B3).with(new Radiation(0.01))));
    public static final DeferredChemical<Chemical> AIR = GASES.register("air", 0xffffff);
    public static final DeferredChemical<Chemical> SINGULARITY_ACID = GASES.register("singularity_acid", 0x1800a8);
    public static final DeferredChemical<Chemical> INTERSTELLAR_ANTIMATTER = GASES
            .register("interstellar_antimatter", 0xBC83D9);
    public static final DeferredChemical<Chemical> SPARKLING_SINGULARITY_RIVULET = GASES
            .register("sparkling_singularity_rivulet", 0x4A27D4);

    public static final EnumMap<AMEProcessableMaterialType, DeferredChemical<Chemical>> RECONSTRUCTED_MATERIALS = createReconstructed();

    private static EnumMap<AMEProcessableMaterialType, DeferredChemical<Chemical>> createReconstructed() {
        EnumMap<AMEProcessableMaterialType, DeferredChemical<Chemical>> result = new EnumMap<>(
                AMEProcessableMaterialType.class);
        for (AMEProcessableMaterialType type : AMEProcessableMaterialType.values()) {
            result.put(type, GASES.register("reconstructed_" + type.name, type.tint));
        }
        return result;
    }
}
