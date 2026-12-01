package astral_mekanism.gametest;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import astral_mekanism.AMEConstants;
import astral_mekanism.AstralMekanism;
import astral_mekanism.registries.AMEBlocks;
import astral_mekanism.registries.AMEMachines;
import astral_mekanism.registries.AMETileEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;

@GameTestHolder(AMEConstants.MODID)
public final class AllMachinePlacementGameTests {
    private static final int ROW_SIZE = 4;
    private static final int MACHINES_PER_TEST = ROW_SIZE * ROW_SIZE;
    private static final int IDLE_TICKS = 20;

    @GameTestGenerator
    public static Collection<TestFunction> everyRegisteredMachinePlacesAndTicks() {
        var machines = new ArrayList<Machine>();
        for (var machine : AMEMachines.MACHINES.getAllMachines()) {
            machines.add(new Machine(machine.getId(), (BlockItem) machine.asItem(), machine.getTile().get()));
        }
        machines.add(new Machine(AMEBlocks.ASTRAL_UNIVERSAL_CABLE.getId(), AMEBlocks.ASTRAL_UNIVERSAL_CABLE.asItem(),
                AMETileEntityTypes.ASTRAL_UNIVERSAL_CABLE.get()));

        var tests = new ArrayList<TestFunction>();
        for (int start = 0; start < machines.size(); start += MACHINES_PER_TEST) {
            int testNumber = start / MACHINES_PER_TEST + 1;
            var group = List.copyOf(machines.subList(start, Math.min(start + MACHINES_PER_TEST, machines.size())));
            tests.add(new TestFunction("machine_placement", "allmachineplacementgametests.place_" + testNumber,
                    AMEConstants.MODID + ":empty", IDLE_TICKS + 10, 0L, true, test -> placeAndTick(test, group)));
        }
        AstralMekanism.LOGGER.info("Queued placement and idle-tick tests for {} registered machines and one cable",
                machines.size() - 1);
        return tests;
    }

    private static void placeAndTick(GameTestHelper test, List<Machine> machines) {
        for (int index = 0; index < machines.size(); index++) {
            Machine machine = machines.get(index);
            BlockPos pos = station(index);
            BlockPos support = test.absolutePos(pos.below());
            test.setBlock(pos.below(), Blocks.STONE);
            var hit = new BlockHitResult(Vec3.atBottomCenterOf(support.above()), Direction.UP, support, false);
            // GameTestServer has no player profile cache for Mekanism's owner attribution.
            var context = new BlockPlaceContext(test.getLevel(), null, InteractionHand.MAIN_HAND,
                    machine.item().getDefaultInstance(), hit);
            try {
                test.assertTrue(machine.item().place(context).consumesAction(), "Placement refused for " + machine.id());
            } catch (RuntimeException exception) {
                throw new IllegalStateException("Block-item placement failed for " + machine.id(), exception);
            }
            assertPlaced(test, pos, machine);
        }
        test.runAfterDelay(IDLE_TICKS, () -> {
            for (int index = 0; index < machines.size(); index++) {
                assertPlaced(test, station(index), machines.get(index));
            }
            test.succeed();
        });
    }

    private static BlockPos station(int index) {
        return new BlockPos(1 + 2 * (index % ROW_SIZE), 2, 1 + 2 * (index / ROW_SIZE));
    }

    private static void assertPlaced(GameTestHelper test, BlockPos pos, Machine machine) {
        test.assertTrue(test.getBlockState(pos).is(machine.item().getBlock()), "Placed block is missing: " + machine.id());
        var tile = test.getBlockEntity(pos);
        test.assertTrue(tile != null && tile.getType() == machine.tile() && !tile.isRemoved(),
                "Live block entity is missing or has the wrong type: " + machine.id());
    }

    private record Machine(ResourceLocation id, BlockItem item, BlockEntityType<?> tile) {
    }
}
