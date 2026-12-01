package astral_mekanism.jei;

import java.util.List;

import javax.annotation.Nullable;

import appeng.api.config.CondenserOutput;
import appeng.core.AppEng;
import appeng.recipes.handlers.ChargerRecipe;
import appeng.recipes.handlers.InscriberRecipe;
import appeng.recipes.transform.TransformRecipe;
import astral_mekanism.AMEConstants;
import astral_mekanism.AMETier;
import astral_mekanism.generalrecipe.recipe.CropSoilRecipe;
import astral_mekanism.jei.jeirecipe.GasBurningJEIRecipe;
import astral_mekanism.jei.jeirecipe.MekanicalComposterJEIRecipe;
import astral_mekanism.jei.jeirecipe.MixingReactorJEIrecipe;
import astral_mekanism.recipes.recipe.AstralCraftingRecipe;
import astral_mekanism.recipes.recipe.FluidFluidToFluidRecipe;
import astral_mekanism.recipes.recipe.GasInfusionToFluidRecipe;
import astral_mekanism.recipes.recipe.MekanicalTransformRecipe;
import astral_mekanism.recipes.recipe.ReconstructionRecipe;
import astral_mekanism.registration.MachineRegistryObject;
import astral_mekanism.registries.AMEMachines;
import fixdol.mekanismelements.client.MSJEIRecipeType;
import fr.iglee42.evolvedmekanism.jei.JEIRecipeTypes;
import mekanism.api.recipes.ChemicalToChemicalRecipe;
import mekanism.api.recipes.ItemStackToItemStackRecipe;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mekanism.client.recipe_viewer.type.RecipeViewerRecipeType;
import mekanism.generators.client.recipe_viewer.GeneratorsRVRecipeType;
import mekanism.generators.common.registries.GeneratorsBlocks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.ItemLike;
import net.pedroksl.advanced_ae.recipes.ReactionChamberRecipe;

