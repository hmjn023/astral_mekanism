package astral_mekanism.gametest;

import java.io.IOException;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;

import appeng.recipes.handlers.InscriberRecipe;
import astral_mekanism.AMEConstants;
import astral_mekanism.config.AMEConfig;
import astral_mekanism.generalrecipe.GeneralRecipeType;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.common.conditions.ConditionalOps;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.pedroksl.advanced_ae.recipes.ReactionChamberRecipe;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class RecipeCoverageGameTests {
    private static final Set<String> HARDER_ALLOYS = Set.of("alloy/infused", "alloy/reinforced", "alloy/atomic");

    @GameTest(template = "empty")
    public static void allEnabledRecipeResourcesLoadAndHaveIngredients(GameTestHelper test) throws IOException {
        var level = test.getLevel();
        var registryAccess = level.registryAccess();
        var context = new ICondition.IContext() {
            @Override
            public <T> Map<ResourceLocation, Collection<Holder<T>>> getAllTags(ResourceKey<? extends Registry<T>> key) {
                return registryAccess.<T>registry(key).map(registry -> registry.getTags().collect(Collectors.toMap(
                        pair -> pair.getFirst().location(), pair -> (Collection<Holder<T>>) pair.getSecond().stream().toList())))
                        .orElseGet(Map::of);
            }
        };
        var ops = new ConditionalOps<>(registryAccess.createSerializationContext(JsonOps.INSTANCE), context);
        var files = FileToIdConverter.json(Registries.elementsDirPath(Registries.RECIPE));
        var resources = files.listMatchingResourcesFromNamespace(level.getServer().getResourceManager(), AMEConstants.MODID);
        var expected = new TreeSet<ResourceLocation>();
        var disabled = new TreeSet<ResourceLocation>();
        for (var entry : resources.entrySet()) {
            var id = files.fileToId(entry.getKey());
            if (id.getPath().startsWith("_")) {
                continue;
            }
            try (var reader = entry.getValue().openAsReader()) {
                boolean enabled = ICondition.conditionsMatched(ops, JsonParser.parseReader(reader));
                if (enabled && (AMEConfig.MAKE_RECIPE_DIFFICULT.get() || !HARDER_ALLOYS.contains(id.getPath()))) {
                    expected.add(id);
                } else {
                    disabled.add(id);
                }
            }
        }

        var loaded = level.getRecipeManager().getRecipes().stream()
                .filter(holder -> AMEConstants.MODID.equals(holder.id().getNamespace()))
                .collect(Collectors.toMap(RecipeHolder::id, RecipeHolder::value));
        var missing = new TreeSet<>(expected);
        missing.removeAll(loaded.keySet());
        var unexpected = new TreeSet<>(loaded.keySet());
        unexpected.removeAll(expected);
        test.assertTrue(!expected.isEmpty(), "No enabled AME recipes were found in the data packs");
        test.assertTrue(missing.isEmpty() && unexpected.isEmpty(),
                "AME recipe inventory mismatch. Missing: " + missing + "; unexpected: " + unexpected);

        var inscriber = GeneralRecipeType.INSCRIBE.getRecipes(level);
        var reaction = GeneralRecipeType.AAE_REACTION.getRecipes(level);
        var incomplete = new TreeSet<ResourceLocation>();
        loaded.forEach((id, recipe) -> {
            if (recipe.isIncomplete()
                    && !(recipe instanceof InscriberRecipe indexedInscriber && inscriber.contains(indexedInscriber))
                    && !(recipe instanceof ReactionChamberRecipe indexedReaction && reaction.contains(indexedReaction))) {
                incomplete.add(id);
            }
        });
        test.assertTrue(incomplete.isEmpty(), "Missing usable ingredients for AME recipes: " + incomplete);
        LogUtils.getLogger().info("Verified all {} enabled AME recipes from {} resources ({} disabled by data or config)",
                loaded.size(), expected.size() + disabled.size(), disabled.size());
        test.succeed();
    }
}
