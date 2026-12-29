package ame_dynamics;

import org.cyclops.integrateddynamicscompat.modcompat.jei.mechanicaldryingbasin.MechanicalDryingBasinRecipeCategory;
import org.cyclops.integrateddynamicscompat.modcompat.jei.mechanicalsqueezer.MechanicalSqueezerRecipeCategory;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import net.minecraft.resources.ResourceLocation;

@JeiPlugin
public final class DynamicsJEI implements IModPlugin {
    public static final RecipeType<?> SQUEEZER = MechanicalSqueezerRecipeCategory.TYPE;
    public static final RecipeType<?> BASIN = MechanicalDryingBasinRecipeCategory.TYPE;

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(AMEDynamics.MOD_ID, "jei_plugin");
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        AMEDynamics.SQUEEZERS.values().forEach(machine -> registration.addRecipeCatalyst(machine, SQUEEZER));
        AMEDynamics.BASINS.values().forEach(machine -> registration.addRecipeCatalyst(machine, BASIN));
    }
}
