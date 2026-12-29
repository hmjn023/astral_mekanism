package astral_mekanism.patterns.gametest;

import java.util.ArrayList;
import java.util.List;

import org.cyclops.integrateddynamics.RegistryEntries;

import com.cyanogen.cognition.registries.RegisterFluids;
import com.cyanogen.cognition.registries.RegisterRecipes;
import com.mojang.logging.LogUtils;

import ame_the_valine.AMETheValine;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.GridHelper;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import astral_mekanism.patterns.block.blockentity.appliedmachine.BEAppliedPatternProcessor.Kind;
import astral_mekanism.patterns.block.blockentity.appliedmachine.prefab.BEAppliedPatternMachine;
import astral_mekanism.patterns.registries.PatternMachines;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import mekanism.api.chemical.ChemicalStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

// Only loaded by the combined test run. No companion API is needed by the base pattern tests.
final class CompanionPatternRecipes {
    private CompanionPatternRecipes() {
    }

    static void checkAll(GameTestHelper test) {
        var manager = test.getLevel().getRecipeManager();
        var squeezers = manager.getAllRecipesFor(RegistryEntries.RECIPETYPE_MECHANICAL_SQUEEZER.get());
        var basins = manager.getAllRecipesFor(RegistryEntries.RECIPETYPE_MECHANICAL_DRYING_BASIN.get());
        var metamorphers = manager.getAllRecipesFor(RegisterRecipes.MOLECULAR_METAMORPHER_TYPE.get());
        var reactions = manager.getAllRecipesFor(AMETheValine.RECIPES.get());
        var squeezer = machine(test, Kind.SQUEEZER, 1);
        for (var holder : squeezers) {
            var recipe = holder.value();
            var input = recipe.getInputIngredient().getItems()[0].copyWithCount(1);
            if (input.is(RegistryEntries.ITEM_FACADE.get())) {
                input.set(RegistryEntries.DATACOMPONENT_FACADE_BLOCK.get(), Blocks.BRICKS.defaultBlockState());
            }
            // All current Integrated Dynamics probabilities are multiples of 25%.
            var outputs = new ArrayList<GenericStack>();
            for (var product : recipe.assemble(input)) {
                var stack = product.getIngredientFirst();
                int rolls = Math.round(product.getChance() * 4);
                test.assertTrue(rolls == product.getChance() * 4, "Unexpected probability " + holder.id());
                if (rolls > 0) {
                    outputs.add(new GenericStack(AEItemKey.of(stack), (long) rolls * stack.getCount()));
                }
            }
            recipe.getOutputFluid().ifPresent(fluid ->
                    outputs.add(new GenericStack(AEFluidKey.of(fluid), 4L * fluid.getAmount())));
            check(test, squeezer, holder.id(), List.of(new GenericStack(AEItemKey.of(input), 4)), outputs);
        }
        var basin = machine(test, Kind.DRYING_BASIN, 2);
        for (var holder : basins) {
            var recipe = holder.value();
            var inputs = new ArrayList<GenericStack>();
            var outputs = new ArrayList<GenericStack>();
            recipe.getInputIngredient().ifPresent(part -> inputs.add(new GenericStack(AEItemKey.of(part.getItems()[0]), 1)));
            recipe.getInputFluid().ifPresent(fluid -> inputs.add(GenericStack.fromFluidStack(fluid)));
            recipe.getOutputItem().ifPresent(part -> outputs.add(GenericStack.fromItemStack(recipe.getOutputItemFirst())));
            recipe.getOutputFluid().ifPresent(fluid -> outputs.add(GenericStack.fromFluidStack(fluid)));
            check(test, basin, holder.id(), inputs, outputs);
        }
        var metamorpher = machine(test, Kind.MOLECULAR_METAMORPHER, 3);
        for (var holder : metamorphers) {
            var recipe = holder.value();
            var inputs = new ArrayList<GenericStack>();
            if (recipe.getCost() > 0) {
                inputs.add(new GenericStack(AEFluidKey.of(RegisterFluids.COGNITIUM_SOURCE.get()), 20L * recipe.getCost()));
            }
            for (int i = 3; i >= 1; i--) {
                var part = recipe.getIngredients(false).get(i);
                if (!part.getA().isEmpty()) {
                    inputs.add(new GenericStack(AEItemKey.of(part.getA().getItems()[0]), part.getB()));
                }
            }
            var result = recipe.getResultItem(test.getLevel().registryAccess());
            check(test, metamorpher, holder.id(), inputs, List.of(GenericStack.fromItemStack(result)));
        }
        var reactor = machine(test, Kind.VALINE_REACTOR, 4);
        for (var holder : reactions) {
            var recipe = holder.value();
            var fuels = List.of(chemical(recipe.rightInput().getRepresentations().getFirst()),
                    chemical(recipe.leftInput().getRepresentations().getFirst()));
            var products = List.of(chemical(recipe.rightOutput()), chemical(recipe.leftOutput()));
            check(test, reactor, holder.id(), fuels, products);
            check(test, reactor, holder.id(), fuels.reversed(), products.reversed());
        }
        LogUtils.getLogger().info("Pattern registrations checked: {} squeezer, {} basin, {} metamorpher, {} Valine (both orders)",
                squeezers.size(), basins.size(), metamorphers.size(), reactions.size());
        test.succeed();
    }

    private static BEAppliedPatternMachine machine(GameTestHelper test, Kind kind, int x) {
        var pos = new BlockPos(x, 1, 2);
        test.setBlock(pos, PatternMachines.PATTERN_PROCESSORS.get(kind).getBlock());
        BEAppliedPatternMachine machine = test.getBlockEntity(pos);
        test.assertTrue(GridHelper.getNodeHost(test.getLevel(), test.absolutePos(pos)) == machine,
                "Missing in-world grid host " + kind);
        test.assertTrue(machine.isBusy() && machine.getMeStorage() == null, "Offline machine accepted work " + kind);
        return machine;
    }

    private static GenericStack chemical(ChemicalStack stack) {
        return new GenericStack(MekanismKey.of(stack), stack.getAmount());
    }

    private static void check(GameTestHelper test, BEAppliedPatternMachine machine, ResourceLocation recipe,
            List<GenericStack> inputs, List<GenericStack> outputs) {
        var pattern = PatternDetailsHelper.encodeProcessingPattern(inputs, outputs);
        test.assertTrue(machine.installPattern(pattern), "Rejected " + recipe);
        test.assertTrue(ItemStack.matches(machine.removePattern(), pattern), "Changed pattern " + recipe);
    }
}
