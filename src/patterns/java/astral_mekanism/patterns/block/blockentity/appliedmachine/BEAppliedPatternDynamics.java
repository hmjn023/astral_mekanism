package astral_mekanism.patterns.block.blockentity.appliedmachine;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.cyclops.integrateddynamics.core.recipe.type.RecipeSqueezer.IngredientChance;

import ame_dynamics.DryingBasin;
import ame_dynamics.Squeezer;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

final class BEAppliedPatternDynamics extends BEAppliedPatternProcessor {
    BEAppliedPatternDynamics(Holder<Block> block, BlockPos pos, BlockState state, Kind kind) {
        super(block, pos, state, kind);
    }

    @Override
    protected boolean usesProcessingEnergy() {
        return kind.energyUsage() > 0;
    }

    @Override
    protected Batch findBatch(Map<AEKey, Long> inputs, Map<AEKey, Long> declared) {
        return kind == Kind.SQUEEZER ? squeeze(inputs, declared) : dry(inputs, declared);
    }

    private Batch squeeze(Map<AEKey, Long> inputs, Map<AEKey, Long> declared) {
        if (inputs.size() != 1 || !(inputs.keySet().iterator().next() instanceof AEItemKey item)) {
            return null;
        }
        var ingredient = item.toStack();
        var recipe = Squeezer.findRecipe(level, ingredient);
        if (recipe == null) {
            return null;
        }
        // AE2 needs a definite result. Use the smallest batch with whole successful rolls
        // for every output, including e.g. a 75% and a 50% by-product in the same recipe.
        var products = recipe.assemble(ingredient);
        int size = batchSize(products);
        if (size == 0 || size > inputs.get(item) || products.size() > 3) {
            return null;
        }
        var totals = new LinkedHashMap<AEKey, Long>();
        for (var product : products) {
            long rolls = Math.round((double) product.getChance() * size);
            if (rolls == 0) {
                continue;
            }
            var stack = product.getIngredientFirst();
            if (stack.isEmpty()) {
                return null;
            }
            totals.merge(AEItemKey.of(stack), stack.getCount() * rolls, Long::sum);
        }
        recipe.getOutputFluid().filter(stack -> !stack.isEmpty()).ifPresent(stack ->
                totals.put(AEFluidKey.of(stack), (long) stack.getAmount() * size));
        long cost = forgeEnergy(kind.energyUsage());
        if (cost > 0 && size > Long.MAX_VALUE / cost) {
            return null;
        }
        var outputs = new ArrayList<GenericStack>(totals.size());
        totals.forEach((key, amount) -> outputs.add(new GenericStack(key, amount)));
        return matchBatch(inputs, Map.of(item, (long) size), outputs, declared, cost * size);
    }

    private static int batchSize(List<IngredientChance> products) {
        BigInteger size = BigInteger.ONE;
        for (var product : products) {
            float chance = product.getChance();
            if (!Float.isFinite(chance) || chance < 0 || chance > 1) {
                return 0;
            }
            var probability = new BigDecimal(Float.toString(chance));
            if (probability.scale() > 9) {
                return 0;
            }
            var denominator = BigInteger.TEN.pow(probability.scale());
            denominator = denominator.divide(denominator.gcd(probability.unscaledValue()));
            size = size.multiply(denominator.divide(size.gcd(denominator)));
        }
        return size.intValueExact();
    }

    private Batch dry(Map<AEKey, Long> inputs, Map<AEKey, Long> declared) {
        ItemStack item = ItemStack.EMPTY;
        FluidStack fluid = FluidStack.EMPTY;
        for (var key : inputs.keySet()) {
            if (key instanceof AEItemKey itemKey && item.isEmpty()) {
                item = itemKey.toStack();
            } else if (key instanceof AEFluidKey fluidKey && fluid.isEmpty()) {
                fluid = fluidKey.toStack((int) Math.min(inputs.get(key), Integer.MAX_VALUE));
            } else {
                return null;
            }
        }
        var recipe = DryingBasin.findRecipe(level, item, fluid);
        if (recipe == null) {
            return null;
        }
        var required = new LinkedHashMap<AEKey, Long>();
        if (!item.isEmpty()) {
            required.put(AEItemKey.of(item), 1L);
        }
        recipe.getInputFluid().ifPresent(stack -> required.put(AEFluidKey.of(stack), (long) stack.getAmount()));
        var outputs = new ArrayList<GenericStack>(2);
        if (recipe.getOutputItem().isPresent()) {
            outputs.addAll(itemOutput(recipe.getOutputItemFirst()));
        }
        recipe.getOutputFluid().filter(stack -> !stack.isEmpty()).ifPresent(stack ->
                outputs.add(new GenericStack(AEFluidKey.of(stack), stack.getAmount())));
        return matchBatch(inputs, required, outputs, declared, forgeEnergy(kind.energyUsage()));
    }
}
