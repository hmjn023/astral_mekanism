package astral_mekanism.patterns.registries;

import static mekanism.common.lib.transmitter.TransmissionType.HEAT;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;

import astral_mekanism.AMEConstants;
import astral_mekanism.enums.AMEUpgrade;
import astral_mekanism.patterns.block.block.BlockAppliedPatternMachine;
import astral_mekanism.patterns.block.blockentity.appliedmachine.BEAppliedPatternCombiner;
import astral_mekanism.patterns.block.blockentity.appliedmachine.BEAppliedPatternCrusher;
import astral_mekanism.patterns.block.blockentity.appliedmachine.BEAppliedPatternPRC;
import astral_mekanism.patterns.block.blockentity.appliedmachine.BEAppliedPatternProcessor.Kind;
import astral_mekanism.patterns.block.blockentity.appliedmachine.BEAppliedPatternTEP;
import astral_mekanism.patterns.block.blockentity.appliedmachine.BEAppliedPatternThermalizer;
import astral_mekanism.patterns.block.blockentity.appliedmachine.prefab.BEAppliedPatternMachine;
import astral_mekanism.patterns.block.container.prefab.ContainerAppliedPatternMachine;
import astral_mekanism.registration.MachineDeferredRegister;
import astral_mekanism.registration.MachineRegistryObject;
import mekanism.api.Upgrade;
import mekanism.api.text.ILangEntry;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;
import mekanism.common.registries.MekanismSounds;
import mekanism.generators.common.registries.GeneratorsSounds;

public final class PatternMachines {
    private static final ILangEntry DESCRIPTION = () -> "description.astral_mekanism.applied_pattern_machine";

    // These IDs retain their original namespace to load existing worlds with the addon installed.
    public static final MachineDeferredRegister MACHINES = new MachineDeferredRegister(AMEConstants.MODID);

    public static final MachineRegistryObject<BEAppliedPatternMachine, ?, ContainerAppliedPatternMachine, ?> APPLIED_PATTERN_CRUSHER = MACHINES
            .registerDefaultItem("applied_pattern_crusher", BlockAppliedPatternMachine::new,
                    BEAppliedPatternCrusher::new,
                    BEAppliedPatternMachine.class, ContainerAppliedPatternMachine::new,
                    DESCRIPTION,
                    builder -> builder.changeAttributeUpgrade(EnumSet.of(Upgrade.ENERGY, Upgrade.MUFFLING))
                            .withSound(MekanismSounds.CRUSHER));

    public static final MachineRegistryObject<BEAppliedPatternMachine, ?, ContainerAppliedPatternMachine, ?> APPLIED_PATTERN_COMBINER = MACHINES
            .registerDefaultItem("applied_pattern_combiner", BlockAppliedPatternMachine::new,
                    BEAppliedPatternCombiner::new,
                    BEAppliedPatternMachine.class, ContainerAppliedPatternMachine::new,
                    DESCRIPTION,
                    builder -> builder.changeAttributeUpgrade(EnumSet.of(Upgrade.ENERGY, Upgrade.MUFFLING))
                            .withSound(MekanismSounds.COMBINER));

    public static final MachineRegistryObject<BEAppliedPatternMachine, ?, ContainerAppliedPatternMachine, ?> APPLIED_PATTERN_PRC = MACHINES
            .registerDefaultItem("applied_pattern_prc", BlockAppliedPatternMachine::new,
                    BEAppliedPatternPRC::new,
                    BEAppliedPatternMachine.class, ContainerAppliedPatternMachine::new,
                    DESCRIPTION,
                    builder -> builder.changeAttributeUpgrade(EnumSet.of(Upgrade.ENERGY, Upgrade.MUFFLING))
                            .withSound(MekanismSounds.PRESSURIZED_REACTION_CHAMBER));

    public static final MachineRegistryObject<BEAppliedPatternMachine, ?, ContainerAppliedPatternMachine, ?> APPLIED_PATTERN_TEP = MACHINES
            .registerDefaultItem("applied_pattern_tep", BlockAppliedPatternMachine::new,
                    BEAppliedPatternTEP::new, BEAppliedPatternMachine.class, ContainerAppliedPatternMachine::new,
                    DESCRIPTION,
                    builder -> builder.withSideConfig(HEAT).changeAttributeUpgrade(EnumSet.of(Upgrade.MUFFLING)));

    public static final MachineRegistryObject<BEAppliedPatternMachine, ?, ContainerAppliedPatternMachine, ?> APPLIED_PATTERN_THERMALIZER = MACHINES
            .registerDefaultItem("applied_pattern_thermalizer", BlockAppliedPatternMachine::new,
                    BEAppliedPatternThermalizer::new, BEAppliedPatternMachine.class, ContainerAppliedPatternMachine::new,
                    DESCRIPTION,
                    builder -> builder.withSideConfig(HEAT).changeAttributeUpgrade(EnumSet.of(Upgrade.MUFFLING))
                            .withSound(MekanismSounds.CHEMICAL_OXIDIZER));

    public static final Map<Kind, MachineRegistryObject<BEAppliedPatternMachine, ?, ContainerAppliedPatternMachine, ?>> PATTERN_PROCESSORS =
            registerPatternProcessors();

