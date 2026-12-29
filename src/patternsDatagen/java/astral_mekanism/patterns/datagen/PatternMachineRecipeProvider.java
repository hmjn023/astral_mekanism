package astral_mekanism.patterns.datagen;

import java.util.concurrent.CompletableFuture;

import appeng.core.definitions.AEBlocks;
import astral_mekanism.AMEConstants;
import astral_mekanism.patterns.block.blockentity.appliedmachine.BEAppliedPatternProcessor.Kind;
import astral_mekanism.patterns.registries.PatternMachines;
import astral_mekanism.registration.MachineRegistryObject;
import astral_mekanism.registries.AMEItems;
import astral_mekanism.registries.AMEMachines;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;

final class PatternMachineRecipeProvider extends RecipeProvider {
    PatternMachineRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
        super(output, lookup);
    }

    @Override
    protected void buildRecipes(RecipeOutput output) {
        appliedUpgrade(output, PatternMachines.APPLIED_PATTERN_CRUSHER, AMEMachines.APPLIED_CRUSHER, "has_applied_crusher");
        appliedUpgrade(output, PatternMachines.APPLIED_PATTERN_TEP, AMEMachines.APPLIED_TEP, "has_base_machine");
        shapedUpgrade(output, PatternMachines.APPLIED_PATTERN_THERMALIZER, AMEMachines.ASTRAL_THERMALIZER, "has_base_machine");
        shapedUpgrade(output, PatternMachines.APPLIED_PATTERN_COMBINER, AMEMachines.ASTRAL_COMBINER, "has_astral_combiner");
        shapedUpgrade(output, PatternMachines.APPLIED_PATTERN_PRC, AMEMachines.ASTRAL_PRC, "has_astral_prc");
        PatternMachines.PATTERN_PROCESSORS.forEach((kind, machine) -> {
            if (kind.addonBase != null) {
                var condition = new ModLoadedCondition(kind.addonBase.getNamespace());
                var base = BuiltInRegistries.ITEM.getOptional(kind.addonBase).orElseThrow();
                shapedUpgrade(output.withConditions(condition), machine, base, "has_base_machine");
                return;
            }
            if (kind == Kind.IF_DISSOLUTION_CHAMBER) {
                // This recipe is handwritten because its base item only exists with Industrial Foregoing.
                return;
            }
            ItemLike applied = appliedBase(kind);
            if (applied != null) {
                appliedUpgrade(output, machine, applied, "has_base_machine");
            } else {
                shapedUpgrade(output, machine, upgradeBase(kind), "has_base_machine");
            }
        });
    }

    private static void appliedUpgrade(RecipeOutput output, MachineRegistryObject<?, ?, ?, ?> machine,
            ItemLike base, String criterion) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.REDSTONE, machine)
                .requires(base)
                .requires(AEBlocks.PATTERN_PROVIDER)
                .unlockedBy(criterion, has(base))
                .save(output, AMEConstants.rl("crafting/" + machine.getName()));
    }

    private static void shapedUpgrade(RecipeOutput output, MachineRegistryObject<?, ?, ?, ?> machine,
            ItemLike base, String criterion) {
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, machine)
                .pattern("APA")
                .pattern("CXC")
                .pattern("ACA")
                .define('A', AMEItems.AUTONOMY_ALLOY_INGOT)
                .define('C', AMEItems.AUTONOMY_PROCESSOR)
                .define('P', AEBlocks.PATTERN_PROVIDER)
                .define('X', base)
                .unlockedBy(criterion, has(base))
                .save(output, AMEConstants.rl("crafting/" + machine.getName()));
    }

    private static ItemLike appliedBase(Kind kind) {
        return switch (kind) {
            case CHARGER -> AMEMachines.APPLIED_CHARGER;
            case CHEMICAL_OXIDIZER -> AMEMachines.APPLIED_CHEMICAL_OXIDIZER;
            case CRYSTALLIZER -> AMEMachines.APPLIED_CHEMICAL_CRYSTALLIZER;
            case ELECTROLYTIC_SEPARATOR -> AMEMachines.APPLIED_ELECTROLYTIC_SEPARATOR;
            case ENRICHMENT_CHAMBER -> AMEMachines.APPLIED_ENRICHMENT_CHAMBER;
            case ISOTOPIC_CENTRIFUGE -> AMEMachines.APPLIED_ISOTPIC_CENTRIFUGE;
            case NEUTRON_ACTIVATOR -> AMEMachines.APPLIED_NEUTRON_ACTIVATOR;
            case ROTARY_CONDENSENTRATOR -> AMEMachines.APPLIED_ROTALY_CONDENSENTRATOR;
            case SMELTER -> AMEMachines.APPLIED_SMELTER;
            case SPS -> AMEMachines.APPLIED_SPS;
            default -> null;
        };
    }

    private static ItemLike upgradeBase(Kind kind) {
        return switch (kind) {
            case CHEMICAL_INJECTION_CHAMBER -> AMEMachines.ASTRAL_CHEMICAL_INJECTION_CHAMBER;
            case OSMIUM_COMPRESSOR -> AMEMachines.ASTRAL_OSMIUM_COMPRESSOR;
            case PURIFICATION_CHAMBER -> AMEMachines.ASTRAL_PURIFICATION_CHAMBER;
            case METALLURGIC_INFUSER -> AMEMachines.ASTRAL_METALLURGIC_INFUSER;
            case CHEMICAL_INFUSER -> AMEMachines.ASTRAL_CHEMICAL_INFUSER;
            case CHEMICAL_WASHER -> AMEMachines.ASTRAL_CHEMICAL_WASHER;
            case DISSOLUTION_CHAMBER -> AMEMachines.ASTRAL_DISSOLUTION_CHAMBER;
            case ANTIPROTONIC_NUCLEOSYNTHESIZER -> AMEMachines.ASTRAL_ANTIPROTONIC_NUCLEOSYNTHESIZER;
            case PRECISION_SAWMILL -> AMEMachines.ASTRAL_PRECISION_SAWMILL;
            case FLUID_INFUSER -> AMEMachines.ASTRAL_FLUID_INFUSER;
            case INFUSING_CONDENSENTRATOR -> AMEMachines.ASTRAL_INFUSING_CONDENSENTRATOR;
            case ALLOYER -> AMEMachines.ASTRAL_ALLOYER;
            case CHEMIXER -> AMEMachines.ASTRAL_CHEMIXER;
            case APT -> AMEMachines.ASTRAL_APT;
            case SOLIDIFICATION_CHAMBER -> AMEMachines.ASTRAL_SOLIDIFICATION_CHAMBER;
            case RADIATION_IRRADIATOR -> AMEMachines.ASTRAL_RADIATION_IRRADIATOR;
            case REACTION_CHAMBER -> AMEMachines.ASTRAL_REACTION_CHAMBER;
            case MEKANICAL_INSCRIBER -> AMEMachines.ASTRAL_MEKANICAL_INSCRIBER;
            case COMPOSTER -> AMEMachines.ASTRAL_COMPOSTER;
            case ITEM_COMPRESSOR -> AMEMachines.ITEM_COMPRESSOR;
            case ITEM_UNZIPPER -> AMEMachines.ITEM_UNZIPPER;
            case GAS_CONVERTER -> AMEMachines.GAS_CONVERTER;
            case GAS_SYNTHESIZER -> AMEMachines.GAS_SYNTHESIZER;
            case INFUSE_SYNTHESIZER -> AMEMachines.INFUSE_SYNTHESIZER;
            case TRANSFORMER -> AMEMachines.ASTRAL_TRANSFORMER;
            case ESSENTIAL_CRAFTER -> AMEMachines.ASTRAL_CRAFTER;
            case MATTER_RECONSTRUCTION -> AMEMachines.INTERSTELLAR_POSITRONIC_MATTER_RECONSTRUCTION_APPARATUS;
            case PAINTING_MACHINE -> AMEMachines.ENCHANTED_PAINTING_MACHINE;
            case MATTER_CONDENSER -> AMEMachines.MEKANICAL_MATTER_CONDENSER;
            default -> throw new IllegalArgumentException("No base machine for " + kind);
        };
    }
}
