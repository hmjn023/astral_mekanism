package astral_mekanism.patterns.block.blockentity.appliedmachine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.cyanogen.cognition.recipe.MolecularMetamorpherRecipe;
import com.cyanogen.cognition.registries.RegisterFluids;
import com.cyanogen.cognition.registries.RegisterItems;
import com.cyanogen.cognition.registries.RegisterRecipes;
import com.cyanogen.cognition.utils.EnchantmentUtils;

import ame_cognition.Metamorpher;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

final class BEAppliedPatternMetamorpher extends BEAppliedPatternAdvancedProcessor {
    BEAppliedPatternMetamorpher(Holder<Block> block, BlockPos pos, BlockState state) {
        super(block, pos, state, Kind.MOLECULAR_METAMORPHER);
    }

    @Override
    protected Batch findBatch(Map<AEKey, Long> inputs, Map<AEKey, Long> declared) {
        boolean hasFocus = inputs.keySet().stream().anyMatch(BEAppliedPatternMetamorpher::isFocus);
        return firstMatch(RegisterRecipes.MOLECULAR_METAMORPHER_TYPE.get(), inputs, declared,
                recipe -> ports(recipe, declared, hasFocus));
    }

    private RecipePorts ports(MolecularMetamorpherRecipe recipe, Map<AEKey, Long> declared, boolean hasFocus) {
        if (!Metamorpher.isValidRecipe(recipe)) {
            return null;
        }
        var result = recipe.getResultItem(level.registryAccess());
        if (result.isEmpty()) {
            return null;
        }
        var resultKey = AEItemKey.of(result);
        long requested = declared.getOrDefault(resultKey, 0L);
        if (requested == 0 || requested % result.getCount() != 0) {
            return null;
        }
        // A single focus can survive several operations. Keep those operations together so
        // returning a tool, saving the queue or canceling the order never multiplies the focus.
        long count = hasFocus ? requested / result.getCount() : 1;
        var ingredients = recipe.getIngredients(false);
        var ports = new ArrayList<InputPort>(4);
        var ingredientCounts = new ArrayList<Integer>(3);
        for (int slot = 1; slot <= 3; slot++) {
            var part = ingredients.get(slot);
            if (!part.getA().isEmpty()) {
                if (count > Long.MAX_VALUE / part.getB()) {
                    return null;
                }
                long needed = part.getB() * count;
                ingredientCounts.add(part.getB());
                ports.add((key, available) -> {
                    if (!(key instanceof AEItemKey item) || !part.getA().test(item.toStack())) {
                        return 0;
                    }
                    if (!isFocus(key)) {
                        return needed;
                    }
                    var focus = item.toStack();
                    return Metamorpher.isReusableFocus(focus) || focus.getMaxDamage() - focus.getDamageValue() >= needed
                            ? 1 : 0;
                });
            }
        }
        long fluidCost = (long) recipe.getCost() * Metamorpher.COGNITIUM_PER_XP;
        if (fluidCost > 0) {
            if (count > Long.MAX_VALUE / fluidCost) {
                return null;
            }
            var fluid = AEFluidKey.of(RegisterFluids.COGNITIUM_SOURCE.get());
            ports.add((key, available) -> key.equals(fluid) ? fluidCost * count : 0);
        }
        var product = new GenericStack(resultKey, result.getCount() * count);
        return new RecipePorts(ports, parts -> {
            List<GenericStack> outputs = List.of(product);
            for (int i = 0; i < parts.size(); i++) {
                var input = parts.get(i);
                if (input.what() instanceof AEItemKey item) {
                    var stack = item.toStack();
                    if (isFocus(item)) {
                        if (!Metamorpher.isReusableFocus(stack)) {
                            int wear = Math.toIntExact(count * ingredientCounts.get(i));
                            if (wear >= stack.getMaxDamage() - stack.getDamageValue()) {
                                continue;
                            }
                            stack.setDamageValue(stack.getDamageValue() + wear);
                        }
                        outputs = appendProduct(outputs, GenericStack.fromItemStack(stack));
                    } else if (stack.hasCraftingRemainingItem()) {
                        var container = stack.getCraftingRemainingItem();
                        if (!container.isEmpty()) {
                            if (input.amount() > Long.MAX_VALUE / container.getCount()) {
                                return List.of();
                            }
                            outputs = appendProduct(outputs, new GenericStack(AEItemKey.of(container),
                                    container.getCount() * input.amount()));
                        }
                    }
                }
            }
            return outputs;
        }, 0);
    }

    private static boolean isFocus(AEKey key) {
        return key instanceof AEItemKey item && item.getItem() == RegisterItems.TRANSFORMING_FOCUS.get();
    }

    @Override
    Batch matchProducts(Map<AEKey, Long> inputs, Map<AEKey, Long> required, List<GenericStack> products,
            Map<AEKey, Long> declared, RecipePorts recipe) {
        if (products.isEmpty() || !declared.containsKey(products.getFirst().what())) {
            return null;
        }
        // A focus with Unbreaking can come back with a different damage component. Never
        // advertise that uncertain key to a crafting CPU waiting for a specific result.
        if (declared.keySet().stream().anyMatch(BEAppliedPatternMetamorpher::isFocus) && unbreakingFocus(inputs) != null) {
            return null;
        }
        var requested = products.stream().filter(product -> declared.containsKey(product.what())).toList();
        var batch = super.matchProducts(inputs, required, requested, declared, recipe);
        return batch == null ? null : batch.withReturns(products);
    }

    private static ItemStack unbreakingFocus(Map<AEKey, Long> inputs) {
        for (var input : inputs.keySet()) {
            if (isFocus(input)) {
                var stack = ((AEItemKey) input).toStack();
                if (!Metamorpher.isReusableFocus(stack)
                        && EnchantmentUtils.getEnchantmentLevel(stack, Enchantments.UNBREAKING) > 0) {
                    return stack;
                }
            }
        }
        return null;
    }

    @Override
    protected List<GenericStack> prepareReturns(Batch batch) {
        ItemStack focus = unbreakingFocus(batch.inputs());
        if (focus == null) {
            return super.prepareReturns(batch);
        }
        // Roll durability once per accepted order. The saved queue holds the actual result
        // and the original input is still available for a refund until processing completes.
        var outputs = new ArrayList<GenericStack>();
        int damage = focus.getMaxDamage();
        for (var product : batch.outputsPerOperation()) {
            if (isFocus(product.what())) {
                damage = ((AEItemKey) product.what()).toStack().getDamageValue();
            } else {
                outputs.add(product);
            }
        }
        focus.hurtAndBreak(damage - focus.getDamageValue(), (ServerLevel) level, null, ignored -> {});
        if (!focus.isEmpty()) {
            outputs.add(GenericStack.fromItemStack(focus));
        }
        return List.copyOf(outputs);
    }
}
