package astral_mekanism.patterns.gametest;

import static astral_mekanism.patterns.gametest.AppliedPatternMachineGameTests.assertStored;
import static astral_mekanism.patterns.gametest.AppliedPatternMachineGameTests.cell;
import static astral_mekanism.patterns.gametest.AppliedPatternMachineGameTests.chemical;
import static astral_mekanism.patterns.gametest.AppliedPatternMachineGameTests.fluidKey;
import static astral_mekanism.patterns.gametest.AppliedPatternMachineGameTests.item;
import static astral_mekanism.patterns.gametest.AppliedPatternMachineGameTests.operationEnergy;
import static astral_mekanism.patterns.gametest.AppliedPatternMachineGameTests.runProcessorOrder;
import static astral_mekanism.patterns.gametest.AppliedPatternMachineGameTests.supplyEnergy;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import com.glodblock.github.appflux.common.me.key.FluxKey;
import com.glodblock.github.appflux.common.me.key.type.EnergyType;

import appeng.api.config.Actionable;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import astral_mekanism.AMEConstants;
import astral_mekanism.patterns.PatternAddon;
import astral_mekanism.patterns.block.blockentity.appliedmachine.BEAppliedPatternProcessor.Kind;
import astral_mekanism.patterns.block.blockentity.appliedmachine.prefab.BEAppliedPatternMachine;
import astral_mekanism.patterns.registries.PatternMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.nbt.Tag;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(PatternAddon.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CompanionPatternGameTests {
    private static final String FOCUS = "cognition:transforming_focus";

    @GameTest(template = "empty")
    public static void companionContentFollowsInstalledMods(GameTestHelper test) {
        var level = test.getLevel();
        for (var kind : Kind.values()) {
            if (kind.addonBase == null) {
                continue;
            }
            var id = AMEConstants.rl("applied_pattern_" + kind.id);
            boolean present = ModList.get().isLoaded(kind.addonBase.getNamespace());
            test.assertValueEqual(PatternMachines.PATTERN_PROCESSORS.containsKey(kind), present, "Registration " + id);
            test.assertValueEqual(BuiltInRegistries.BLOCK.containsKey(id), present, "Block " + id);
            test.assertValueEqual(BuiltInRegistries.ITEM.containsKey(id), present, "Item " + id);
            test.assertValueEqual(level.getRecipeManager().byKey(id.withPrefix("crafting/")).isPresent(), present, "Upgrade " + id);
            if (present) {
                var block = BuiltInRegistries.BLOCK.get(id);
                test.assertTrue(block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE), "Pickaxe tag " + id);
                test.assertTrue(level.getServer().reloadableRegistries().getLootTable(block.getLootTable()) != LootTable.EMPTY,
                        "Missing drop " + id);
            }
        }
        test.succeed();
    }

    @GameTestGenerator
    public static Collection<TestFunction> companionOrdersAndRefunds() {
        var tests = new ArrayList<TestFunction>();
        if (ModList.get().isLoaded("ame_addon_tests")) {
            tests.add(new TestFunction("pattern_processors", "pattern_processor.companion_recipe_matrix",
                    "astral_mekanism_patterns:empty", 240, 0L, true, CompanionPatternRecipes::checkAll));
        }
        if (Kind.SQUEEZER.isAvailable()) {
            tests.add(new TestFunction("pattern_processors", "pattern_processor.squeezer_incomplete",
                    "astral_mekanism_patterns:empty", 80, 0L, true, CompanionPatternGameTests::rejectIncompleteOutputs));
            tests.add(new TestFunction("pattern_processors", "pattern_processor.squeezer_shared_cell",
                    "astral_mekanism_patterns:empty", 160, 0L, true, CompanionPatternGameTests::sharedItemCell));
            tests.add(order(Kind.SQUEEZER, "_fluid", 2, List.of(item("minecraft:wet_sponge", 2)),
                    List.of(item("minecraft:sponge", 2), fluid("minecraft:water", 100))));
            tests.add(order(Kind.SQUEEZER, "_merged_half", 2, List.of(item("minecraft:sugar_cane", 2)),
                    List.of(item("minecraft:sugar", 10))));
            tests.add(order(Kind.SQUEEZER, "_three_quarters", 4, List.of(item("minecraft:honey_bottle", 4)),
                    List.of(item("minecraft:sugar", 23))));
            tests.add(order(Kind.SQUEEZER, "_byproduct", 4, List.of(item("minecraft:cobblestone", 4)),
                    List.of(item("minecraft:gravel", 4), item("minecraft:flint", 2))));
            tests.add(order(Kind.DRYING_BASIN, "_mixed", 2,
                    List.of(fluid("minecraft:water", 500), item("minecraft:blue_terracotta", 2)),
                    List.of(item("minecraft:terracotta", 2))));
            tests.add(order(Kind.DRYING_BASIN, "_solid", 1, List.of(item("minecraft:kelp", 1)),
                    List.of(item("minecraft:dried_kelp", 1))));
            tests.add(order(Kind.DRYING_BASIN, "_liquid", 1, List.of(fluid("integrateddynamics:menril_resin", 1_000)),
                    List.of(item("integrateddynamics:crystalized_menril_block", 1))));
        }
        if (Kind.MOLECULAR_METAMORPHER.isAvailable()) {
            tests.add(new TestFunction("pattern_processors", "pattern_processor.metamorpher_exhausted_focus",
                    "astral_mekanism_patterns:empty", 80, 0L, true, CompanionPatternGameTests::rejectExcessiveFocusWear));
            tests.add(new TestFunction("pattern_processors", "pattern_processor.metamorpher_mending",
                    "astral_mekanism_patterns:empty", 300, 0L, true, CompanionPatternGameTests::mendingFocus));
            tests.add(new TestFunction("pattern_processors", "pattern_processor.metamorpher_unbreaking",
                    "astral_mekanism_patterns:empty", 160, 0L, true, CompanionPatternGameTests::unbreakingFocus));
            var kind = Kind.MOLECULAR_METAMORPHER;
            tests.add(order(kind, "_alloy", 0,
                    List.of(item("cognition:cognitive_flux", 4), cognitium(640), item("minecraft:copper_ingot", 2)),
                    List.of(item("cognition:cognitive_alloy", 2))));
            var focus = cell(FOCUS);
            focus.setDamageValue(3);
            tests.add(order(kind, "_focus", 0,
                    List.of(item(FOCUS, 1), item("minecraft:cobblestone", 3), cognitium(960)),
                    List.of(item("minecraft:gravel", 3)), GenericStack.fromItemStack(focus)));
            focus.setDamageValue(focus.getMaxDamage() - 1);
            tests.add(order(kind, "_last_use", 0,
                    List.of(item("minecraft:cobblestone", 1), GenericStack.fromItemStack(focus), cognitium(320)),
                    List.of(item("minecraft:gravel", 1))));
            var reusable = cell(FOCUS);
            reusable.set(DataComponents.UNBREAKABLE, new Unbreakable(true));
            tests.add(order(kind, "_unbreakable", 0,
                    List.of(item("minecraft:cobblestone", 2), GenericStack.fromItemStack(reusable), cognitium(640)),
                    List.of(item("minecraft:gravel", 2)), GenericStack.fromItemStack(reusable)));
            if (ModList.get().isLoaded("ame_addon_tests")) {
                tests.add(order(kind, "_containers", 0, List.of(item("minecraft:water_bucket", 2),
                        item("minecraft:milk_bucket", 2), cognitium(40), item("minecraft:honey_bottle", 4)),
                        List.of(item("minecraft:sugar", 6)), item("minecraft:bucket", 4), item("minecraft:glass_bottle", 4)));
            }
        }
        if (Kind.VALINE_REACTOR.isAvailable()) {
            var energy = new GenericStack(FluxKey.of(EnergyType.FE), operationEnergy(961_573_468L, 1));
            tests.add(order(Kind.VALINE_REACTOR, "_implicit_fe", 0, fuels(), products(), energy));
            tests.add(order(Kind.VALINE_REACTOR, "_declared_fe", 0, fuels().reversed(),
                    List.of(products().getFirst(), products().getLast(), energy)));
            tests.add(new TestFunction("pattern_processors", "pattern_processor.valine_reactor_blocked_fe",
                    "astral_mekanism_patterns:empty", 240, 0L, true, CompanionPatternGameTests::blockedGeneration));
        }
        return tests;
    }

    private static TestFunction order(Kind kind, String suffix, int poweredOperations, List<GenericStack> inputs,
            List<GenericStack> declared, GenericStack... automatic) {
        return new TestFunction("pattern_processors", "pattern_processor." + kind.id + suffix,
                "astral_mekanism_patterns:empty", 300, 0L, true,
                test -> runProcessorOrder(test, PatternMachines.PATTERN_PROCESSORS.get(kind).getBlock(),
                        inputs, declared, List.of(automatic), poweredOperations == 0 ? null :
                                machine -> supplyEnergy(test, machine, operationEnergy(10_000, 1) * poweredOperations)));
    }

    private static GenericStack fluid(String id, long amount) {
        return new GenericStack(fluidKey(id), amount);
    }

    private static GenericStack cognitium(long amount) {
        return fluid("cognition:cognitium_source", amount);
    }

    private static List<GenericStack> fuels() {
        return List.of(chemical("mekanism:fissile_fuel", 100), chemical("mekanism_the_valine:valine3g", 100));
    }

    private static List<GenericStack> products() {
        return List.of(chemical("mekanism:polonium", 500), chemical("mekanism:plutonium", 500));
    }

    private static void rejectIncompleteOutputs(GameTestHelper test) {
        var pos = new BlockPos(2, 1, 2);
        test.setBlock(pos, PatternMachines.PATTERN_PROCESSORS.get(Kind.SQUEEZER).getBlock());
        BEAppliedPatternMachine machine = test.getBlockEntity(pos);
        test.assertTrue(!machine.installPattern(PatternDetailsHelper.encodeProcessingPattern(
                List.of(item("minecraft:sugar_cane", 1)), List.of(item("minecraft:sugar", 5)))),
                "Accepted a fractional bonus roll");
        test.assertTrue(!machine.installPattern(PatternDetailsHelper.encodeProcessingPattern(
                List.of(item("minecraft:wet_sponge", 1)), List.of(item("minecraft:sponge", 1)))),
                "Discarded the output fluid");
        test.assertTrue(machine.installPattern(PatternDetailsHelper.encodeProcessingPattern(
                List.of(item("minecraft:wet_sponge", 1)), List.of(fluid("minecraft:water", 50), item("minecraft:sponge", 1)))),
                "Water should be selectable as the primary output");
        test.succeed();
    }

    private static void sharedItemCell(GameTestHelper test) {
        var pos = new BlockPos(2, 1, 2);
        test.setBlock(pos, PatternMachines.PATTERN_PROCESSORS.get(Kind.SQUEEZER).getBlock());
        test.setBlock(pos.east(), AEBlocks.DRIVE.block());
        test.setBlock(pos.east(2), AEBlocks.CREATIVE_ENERGY_CELL.block());
        BEAppliedPatternMachine machine = test.getBlockEntity(pos);
        DriveBlockEntity drive = test.getBlockEntity(pos.east());
        drive.getInternalInventory().setItemDirect(0, AEItems.ITEM_CELL_1K.stack());
        drive.getInternalInventory().setItemDirect(1, cell("appflux:fe_1k_cell"));
        var input = item("minecraft:cobblestone", 4);
        var gravel = item("minecraft:gravel", 4);
        var flint = item("minecraft:flint", 2);
        var initialGravel = new AtomicLong();
        var source = IActionSource.empty();
        var registries = test.getLevel().registryAccess();
        test.startSequence()
                .thenWaitUntil(() -> test.assertTrue(machine.getMainNode().isActive(), "No ME grid"))
                .thenExecute(() -> {
                    var storage = machine.getMeStorage();
                    test.assertValueEqual(storage.insert(flint.what(), 1, Actionable.MODULATE, source), 1L, "Seed flint");
                    long room = storage.insert(gravel.what(), Long.MAX_VALUE, Actionable.SIMULATE, source);
                    test.assertTrue(room > 5, "No space for the fixture");
                    initialGravel.set(storage.insert(gravel.what(), room - 5, Actionable.MODULATE, source));
                    test.assertValueEqual(storage.insert(flint.what(), 6, Actionable.SIMULATE, source), 5L,
                            "Both products must share five spaces");
                    supplyEnergy(test, machine, 4 * operationEnergy(10_000, 1));
                    test.assertTrue(machine.installPattern(PatternDetailsHelper.encodeProcessingPattern(
                            List.of(input), List.of(gravel, flint))), "Rejected gravel and flint");
                    var counters = new KeyCounter();
                    counters.add(input.what(), input.amount());
                    test.assertTrue(machine.pushPattern(machine.getAvailablePatterns().getFirst(), new KeyCounter[]{counters}),
                            "Failed to dispatch the batch");
                })
                .thenWaitUntil(() -> assertStored(test, machine, machine.feKey, 0))
                .thenExecute(() -> {
                    var saved = machine.saveWithoutMetadata(registries);
                    var pending = saved.getList("pending_craft", Tag.TAG_COMPOUND);
                    test.assertValueEqual(pending.size(), 1, "One partial delivery");
                    var buffered = pending.getCompound(0).getList("to_return", Tag.TAG_COMPOUND);
                    test.assertValueEqual(buffered.size(), 1, "One product pending");
                    test.assertValueEqual(GenericStack.readTag(registries, buffered.getCompound(0)).amount(), 1L,
                            "Only the last item should be waiting");
                    machine.loadWithComponents(saved, registries);
                    test.assertValueEqual(machine.cancelPendingCrafts().batches(), 0, "Refunded processed cobblestone");
                    test.assertValueEqual(machine.getMeStorage().extract(gravel.what(), 1, Actionable.MODULATE, source),
                            1L, "Free space for the last item");
                })
                .thenWaitUntil(() -> {
                    assertStored(test, machine, gravel.what(), initialGravel.get() + 3);
                    assertStored(test, machine, flint.what(), 3);
                    assertStored(test, machine, machine.feKey, 0);
                    test.assertTrue(!machine.saveWithoutMetadata(registries).contains("pending_craft"), "Stale return");
                })
                .thenSucceed();
    }

    private static void rejectExcessiveFocusWear(GameTestHelper test) {
        var pos = new BlockPos(2, 1, 2);
        test.setBlock(pos, PatternMachines.PATTERN_PROCESSORS.get(Kind.MOLECULAR_METAMORPHER).getBlock());
        BEAppliedPatternMachine machine = test.getBlockEntity(pos);
        var focus = cell(FOCUS);
        focus.setDamageValue(focus.getMaxDamage() - 1);
        var inputs = List.of(GenericStack.fromItemStack(focus), item("minecraft:cobblestone", 2), cognitium(640));
        test.assertTrue(!machine.installPattern(PatternDetailsHelper.encodeProcessingPattern(
                inputs, List.of(item("minecraft:gravel", 2)))), "The focus only has one use left");
        test.assertTrue(!machine.installPattern(PatternDetailsHelper.encodeProcessingPattern(
                List.of(item(FOCUS, 1), item("minecraft:cobblestone", 1), cognitium(320)),
                List.of(item("minecraft:gravel", 1), item(FOCUS, 1)))), "Accepted a return with no wear");
        test.succeed();
    }

    private static void mendingFocus(GameTestHelper test) {
        var focus = cell(FOCUS);
        focus.setDamageValue(focus.getMaxDamage() - 1);
        focus.enchant(test.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.MENDING), 1);
        var tool = GenericStack.fromItemStack(focus);
        runProcessorOrder(test, PatternMachines.PATTERN_PROCESSORS.get(Kind.MOLECULAR_METAMORPHER).getBlock(),
                List.of(tool, item("minecraft:cobblestone", 3), cognitium(960)),
                List.of(item("minecraft:gravel", 3)), List.of(tool), null);
    }

    private static void unbreakingFocus(GameTestHelper test) {
        var pos = new BlockPos(2, 1, 2);
        test.setBlock(pos, PatternMachines.PATTERN_PROCESSORS.get(Kind.MOLECULAR_METAMORPHER).getBlock());
        test.setBlock(pos.east(), AEBlocks.DRIVE.block());
        test.setBlock(pos.east(2), AEBlocks.CREATIVE_ENERGY_CELL.block());
        BEAppliedPatternMachine machine = test.getBlockEntity(pos);
        DriveBlockEntity drive = test.getBlockEntity(pos.east());
        var registries = test.getLevel().registryAccess();
        var focus = cell(FOCUS);
        focus.enchant(registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.UNBREAKING), 3);
        var inputs = List.of(GenericStack.fromItemStack(focus), item("minecraft:cobblestone", 3), cognitium(960));
        var gravel = item("minecraft:gravel", 3);
        var expected = new AtomicReference<GenericStack>();
        test.startSequence()
                .thenWaitUntil(() -> test.assertTrue(machine.getMainNode().isActive(), "No ME grid"))
                .thenExecute(() -> {
                    var worn = focus.copy();
                    worn.setDamageValue(3);
                    test.assertTrue(!machine.installPattern(PatternDetailsHelper.encodeProcessingPattern(
                            inputs, List.of(gravel, GenericStack.fromItemStack(worn)))), "Promised an uncertain focus");
                    test.assertTrue(machine.installPattern(PatternDetailsHelper.encodeProcessingPattern(
                            inputs, List.of(gravel))), "Rejected an automatic focus return");
                    var counters = new KeyCounter();
                    inputs.forEach(stack -> counters.add(stack.what(), stack.amount()));
                    test.assertTrue(machine.pushPattern(machine.getAvailablePatterns().getFirst(), new KeyCounter[]{counters}),
                            "Failed to dispatch the focus");
                    var saved = machine.saveWithoutMetadata(registries);
                    var products = saved.getList("pending_craft", Tag.TAG_COMPOUND).getCompound(0)
                            .getList("outputs_per_operation", Tag.TAG_COMPOUND);
                    test.assertValueEqual(products.size(), 2, "Expected gravel and one focus");
                    expected.set(GenericStack.readTag(registries, products.getCompound(1)));
                    machine.loadWithComponents(saved, registries);
                })
                .thenWaitUntil(() -> test.assertTrue(machine.getActive(), "Did not process the focus"))
                .thenExecute(() -> {
                    machine.loadWithComponents(machine.saveWithoutMetadata(registries), registries);
                    drive.getInternalInventory().setItemDirect(0, AEItems.ITEM_CELL_1K.stack());
                })
                .thenWaitUntil(() -> {
                    assertStored(test, machine, gravel.what(), 3);
                    var tool = expected.get();
                    test.assertValueEqual(tool.amount(), 1L, "Returned focus count");
                    var stack = ((AEItemKey) tool.what()).toStack();
                    test.assertTrue(stack.getDamageValue() <= 3, "Excessive focus wear");
                    var copy = focus.copy();
                    copy.setDamageValue(stack.getDamageValue());
                    test.assertTrue(ItemStack.matches(stack, copy), "Lost focus components");
                    assertStored(test, machine, tool.what(), 1);
                })
                .thenSucceed();
    }

    private static void blockedGeneration(GameTestHelper test) {
        var pos = new BlockPos(2, 1, 2);
        test.setBlock(pos, PatternMachines.PATTERN_PROCESSORS.get(Kind.VALINE_REACTOR).getBlock());
        test.setBlock(pos.east(), AEBlocks.DRIVE.block());
        test.setBlock(pos.east(2), AEBlocks.CREATIVE_ENERGY_CELL.block());
        BEAppliedPatternMachine machine = test.getBlockEntity(pos);
        DriveBlockEntity drive = test.getBlockEntity(pos.east());
        var cells = drive.getInternalInventory();
        var registries = test.getLevel().registryAccess();
        var recipe = PatternDetailsHelper.encodeProcessingPattern(fuels(), products());
        test.startSequence()
                .thenWaitUntil(() -> test.assertTrue(machine.getMainNode().isActive(), "No ME grid"))
                .thenExecute(() -> {
                    test.assertTrue(!machine.installPattern(PatternDetailsHelper.encodeProcessingPattern(
                            fuels(), List.of(products().getFirst()))), "Reactor discarded a chemical output");
                    var excessive = new ArrayList<>(products());
                    excessive.add(new GenericStack(machine.feKey, operationEnergy(961_573_468L, 1) + 1));
                    test.assertTrue(!machine.installPattern(PatternDetailsHelper.encodeProcessingPattern(fuels(), excessive)),
                            "Reactor promised extra FE");
                    test.assertTrue(machine.installPattern(recipe), "Reactor pattern rejected");
                    var inputs = new KeyCounter();
                    fuels().forEach(input -> inputs.add(input.what(), input.amount()));
                    test.assertTrue(machine.pushPattern(machine.getAvailablePatterns().getFirst(), new KeyCounter[]{inputs}),
                            "Could not start the reactor");
                })
                .thenWaitUntil(() -> test.assertTrue(machine.getActive(), "Reactor did not consume the fuel"))
                .thenExecute(() -> {
                    var saved = machine.saveWithoutMetadata(registries);
                    test.assertValueEqual(saved.getList("pending_craft", Tag.TAG_COMPOUND).size(), 1, "Blocked returns saved");
                    machine.loadWithComponents(saved, registries);
                    test.assertValueEqual(machine.cancelPendingCrafts().batches(), 0, "Spent fuel cannot be refunded");
                    cells.setItemDirect(0, cell("appflux:fe_256m_cell"));
                })
                .thenWaitUntil(() -> assertStored(test, machine, machine.feKey, operationEnergy(961_573_468L, 1)))
                .thenExecute(() -> {
                    machine.loadWithComponents(machine.saveWithoutMetadata(registries), registries);
                    test.assertValueEqual(machine.cancelPendingCrafts().batches(), 0, "Reactor duplicated spent fuel");
                    var drop = Block.getDrops(machine.getBlockState(), test.getLevel(), machine.getBlockPos(), machine).getFirst();
                    test.setBlock(pos, Blocks.AIR);
                    test.setBlock(pos.below(), Blocks.STONE);
                    var support = test.absolutePos(pos.below());
                    var hit = new BlockHitResult(Vec3.atBottomCenterOf(support.above()), Direction.UP, support, false);
                    var context = new BlockPlaceContext(test.getLevel(), null, InteractionHand.MAIN_HAND, drop, hit);
                    test.assertTrue(((BlockItem) drop.getItem()).place(context).consumesAction(), "Could not replace reactor");
                    for (int i = 0; i < products().size(); i++) {
                        var cell = cell("megacells:radioactive_chemical_cell");
                        ((ICellWorkbenchItem) cell.getItem()).getConfigInventory(cell).setStack(0, products().get(i));
                        cells.setItemDirect(1 + i, cell);
                    }
                })
                .thenWaitUntil(() -> {
                    BEAppliedPatternMachine restored = test.getBlockEntity(pos);
                    test.assertTrue(restored.getMainNode().isActive(), "Replacement did not connect");
                    products().forEach(stack -> assertStored(test, restored, stack.what(), stack.amount()));
                    test.assertTrue(restored.saveWithoutMetadata(registries).getList("pending_craft", Tag.TAG_COMPOUND).isEmpty(),
                            "Remaining chemicals not delivered");
                })
                .thenExecute(() -> {
                    BEAppliedPatternMachine restored = test.getBlockEntity(pos);
                    test.assertTrue(ItemStack.matches(restored.removePattern(), recipe), "Reactor drop lost its pattern");
                    assertStored(test, restored, restored.feKey, operationEnergy(961_573_468L, 1));
                })
                .thenSucceed();
    }
}
