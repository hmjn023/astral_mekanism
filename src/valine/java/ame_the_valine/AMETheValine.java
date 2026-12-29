package ame_the_valine;

import java.util.EnumSet;

import astral_mekanism.enums.AMEUpgrade;
import astral_mekanism.mixin.mekanism.recipe.MekanismRecipeTypeMixin;
import astral_mekanism.registration.MachineDeferredRegister;
import astral_mekanism.registration.MachineRegistryObject;
import astral_mekanism.util.RecipeTypeUtils;
import mekanism.api.Upgrade;
import mekanism.api.recipes.vanilla_input.BiChemicalRecipeInput;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registration.impl.ChemicalDeferredRegister;
import mekanism.common.registration.impl.CreativeTabDeferredRegister;
import mekanism.common.registration.impl.RecipeTypeDeferredRegister;
import mekanism.common.registration.impl.RecipeTypeRegistryObject;
import mekanism.generators.common.registries.GeneratorsSounds;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(AMETheValine.MOD_ID)
public final class AMETheValine {
    public static final String MOD_ID = "ame_the_valine";
    public static final MachineDeferredRegister MACHINES = new MachineDeferredRegister(MOD_ID);
    public static final MachineRegistryObject<ValineReactor, ?, MekanismTileContainer<ValineReactor>, ?> REACTOR =
            MACHINES.registerSimple("valine_reactor", ValineReactor::new, ValineReactor.class,
                    () -> "description.ame_the_valine.valine_reactor",
                    builder -> builder.withSideConfig(TransmissionType.ENERGY, TransmissionType.CHEMICAL)
                            .withSound(GeneratorsSounds.GAS_BURNING_GENERATOR)
                            .changeAttributeUpgrade(EnumSet.of(Upgrade.MUFFLING, AMEUpgrade.RADIOACTIVE_SEALING.getValue())));
    private static final RecipeTypeDeferredRegister TYPES = new RecipeTypeDeferredRegister(MOD_ID);
    public static final RecipeTypeRegistryObject<BiChemicalRecipeInput, ValineRecipe, ValineRecipe.InputCache> RECIPES =
            RecipeTypeUtils.registerRecipeType(TYPES, "valine_reactor", ValineRecipe.InputCache::new);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, MOD_ID);
    static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ValineRecipe>> SERIALIZER =
            SERIALIZERS.register("valine_reactor", ValineRecipe::serializer);

    public AMETheValine(IEventBus bus) {
        MACHINES.register(bus);
        TYPES.register(bus);
        SERIALIZERS.register(bus);
        ChemicalDeferredRegister chemicals = new ChemicalDeferredRegister(MOD_ID);
        chemicals.register("valine_naquadah_fuel", 0xC7C7CA);
        chemicals.register("valine_uranium_fuel", 0x8691B7);
        chemicals.register(bus);
        CreativeTabDeferredRegister tabs = new CreativeTabDeferredRegister(MOD_ID);
        tabs.register("creative_tab", () -> "title.ame_the_valine.name", REACTOR.getBlockObject().getItemHolder(),
                builder -> builder.displayItems((parameters, output) -> output.accept(REACTOR)));
        tabs.register(bus);
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> {
            if (event.getPlayer() == null) {
                clearRecipes();
            }
        });
    }

    static void clearRecipes() {
        ((MekanismRecipeTypeMixin) RECIPES.get()).astral_mekanism$clearCaches();
    }
}
