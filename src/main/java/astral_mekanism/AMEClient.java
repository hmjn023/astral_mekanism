package astral_mekanism;

import java.util.Arrays;

import astral_mekanism.block.blockentity.appliedmachine.BEAppliedFusionReactor;
import astral_mekanism.block.blockentity.appliedmachine.BEAppliedNaquadahReactor;
import astral_mekanism.block.blockentity.astralfactory.BEAstralEnergizedSmeltingFactory;
import astral_mekanism.block.blockentity.astralmachine.BEAstralAPT;
import astral_mekanism.block.blockentity.astralmachine.BEAstralAlloyer;
import astral_mekanism.block.blockentity.astralmachine.BEAstralAntiprotonicNucleosynthesizer;
import astral_mekanism.block.blockentity.astralmachine.BEAstralChemicalInfuser;
import astral_mekanism.block.blockentity.astralmachine.BEAstralChemicalOxidizer;
import astral_mekanism.block.blockentity.astralmachine.BEAstralChemicalWasher;
import astral_mekanism.block.blockentity.astralmachine.BEAstralChemixer;
import astral_mekanism.block.blockentity.astralmachine.BEAstralCombiner;
import astral_mekanism.block.blockentity.astralmachine.BEAstralComposter;
import astral_mekanism.block.blockentity.astralmachine.BEAstralCrystallizer;
import astral_mekanism.block.blockentity.astralmachine.BEAstralDissolutionChamber;
import astral_mekanism.block.blockentity.astralmachine.BEAstralElectrolyticSeparator;
import astral_mekanism.block.blockentity.astralmachine.BEAstralEnergizedSmelter;
import astral_mekanism.block.blockentity.astralmachine.BEAstralFluidInfuser;
import astral_mekanism.block.blockentity.astralmachine.BEAstralFormulaicAssemblicator;
import astral_mekanism.block.blockentity.astralmachine.BEAstralGNA;
import astral_mekanism.block.blockentity.astralmachine.BEAstralGreenHouse;
import astral_mekanism.block.blockentity.astralmachine.BEAstralInfusingCondensentrator;
import astral_mekanism.block.blockentity.astralmachine.BEAstralIsotopicCentrifuge;
import astral_mekanism.block.blockentity.astralmachine.BEAstralMekanicalCharger;
import astral_mekanism.block.blockentity.astralmachine.BEAstralMekanicalInscriber;
import astral_mekanism.block.blockentity.astralmachine.BEAstralMelter;
import astral_mekanism.block.blockentity.astralmachine.BEAstralMetallurgicInfuser;
import astral_mekanism.block.blockentity.astralmachine.BEAstralPRC;
import astral_mekanism.block.blockentity.astralmachine.BEAstralPrecisionSawmill;
import astral_mekanism.block.blockentity.astralmachine.BEAstralRadiationIrradiator;
import astral_mekanism.block.blockentity.astralmachine.BEAstralReactionChamber;
import astral_mekanism.block.blockentity.astralmachine.BEAstralRotaryCondensentrator;
import astral_mekanism.block.blockentity.astralmachine.BEAstralSPS;
import astral_mekanism.block.blockentity.astralmachine.BEAstralSolidifier;
import astral_mekanism.block.blockentity.astralmachine.BEAstralTransformer;
import astral_mekanism.block.blockentity.astralmachine.advanced.BEAstralChemicalInjectionChamber;
import astral_mekanism.block.blockentity.astralmachine.advanced.BEAstralOsmiumCompressor;
import astral_mekanism.block.blockentity.astralmachine.advanced.BEAstralPurificationChamber;
import astral_mekanism.block.blockentity.astralmachine.electric.BEAstralCrusher;
import astral_mekanism.block.blockentity.astralmachine.electric.BEAstralEnrichmentChamber;
import astral_mekanism.block.blockentity.compact.BECompactAPT;
import astral_mekanism.block.blockentity.compact.BECompactFusionReactor;
import astral_mekanism.block.blockentity.compact.BECompactNaquadahReactor;
import astral_mekanism.block.blockentity.compact.BECompactSPS;
import astral_mekanism.block.blockentity.enchantedmachine.*;
import astral_mekanism.block.blockentity.enchantedmachine.advanced.BEEnchantedChemicalInjectionChamber;
import astral_mekanism.block.blockentity.enchantedmachine.advanced.BEEnchantedOsmiumCompressor;
import astral_mekanism.block.blockentity.enchantedmachine.advanced.BEEnchantedPurificationChamber;
import astral_mekanism.block.blockentity.enchantedmachine.electric.BEEnchantedCrusher;
import astral_mekanism.block.blockentity.enchantedmachine.electric.BEEnchantedEnrichmentChamber;
import astral_mekanism.block.blockentity.normalfactory.BEEnergizedSmeltingFactory;
import astral_mekanism.block.blockentity.normalmachine.*;
import astral_mekanism.block.blockentity.other.BEUpgradeExtractor;
import astral_mekanism.block.blockentity.storage.BEItemSortableStorage;
import astral_mekanism.block.blockentity.storage.BEUniversalStorage;
import astral_mekanism.block.gui.appliedmachine.*;
import astral_mekanism.block.gui.basemachine.*;
import astral_mekanism.block.gui.compact.*;
import astral_mekanism.block.gui.factory.GuiEnergizedSmeltingFactory;
import astral_mekanism.block.gui.generator.GuiAppliedGasBurningGenerator;
import astral_mekanism.block.gui.generator.GuiGasBurningGenerator;
import astral_mekanism.block.gui.generator.GuiHeatGenerator;
import astral_mekanism.block.gui.normalmachine.*;
import astral_mekanism.block.gui.other.GuiMekanicalMagmaBlock;
import astral_mekanism.block.gui.other.GuiNothing;
import astral_mekanism.block.gui.prefab.GuiDoubleItemToItemRecipeMachine;
import astral_mekanism.block.gui.prefab.GuiGasToGasBlock;
import astral_mekanism.block.gui.prefab.GuiGasToGasMachine;
import astral_mekanism.block.gui.prefab.GuiItemToItemBlock;
import astral_mekanism.block.gui.storage.*;
import astral_mekanism.registration.MachineRegistryObject;
import astral_mekanism.registries.AMEBlocks;
import astral_mekanism.registries.AMEFluids;
import astral_mekanism.registries.AMEMachines;
import astral_mekanism.registries.AMETileEntityTypes;
import mekanism.client.ClientRegistrationUtil;
import mekanism.client.render.item.TransmitterTypeDecorator;
import mekanism.client.render.transmitter.RenderUniversalCable;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@Mod(value = AMEConstants.MODID, dist = Dist.CLIENT)
public class AMEClient {

