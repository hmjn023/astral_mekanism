package astral_mekanism.patterns.integration;

import ame_dynamics.DynamicsJEI;
import ame_the_valine.ValineJEI;
import astral_mekanism.patterns.PatternAddon;
import astral_mekanism.patterns.block.blockentity.appliedmachine.BEAppliedPatternProcessor.Kind;
import astral_mekanism.patterns.registries.PatternMachines;
import com.cyanogen.cognition.recipe.jei.MolecularMetamorpherCategory;
import mekanism.client.recipe_viewer.jei.MekanismJEI;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import net.minecraft.resources.ResourceLocation;

@JeiPlugin
public final class PatternAddonJEI implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(PatternAddon.MOD_ID, "companions");
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        PatternMachines.PATTERN_PROCESSORS.forEach((kind, machine) -> {
            if (kind.addonBase != null) {
                registration.addRecipeCatalyst(machine, recipeType(kind));
            }
        });
    }

    // Only resolve the JEI class of a companion when its machine has actually been registered.
    public static RecipeType<?> recipeType(Kind kind) {
        return switch (kind) {
            case SQUEEZER -> DynamicsJEI.SQUEEZER;
            case DRYING_BASIN -> DynamicsJEI.BASIN;
            case MOLECULAR_METAMORPHER -> MolecularMetamorpherCategory.METAMORPHER_TYPE;
            case VALINE_REACTOR -> MekanismJEI.holderRecipeType(ValineJEI.View.TYPE);
            default -> throw new IllegalArgumentException("No companion recipe category for " + kind);
        };
    }
}