public final class AMEJEIRecipeType {
    // Mekanism adds these offsets to both widget positions and ingredient slots.
    public static final IRecipeViewerRecipeType<FluidFluidToFluidRecipe> FLUID_INFUSER_RECIPE =
            machine(AMEMachines.FLUID_INFUSER, FluidFluidToFluidRecipe.class, true, -3, -1, 172, 85);
    public static final IRecipeViewerRecipeType<ChemicalToChemicalRecipe> SPS_RECIPE =
            machine(AMEMachines.COMPACT_SPS, ChemicalToChemicalRecipe.class, RecipeViewerRecipeType.CENTRIFUGING);
    public static final IRecipeViewerRecipeType<AstralCraftingRecipe> ASTRAL_CRAFTING =
            machine(AMEMachines.ASTRAL_CRAFTER, AstralCraftingRecipe.class, true, -3, -4, 193, 99);
    public static final IRecipeViewerRecipeType<ItemStackToItemStackRecipe> ITEM_COMPRESSING =
            machine(AMEMachines.ITEM_COMPRESSOR, ItemStackToItemStackRecipe.class, RecipeViewerRecipeType.CRUSHING);
    public static final IRecipeViewerRecipeType<ItemStackToItemStackRecipe> ITEM_UNZIPPING =
            machine(AMEMachines.ITEM_UNZIPPER, ItemStackToItemStackRecipe.class, RecipeViewerRecipeType.CRUSHING);
    public static final IRecipeViewerRecipeType<MekanicalTransformRecipe> MEKANICAL_TRANSFORM =
            machine(AMEMachines.TRANSFORMER, MekanicalTransformRecipe.class, true, -5, 0, 203, 81);
    public static final IRecipeViewerRecipeType<MixingReactorJEIrecipe> FUSION_REACTOR =
            type(AMEMachines.COMPACT_FUSION_REACTOR.get(AMETier.ASTRAL).getId(),
                    GeneratorsBlocks.FUSION_REACTOR_CONTROLLER, MixingReactorJEIrecipe.class, false, -3, -10, 170, 81);
    public static final IRecipeViewerRecipeType<MixingReactorJEIrecipe> NAQUADAH_REACTOR =
            machine(AMEMachines.COMPACT_NAQUADAH_REACTOR.get(AMETier.ASTRAL), MixingReactorJEIrecipe.class,
                    false, -3, -10, 170, 81);
    public static final IRecipeViewerRecipeType<MekanicalComposterJEIRecipe> MEKANICAL_COMPOSTER =
            machine(AMEMachines.MEKANICAL_COMPOSTER, MekanicalComposterJEIRecipe.class, false, -26, -29, 144, 28);
    public static final IRecipeViewerRecipeType<ReactionChamberRecipe> AAE_REACTION =
            external(ResourceLocation.fromNamespaceAndPath("advanced_ae", "reaction_chamber"), AMEMachines.ESSENTIAL_REACTION_CHAMBER,
                    ReactionChamberRecipe.class, false);
    public static final IRecipeViewerRecipeType<SmeltingRecipe> ESSENTIAL_SMELTING =
            type(AMEConstants.rl("essential_smelter"), AMEMachines.ESSENTIAL_ENERGIZED_SMELTER, SmeltingRecipe.class,
                    true, -32, -9, 168, 68);
    public static final IRecipeViewerRecipeType<ChargerRecipe> AE_CHARGER =
            external(AppEng.makeId("charger"), AMEMachines.MEKANICAL_CHARGER, ChargerRecipe.class, true);
    public static final IRecipeViewerRecipeType<InscriberRecipe> INSCRIBE =
            external(AppEng.makeId("inscriber"), AMEMachines.MEKANICAL_INSCRIBER, InscriberRecipe.class, true);
    public static final IRecipeViewerRecipeType<TransformRecipe> TRANSFORM =
            type(AMEConstants.rl("ae2_transform"), AMEMachines.TRANSFORMER, TransformRecipe.class, true, -5, 0, 203, 81);
    public static final IRecipeViewerRecipeType<CropSoilRecipe> CROP_SOIL =
            type(AMEConstants.rl("crop_soil_fluid"), AMEMachines.GREEN_HOUSE, CropSoilRecipe.class,
                    false, -5, -8, 174, 82);
    public static final IRecipeViewerRecipeType<CondenserOutput> MATTER_CONDENSER =
            external(AppEng.makeId("condenser"), AMEMachines.MEKANICAL_MATTER_CONDENSER, CondenserOutput.class, false);
    public static final IRecipeViewerRecipeType<GasBurningJEIRecipe> GAS_BURNING =
            type(GeneratorsBlocks.GAS_BURNING_GENERATOR.getId(), GeneratorsBlocks.GAS_BURNING_GENERATOR,
                    GasBurningJEIRecipe.class, false, -20, -8, 136, 70);
    public static final IRecipeViewerRecipeType<GasInfusionToFluidRecipe> INFUSING_CONDENSE =
            machine(AMEMachines.INFUSING_CONDENSENTRATOR, GasInfusionToFluidRecipe.class, true, -3, -8, 169, 68);
    public static final IRecipeViewerRecipeType<ChemicalToChemicalRecipe> GAS_CONVERSION =
            machine(AMEMachines.GAS_CONVERTER, ChemicalToChemicalRecipe.class, RecipeViewerRecipeType.CENTRIFUGING);
    public static final IRecipeViewerRecipeType<ReconstructionRecipe> RECONSTRUCTION =
            machine(AMEMachines.INTERSTELLAR_POSITRONIC_MATTER_RECONSTRUCTION_APPARATUS, ReconstructionRecipe.class,
                    true, -3, -12, 222, 74);

    private static final List<IRecipeViewerRecipeType<?>> TYPES = List.of(
            FLUID_INFUSER_RECIPE, SPS_RECIPE, ASTRAL_CRAFTING, ITEM_COMPRESSING, ITEM_UNZIPPING, MEKANICAL_TRANSFORM,
            FUSION_REACTOR, NAQUADAH_REACTOR, MEKANICAL_COMPOSTER, AAE_REACTION, ESSENTIAL_SMELTING, AE_CHARGER, INSCRIBE,
            TRANSFORM, CROP_SOIL, MATTER_CONDENSER, GAS_BURNING, INFUSING_CONDENSE, GAS_CONVERSION, RECONSTRUCTION,
            RecipeViewerRecipeType.VANILLA_CRAFTING, RecipeViewerRecipeType.VANILLA_SMELTING,
            RecipeViewerRecipeType.CRUSHING, RecipeViewerRecipeType.ENRICHING, RecipeViewerRecipeType.SMELTING,
            RecipeViewerRecipeType.CHEMICAL_INFUSING, RecipeViewerRecipeType.COMBINING, RecipeViewerRecipeType.SEPARATING,
            RecipeViewerRecipeType.WASHING, RecipeViewerRecipeType.EVAPORATING, RecipeViewerRecipeType.ACTIVATING,
            RecipeViewerRecipeType.CENTRIFUGING, RecipeViewerRecipeType.CRYSTALLIZING, RecipeViewerRecipeType.DISSOLUTION,
            RecipeViewerRecipeType.COMPRESSING, RecipeViewerRecipeType.PURIFYING, RecipeViewerRecipeType.INJECTING,
            RecipeViewerRecipeType.NUCLEOSYNTHESIZING, RecipeViewerRecipeType.ENERGY_CONVERSION,
            RecipeViewerRecipeType.CHEMICAL_CONVERSION, RecipeViewerRecipeType.OXIDIZING,
            RecipeViewerRecipeType.PIGMENT_EXTRACTING, RecipeViewerRecipeType.PIGMENT_MIXING,
            RecipeViewerRecipeType.METALLURGIC_INFUSING, RecipeViewerRecipeType.PAINTING, RecipeViewerRecipeType.REACTION,
            RecipeViewerRecipeType.CONDENSENTRATING, RecipeViewerRecipeType.DECONDENSENTRATING, RecipeViewerRecipeType.SAWING,
            RecipeViewerRecipeType.SPS, GeneratorsRVRecipeType.FISSION, JEIRecipeTypes.APT, JEIRecipeTypes.ALLOYING,
            JEIRecipeTypes.CHEMIXING, JEIRecipeTypes.MELTING, JEIRecipeTypes.SOLIDIFICATION,
            MSJEIRecipeType.RADIATION_IRRADIATOR, MSJEIRecipeType.ADSORPTION_SEPARATOR);