    private static Map<Kind, MachineRegistryObject<BEAppliedPatternMachine, ?, ContainerAppliedPatternMachine, ?>> registerPatternProcessors() {
        var processors = new EnumMap<Kind, MachineRegistryObject<BEAppliedPatternMachine, ?, ContainerAppliedPatternMachine, ?>>(Kind.class);
        for (var kind : Kind.values()) {
            if (kind.addonBase != null && !kind.isAvailable()) {
                continue;
            }
            processors.put(kind, MACHINES.registerDefaultItem("applied_pattern_" + kind.id, BlockAppliedPatternMachine::new,
                    kind::create,
                    BEAppliedPatternMachine.class, ContainerAppliedPatternMachine::new,
                    kind.addonBase == null ? DESCRIPTION : () -> "description.astral_mekanism.applied_pattern_" + kind.id, builder -> {
                        switch (kind) {
                            case NEUTRON_ACTIVATOR, APT, COMPOSTER, ITEM_COMPRESSOR, ITEM_UNZIPPER,
                                    GAS_CONVERTER, GAS_SYNTHESIZER, INFUSE_SYNTHESIZER, ESSENTIAL_CRAFTER,
                                    MATTER_CONDENSER, MOLECULAR_METAMORPHER -> builder.removeAttributeUpgrade();
                            case VALINE_REACTOR -> builder.changeAttributeUpgrade(EnumSet.of(Upgrade.MUFFLING,
                                    AMEUpgrade.RADIOACTIVE_SEALING.getValue()));
                            case MATTER_RECONSTRUCTION -> builder.changeAttributeUpgrade(EnumSet.of(Upgrade.MUFFLING,
                                    AMEUpgrade.STARDUST_SPEED.getValue()));
                            case CHARGER, RADIATION_IRRADIATOR, TRANSFORMER, SQUEEZER, DRYING_BASIN ->
                                builder.changeAttributeUpgrade(EnumSet.of(Upgrade.ENERGY));
                            case SPS, ANTIPROTONIC_NUCLEOSYNTHESIZER -> builder.changeAttributeUpgrade(EnumSet.of(Upgrade.MUFFLING));
                            default -> builder.changeAttributeUpgrade(EnumSet.of(Upgrade.ENERGY, Upgrade.MUFFLING));
                        }
                        return switch (kind) {
                            case VALINE_REACTOR -> builder.withSound(GeneratorsSounds.GAS_BURNING_GENERATOR);
                            case CHEMICAL_OXIDIZER -> builder.withSound(MekanismSounds.CHEMICAL_OXIDIZER);
                            case CRYSTALLIZER -> builder.withSound(MekanismSounds.CHEMICAL_CRYSTALLIZER);
                            case ELECTROLYTIC_SEPARATOR -> builder.withSound(MekanismSounds.ELECTROLYTIC_SEPARATOR);
                            case ENRICHMENT_CHAMBER -> builder.withSound(MekanismSounds.ENRICHMENT_CHAMBER);
                            case CHEMICAL_INJECTION_CHAMBER -> builder.withSound(MekanismSounds.CHEMICAL_INJECTION_CHAMBER);
                            case OSMIUM_COMPRESSOR -> builder.withSound(MekanismSounds.OSMIUM_COMPRESSOR);
                            case PURIFICATION_CHAMBER -> builder.withSound(MekanismSounds.PURIFICATION_CHAMBER);
                            case METALLURGIC_INFUSER -> builder.withSound(MekanismSounds.METALLURGIC_INFUSER);
                            case CHEMICAL_INFUSER -> builder.withSound(MekanismSounds.CHEMICAL_INFUSER);
                            case CHEMICAL_WASHER -> builder.withSound(MekanismSounds.CHEMICAL_WASHER);
                            case DISSOLUTION_CHAMBER -> builder.withSound(MekanismSounds.CHEMICAL_DISSOLUTION_CHAMBER);
                            case ANTIPROTONIC_NUCLEOSYNTHESIZER -> builder.withSound(MekanismSounds.ANTIPROTONIC_NUCLEOSYNTHESIZER);
                            case PRECISION_SAWMILL -> builder.withSound(MekanismSounds.PRECISION_SAWMILL);
                            case ALLOYER -> builder.withSound(MekanismSounds.COMBINER);
                            case CHEMIXER, SOLIDIFICATION_CHAMBER -> builder.withSound(MekanismSounds.PRESSURIZED_REACTION_CHAMBER);
                            case FLUID_INFUSER -> builder.withSound(MekanismSounds.CHEMICAL_INFUSER);
                            case REACTION_CHAMBER -> builder.withSound(MekanismSounds.PRECISION_SAWMILL);
                            case MATTER_RECONSTRUCTION -> builder.withSound(MekanismSounds.SPS);
                            case PAINTING_MACHINE -> builder.withSound(MekanismSounds.PAINTING_MACHINE);
                            default -> builder;
                        };
                    }));
        }
        return Collections.unmodifiableMap(processors);
    }

    public static final ContainerTypeRegistryObject<ContainerAppliedPatternMachine.Patterns> APPLIED_PATTERN_MACHINE_PATTERNS = MACHINES
            .registerContainer("applied_pattern_crusher_patterns", BEAppliedPatternMachine.class,
                    ContainerAppliedPatternMachine.Patterns::new);

    private PatternMachines() {
    }
}
