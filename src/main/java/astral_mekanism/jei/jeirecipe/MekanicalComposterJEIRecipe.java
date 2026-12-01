package astral_mekanism.jei.jeirecipe;

import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ComposterBlock;

public record MekanicalComposterJEIRecipe(ItemStack input) {
    public static List<MekanicalComposterJEIRecipe> getRecipes() {
        return BuiltInRegistries.ITEM.stream()
                .filter(ComposterBlock.COMPOSTABLES::containsKey)
                .map(item -> new MekanicalComposterJEIRecipe(
                        new ItemStack(item, (int) Math.floor(7 / ComposterBlock.COMPOSTABLES.getFloat(item)))))
                .toList();
    }
}
