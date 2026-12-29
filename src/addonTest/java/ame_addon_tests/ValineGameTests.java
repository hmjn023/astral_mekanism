package ame_addon_tests;

import static ame_addon_tests.AddonGameTests.place;

import java.util.ArrayList;
import java.util.List;

import ame_the_valine.AMETheValine;
import ame_the_valine.ValineReactor;
import ame_the_valine.ValineRecipe;
import io.netty.buffer.Unpooled;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.RelativeSide;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalHandler;
import mekanism.common.capabilities.Capabilities;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class ValineGameTests {
    @GameTest(template = "empty")
    public static void firstNineReactions(GameTestHelper test) {
        verifyReactions(test, 0);
    }

    @GameTest(template = "empty")
    public static void lastNineReactions(GameTestHelper test) {
        verifyReactions(test, 9);
    }

    private static List<RecipeHolder<ValineRecipe>> reactions(GameTestHelper test) {
        var recipes = test.getLevel().getRecipeManager().getAllRecipesFor(AMETheValine.RECIPES.get()).stream()
                .filter(holder -> holder.id().getNamespace().equals(AMETheValine.MOD_ID)).toList();
        test.assertValueEqual(recipes.size(), 18, "Loaded Valine reactions");
        return recipes;
    }

    private static void verifyReactions(GameTestHelper test, int start) {
        var reactors = new ArrayList<ValineReactor>();
        var recipes = reactions(test).subList(start, start + 9);
        for (int i = 0; i < recipes.size(); i++) {
            var reactor = place(test, AMETheValine.REACTOR, i);
            reactors.add(reactor);
            var recipe = recipes.get(i).value();
            var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), test.getLevel().registryAccess(), ConnectionType.NEOFORGE);
            try {
                var stream = recipe.getSerializer().streamCodec();
                stream.encode(buffer, recipe);
                ValineRecipe decoded = stream.decode(buffer);
                test.assertTrue(!buffer.isReadable() && decoded.energy() == recipe.energy()
                        && decoded.leftOutput().equals(recipe.leftOutput()) && decoded.rightOutput().equals(recipe.rightOutput())
                        && decoded.test(recipe.leftInput().getRepresentations().getFirst(), recipe.rightInput().getRepresentations().getFirst()),
                        "Incorrect recipe sync for " + recipes.get(i).id());
            } finally {
                buffer.release();
            }
            supply(test, reactor, recipe, false, 1);
        }
        test.runAfterDelay(3, () -> {
            for (int i = 0; i < recipes.size(); i++) {
                verifyProducts(test, reactors.get(i), recipes.get(i), 1);
                supply(test, reactors.get(i), recipes.get(i).value(), true, 3);
            }
            test.runAfterDelay(3, () -> {
                for (int i = 0; i < recipes.size(); i++) {
                    verifyProducts(test, reactors.get(i), recipes.get(i), 4);
                }
                test.succeed();
            });
        });
    }

    private static IChemicalHandler port(GameTestHelper test, ValineReactor reactor, RelativeSide side) {
        var handler = test.getLevel().getCapability(Capabilities.CHEMICAL.block(), reactor.getBlockPos(),
                side.getDirection(reactor.getDirection()));
        test.assertTrue(handler != null && handler.getChemicalTanks() == 1, "Unexpected chemical port at " + side);
        return handler;
    }

    private static ChemicalStack times(ChemicalStack stack, int count) {
        return stack.copyWithAmount(stack.getAmount() * count);
    }

    private static void supply(GameTestHelper test, ValineReactor reactor, ValineRecipe recipe, boolean reverse, int count) {
        ChemicalStack first = times(recipe.leftInput().getRepresentations().getFirst(), count);
        ChemicalStack second = times(recipe.rightInput().getRepresentations().getFirst(), count);
        test.assertTrue(port(test, reactor, RelativeSide.LEFT).insertChemical(reverse ? second : first, Action.EXECUTE).isEmpty(),
                "Rejected first fuel " + (reverse ? second : first));
        test.assertTrue(port(test, reactor, RelativeSide.TOP).insertChemical(reverse ? first : second, Action.EXECUTE).isEmpty(),
                "Rejected second fuel " + (reverse ? first : second));
    }

    private static void verifyProducts(GameTestHelper test, ValineReactor reactor, RecipeHolder<ValineRecipe> holder, int count) {
        var recipe = holder.value();
        test.assertTrue(port(test, reactor, RelativeSide.LEFT).getChemicalInTank(0).isEmpty()
                && port(test, reactor, RelativeSide.TOP).getChemicalInTank(0).isEmpty(), "Unspent fuel for " + holder.id());
        test.assertValueEqual(port(test, reactor, RelativeSide.RIGHT).getChemicalInTank(0), times(recipe.leftOutput(), count),
                "First chemical from " + holder.id());
        test.assertValueEqual(port(test, reactor, RelativeSide.BOTTOM).getChemicalInTank(0), times(recipe.rightOutput(), count),
                "Second chemical from " + holder.id());
        test.assertValueEqual(reactor.energy().getEnergy(), recipe.energy() * count, "Generated energy for " + holder.id());
    }

    @GameTest(template = "empty")
    public static void valinePausesWhenEachOutputIsFull(GameTestHelper test) {
        var recipe = reactions(test).getFirst().value();
        var reactor = place(test, AMETheValine.REACTOR, 0);
        var tanks = reactor.getChemicalTanks(null);
        var energy = reactor.energy();
        energy.setEnergy(Long.MAX_VALUE - recipe.energy() + 1);
        supply(test, reactor, recipe, false, 2);
        test.runAfterDelay(3, () -> {
            test.assertTrue(tanks.get(2).isEmpty() && tanks.get(3).isEmpty(), "Partially stored energy consumed fuel");
            energy.extract(1, Action.EXECUTE, AutomationType.EXTERNAL);
            test.runAfterDelay(3, () -> {
                test.assertValueEqual(energy.getEnergy(), Long.MAX_VALUE, "A single operation should fit");
                test.assertValueEqual(tanks.get(2).getStack(), recipe.leftOutput(), "Too many operations for available storage");
                tanks.get(2).setStack(recipe.leftOutput().copyWithAmount(Long.MAX_VALUE));
                energy.setEnergy(0);
                test.runAfterDelay(3, () -> {
                    test.assertValueEqual(energy.getEnergy(), 0L, "First chemical output overflowed");
                    tanks.get(3).setStack(recipe.rightOutput().copyWithAmount(Long.MAX_VALUE));
                    tanks.get(2).setEmpty();
                    test.runAfterDelay(3, () -> {
                        test.assertValueEqual(energy.getEnergy(), 0L, "Second chemical output overflowed");
                        tanks.get(3).setEmpty();
                        test.succeedWhen(() -> {
                            test.assertValueEqual(energy.getEnergy(), recipe.energy(), "Reactor did not resume");
                            test.assertTrue(tanks.get(0).isEmpty() && tanks.get(1).isEmpty(), "Incorrect fuel consumption");
                        });
                    });
                });
            });
        });
    }
}
