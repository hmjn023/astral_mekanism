package astral_mekanism.patterns.block.gui.appliedmachine;

import java.util.List;

import astral_mekanism.jei.AMEJEIPlugin;
import astral_mekanism.jei.AMEJEIRecipeType;
import astral_mekanism.patterns.block.blockentity.appliedmachine.BEAppliedPatternProcessor.Kind;
import astral_mekanism.patterns.block.container.prefab.ContainerAppliedPatternMachine;
import astral_mekanism.patterns.integration.PatternAddonJEI;
import fixdol.mekanismelements.client.MSJEIRecipeType;
import fr.iglee42.evolvedmekanism.jei.JEIRecipeTypes;
import mekanism.client.gui.element.button.MekanismImageButton;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiChemicalGauge;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mekanism.client.recipe_viewer.type.RecipeViewerRecipeType;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class GuiAppliedPatternProcessor extends GuiAppliedPatternMachine {
    private final Kind kind;

    public GuiAppliedPatternProcessor(ContainerAppliedPatternMachine menu, Inventory inventory, Component title, Kind kind) {
        super(menu, inventory, title, categories(kind));
        this.kind = kind;
    }

    @Override
    protected void addProcessingElements() {
        if (kind.addonBase != null) {
            addRenderableWidget(new MekanismImageButton(this, 80, 53, 18, 18, 16, 16,
                    ResourceLocation.withDefaultNamespace("textures/item/knowledge_book.png"), (button, x, y) -> {
                        var gui = AMEJEIPlugin.getRecipesGui();
                        if (gui != null) {
                            gui.showTypes(List.of(PatternAddonJEI.recipeType(kind)));
                        }
                        return gui != null;
                    })).setTooltip(Tooltip.create(Component.translatable("gui.astral_mekanism.pattern_recipes." + kind.id)));
        }
        if (kind == Kind.ESSENTIAL_CRAFTER) {
            for (int row = 0; row < 5; row++) {
                for (int column = 0; column < 5; column++) {
                    addDisabledItemSlot(9 + 18 * column, 18 + 18 * row);
                }
            }
            addFluidGauge(108, 24);
            addChemicalGauge(108, 67);
            addProgressArrow(ProgressType.BAR, 129, 56);
            addDisabledItemSlot(156, 52);
            return;
        }
        if (kind == Kind.REACTION_CHAMBER || kind == Kind.IF_DISSOLUTION_CHAMBER) {
            for (int column = 0; column < 3; column++) {
                for (int row = 0; row < 3; row++) {
                    if (kind == Kind.REACTION_CHAMBER || column != 1 || row != 1) {
                        addDisabledItemSlot(11 + 18 * column, 17 + 18 * row);
                    }
                }
            }
            addFluidGauge(72);
            addProgressArrow(ProgressType.BAR, 95, 38);
            addDisabledItemSlot(127, 34);
            addFluidGauge(149);
            return;
        }
        if (kind == Kind.TRANSFORMER) {
            addDisabledItemSlot(16, 19);
            addDisabledItemSlot(37, 19);
            addDisabledItemSlot(58, 19);
            addFluidGauge(27, 39);
            addFluidGauge(49, 39);
            addProgressArrow(ProgressType.BAR, 83, 38);
            addDisabledItemSlot(115, 34);
            addFluidGauge(137);
            return;
        }
        switch (kind) {
            case CRYSTALLIZER, ISOTOPIC_CENTRIFUGE, NEUTRON_ACTIVATOR, SPS, GAS_CONVERTER -> addChemicalGauge(48);
            case ELECTROLYTIC_SEPARATOR -> addFluidGauge(48);
            case ROTARY_CONDENSENTRATOR -> {
                addFluidGauge(26);
                addChemicalGauge(48);
            }
            case CHEMICAL_INFUSER, INFUSING_CONDENSENTRATOR, VALINE_REACTOR -> {
                addChemicalGauge(26);
                addChemicalGauge(48);
            }
            case CHEMICAL_WASHER -> {
                addFluidGauge(26);
                addChemicalGauge(48);
            }
            case FLUID_INFUSER -> {
                addFluidGauge(26);
                addFluidGauge(48);
            }
            case MATTER_CONDENSER, DRYING_BASIN -> {
                addFluidGauge(26);
                addDisabledItemSlot(48, 34);
            }
            case MOLECULAR_METAMORPHER -> {
                addFluidGauge(18);
                for (int row = 0; row < 3; row++) {
                    addDisabledItemSlot(44, 16 + 18 * row);
                }
            }
            case ALLOYER, CHEMIXER, SOLIDIFICATION_CHAMBER -> {
                addDisabledItemSlot(11, 34);
                if (kind == Kind.SOLIDIFICATION_CHAMBER) {
                    addFluidGauge(32);
                    addFluidGauge(53);
                } else {
                    addDisabledItemSlot(32, 34);
                    if (kind == Kind.CHEMIXER) {
                        addChemicalGauge(53);
                    } else {
                        addDisabledItemSlot(53, 34);
                    }
                }
            }
            case CHEMICAL_INJECTION_CHAMBER, OSMIUM_COMPRESSOR, PURIFICATION_CHAMBER,
                    METALLURGIC_INFUSER, DISSOLUTION_CHAMBER, ANTIPROTONIC_NUCLEOSYNTHESIZER, APT,
                    RADIATION_IRRADIATOR, PAINTING_MACHINE -> {
                addChemicalGauge(26);
                addDisabledItemSlot(48, 34);
            }
            case MEKANICAL_INSCRIBER -> {
                addDisabledItemSlot(35, 17);
                addDisabledItemSlot(56, 34);
                addDisabledItemSlot(35, 51);
            }
            case MATTER_RECONSTRUCTION -> {
                addFluidGauge(6);
                addChemicalGauge(28);
                addDisabledItemSlot(50, 34);
            }
            default -> addDisabledItemSlot(48, 34);
        }
        addProgressArrow(ProgressType.BAR, 77, 38);
        switch (kind) {
            case CHEMICAL_OXIDIZER, ISOTOPIC_CENTRIFUGE, NEUTRON_ACTIVATOR, SPS,
                    CHEMICAL_INFUSER, CHEMICAL_WASHER, DISSOLUTION_CHAMBER, RADIATION_IRRADIATOR,
                    GAS_CONVERTER, GAS_SYNTHESIZER, INFUSE_SYNTHESIZER -> addChemicalGauge(115);
            case FLUID_INFUSER, INFUSING_CONDENSENTRATOR -> addFluidGauge(115);
            case ELECTROLYTIC_SEPARATOR, VALINE_REACTOR -> {
                addChemicalGauge(115);
                addChemicalGauge(137);
            }
            case SQUEEZER -> {
                for (int row = 0; row < 3; row++) {
                    addDisabledItemSlot(115, 16 + 18 * row);
                }
                addFluidGauge(137);
            }
            case DRYING_BASIN -> {
                addDisabledItemSlot(115, 34);
                addFluidGauge(137);
            }
            case MOLECULAR_METAMORPHER -> {
                addDisabledItemSlot(112, 34);
                for (int row = 0; row < 3; row++) {
                    addDisabledItemSlot(138, 16 + 18 * row);
                }
            }
            case ROTARY_CONDENSENTRATOR -> {
                addFluidGauge(115);
                addChemicalGauge(137);
            }
            case SMELTER, MATTER_RECONSTRUCTION -> {
                addDisabledItemSlot(115, 34);
                addChemicalGauge(137);
            }
            case PRECISION_SAWMILL -> {
                addDisabledItemSlot(115, 34);
                addDisabledItemSlot(137, 34);
            }
            default -> addDisabledItemSlot(115, 34);
        }
    }

    private void addChemicalGauge(int x) {
        addChemicalGauge(x, 28);
    }

    private void addChemicalGauge(int x, int y) {
        addRenderableWidget(new GuiChemicalGauge(() -> null, List::of, GaugeType.SMALL, this, x, y));
    }

    private static IRecipeViewerRecipeType<?>[] categories(Kind kind) {
        return switch (kind) {
            case CHARGER -> new IRecipeViewerRecipeType<?>[]{AMEJEIRecipeType.AE_CHARGER};
            case CHEMICAL_OXIDIZER -> new IRecipeViewerRecipeType<?>[]{RecipeViewerRecipeType.OXIDIZING};
            case CRYSTALLIZER -> new IRecipeViewerRecipeType<?>[]{RecipeViewerRecipeType.CRYSTALLIZING};
            case ELECTROLYTIC_SEPARATOR -> new IRecipeViewerRecipeType<?>[]{RecipeViewerRecipeType.SEPARATING};
            case ENRICHMENT_CHAMBER -> new IRecipeViewerRecipeType<?>[]{RecipeViewerRecipeType.ENRICHING};
            case ISOTOPIC_CENTRIFUGE -> new IRecipeViewerRecipeType<?>[]{RecipeViewerRecipeType.CENTRIFUGING};
            case NEUTRON_ACTIVATOR -> new IRecipeViewerRecipeType<?>[]{RecipeViewerRecipeType.ACTIVATING};
            case ROTARY_CONDENSENTRATOR -> new IRecipeViewerRecipeType<?>[]{
                    RecipeViewerRecipeType.CONDENSENTRATING, RecipeViewerRecipeType.DECONDENSENTRATING};
            case SMELTER -> new IRecipeViewerRecipeType<?>[]{RecipeViewerRecipeType.SMELTING};
            case SPS -> new IRecipeViewerRecipeType<?>[]{AMEJEIRecipeType.SPS_RECIPE};
            case CHEMICAL_INJECTION_CHAMBER -> new IRecipeViewerRecipeType<?>[]{RecipeViewerRecipeType.INJECTING};
            case OSMIUM_COMPRESSOR -> new IRecipeViewerRecipeType<?>[]{RecipeViewerRecipeType.COMPRESSING};
            case PURIFICATION_CHAMBER -> new IRecipeViewerRecipeType<?>[]{RecipeViewerRecipeType.PURIFYING};
            case METALLURGIC_INFUSER -> new IRecipeViewerRecipeType<?>[]{RecipeViewerRecipeType.METALLURGIC_INFUSING};
            case CHEMICAL_INFUSER -> new IRecipeViewerRecipeType<?>[]{RecipeViewerRecipeType.CHEMICAL_INFUSING};
            case CHEMICAL_WASHER -> new IRecipeViewerRecipeType<?>[]{RecipeViewerRecipeType.WASHING};
            case DISSOLUTION_CHAMBER -> new IRecipeViewerRecipeType<?>[]{RecipeViewerRecipeType.DISSOLUTION};
            case ANTIPROTONIC_NUCLEOSYNTHESIZER -> new IRecipeViewerRecipeType<?>[]{RecipeViewerRecipeType.NUCLEOSYNTHESIZING};
            case PRECISION_SAWMILL -> new IRecipeViewerRecipeType<?>[]{RecipeViewerRecipeType.SAWING};
            case FLUID_INFUSER -> new IRecipeViewerRecipeType<?>[]{AMEJEIRecipeType.FLUID_INFUSER_RECIPE};
            case INFUSING_CONDENSENTRATOR -> new IRecipeViewerRecipeType<?>[]{AMEJEIRecipeType.INFUSING_CONDENSE};
            case ALLOYER -> new IRecipeViewerRecipeType<?>[]{JEIRecipeTypes.ALLOYING};
            case CHEMIXER -> new IRecipeViewerRecipeType<?>[]{JEIRecipeTypes.CHEMIXING};
            case APT -> new IRecipeViewerRecipeType<?>[]{JEIRecipeTypes.APT};
            case SOLIDIFICATION_CHAMBER -> new IRecipeViewerRecipeType<?>[]{JEIRecipeTypes.SOLIDIFICATION};
            case RADIATION_IRRADIATOR -> new IRecipeViewerRecipeType<?>[]{MSJEIRecipeType.RADIATION_IRRADIATOR};
            case REACTION_CHAMBER -> new IRecipeViewerRecipeType<?>[]{AMEJEIRecipeType.AAE_REACTION};
            case MEKANICAL_INSCRIBER -> new IRecipeViewerRecipeType<?>[]{AMEJEIRecipeType.INSCRIBE};
            case COMPOSTER -> new IRecipeViewerRecipeType<?>[]{AMEJEIRecipeType.MEKANICAL_COMPOSTER};
            case ITEM_COMPRESSOR -> new IRecipeViewerRecipeType<?>[]{AMEJEIRecipeType.ITEM_COMPRESSING};
            case ITEM_UNZIPPER -> new IRecipeViewerRecipeType<?>[]{AMEJEIRecipeType.ITEM_UNZIPPING};
            case GAS_CONVERTER -> new IRecipeViewerRecipeType<?>[]{AMEJEIRecipeType.GAS_CONVERSION};
            case GAS_SYNTHESIZER, INFUSE_SYNTHESIZER -> new IRecipeViewerRecipeType<?>[]{RecipeViewerRecipeType.CHEMICAL_CONVERSION};
            case TRANSFORMER -> new IRecipeViewerRecipeType<?>[]{AMEJEIRecipeType.TRANSFORM, AMEJEIRecipeType.MEKANICAL_TRANSFORM};
            case ESSENTIAL_CRAFTER -> new IRecipeViewerRecipeType<?>[]{AMEJEIRecipeType.ASTRAL_CRAFTING};
            case MATTER_RECONSTRUCTION -> new IRecipeViewerRecipeType<?>[]{AMEJEIRecipeType.RECONSTRUCTION};
            case PAINTING_MACHINE -> new IRecipeViewerRecipeType<?>[]{RecipeViewerRecipeType.PAINTING};
            case MATTER_CONDENSER -> new IRecipeViewerRecipeType<?>[]{AMEJEIRecipeType.MATTER_CONDENSER};
            case IF_DISSOLUTION_CHAMBER, SQUEEZER, DRYING_BASIN, MOLECULAR_METAMORPHER, VALINE_REACTOR ->
                    new IRecipeViewerRecipeType<?>[0];
        };
    }
}
