package astral_mekanism;

import java.util.concurrent.CompletableFuture;

import astral_mekanism.block.AstralMekanismBlockStateProvider;
import astral_mekanism.item.AstralMekanismItemModelProvider;
import astral_mekanism.lang.AstralMekanismEnglishLangProvider;
import astral_mekanism.lang.AstralMekanismJapaneseLangProvider;
import astral_mekanism.loottable.AstralMekanismLootTableProvider;
import astral_mekanism.recipe.AstralMekanismRecipeProvider;
import astral_mekanism.tag.AstralMekanismBlockTags;
import astral_mekanism.tag.AstralMekanismItemTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagsProvider.TagLookup;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.config.ConfigTracker;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

@EventBusSubscriber(modid = AMEConstants.MODID)
public class AstralMekanismDataGenerator {

    private AstralMekanismDataGenerator() {
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {

        bootstrapConfigs();
        DataGenerator gen = event.getGenerator();
        PackOutput output = gen.getPackOutput();
        ExistingFileHelper helper = event.getExistingFileHelper();
        CompletableFuture<HolderLookup.Provider> lookup = event.getLookupProvider();

        if (event.includeServer()) {
            gen.addProvider(true, new AstralMekanismLootTableProvider(output, lookup));
            gen.addProvider(true, new AstralMekanismBlockTags(output, lookup, helper));
            gen.addProvider(true, new AstralMekanismItemTags(output, lookup,
                    CompletableFuture.completedFuture(TagLookup.empty()), helper));
            gen.addProvider(true, new AstralMekanismRecipeProvider(output, lookup));
        }
        if (event.includeClient()) {
            gen.addProvider(true, new AstralMekanismBlockStateProvider(output, helper));
            gen.addProvider(true, new AstralMekanismEnglishLangProvider(output));
            gen.addProvider(true, new AstralMekanismJapaneseLangProvider(output));
            gen.addProvider(true, new AstralMekanismItemModelProvider(output, helper));
        }
    }

    private static void bootstrapConfigs() {
        ConfigTracker tracker = ConfigTracker.INSTANCE;
        tracker.loadConfigs(ModConfig.Type.CLIENT, FMLPaths.CONFIGDIR.get());
        tracker.loadConfigs(ModConfig.Type.COMMON, FMLPaths.CONFIGDIR.get());
        tracker.loadDefaultServerConfigs();
    }
}