    private AMEJEIRecipeType() {
    }

    public static @Nullable IRecipeViewerRecipeType<?> findType(ResourceLocation id) {
        if (id == null) {
            return null;
        }
        for (IRecipeViewerRecipeType<?> type : TYPES) {
            if (type.id().equals(id)) {
                return type;
            }
        }
        if (!id.getNamespace().equals("mekanism")) {
            return null;
        }
        return switch (id.getPath()) {
            case "chemical_injection_chamber" -> RecipeViewerRecipeType.INJECTING;
            case "combiner" -> RecipeViewerRecipeType.COMBINING;
            case "crusher" -> RecipeViewerRecipeType.CRUSHING;
            case "enrichment_chamber" -> RecipeViewerRecipeType.ENRICHING;
            case "gas_conversion", "infusion_conversion" -> RecipeViewerRecipeType.CHEMICAL_CONVERSION;
            case "isotopic_centrifuge" -> RecipeViewerRecipeType.CENTRIFUGING;
            case "osmium_compressor" -> RecipeViewerRecipeType.COMPRESSING;
            case "purification_chamber" -> RecipeViewerRecipeType.PURIFYING;
            case "solar_neutron_activator" -> RecipeViewerRecipeType.ACTIVATING;
            case "sps_casing" -> RecipeViewerRecipeType.SPS;
            default -> null;
        };
    }

    private static <RECIPE> IRecipeViewerRecipeType<RECIPE> type(ResourceLocation id, ItemLike item, Class<RECIPE> recipe,
            boolean holder, int x, int y, int width, int height) {
        return new CategoryType<>(id, item, recipe, holder, x, y, width, height);
    }

    private static <RECIPE> IRecipeViewerRecipeType<RECIPE> machine(MachineRegistryObject<?, ?, ?, ?> machine,
            Class<RECIPE> recipe, boolean holder, int x, int y, int width, int height) {
        return type(machine.getId(), machine, recipe, holder, x, y, width, height);
    }

    private static <RECIPE> IRecipeViewerRecipeType<RECIPE> machine(MachineRegistryObject<?, ?, ?, ?> machine,
            Class<RECIPE> recipe, IRecipeViewerRecipeType<?> template) {
        return machine(machine, recipe, true, template.xOffset(), template.yOffset(), template.width(),
                template.height());
    }

    private static <RECIPE> IRecipeViewerRecipeType<RECIPE> external(ResourceLocation id, ItemLike item,
            Class<RECIPE> recipe, boolean holder) {
        return type(id, item, recipe, holder, 0, 0, 0, 0);
    }

    private record CategoryType<RECIPE>(ResourceLocation id, ItemLike item, Class<RECIPE> recipeClass,
            boolean requiresHolder, int xOffset, int yOffset, int width, int height)
            implements IRecipeViewerRecipeType<RECIPE> {
        @Override
        public ItemStack iconStack() {
            return new ItemStack(item);
        }

        @Override
        public @Nullable ResourceLocation icon() {
            return null;
        }

        @Override
        public List<ItemLike> workstations() {
            return List.of();
        }

        @Override
        public Component getTextComponent() {
            return item.asItem().getDescription();
        }
    }
}
