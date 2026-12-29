package ame_cognition;

import com.cyanogen.cognition.recipe.jei.MolecularMetamorpherCategory;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import net.minecraft.resources.ResourceLocation;

@JeiPlugin
public final class CognitionJEI implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(AMECognition.MOD_ID, "jei_plugin");
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        AMECognition.METAMORPHERS.values().forEach(machine ->
                registration.addRecipeCatalyst(machine, MolecularMetamorpherCategory.METAMORPHER_TYPE));
    }
}
