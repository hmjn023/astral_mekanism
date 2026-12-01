package astral_mekanism.config;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.fml.event.config.ModConfigEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import astral_mekanism.AMEConstants;
import mekanism.common.config.IMekanismConfig;
import mekanism.common.config.MekanismConfigHelper;

public class AMEConfig {

    public static final AMEStorageConfig storage = new AMEStorageConfig();
    public static final AMEUsageConfig usage = new AMEUsageConfig();

    private static final Map<IConfigSpec, IMekanismConfig> KNOWN_CONFIGS = new HashMap<>();
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    private static final ModConfigSpec.BooleanValue LOG_DIRT_BLOCK = BUILDER
            .comment("Whether to log the dirt block on common setup")
            .define("logDirtBlock", true);

    public static final ModConfigSpec.BooleanValue MAKE_RECIPE_DIFFICULT = BUILDER
            .comment("Makes Mekanism Alloy/Control Circuit Recipe Defficult")
            .define("makeRecipeDifficult", false);

    private static final ModConfigSpec.IntValue ENERGY_RATE = BUILDER
            .comment("Machine energy using rate")
            .defineInRange("value", 1, 0, Integer.MAX_VALUE);

    public static final ModConfigSpec.ConfigValue<String> MAGIC_NUMBER_INTRODUCTION = BUILDER
            .comment("What you want the introduction message to be for the magic number")
            .define("magicNumberIntroduction", "The magic number is... ");

    private static final ModConfigSpec.ConfigValue<List<? extends String>> ITEM_STRINGS = BUILDER
            .comment("A list of items to log on common setup.")
            .defineListAllowEmpty("items", List.of("minecraft:iron_ingot"), AMEConfig::validateItemName);

    public static final ModConfigSpec SPEC = BUILDER.build();

    public static boolean logDirtBlock;
    public static int energyRate;
    public static String magicNumberIntroduction;
    public static Set<Item> items;

    private static boolean validateItemName(final Object obj) {
        if (!(obj instanceof String itemName)) {
            return false;
        }
        ResourceLocation id = ResourceLocation.tryParse(itemName);
        return id != null && BuiltInRegistries.ITEM.containsKey(id);
    }

    public static void registerConfigs(IEventBus eventBus, ModContainer modContainer) {
        MekanismConfigHelper.registerConfig(KNOWN_CONFIGS, modContainer, storage);
        MekanismConfigHelper.registerConfig(KNOWN_CONFIGS, modContainer, usage);
        eventBus.addListener(AMEConfig::onLoad);
    }

    private static void onLoad(final ModConfigEvent event) {
        MekanismConfigHelper.onConfigLoad(event, AMEConstants.MODID, KNOWN_CONFIGS);
        if (event.getConfig().getSpec() != SPEC || event instanceof ModConfigEvent.Unloading) {
            return;
        }
        logDirtBlock = LOG_DIRT_BLOCK.get();
        energyRate = ENERGY_RATE.get();
        magicNumberIntroduction = MAGIC_NUMBER_INTRODUCTION.get();

        // convert the list of strings into a set of items
        items = ITEM_STRINGS.get().stream()
                .map(ResourceLocation::tryParse)
                .filter(Objects::nonNull)
                .map(BuiltInRegistries.ITEM::get)
                .collect(Collectors.toSet());
    }
}
