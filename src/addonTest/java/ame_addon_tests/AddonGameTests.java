package ame_addon_tests;

import java.util.ArrayList;
import java.util.List;

import ame_cognition.AMECognition;
import ame_dynamics.AMEDynamics;
import ame_the_valine.AMETheValine;
import astral_mekanism.gametest.AllMachineSideConfigurationGameTests;
import astral_mekanism.gametest.MachinePermissionGameTests;
import astral_mekanism.registration.MachineRegistryObject;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@Mod("ame_addon_tests")
@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class AddonGameTests {
    private static List<MachineRegistryObject<?, ?, ?, ?>> machines() {
        var machines = new ArrayList<MachineRegistryObject<?, ?, ?, ?>>();
        machines.addAll(AMEDynamics.MACHINES.getAllMachines());
        machines.addAll(AMECognition.MACHINES.getAllMachines());
        machines.add(AMETheValine.REACTOR);
        return machines;
    }

    @GameTest(template = "empty")
    public static void allAddonMachinePorts(GameTestHelper test) {
        AllMachineSideConfigurationGameTests.verifyMachines(test, machines(), "add-ons");
    }

    @GameTest(template = "empty")
    public static void allAddonMachineControlsRespectOwnership(GameTestHelper test) {
        var machines = machines();
        for (int i = 0; i < machines.size(); i++) {
            var machine = machines.get(i);
            var tile = (TileEntityConfigurableMachine) place(test, machine, i);
            MachinePermissionGameTests.verifyInheritedControls(test, tile,
                    machine == AMETheValine.REACTOR ? TransmissionType.CHEMICAL : TransmissionType.ITEM);
        }
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void allAddonMachinesPlaceAndTick(GameTestHelper test) {
        var machines = machines();
        test.assertTrue(machines.size() == 10, "Missing add-on machines");
        var tiles = new ArrayList<TileEntityMekanism>();
        for (int i = 0; i < machines.size(); i++) {
            tiles.add(place(test, machines.get(i), i));
        }
        test.runAfterDelay(20, () -> {
            for (var tile : tiles) {
                test.assertFalse(tile.isRemoved(), "Machine disappeared " + tile.getBlockState());
                test.assertTrue(tile.getBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE), "Missing pickaxe tag for " + tile);
                var drops = Block.getDrops(tile.getBlockState(), test.getLevel(), tile.getBlockPos(), tile);
                test.assertTrue(drops.size() == 1 && drops.getFirst().is(tile.getBlockState().getBlock().asItem()),
                        "Machine did not drop itself " + tile);
            }
            test.succeed();
        });
    }

    static <T extends TileEntityMekanism> T place(GameTestHelper test, MachineRegistryObject<T, ?, ?, ?> machine, int index) {
        return place(test, machine, index, machine.asItem().getDefaultInstance());
    }

    static <T extends TileEntityMekanism> T place(GameTestHelper test, MachineRegistryObject<T, ?, ?, ?> machine, int index,
            ItemStack stack) {
        BlockPos pos = new BlockPos(1 + 2 * (index % 4), 2, 1 + 2 * (index / 4));
        test.setBlock(pos.below(), Blocks.STONE);
        BlockPos support = test.absolutePos(pos.below());
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(support.above()), Direction.UP, support, false);
        var item = (BlockItem) machine.asItem();
        var context = new BlockPlaceContext(test.getLevel(), null, InteractionHand.MAIN_HAND, stack, hit);
        test.assertTrue(item.place(context).consumesAction(), "Placement refused for " + machine.getId());
        T tile = test.getBlockEntity(pos);
        test.assertTrue(tile != null && tile.getType() == machine.getTile().get(), "Wrong tile for " + machine.getId());
        return tile;
    }
}
