package ame_addon_tests;

import static ame_addon_tests.AddonGameTests.place;

import java.util.ArrayList;

import com.cyanogen.cognition.registries.RegisterFluids;
import com.cyanogen.cognition.registries.RegisterItems;
import com.cyanogen.cognition.registries.RegisterRecipes;

import ame_cognition.AMECognition;
import ame_cognition.AMECognition.Tier;
import ame_cognition.Metamorpher;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class CognitionGameTests {
    private static void insert(GameTestHelper test, Metamorpher machine, int slot, ItemStack stack) {
        test.assertTrue(machine.getInventorySlots(null).get(slot).insertItem(stack, Action.EXECUTE, AutomationType.EXTERNAL)
                .isEmpty(), "Rejected " + stack + " in slot " + slot);
    }

    private static void fill(GameTestHelper test, Metamorpher machine, int amount) {
        var fluid = new FluidStack(RegisterFluids.COGNITIUM_SOURCE.get(), amount);
        test.assertTrue(machine.tank().insert(fluid, Action.EXECUTE, AutomationType.EXTERNAL).isEmpty(), "Rejected Cognitium");
    }

    private static ItemStack stack(Metamorpher machine, int slot) {
        return machine.getInventorySlots(null).get(slot).getStack();
    }

    @GameTest(template = "empty")
    public static void firstCognitionRecipes(GameTestHelper test) {
        verifyRecipes(test, 0, 15);
    }

    @GameTest(template = "empty")
    public static void remainingCognitionRecipes(GameTestHelper test) {
        verifyRecipes(test, 15, 29);
    }

    private static void verifyRecipes(GameTestHelper test, int start, int end) {
        var recipes = test.getLevel().getRecipeManager().getAllRecipesFor(RegisterRecipes.MOLECULAR_METAMORPHER_TYPE.get())
                .stream().filter(holder -> holder.id().getNamespace().equals("cognition")).toList();
        test.assertValueEqual(recipes.size(), 29, "Cognition recipe count");
        var machines = new ArrayList<Metamorpher>();
        for (int i = start; i < end; i++) {
            var recipe = recipes.get(i).value();
            var machine = place(test, AMECognition.METAMORPHERS.get(Tier.ASTRAL), i - start);
            machines.add(machine);
            // Insert in reverse order to exercise partial matching and optional slots.
            for (int slot = 2; slot >= 0; slot--) {
                var ingredient = recipe.getIngredients(false).get(slot + 1);
                if (!ingredient.getA().isEmpty()) {
                    var choices = ingredient.getA().getItems();
                    test.assertTrue(choices.length > 0, "Missing ingredient for " + recipes.get(i).id());
                    insert(test, machine, slot, choices[0].copyWithCount(ingredient.getB()));
                }
            }
            fill(test, machine, recipe.getCost() * 20 + 1);
        }
        test.runAfterDelay(3, () -> {
            for (int i = start; i < end; i++) {
                var machine = machines.get(i - start);
                var holder = recipes.get(i);
                var expected = holder.value().getResultItem(test.getLevel().registryAccess());
                test.assertTrue(ItemStack.matches(stack(machine, 3), expected),
                        "Expected " + expected + " for " + holder.id() + ", got " + stack(machine, 3));
                test.assertValueEqual(machine.tank().getFluidAmount(), 1, "Cognitium after " + holder.id());
                for (int slot = 0; slot < 3; slot++) {
                    var input = stack(machine, slot);
                    test.assertTrue(input.isEmpty() || (input.is(RegisterItems.TRANSFORMING_FOCUS.get()) && input.getDamageValue() == 1),
                            "Unconsumed input for " + holder.id() + " in slot " + slot);
                }
            }
            test.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void essentialRequiresAllIngredientsAndCognitium(GameTestHelper test) {
        var machine = place(test, AMECognition.METAMORPHERS.get(Tier.ESSENTIAL), 0);
        test.assertValueEqual(machine.tank().getCapacity(), 2_000_000, "Essential capacity");
        test.assertFalse(machine.tank().insert(new FluidStack(Fluids.WATER, 1), Action.SIMULATE,
                AutomationType.EXTERNAL).isEmpty(), "Accepted water");
        insert(test, machine, 0, new ItemStack(Items.COPPER_INGOT));
        insert(test, machine, 1, new ItemStack(RegisterItems.COGNITIVE_FLUX.get()));
        test.assertFalse(machine.getInventorySlots(null).get(2).insertItem(new ItemStack(Items.AMETHYST_SHARD),
                Action.SIMULATE, AutomationType.EXTERNAL).isEmpty(), "Accepted incompatible third ingredient");
        fill(test, machine, 319);
        test.runAfterDelay(5, () -> {
            test.assertValueEqual(machine.getOperatingTicks(), 0, "Started a partial recipe");
            insert(test, machine, 1, new ItemStack(RegisterItems.COGNITIVE_FLUX.get()));
            test.runAfterDelay(4, () -> {
                test.assertValueEqual(machine.getOperatingTicks(), 0, "Started with too little Cognitium");
                fill(test, machine, 1);
                test.runAfterDelay(8, () -> {
                    test.assertValueEqual(machine.getTicksRequired(), 20, "Cognition recipe time");
                    test.assertTrue(machine.getOperatingTicks() > 0 && stack(machine, 3).isEmpty(), "Invalid Essential progress");
                    test.succeedWhen(() -> {
                        test.assertTrue(stack(machine, 3).is(RegisterItems.COGNITIVE_ALLOY.get()), "Missing alloy");
                        test.assertTrue(stack(machine, 0).isEmpty() && stack(machine, 1).isEmpty() && machine.tank().isEmpty(),
                                "Alloy did not consume exactly one copper, two flux and 320 mB");
                    });
                });
            });
        });
    }

    @GameTest(template = "empty")
    public static void focusDurabilityLimitsParallelRecipes(GameTestHelper test) {
        var lastUse = place(test, AMECognition.METAMORPHERS.get(Tier.ASTRAL), 0);
        var reusable = place(test, AMECognition.METAMORPHERS.get(Tier.ENCHANTED), 1);
        var focus = new ItemStack(RegisterItems.TRANSFORMING_FOCUS.get());
        focus.setDamageValue(focus.getMaxDamage() - 1);
        insert(test, lastUse, 1, focus);
        var unbreakable = new ItemStack(RegisterItems.TRANSFORMING_FOCUS.get());
        unbreakable.set(DataComponents.UNBREAKABLE, new Unbreakable(true));
        insert(test, reusable, 1, unbreakable);
        for (var machine : new Metamorpher[]{lastUse, reusable}) {
            insert(test, machine, 0, new ItemStack(Items.COBBLESTONE, 8));
            fill(test, machine, 320 * 8);
        }
        test.runAfterDelay(2, () -> {
            test.assertTrue(stack(lastUse, 1).isEmpty() && stack(lastUse, 0).getCount() == 7
                    && stack(lastUse, 3).is(Items.GRAVEL) && stack(lastUse, 3).getCount() == 1, "Focus durability exceeded");
            test.assertTrue(stack(reusable, 3).getCount() > 0 && stack(reusable, 3).getCount() < 8,
                    "Enchanted did not limit its batch size");
            test.succeedWhen(() -> {
                test.assertValueEqual(stack(reusable, 3).getCount(), 8, "Enchanted gravel count");
                test.assertTrue(ItemStack.matches(stack(reusable, 1), unbreakable) && reusable.tank().isEmpty(),
                        "Unbreakable focus or Cognitium changed unexpectedly");
            });
        });
    }

    @GameTest(template = "empty")
    public static void containerItemsAreReturnedAtomically(GameTestHelper test) {
        var machine = place(test, AMECognition.METAMORPHERS.get(Tier.ASTRAL), 0);
        insert(test, machine, 0, new ItemStack(Items.HONEY_BOTTLE, 2));
        insert(test, machine, 1, new ItemStack(Items.WATER_BUCKET));
        insert(test, machine, 2, new ItemStack(Items.MILK_BUCKET));
        fill(test, machine, 20);
        var blocked = machine.getInventorySlots(null).get(4);
        blocked.setStack(new ItemStack(Items.GLASS_BOTTLE, 63));
        test.runAfterDelay(3, () -> {
            test.assertTrue(stack(machine, 3).isEmpty() && stack(machine, 0).getCount() == 2
                    && machine.tank().getFluidAmount() == 20, "Partially consumed a recipe with blocked remainders");
            blocked.setEmpty();
            test.succeedWhen(() -> {
                test.assertTrue(ItemStack.matches(stack(machine, 3), new ItemStack(Items.SUGAR, 3)), "Missing sugar");
                test.assertTrue(ItemStack.matches(stack(machine, 4), new ItemStack(Items.GLASS_BOTTLE, 2)), "Missing bottles");
                test.assertTrue(stack(machine, 5).is(Items.BUCKET) && stack(machine, 6).is(Items.BUCKET), "Missing buckets");
            });
        });
    }
}
