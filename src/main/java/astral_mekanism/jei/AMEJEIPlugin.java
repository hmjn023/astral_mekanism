package astral_mekanism.jei;

import javax.annotation.Nullable;

import fixdol.mekanismelements.client.MSJEIRecipeType;
import com.jerry.genextras.common.GenExtraLang;
import com.jerry.genextras.common.registries.GenExtraBlocks;
import com.jerry.genextras.common.registries.GenExtraItems;

import appeng.recipes.AERecipeTypes;
import astral_mekanism.AMEConstants;
import astral_mekanism.block.container.prefab.ContainerAMEFormulaicAssemblicator.ContainerAstralFormulaicAssemblicator;
import astral_mekanism.block.container.prefab.ContainerAMEFormulaicAssemblicator.ContainerEnchantedFormulaicAssemblicator;
import astral_mekanism.block.container.prefab.ContainerAMEFormulaicAssemblicator.ContainerEssentialFormulaicAseemblicator;
import astral_mekanism.generalrecipe.recipe.CropSoilRecipe;
import astral_mekanism.jei.ae2.AE2JeiFallback;
import astral_mekanism.jei.jeirecipe.GasBurningJEIRecipe;
import astral_mekanism.jei.jeirecipe.MekanicalComposterJEIRecipe;
import astral_mekanism.jei.jeirecipe.MixingReactorJEIrecipe;
import astral_mekanism.jei.recipeCategory.AstralCraftingRecipeCategory;
import astral_mekanism.jei.recipeCategory.CropSoilRecipeCategory;
import astral_mekanism.jei.recipeCategory.EssentialSmeltingRecipeCategory;
import astral_mekanism.jei.recipeCategory.FluidInfuserRecipeCategory;
import astral_mekanism.jei.recipeCategory.GasBurningRecipeCategory;
import astral_mekanism.jei.recipeCategory.GasInfusionToFluidRecipeCategory;
import astral_mekanism.jei.recipeCategory.MekanicalComposterRecipeCategory;
import astral_mekanism.jei.recipeCategory.MekanicalTransformRecipeCategory;
import astral_mekanism.jei.recipeCategory.MixingReactorRecipeCategory;
import astral_mekanism.jei.recipeCategory.ReconstructionRecipeCategory;
import astral_mekanism.jei.recipeCategory.TransformRecipeCategory;
import astral_mekanism.jei.transferHandler.AMEFormulaicAssemblicatorTransferHandler;
import astral_mekanism.registries.AMEMachines;
import astral_mekanism.registries.AMERecipeTypes;
import fr.iglee42.evolvedmekanism.jei.JEIRecipeTypes;
import mekanism.client.recipe_viewer.jei.MekanismJEI;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mekanism.client.recipe_viewer.type.RecipeViewerRecipeType;
import mekanism.client.recipe_viewer.jei.RecipeRegistryHelper;
import mekanism.client.recipe_viewer.jei.machine.ChemicalToChemicalRecipeCategory;
import mekanism.client.recipe_viewer.jei.machine.ItemStackToItemStackRecipeCategory;
import mekanism.generators.client.recipe_viewer.GeneratorsRVRecipeType;
import mekanism.generators.common.GeneratorsLang;
import mekanism.generators.common.registries.GeneratorsBlocks;
import mekanism.generators.common.registries.GeneratorsItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.runtime.IRecipesGui;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;
import net.neoforged.fml.ModList;

@JeiPlugin

public class AMEJEIPlugin implements IModPlugin {
    private static IJeiRuntime runtime;
    private static IRecipesGui recipesGui;

