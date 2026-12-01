package astral_mekanism.gametest;

import java.util.ArrayList;
import java.util.List;

import com.mojang.logging.LogUtils;

import astral_mekanism.AMEConstants;
import astral_mekanism.recipes.recipe.AstralCraftingRecipe;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class CraftingRecipeGameTests {

    @GameTest(template = "empty")
    public static void loadedCraftingRecipesProduceTheirOutputs(GameTestHelper test) {
        var level = test.getLevel();
        int checked = 0;
        for (var holder : level.getRecipeManager().getRecipes()) {
            if (!holder.id().getNamespace().equals(AMEConstants.MODID)
                    || !(holder.value() instanceof CraftingRecipe recipe)) {
                continue;
            }
            String recipeId = holder.id().toString();
            int width = 3;
            int height = 3;
            if (recipe instanceof ShapedRecipe shaped) {
                width = shaped.getWidth();
                height = shaped.getHeight();
            }
            List<Ingredient> ingredients = recipe.getIngredients();
            test.assertTrue(ingredients.size() <= width * height, recipeId + " exceeds its crafting grid");
            List<ItemStack> grid = new ArrayList<>(width * height);
            for (int slot = 0; slot < width * height; slot++) {
                if (slot >= ingredients.size() || ingredients.get(slot).isEmpty()) {
                    grid.add(ItemStack.EMPTY);
                } else {
                    ItemStack[] candidates = ingredients.get(slot).getItems();
                    test.assertTrue(candidates.length > 0 && !candidates[0].isEmpty(),
                            recipeId + " has no ingredient for slot " + slot);
                    grid.add(candidates[0].copy());
                }
            }
            CraftingInput input = CraftingInput.of(width, height, grid);
            test.assertTrue(recipe.matches(input, level), recipeId + " rejected its declared ingredients");
            ItemStack output = recipe.assemble(input, level.registryAccess());
            ItemStack expected = recipe.getResultItem(level.registryAccess());
            test.assertTrue(!output.isEmpty() && ItemStack.matches(output, expected),
                    recipeId + " produced " + output + ", expected " + expected);
            checked++;
        }
        test.assertTrue(checked > 0, "No AME crafting-table recipes were loaded");
        LogUtils.getLogger().info("Matched and assembled {} loaded AME crafting-table recipes", checked);
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void loadedEssentialCrafterRecipesMatchTheirInputs(GameTestHelper test) {
        var level = test.getLevel();
        int checked = 0;
        for (var holder : level.getRecipeManager().getRecipes()) {
            if (!holder.id().getNamespace().equals(AMEConstants.MODID)
                    || !(holder.value() instanceof AstralCraftingRecipe recipe)) {
                continue;
            }
            test.assertTrue(!recipe.isIncomplete(), holder.id() + " has an empty ingredient");
            var items = new ItemStack[AstralCraftingRecipe.SLOT_COUNT];
            for (int slot = 0; slot < items.length; slot++) {
                items[slot] = recipe.getInputItem(slot).getRepresentations().getFirst();
            }
            var fluid = recipe.getInputFluid().getRepresentations().getFirst();
            var chemical = recipe.getInputGas().getRepresentations().getFirst();
            var input = new AstralCraftingRecipe.Input(items, fluid, chemical);
            test.assertTrue(recipe.matches(input, level), holder.id() + " rejected its declared 5×5 ingredients");
            test.assertTrue(!recipe.getOutput().isEmpty(), holder.id() + " produced an empty crafting output");
            checked++;
        }
        test.assertTrue(checked > 0, "No AME Essential Crafter recipes were loaded");
        LogUtils.getLogger().info("Matched {} loaded AME Essential Crafter recipes", checked);
        test.succeed();
    }
}