    public AMEClient(IEventBus eventBus) {
        eventBus.addListener(AMEClient::clientSetup);
        eventBus.addListener(AMEClient::initScreens);
        eventBus.addListener(AMEClient::registerClientExtensions);
        eventBus.addListener(AMEClient::registerItemColors);
        eventBus.addListener(AMEClient::registerCableRenderer);
        eventBus.addListener(AMEClient::registerCableDecorator);
        AstralMekanism.LOGGER.info(AMEConstants.MODID + " client was initialized");
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> AMEFluids.FLUIDS.getFluidEntries()
                .forEach(fluid -> ItemBlockRenderTypes.setRenderLayer(fluid.get(), RenderType.translucent())));
    }

    private static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        ClientRegistrationUtil.registerFluidExtensions(event, AMEFluids.FLUIDS);
    }

    private static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        ClientRegistrationUtil.registerBucketColorHandler(event, AMEFluids.FLUIDS);
    }

    private static void registerCableRenderer(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(AMETileEntityTypes.ASTRAL_UNIVERSAL_CABLE.get(), RenderUniversalCable::new);
    }

    private static void registerCableDecorator(RegisterItemDecorationsEvent event) {
        TransmitterTypeDecorator.registerDecorators(event, AMEBlocks.ASTRAL_UNIVERSAL_CABLE);
    }

    private static void initScreens(RegisterMenuScreensEvent event) {
        registerScreenMek(event, AMEMachines.APPLIED_CHARGER, GuiAppliedCharger::new);
        registerScreenMek(event, AMEMachines.APPLIED_CHEMICAL_OXIDIZER, GuiAppliedChemicalOxidizer::new);
        registerScreenMek(event, AMEMachines.APPLIED_CRUSHER, GuiAppliedCrusher::new);
        registerScreenMek(event, AMEMachines.APPLIED_CHEMICAL_CRYSTALLIZER, GuiAppliedCrystallizer::new);
        registerScreenMek(event, AMEMachines.APPLIED_ELECTROLYTIC_SEPARATOR, GuiAppliedElectrolyticSeparator::new);
        registerScreenMek(event, AMEMachines.APPLIED_ENRICHMENT_CHAMBER, GuiAppliedEnrichmentChamber::new);
        registerScreenMek(event, AMEMachines.APPLIED_FISSION_REACTOR, GuiAppliedFissionReactor::new);
        registerScreenMek(event, AMEMachines.APPLIED_FUSION_REACTOR, GuiAppliedMixingReactor<BEAppliedFusionReactor>::new);
        registerScreenMek(event, AMEMachines.APPLIED_ISOTPIC_CENTRIFUGE, GuiAppliedIsotopicCentrifuge::new);
        registerScreenMek(event, AMEMachines.APPLIED_NAQUADAH_REACTOR, GuiAppliedMixingReactor<BEAppliedNaquadahReactor>::new);
        registerScreenMek(event, AMEMachines.APPLIED_NEUTRON_ACTIVATOR, GuiAppliedNeutronActivator::new);
        registerScreenMek(event, AMEMachines.APPLIED_ROTALY_CONDENSENTRATOR, GuiAppliedRotaryCondensentrator::new);
        registerScreenMek(event, AMEMachines.APPLIED_SMELTER, GuiAppliedSmelter::new);
        registerScreenMek(event, AMEMachines.APPLIED_SPS, GuiAppliedSPS::new);
        registerScreenMek(event, AMEMachines.APPLIED_TEP, GuiAppliedTEP::new);
        AMEMachines.ASTRAL_ENERGIZED_SMELTING_FACTRIES.forEach(
                (t, object) -> registerScreenMek(event, object,
                        GuiEnergizedSmeltingFactory<BEAstralEnergizedSmeltingFactory>::new));
        AMEMachines.ENERGIZED_SMELTING_FACTORIES.forEach(
                (t, object) -> registerScreenMek(event, object, GuiEnergizedSmeltingFactory<BEEnergizedSmeltingFactory>::new));
        registerScreenMek(event, AMEMachines.ASTRAL_CHEMICAL_INJECTION_CHAMBER,
                GuiAMEAdvancedMachine<BEAstralChemicalInjectionChamber>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_OSMIUM_COMPRESSOR,
                GuiAMEAdvancedMachine<BEAstralOsmiumCompressor>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_PURIFICATION_CHAMBER,
                GuiAMEAdvancedMachine<BEAstralPurificationChamber>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_CRUSHER, GuiAMEElectricMachine<BEAstralCrusher>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_ENRICHMENT_CHAMBER,
                GuiAMEElectricMachine<BEAstralEnrichmentChamber>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_ALLOYER, GuiAMEAlloyer<BEAstralAlloyer>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_ANTIPROTONIC_NUCLEOSYNTHESIZER,
                GuiAMEAntiprotonicNucleoSynthesizer<BEAstralAntiprotonicNucleosynthesizer>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_APT, GuiCompactAPT<BEAstralAPT>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_CHEMICAL_INFUSER, GuiAMEChemicalInfuser<BEAstralChemicalInfuser>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_CHEMICAL_OXIDIZER, GuiAMEChemicalOxider<BEAstralChemicalOxidizer>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_CHEMICAL_WASHER, GuiAMEChemicalWasher<BEAstralChemicalWasher>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_CHEMIXER, GuiAMEChemixer<BEAstralChemixer>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_COMBINER,
                GuiDoubleItemToItemRecipeMachine<BEAstralCombiner>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_COMPOSTER, GuiMekanicalComposter<BEAstralComposter>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_CRYSTALLIZER, GuiAMECrystallizer<BEAstralCrystallizer>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_DISSOLUTION_CHAMBER,
                GuiAMEDissolutionChamber<BEAstralDissolutionChamber>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_ELECTROLYTIC_SEPARATOR,
                GuiAMEElectrolyticSeparator<BEAstralElectrolyticSeparator>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_ENERGIZED_SMELTER,
                GuiEssentialEnergizedSmelter<BEAstralEnergizedSmelter>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_FLUID_INFUSER, GuiFluidInfuser<BEAstralFluidInfuser>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_FORMULAIC_ASSEMBLICATOR,
                GuiAMEFormulaicAssemblicator<BEAstralFormulaicAssemblicator>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_GNA, GuiGasToGasBlock<BEAstralGNA>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_GREEN_HOUSE, GuiGreenHouse<BEAstralGreenHouse>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_INFUSING_CONDENSENTRATOR,
                GuiInfusingCondensentrator<BEAstralInfusingCondensentrator>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_ISOTOPIC_CENTRIFUGE,
                GuiGasToGasMachine<BEAstralIsotopicCentrifuge>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_MEKANICAL_CHARGER,
                GuiMekanicalCharger<BEAstralMekanicalCharger>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_MEKANICAL_INSCRIBER,
                GuiMekanicalInscriber<BEAstralMekanicalInscriber>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_THERMALIZER, GuiAMEMelter<BEAstralMelter>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_METALLURGIC_INFUSER,
                GuiAMEMetallurgicInfuser<BEAstralMetallurgicInfuser>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_PRC, GuiAMEPRC<BEAstralPRC>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_PRECISION_SAWMILL, GuiAMEPrecisionSawmill<BEAstralPrecisionSawmill>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_RADIATION_IRRADIATOR,
                GuiAMERadiationIrradiator<BEAstralRadiationIrradiator>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_REACTION_CHAMBER,
                GuiAAEReactionChamber<BEAstralReactionChamber>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_ROTARY_CONDENSENTRATOR,
                GuiAMERotaryCondensentrator<BEAstralRotaryCondensentrator>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_SPS, GuiGasToGasMachine<BEAstralSPS>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_SOLIDIFICATION_CHAMBER, GuiAMESolidifier<BEAstralSolidifier>::new);
        registerScreenMek(event, AMEMachines.ASTRAL_TRANSFORMER, GuiTransformer<BEAstralTransformer>::new);
        registerScreenMek(event, AMEMachines.COMPACT_APT, GuiCompactAPT<BECompactAPT>::new);
        AMEMachines.COMPACT_FIR
                .forEach((t, m) -> registerScreenMek(event, m, GuiCompactFissionReactor::new));
        AMEMachines.COMPACT_FUSION_REACTOR
                .forEach((t, m) -> registerScreenMek(event, m, GuiCompactMixingReactor<BECompactFusionReactor>::new));
        AMEMachines.COMPACT_NAQUADAH_REACTOR
                .forEach((t, m) -> registerScreenMek(event, m, GuiCompactMixingReactor<BECompactNaquadahReactor>::new));
        registerScreenMek(event, AMEMachines.COMPACT_SPS, GuiGasToGasMachine<BECompactSPS>::new);
        AMEMachines.COMPACT_TEP
                .forEach((t, m) -> registerScreenMek(event, m, GuiCompactTEP::new));
        registerScreenMek(event, AMEMachines.ENCHANTED_CHEMICAL_INJECTION_CHAMBER,
                GuiAMEAdvancedMachine<BEEnchantedChemicalInjectionChamber>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_OSMIUM_COMPRESSOR,
                GuiAMEAdvancedMachine<BEEnchantedOsmiumCompressor>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_PURIFICATION_CHAMBER,
                GuiAMEAdvancedMachine<BEEnchantedPurificationChamber>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_CRUSHER, GuiAMEElectricMachine<BEEnchantedCrusher>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_ENRICHMENT_CHAMBER,
                GuiAMEElectricMachine<BEEnchantedEnrichmentChamber>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_ADSORPTION_SEPARATOR,
                GuiAMEAdsorptionSeparator<BEEnchantedAdsorptionSeparator>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_AIR_COMPRESSOR, GuiAMEAirCompressor<BEEnchantedAirCompressor>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_ALLOYER, GuiAMEAlloyer<BEEnchantedAlloyer>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_ANTIPROTONIC_NUCLEOSYNTHESIZER,
                GuiAMEAntiprotonicNucleoSynthesizer<BEEnchantedAntiprotonicNucleosynthesizer>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_APT, GuiCompactAPT<BEEnchantedAPT>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_CHEMICAL_INFUSER,
                GuiAMEChemicalInfuser<BEEnchantedChemicalInfuser>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_CHEMICAL_OXIDIZER,
                GuiAMEChemicalOxider<BEEnchantedChemicalOxidizer>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_CHEMICAL_WASHER, GuiAMEChemicalWasher<BEEnchantedChemicalWasher>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_CHEMIXER, GuiAMEChemixer<BEEnchantedChemixer>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_CRYSTALLIZER, GuiAMECrystallizer<BEEnchantedCrystallizer>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_DISSOLUTION_CHAMBER,
                GuiAMEDissolutionChamber<BEEnchantedDissolutionChamber>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_ELECTROLYTIC_SEPARATOR,
                GuiAMEElectrolyticSeparator<BEEnchantedElectrolyticSeparator>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_ENERGIZED_SMELTER,
                GuiEssentialEnergizedSmelter<BEEnchantedEnergizedSmelter>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_FORMULAIC_ASSEMBLICATOR,
                GuiAMEFormulaicAssemblicator<BEEnchantedFormulaicAssemblicator>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_GREEN_HOUSE, GuiGreenHouse<BEEnchantedGreenHouse>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_INFUSING_CONDENSENTRATOR,
                GuiInfusingCondensentrator<BEEnchantedInfusingCondensentrator>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_ISTOPIC_CENTRIFUGE,
                GuiGasToGasMachine<BEEnchantedIsotopicCentrifuge>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_MEKANICAL_INSCRIBER,
                GuiMekanicalInscriber<BEEnchantedMekanicalInscriber>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_SPS, GuiGasToGasMachine<BEEnchantedSPS>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_MELTER, GuiAMEMelter<BEEnchantedMelter>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_METALLURGIC_INFUSER,
                GuiAMEMetallurgicInfuser<BEEnchantedMetallurgicInfuser>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_PAINTING_MACHINE,
                GuiAMEPaintingMachine<BEEnchantedPaintingMachine>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_PRC, GuiAMEPRC<BEEnchantedPRC>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_PRECISION_SAWMILL,
                GuiAMEPrecisionSawmill<BEEnchantedPrecisionSawmill>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_RADIATION_IRRADIATOR,
                GuiAMERadiationIrradiator<BEEnchantedRadiationIrradiator>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_ROTARY_CONDENSENTRATOR,
                GuiAMERotaryCondensentrator<BEEnchantedRotaryCondensentrator>::new);
        registerScreenMek(event, AMEMachines.ENCHANTED_SOLIDIFIER, GuiAMESolidifier<BEEnchantedSolidifier>::new);
        registerScreenMek(event, AMEMachines.APPLIED_GAS_BURNING_GENERATOR, GuiAppliedGasBurningGenerator::new);
        AMEMachines.GAS_BURNING_GENERATORS
                .forEach((t, m) -> registerScreenMek(event, m, GuiGasBurningGenerator::new));
        AMEMachines.HEAT_GENERATORS.forEach((t, m) -> registerScreenMek(event, m, GuiHeatGenerator::new));
        registerScreenMek(event, AMEMachines.ASTRAL_CRAFTER, GuiAstralCrafter::new);
        registerScreenMek(event, AMEMachines.ESSENTIAL_ENERGIZED_SMELTER,
                GuiEssentialEnergizedSmelter<BEEssentialEnergizedSmelter>::new);
        registerScreenMek(event, AMEMachines.ESSENTIAL_FORMULAIC_ASSEMBLICATOR,
                GuiAMEFormulaicAssemblicator<BEEssentialFormulaicAssemblicator>::new);
        registerScreenMek(event, AMEMachines.ESSENTIAL_METALLURGIC_INFUSER,
                GuiEssentialMetallurgicInfuser::new);
        registerScreenMek(event, AMEMachines.ESSENTIAL_OSMIUM_COMPRESSOR,
                GuiEssentialItemGasToItem<BEEssentialOsmiumCompressor>::new);
        registerScreenMek(event, AMEMachines.ESSENTIAL_REACTION_CHAMBER,
                GuiAAEReactionChamber<BEEssentialReactionChamber>::new);
        registerScreenMek(event, AMEMachines.FLUID_INFUSER, GuiFluidInfuser<BEFluidInfuser>::new);
        registerScreenMek(event, AMEMachines.GAS_CONVERTER, GuiGasToGasBlock<BEGasConverter>::new);
        registerScreenMek(event, AMEMachines.GAS_SYNTHESIZER, GuiGasSynthesizer::new);
        registerScreenMek(event, AMEMachines.GLOWSTONE_NEUTRON_ACTIVATOR,
                GuiGasToGasBlock<BEGlowstoneNeutronActivator>::new);
        registerScreenMek(event, AMEMachines.GREEN_HOUSE, GuiGreenHouse<BEGreenHouse>::new);
        registerScreenMek(event, AMEMachines.INFUSE_SYNTHESIZER, GuiInfuseSynthesizer::new);
        registerScreenMek(event, AMEMachines.INFUSING_CONDENSENTRATOR,
                GuiInfusingCondensentrator<BEInfusingCondensentrator>::new);
        registerScreenMek(event, AMEMachines.INTERSTELLAR_POSITRONIC_MATTER_RECONSTRUCTION_APPARATUS,
                GuiInterstellarAntineutronicMatterReconstructionApparatus::new);
        registerScreenMek(event, AMEMachines.ITEM_COMPRESSOR,
                GuiItemToItemBlock<BEItemCompressor>::new);
        registerScreenMek(event, AMEMachines.ITEM_UNZIPPER,
                GuiItemToItemBlock<BEItemUnzipper>::new);
        registerScreenMek(event, AMEMachines.MEKANICAL_CHARGER,
                GuiMekanicalCharger<BEMekanicalCharger>::new);
        registerScreenMek(event, AMEMachines.MEKANICAL_COMPOSTER, GuiMekanicalComposter<BEMekanicalComposter>::new);
        registerScreenMek(event, AMEMachines.MEKANICAL_INSCRIBER, GuiMekanicalInscriber<BEMekanicalInscriber>::new);
        registerScreenMek(event, AMEMachines.MEKANICAL_MATTER_CONDENSER, GuiMekanicalMatterCondenser::new);
        registerScreenMek(event, AMEMachines.TRANSFORMER, GuiTransformer<BETransformer>::new);
        Arrays.asList(AMEMachines.MEKANICAL_MAGMABLOCKS)
                .forEach(obj -> registerScreenMek(event, obj, GuiMekanicalMagmaBlock::new));
        registerScreenMek(event, AMEMachines.UPGRADE_EXTRACTOR, GuiNothing<BEUpgradeExtractor>::new);
        registerScreenMek(event, AMEMachines.EVENLY_INSERTER, GuiEvenlyInserter::new);
        registerScreenMek(event, AMEMachines.UNIVERSAL_STORAGE, GuiUniversalStorage<BEUniversalStorage>::new);
        registerScreenMek(event, AMEMachines.ITEM_SORTABLE_STORAGE, GuiUniversalStorage<BEItemSortableStorage>::new);
        registerScreenMek(event, AMEMachines.RATIO_SEPARATOR, GuiRatioSeparator::new);
        registerScreenMek(event, AMEMachines.XP_TANK, GuiXpTank::new);
    }

    private static <BE extends TileEntityMekanism, CONTAINER extends MekanismTileContainer<BE>, U extends Screen & MenuAccess<CONTAINER>> void registerScreenMek(
            RegisterMenuScreensEvent event, MachineRegistryObject<BE, ?, ? extends CONTAINER, ?> registryObject,
            ScreenConstructor<CONTAINER, U> constructor) {
        event.register(registryObject.getContainer().get(), constructor);
    }
}