    @Override
    public ResourceLocation getPluginUid() {
        return AMEConstants.rl("jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registry) {
        IGuiHelper guiHelper = registry.getJeiHelpers().getGuiHelper();
        registry.addRecipeCategories(
                new ReconstructionRecipeCategory(guiHelper, AMEJEIRecipeType.RECONSTRUCTION),
                new FluidInfuserRecipeCategory(guiHelper, AMEJEIRecipeType.FLUID_INFUSER_RECIPE),
                new ChemicalToChemicalRecipeCategory(guiHelper, AMEJEIRecipeType.SPS_RECIPE),
                new AstralCraftingRecipeCategory(guiHelper, AMEJEIRecipeType.ASTRAL_CRAFTING),
                new EssentialSmeltingRecipeCategory(guiHelper, AMEJEIRecipeType.ESSENTIAL_SMELTING),
                new GasInfusionToFluidRecipeCategory(guiHelper, AMEJEIRecipeType.INFUSING_CONDENSE),
                new MekanicalComposterRecipeCategory(guiHelper, AMEJEIRecipeType.MEKANICAL_COMPOSTER),
                new MekanicalTransformRecipeCategory(guiHelper, AMEJEIRecipeType.MEKANICAL_TRANSFORM),
                new TransformRecipeCategory(guiHelper, AMEJEIRecipeType.TRANSFORM),
                new MixingReactorRecipeCategory(guiHelper, AMEJEIRecipeType.FUSION_REACTOR,
                        GeneratorsLang.FUSION_REACTOR.translate()),
                new MixingReactorRecipeCategory(guiHelper, AMEJEIRecipeType.NAQUADAH_REACTOR,
                        GenExtraLang.NAQUADAH_REACTOR.translate()),
                new CropSoilRecipeCategory(guiHelper, AMEJEIRecipeType.CROP_SOIL),
                new GasBurningRecipeCategory(guiHelper, AMEJEIRecipeType.GAS_BURNING),
                new ItemStackToItemStackRecipeCategory(guiHelper, AMEJEIRecipeType.ITEM_COMPRESSING),
                new ItemStackToItemStackRecipeCategory(guiHelper, AMEJEIRecipeType.ITEM_UNZIPPING),
                new ChemicalToChemicalRecipeCategory(guiHelper, AMEJEIRecipeType.GAS_CONVERSION));
        if (!ModList.get().isLoaded("ae2jeiintegration")) {
            AE2JeiFallback.registerCategories(registry, guiHelper);
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registry) {
        RecipeRegistryHelper.register(registry, AMEJEIRecipeType.RECONSTRUCTION, AMERecipeTypes.RECONSTRUCTION);
        RecipeRegistryHelper.register(registry, AMEJEIRecipeType.FLUID_INFUSER_RECIPE,
                AMERecipeTypes.FLUID_INFUSER_RECIPE);
        RecipeRegistryHelper.register(registry, AMEJEIRecipeType.SPS_RECIPE, AMERecipeTypes.SPS_RECIPE);
        RecipeRegistryHelper.register(registry, AMEJEIRecipeType.ASTRAL_CRAFTING,
                AMERecipeTypes.ASTRAL_CRAFTING);
        RecipeRegistryHelper.register(registry, AMEJEIRecipeType.ITEM_COMPRESSING,
                AMERecipeTypes.ITEM_COMPRESSING);
        RecipeRegistryHelper.register(registry, AMEJEIRecipeType.ITEM_UNZIPPING,
                AMERecipeTypes.ITEM_UNZIPPING);
        RecipeRegistryHelper.register(registry, AMEJEIRecipeType.MEKANICAL_TRANSFORM,
                AMERecipeTypes.MEKANICAL_TRAMSFORM);
        RecipeRegistryHelper.register(registry, AMEJEIRecipeType.INFUSING_CONDENSE,
                AMERecipeTypes.INFUSING_CONDENSE);
        RecipeRegistryHelper.register(registry, AMEJEIRecipeType.FUSION_REACTOR,
                MixingReactorJEIrecipe.fusionRecipes);
        RecipeRegistryHelper.register(registry, AMEJEIRecipeType.NAQUADAH_REACTOR,
                MixingReactorJEIrecipe.naquadahRecipes);
        RecipeRegistryHelper.register(registry, AMEJEIRecipeType.MEKANICAL_COMPOSTER,
                MekanicalComposterJEIRecipe.getRecipes());
        var level = Minecraft.getInstance().level;
        if (level != null) {
            var manager = level.getRecipeManager();
            registry.addRecipes(MekanismJEI.holderRecipeType(AMEJEIRecipeType.ESSENTIAL_SMELTING),
                    manager.getAllRecipesFor(RecipeType.SMELTING));
            registry.addRecipes(MekanismJEI.holderRecipeType(AMEJEIRecipeType.TRANSFORM),
                    manager.getAllRecipesFor(AERecipeTypes.TRANSFORM));
            RecipeRegistryHelper.register(registry, AMEJEIRecipeType.CROP_SOIL, CropSoilRecipe.getAllRecipes(manager));
            if (!ModList.get().isLoaded("ae2jeiintegration")) {
                AE2JeiFallback.registerRecipes(registry, manager);
            }
        }
        RecipeRegistryHelper.register(registry, AMEJEIRecipeType.GAS_BURNING,
                GasBurningJEIRecipe.getRecipes());
        RecipeRegistryHelper.register(registry, AMEJEIRecipeType.GAS_CONVERSION,
                AMERecipeTypes.GAS_CONVERSION);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registry) {
        addCatalysts(registry, AMEJEIRecipeType.AE_CHARGER,
                AMEMachines.MEKANICAL_CHARGER, AMEMachines.ASTRAL_MEKANICAL_CHARGER, AMEMachines.APPLIED_CHARGER);
        addCatalysts(registry, AMEJEIRecipeType.INSCRIBE, AMEMachines.MEKANICAL_INSCRIBER,
                AMEMachines.ENCHANTED_MEKANICAL_INSCRIBER, AMEMachines.ASTRAL_MEKANICAL_INSCRIBER);
        addCatalysts(registry, AMEJEIRecipeType.MATTER_CONDENSER, AMEMachines.MEKANICAL_MATTER_CONDENSER);
        if (ModList.get().isLoaded("ae2jeiintegration")) {
            registry.addRecipeCatalysts(mezz.jei.api.recipe.RecipeType.createFromVanilla(AERecipeTypes.TRANSFORM),
                    AMEMachines.TRANSFORMER, AMEMachines.ASTRAL_TRANSFORMER);
        } else {
            AE2JeiFallback.registerCatalysts(registry);
        }
        addCatalysts(registry, AMEJEIRecipeType.TRANSFORM, AMEMachines.TRANSFORMER, AMEMachines.ASTRAL_TRANSFORMER);
        // advanced ae
        addCatalysts(registry, AMEJEIRecipeType.AAE_REACTION,
                AMEMachines.ESSENTIAL_REACTION_CHAMBER, AMEMachines.ASTRAL_REACTION_CHAMBER);
        // mekanism
        addCatalysts(registry, RecipeViewerRecipeType.INJECTING,
                AMEMachines.ENCHANTED_CHEMICAL_INJECTION_CHAMBER,
                AMEMachines.ASTRAL_CHEMICAL_INJECTION_CHAMBER);
        addCatalysts(registry, RecipeViewerRecipeType.COMPRESSING,
                AMEMachines.ESSENTIAL_OSMIUM_COMPRESSOR,
                AMEMachines.ENCHANTED_OSMIUM_COMPRESSOR,
                AMEMachines.ASTRAL_OSMIUM_COMPRESSOR);
        addCatalysts(registry, RecipeViewerRecipeType.PURIFYING,
                AMEMachines.ENCHANTED_PURIFICATION_CHAMBER,
                AMEMachines.ASTRAL_PURIFICATION_CHAMBER);
        addCatalysts(registry, RecipeViewerRecipeType.CRUSHING,
                AMEMachines.ENCHANTED_CRUSHER,
                AMEMachines.ASTRAL_CRUSHER,
                AMEMachines.APPLIED_CRUSHER);
        addCatalysts(registry, RecipeViewerRecipeType.SMELTING, AMEMachines.ASTRAL_ENERGIZED_SMELTER);
        registry.addRecipeCatalysts(RecipeTypes.SMELTING, AMEMachines.ASTRAL_ENERGIZED_SMELTER);
        addCatalysts(registry, RecipeViewerRecipeType.SMELTING, AMEMachines.ENCHANTED_ENERGIZED_SMELTER);
        registry.addRecipeCatalysts(RecipeTypes.SMELTING, AMEMachines.ENCHANTED_ENERGIZED_SMELTER);
        addCatalysts(registry, RecipeViewerRecipeType.SMELTING,
                AMEMachines.ESSENTIAL_ENERGIZED_SMELTER, AMEMachines.APPLIED_SMELTER);
        addCatalysts(registry, RecipeViewerRecipeType.SMELTING,
                AMEMachines.ENERGIZED_SMELTING_FACTORIES.values().toArray(ItemLike[]::new));
        addCatalysts(registry, RecipeViewerRecipeType.SMELTING,
                AMEMachines.ASTRAL_ENERGIZED_SMELTING_FACTRIES.values().toArray(ItemLike[]::new));
        addCatalysts(registry, RecipeViewerRecipeType.ENRICHING,
                AMEMachines.ENCHANTED_ENRICHMENT_CHAMBER,
                AMEMachines.ASTRAL_ENRICHMENT_CHAMBER,
                AMEMachines.APPLIED_ENRICHMENT_CHAMBER);
        addCatalysts(registry, RecipeViewerRecipeType.NUCLEOSYNTHESIZING,
                AMEMachines.ENCHANTED_ANTIPROTONIC_NUCLEOSYNTHESIZER,
                AMEMachines.ASTRAL_ANTIPROTONIC_NUCLEOSYNTHESIZER);
        addCatalysts(registry, RecipeViewerRecipeType.CHEMICAL_INFUSING,
                AMEMachines.ENCHANTED_CHEMICAL_INFUSER,
                AMEMachines.ASTRAL_CHEMICAL_INFUSER);
        addCatalysts(registry, RecipeViewerRecipeType.OXIDIZING,
                AMEMachines.ENCHANTED_CHEMICAL_OXIDIZER,
                AMEMachines.ASTRAL_CHEMICAL_OXIDIZER,
                AMEMachines.APPLIED_CHEMICAL_OXIDIZER);
        addCatalysts(registry, RecipeViewerRecipeType.WASHING,
                AMEMachines.ENCHANTED_CHEMICAL_WASHER,
                AMEMachines.ASTRAL_CHEMICAL_WASHER);
        addCatalysts(registry, RecipeViewerRecipeType.COMBINING,
                AMEMachines.ASTRAL_COMBINER);
        addCatalysts(registry, RecipeViewerRecipeType.CRYSTALLIZING,
                AMEMachines.ENCHANTED_CRYSTALLIZER,
                AMEMachines.ASTRAL_CRYSTALLIZER,
                AMEMachines.APPLIED_CHEMICAL_CRYSTALLIZER);
        addCatalysts(registry, RecipeViewerRecipeType.DISSOLUTION,
                AMEMachines.ENCHANTED_DISSOLUTION_CHAMBER,
                AMEMachines.ASTRAL_DISSOLUTION_CHAMBER);
        addCatalysts(registry, RecipeViewerRecipeType.SEPARATING,
                AMEMachines.ENCHANTED_ELECTROLYTIC_SEPARATOR,
                AMEMachines.ASTRAL_ELECTROLYTIC_SEPARATOR,
                AMEMachines.APPLIED_ELECTROLYTIC_SEPARATOR);
        addCatalysts(registry, RecipeViewerRecipeType.ACTIVATING,
                AMEMachines.GLOWSTONE_NEUTRON_ACTIVATOR,
                AMEMachines.ASTRAL_GNA,
                AMEMachines.APPLIED_NEUTRON_ACTIVATOR);
        addCatalysts(registry, RecipeViewerRecipeType.CENTRIFUGING,
                AMEMachines.ENCHANTED_ISTOPIC_CENTRIFUGE,
                AMEMachines.ASTRAL_ISOTOPIC_CENTRIFUGE,
                AMEMachines.APPLIED_ISOTPIC_CENTRIFUGE);
        addCatalysts(registry, RecipeViewerRecipeType.METALLURGIC_INFUSING,
                AMEMachines.ESSENTIAL_METALLURGIC_INFUSER,
                AMEMachines.ENCHANTED_METALLURGIC_INFUSER,
                AMEMachines.ASTRAL_METALLURGIC_INFUSER);
        addCatalysts(registry, RecipeViewerRecipeType.REACTION,
                AMEMachines.ENCHANTED_PRC,
                AMEMachines.ASTRAL_PRC);
        addCatalysts(registry, RecipeViewerRecipeType.SAWING,
                AMEMachines.ENCHANTED_PRECISION_SAWMILL,
                AMEMachines.ASTRAL_PRECISION_SAWMILL);
        addCatalysts(registry, RecipeViewerRecipeType.CONDENSENTRATING,
                AMEMachines.ENCHANTED_ROTARY_CONDENSENTRATOR, AMEMachines.ASTRAL_ROTARY_CONDENSENTRATOR,
                AMEMachines.APPLIED_ROTALY_CONDENSENTRATOR);
        addCatalysts(registry, RecipeViewerRecipeType.DECONDENSENTRATING,
                AMEMachines.ENCHANTED_ROTARY_CONDENSENTRATOR, AMEMachines.ASTRAL_ROTARY_CONDENSENTRATOR,
                AMEMachines.APPLIED_ROTALY_CONDENSENTRATOR);
        addCatalysts(registry, RecipeViewerRecipeType.SPS,
                AMEMachines.COMPACT_SPS,
                AMEMachines.ENCHANTED_SPS,
                AMEMachines.ASTRAL_SPS,
                AMEMachines.APPLIED_SPS);
        addCatalysts(registry, AMEJEIRecipeType.SPS_RECIPE,
                AMEMachines.COMPACT_SPS,
                AMEMachines.ENCHANTED_SPS,
                AMEMachines.ASTRAL_SPS,
                AMEMachines.APPLIED_SPS);
        addCatalysts(registry, RecipeViewerRecipeType.CHEMICAL_CONVERSION,
                AMEMachines.INFUSE_SYNTHESIZER);
        addCatalysts(registry, RecipeViewerRecipeType.EVAPORATING,
                AMEMachines.COMPACT_TEP.values().toArray(ItemLike[]::new));
        addCatalysts(registry, RecipeViewerRecipeType.EVAPORATING, AMEMachines.APPLIED_TEP);
        addCatalysts(registry, GeneratorsRVRecipeType.FISSION,
                AMEMachines.COMPACT_FIR.values().toArray(ItemLike[]::new));
        addCatalysts(registry, GeneratorsRVRecipeType.FISSION, AMEMachines.APPLIED_FISSION_REACTOR);
        addCatalysts(registry, RecipeViewerRecipeType.CHEMICAL_CONVERSION,
                AMEMachines.GAS_SYNTHESIZER);
        addCatalysts(registry, AMEJEIRecipeType.FUSION_REACTOR,
                AMEMachines.COMPACT_FUSION_REACTOR.values().toArray(ItemLike[]::new));
        addCatalysts(registry, AMEJEIRecipeType.FUSION_REACTOR,
                GeneratorsBlocks.FUSION_REACTOR_CONTROLLER,
                GeneratorsBlocks.FUSION_REACTOR_FRAME,
                GeneratorsBlocks.FUSION_REACTOR_LOGIC_ADAPTER,
                GeneratorsBlocks.FUSION_REACTOR_PORT,
                GeneratorsBlocks.REACTOR_GLASS,
                GeneratorsItems.HOHLRAUM,
                AMEMachines.APPLIED_FUSION_REACTOR);
        addCatalysts(registry, AMEJEIRecipeType.GAS_BURNING,
                GeneratorsBlocks.GAS_BURNING_GENERATOR, AMEMachines.APPLIED_GAS_BURNING_GENERATOR);
        addCatalysts(registry, AMEJEIRecipeType.GAS_BURNING,
                AMEMachines.GAS_BURNING_GENERATORS.values().toArray(ItemLike[]::new));
        addCatalysts(registry, RecipeViewerRecipeType.PAINTING,
                AMEMachines.ENCHANTED_PAINTING_MACHINE);

        // Evolved Mekanism
        addCatalysts(registry, JEIRecipeTypes.APT,
                AMEMachines.COMPACT_APT,
                AMEMachines.ENCHANTED_APT,
                AMEMachines.ASTRAL_APT);
        addCatalysts(registry, JEIRecipeTypes.ALLOYING,
                AMEMachines.ENCHANTED_ALLOYER,
                AMEMachines.ASTRAL_ALLOYER);
        addCatalysts(registry, JEIRecipeTypes.CHEMIXING, AMEMachines.ENCHANTED_CHEMIXER,
                AMEMachines.ASTRAL_CHEMIXER);
        addCatalysts(registry, JEIRecipeTypes.MELTING,
                AMEMachines.ASTRAL_THERMALIZER,
                AMEMachines.ENCHANTED_MELTER);
        addCatalysts(registry, JEIRecipeTypes.SOLIDIFICATION,
                AMEMachines.ENCHANTED_SOLIDIFIER,
                AMEMachines.ASTRAL_SOLIDIFICATION_CHAMBER);

        // mekanism extras
        addCatalysts(registry, AMEJEIRecipeType.NAQUADAH_REACTOR,
                AMEMachines.COMPACT_NAQUADAH_REACTOR.values().toArray(ItemLike[]::new));
        addCatalysts(registry, AMEJEIRecipeType.NAQUADAH_REACTOR,
                GenExtraBlocks.NAQUADAH_REACTOR_CASING,
                GenExtraBlocks.NAQUADAH_REACTOR_CONTROLLER,
                GenExtraBlocks.NAQUADAH_REACTOR_LOGIC_ADAPTER,
                GenExtraBlocks.NAQUADAH_REACTOR_PORT,
                GenExtraBlocks.LEAD_COATED_LASER_FOCUS_MATRIX,
                GenExtraItems.NAQUADAH_HOHLRAUM,
                AMEMachines.APPLIED_NAQUADAH_REACTOR);

        // astral_mekanism
        addCatalysts(registry, AMEJEIRecipeType.RECONSTRUCTION,
                AMEMachines.INTERSTELLAR_POSITRONIC_MATTER_RECONSTRUCTION_APPARATUS);
        addCatalysts(registry, AMEJEIRecipeType.ASTRAL_CRAFTING,
                AMEMachines.ASTRAL_CRAFTER);
        addCatalysts(registry, AMEJEIRecipeType.FLUID_INFUSER_RECIPE,
                AMEMachines.FLUID_INFUSER,
                AMEMachines.ASTRAL_FLUID_INFUSER);
        addCatalysts(registry, AMEJEIRecipeType.ITEM_COMPRESSING,
                AMEMachines.ITEM_COMPRESSOR);
        addCatalysts(registry, AMEJEIRecipeType.ITEM_UNZIPPING,
                AMEMachines.ITEM_UNZIPPER);
        addCatalysts(registry, AMEJEIRecipeType.MEKANICAL_TRANSFORM,
                AMEMachines.TRANSFORMER,
                AMEMachines.ASTRAL_TRANSFORMER);
        addCatalysts(registry, AMEJEIRecipeType.ESSENTIAL_SMELTING,
                AMEMachines.ESSENTIAL_ENERGIZED_SMELTER, AMEMachines.ENCHANTED_ENERGIZED_SMELTER,
                AMEMachines.ASTRAL_ENERGIZED_SMELTER, AMEMachines.APPLIED_SMELTER);
        addCatalysts(registry, AMEJEIRecipeType.ESSENTIAL_SMELTING,
                AMEMachines.ENERGIZED_SMELTING_FACTORIES.values().toArray(ItemLike[]::new));
        addCatalysts(registry, AMEJEIRecipeType.ESSENTIAL_SMELTING,
                AMEMachines.ASTRAL_ENERGIZED_SMELTING_FACTRIES.values().toArray(ItemLike[]::new));
        addCatalysts(registry, AMEJEIRecipeType.CROP_SOIL,
                AMEMachines.GREEN_HOUSE, AMEMachines.ENCHANTED_GREEN_HOUSE, AMEMachines.ASTRAL_GREEN_HOUSE);
        addCatalysts(registry, AMEJEIRecipeType.MEKANICAL_COMPOSTER,
                AMEMachines.MEKANICAL_COMPOSTER, AMEMachines.ASTRAL_COMPOSTER);
        addCatalysts(registry, AMEJEIRecipeType.INFUSING_CONDENSE,
                AMEMachines.INFUSING_CONDENSENTRATOR,
                AMEMachines.ENCHANTED_INFUSING_CONDENSENTRATOR,
                AMEMachines.ASTRAL_INFUSING_CONDENSENTRATOR);
        addCatalysts(registry, AMEJEIRecipeType.GAS_CONVERSION,
                AMEMachines.GAS_CONVERTER);

        // minecraft
        registry.addRecipeCatalysts(RecipeTypes.SMELTING,
                AMEMachines.ENERGIZED_SMELTING_FACTORIES.values().toArray(ItemLike[]::new));
        registry.addRecipeCatalysts(RecipeTypes.SMELTING,
                AMEMachines.ASTRAL_ENERGIZED_SMELTING_FACTRIES.values().toArray(ItemLike[]::new));
        addCatalysts(registry, RecipeViewerRecipeType.VANILLA_CRAFTING,
                AMEMachines.ESSENTIAL_FORMULAIC_ASSEMBLICATOR,
                AMEMachines.ENCHANTED_FORMULAIC_ASSEMBLICATOR,
                AMEMachines.ASTRAL_FORMULAIC_ASSEMBLICATOR);
        registry.addRecipeCatalysts(RecipeTypes.COMPOSTING,
                AMEMachines.MEKANICAL_COMPOSTER, AMEMachines.ASTRAL_COMPOSTER);

        if (ModList.get().isLoaded("emi")) {
            return;
        }

        // mekanism elements
        addCatalysts(registry, MSJEIRecipeType.RADIATION_IRRADIATOR,
                AMEMachines.ENCHANTED_RADIATION_IRRADIATOR,
                AMEMachines.ASTRAL_RADIATION_IRRADIATOR);
        addCatalysts(registry, MSJEIRecipeType.ADSORPTION_SEPARATOR,
                AMEMachines.ENCHANTED_ADSORPTION_SEPARATOR);
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(
                new AMEFormulaicAssemblicatorTransferHandler<>(AMEMachines.ASTRAL_FORMULAIC_ASSEMBLICATOR,
                        ContainerAstralFormulaicAssemblicator.class),
                RecipeTypes.CRAFTING);
        registration.addRecipeTransferHandler(
                new AMEFormulaicAssemblicatorTransferHandler<>(AMEMachines.ENCHANTED_FORMULAIC_ASSEMBLICATOR,
                        ContainerEnchantedFormulaicAssemblicator.class),
                RecipeTypes.CRAFTING);
        registration.addRecipeTransferHandler(
                new AMEFormulaicAssemblicatorTransferHandler<>(AMEMachines.ESSENTIAL_FORMULAIC_ASSEMBLICATOR,
                        ContainerEssentialFormulaicAseemblicator.class),
                RecipeTypes.CRAFTING);
    }

    private static void addCatalysts(IRecipeCatalystRegistration registration, IRecipeViewerRecipeType<?> type,
            ItemLike... catalysts) {
        registration.addRecipeCatalysts(MekanismJEI.genericRecipeType(type), catalysts);
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
        recipesGui = runtime.getRecipesGui();
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
        recipesGui = null;
    }

    public static @Nullable IJeiRuntime getRuntime() {
        return runtime;
    }

    public static @Nullable IRecipesGui getRecipesGui() {
        return recipesGui;
    }
}
