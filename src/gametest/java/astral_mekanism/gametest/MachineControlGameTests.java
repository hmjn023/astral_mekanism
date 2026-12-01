package astral_mekanism.gametest;

import java.util.List;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import astral_mekanism.block.blockentity.appliedmachine.BEAppliedFusionReactor;
import astral_mekanism.block.blockentity.appliedmachine.prefab.BEAbstractAppliedMixingReactor;
import astral_mekanism.enums.AppliedMixingReactorMode;
import astral_mekanism.registries.AMEMachines;
import mekanism.common.network.to_server.PacketGuiInteract.GuiInteraction;
import mekanism.common.tile.interfaces.IRedstoneControl.RedstoneControl;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class MachineControlGameTests {
    private static final BlockPos REACTOR = new BlockPos(2, 1, 2);

    @GameTest(template = "empty")
    public static void appliedMixingReactorsCycleModesBothWaysAndKeepTheirSettings(GameTestHelper test) {
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var registries = test.getLevel().registryAccess();
        var modes = AppliedMixingReactorMode.values();

        for (var block : List.of(AMEMachines.APPLIED_FUSION_REACTOR.getBlock(),
                AMEMachines.APPLIED_NAQUADAH_REACTOR.getBlock())) {
            test.setBlock(REACTOR, block);
            BEAbstractAppliedMixingReactor reactor = test.getBlockEntity(REACTOR);
            test.assertValueEqual(reactor.getMode(), modes[0], "Initial mixing mode");
            for (int i = modes.length - 1; i >= 0; i--) {
                GuiInteraction.PREVIOUS_MODE.consume(reactor, player, 0);
                test.assertValueEqual(reactor.getMode(), modes[i], "Previous mixing mode");
            }
            for (int i = 1; i <= modes.length; i++) {
                GuiInteraction.NEXT_MODE.consume(reactor, player, 0);
                test.assertValueEqual(reactor.getMode(), modes[i % modes.length], "Next mixing mode");
            }

            GuiInteraction.PREVIOUS_MODE.consume(reactor, player, 0);
            reactor.receive(0, 12);
            reactor.receive(0, -1);
            reactor.receive(1, 30);
            test.assertValueEqual(reactor.getEfficiency(), 12L, "Invalid burn-rate changes must be ignored");
            var saved = reactor.saveWithoutMetadata(registries);
            test.setBlock(REACTOR, Blocks.AIR);
            test.setBlock(REACTOR, block);
            BEAbstractAppliedMixingReactor restored = test.getBlockEntity(REACTOR);
            restored.loadWithComponents(saved, registries);
            test.assertValueEqual(restored.getMode(), modes[modes.length - 1], "Reloaded mixing mode");
            test.assertValueEqual(restored.getEfficiency(), 12L, "Reloaded burn rate");

            saved.putLong("mixingRate", -1L);
            restored.loadWithComponents(saved, registries);
            test.assertValueEqual(restored.getEfficiency(), 0L, "Legacy negative burn rate is disabled on load");
        }

        test.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void appliedFusionReactorRespectsRedstoneWhenBurningFuel(GameTestHelper test) {
        BlockPos drivePos = REACTOR.east();
        test.setBlock(REACTOR, AMEMachines.APPLIED_FUSION_REACTOR.getBlock());
        test.setBlock(drivePos, AEBlocks.DRIVE.block());
        test.setBlock(drivePos.east(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        BEAppliedFusionReactor reactor = test.getBlockEntity(REACTOR);
        DriveBlockEntity drive = test.getBlockEntity(drivePos);
        var chemicalCell = BuiltInRegistries.ITEM
                .getOptional(ResourceLocation.fromNamespaceAndPath("appmek", "chemical_storage_cell_1k"))
                .orElseThrow();
        drive.getInternalInventory().setItemDirect(0, chemicalCell.getDefaultInstance());
        var source = IActionSource.empty();
        reactor.setControlType(RedstoneControl.HIGH);

        test.startSequence()
                .thenWaitUntil(() -> test.assertTrue(reactor.getMainNode().isOnline(), "ME grid is still booting"))
                .thenExecute(() -> {
                    var storage = reactor.getMeStorage();
                    test.assertValueEqual(storage.insert(reactor.mixedFuelKey, 8, Actionable.MODULATE, source), 8L,
                            "Provide fusion fuel");
                    test.assertTrue(!reactor.canFunction(), "Fusion reactor is not configured to require redstone");
                    reactor.getHeatCapacitor().setHeat(200_000_000);
                    reactor.receive(0, 2);
                })
                .thenExecuteAfter(5, () -> {
                    var storage = reactor.getMeStorage();
                    test.assertValueEqual(storage.extract(reactor.mixedFuelKey, 8, Actionable.SIMULATE, source), 8L,
                            "Unpowered fusion reactor must retain all fuel");
                    test.setBlock(REACTOR.north(), Blocks.REDSTONE_BLOCK);
                })
                .thenWaitUntil(() -> {
                    var storage = reactor.getMeStorage();
                    test.assertTrue(storage.extract(reactor.mixedFuelKey, 8, Actionable.SIMULATE, source) < 8L,
                            "Fusion reactor did not burn fuel after receiving a redstone signal");
                })
                .thenSucceed();
    }
}
