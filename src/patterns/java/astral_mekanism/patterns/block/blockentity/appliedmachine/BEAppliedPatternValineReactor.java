package astral_mekanism.patterns.block.blockentity.appliedmachine;

import java.util.List;
import java.util.Map;

import ame_the_valine.AMETheValine;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

final class BEAppliedPatternValineReactor extends BEAppliedPatternAdvancedProcessor {
    BEAppliedPatternValineReactor(Holder<Block> block, BlockPos pos, BlockState state) {
        super(block, pos, state, Kind.VALINE_REACTOR);
    }

    @Override
    protected Batch findBatch(Map<AEKey, Long> inputs, Map<AEKey, Long> declared) {
        return firstMatch(AMETheValine.RECIPES.getRecipeType(), inputs, declared, recipe -> {
            var products = chemicalOutputs(recipe.leftOutput(), recipe.rightOutput());
            if (products.isEmpty()) {
                return null;
            }
            long generated = forgeEnergy(recipe.energy());
            var returns = generated > 0 ? appendProduct(products, new GenericStack(feKey, generated)) : products;
            return new RecipePorts(List.of(chemicalPort(recipe.leftInput(), 1), chemicalPort(recipe.rightInput(), 1)),
                    parts -> returns, 0);
        });
    }

    @Override
    Batch matchProducts(Map<AEKey, Long> inputs, Map<AEKey, Long> required, List<GenericStack> products,
            Map<AEKey, Long> declared, RecipePorts recipe) {
        // Applied Flux can store the generated energy even when the pattern only lists the two chemicals.
        var requested = declared.containsKey(feKey) ? products
                : products.stream().filter(product -> !product.what().equals(feKey)).toList();
        var batch = super.matchProducts(inputs, required, requested, declared, recipe);
        return batch == null ? null : batch.withReturns(products);
    }
}
