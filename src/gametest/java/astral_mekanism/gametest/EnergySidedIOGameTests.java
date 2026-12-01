package astral_mekanism.gametest;

import astral_mekanism.block.blockentity.enchantedmachine.electric.BEEnchantedCrusher;
import astral_mekanism.block.blockentity.generator.AstralMekGeneratorTier;
import astral_mekanism.block.blockentity.generator.BEGasBurningGenerator;
import astral_mekanism.registries.AMEBlocks;
import astral_mekanism.registries.AMEMachines;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.RelativeSide;
import mekanism.common.lib.transmitter.ConnectionType;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.transmitter.TileEntityUniversalCable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class EnergySidedIOGameTests {
    private static final BlockPos GENERATOR = new BlockPos(2, 1, 4);
    private static final BlockPos CABLE = GENERATOR.east();

    @GameTest(template = "empty")
    public static void crusherExposesEnergyInputOnlyOnItsConfiguredFace(GameTestHelper test) {
        BEEnchantedCrusher crusher = placeCrusher(test, GENERATOR);
        crusher.setFacing(Direction.EAST);
        energyPort(crusher.getConfig(), RelativeSide.FRONT, DataType.INPUT);
        assertEnergyInput(test, crusher, Direction.EAST);
        energyPort(crusher.getConfig(), RelativeSide.BACK, DataType.INPUT);
        assertEnergyInput(test, crusher, Direction.WEST);
        test.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void generatorEjectsThroughMixedCablesToConfiguredInput(GameTestHelper test) {
        BEGasBurningGenerator generator = placeGenerator(test);
        generator.setFacing(Direction.SOUTH);
        energyPort(generator.getConfig(), RelativeSide.FRONT, DataType.OUTPUT);
        TileEntityUniversalCable astral = placeAstralCable(test);
        test.setBlock(CABLE.east(), MekanismBlocks.BASIC_UNIVERSAL_CABLE.get());
        TileEntityUniversalCable basic = test.getBlockEntity(CABLE.east());
        BEEnchantedCrusher crusher = placeCrusher(test, CABLE.east(2));
        crusher.setFacing(Direction.WEST);
        energyPort(crusher.getConfig(), RelativeSide.BACK, DataType.INPUT);
        BEEnchantedCrusher decoy = placeCrusher(test, GENERATOR.north());
        addSandstone(test, crusher);
        long generated = fuel(test, generator, crusher);

        test.startSequence()
                .thenWaitUntil(() -> {
                    var network = astral.getTransmitter().getTransmitterNetwork();
                    test.assertTrue(network != null && network == basic.getTransmitter().getTransmitterNetwork(),
                            "Astral and basic cables did not join one network");
                    test.assertValueEqual(network.getCapacity(), Long.MAX_VALUE, "Mixed cable network capacity");
                    test.assertValueEqual(generator.getEnergyContainer().getEnergy(), generated, "Generated energy");
                })
                .thenExecuteAfter(5, () -> {
                    test.assertValueEqual(astral.getTransmitter().getTransmitterNetwork().getBuffer(), 0L,
                            "Cable should not receive from the generator's disabled side");
                    test.assertValueEqual(decoy.getEnergyContainer().getEnergy(), 0L, "Disabled generator side");
                    energyPort(generator.getConfig(), RelativeSide.fromDirections(generator.getDirection(), Direction.EAST),
                            DataType.OUTPUT);
                })
                .thenWaitUntil(() -> {
                    test.assertValueEqual(astral.getTransmitter().getTransmitterNetwork().getBuffer(), generated,
                            "Generator automatically ejected all power into the cable");
                    test.assertValueEqual(crusher.getEnergyContainer().getEnergy(), 0L,
                            "Energy did not enter the crusher through its disabled face");
                    test.assertTrue(crusher.getInventorySlots(null).get(1).isEmpty(), "Unpowered crusher produced sand");
                })
                .thenExecute(() -> energyPort(crusher.getConfig(), RelativeSide.FRONT, DataType.INPUT))
                .thenWaitUntil(() -> assertSand(test, crusher))
                .thenExecute(() -> test.assertValueEqual(decoy.getEnergyContainer().getEnergy(), 0L,
                        "An unconfigured generator side received energy"))
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void astralCablePullsPowerWhenGeneratorAutoEjectIsOff(GameTestHelper test) {
        BEGasBurningGenerator generator = placeGenerator(test);
        energyPort(generator.getConfig(), RelativeSide.fromDirections(generator.getDirection(), Direction.EAST),
                DataType.OUTPUT);
        generator.getConfig().getConfig(TransmissionType.ENERGY).setEjecting(false);
        TileEntityUniversalCable cable = placeAstralCable(test);
        BEEnchantedCrusher crusher = placeCrusher(test, CABLE.east());
        energyPort(crusher.getConfig(), RelativeSide.fromDirections(crusher.getDirection(), Direction.WEST),
                DataType.INPUT);
        addSandstone(test, crusher);
        long generated = fuel(test, generator, crusher);

        test.startSequence()
                .thenWaitUntil(() -> {
                    test.assertTrue(cable.getTransmitter().hasTransmitterNetwork(), "Cable network did not start");
                    test.assertValueEqual(generator.getEnergyContainer().getEnergy(), generated, "Generated energy");
                })
                .thenExecuteAfter(5, () -> {
                    var transmitter = cable.getTransmitter();
                    test.assertValueEqual(transmitter.getTransmitterNetwork().getBuffer(), 0L,
                            "Cable received energy with auto-eject disabled");
                    test.assertValueEqual(crusher.getEnergyContainer().getEnergy(), 0L, "Unexpected automatic energy push");
                    transmitter.setConnectionTypeRaw(Direction.WEST, ConnectionType.PULL);
                    transmitter.onModeChange(Direction.WEST);
                })
                .thenWaitUntil(() -> {
                    assertSand(test, crusher);
                    test.assertValueEqual(generator.getEnergyContainer().getEnergy(), 0L,
                            "Cable did not empty the small generator buffer");
                })
                .thenSucceed();
    }

    private static void assertEnergyInput(GameTestHelper test, BEEnchantedCrusher crusher, Direction input) {
        long before = crusher.getEnergyContainer().getEnergy();
        for (Direction facing : Direction.values()) {
            var port = test.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, crusher.getBlockPos(), facing);
            if (facing == input) {
                test.assertTrue(port != null && port.receiveEnergy(400, false) > 0,
                        "Configured energy socket did not receive on " + facing);
                test.assertValueEqual(port.extractEnergy(400, true), 0, "Input permitted extraction");
            } else {
                test.assertTrue(port == null || port.receiveEnergy(400, false) == 0,
                        "Disabled energy socket received on " + facing);
            }
        }
        test.assertTrue(crusher.getEnergyContainer().getEnergy() > before, "Accepting FE did not charge the crusher");
    }

    private static void energyPort(TileComponentConfig component, RelativeSide enabled, DataType type) {
        var config = component.getConfig(TransmissionType.ENERGY);
        for (var side : RelativeSide.values()) {
            if (config.setDataType(side == enabled ? type : DataType.NONE, side)) {
                component.sideChanged(TransmissionType.ENERGY, side);
            }
        }
    }

    private static BEGasBurningGenerator placeGenerator(GameTestHelper test) {
        test.setBlock(GENERATOR, AMEMachines.GAS_BURNING_GENERATORS.get(AstralMekGeneratorTier.COSMIC).getBlock());
        return test.getBlockEntity(GENERATOR);
    }

    private static BEEnchantedCrusher placeCrusher(GameTestHelper test, BlockPos pos) {
        test.setBlock(pos, AMEMachines.ENCHANTED_CRUSHER.getBlock());
        return test.getBlockEntity(pos);
    }

    private static TileEntityUniversalCable placeAstralCable(GameTestHelper test) {
        test.setBlock(CABLE, AMEBlocks.ASTRAL_UNIVERSAL_CABLE.get());
        return test.getBlockEntity(CABLE);
    }

    private static long fuel(GameTestHelper test, BEGasBurningGenerator generator, BEEnchantedCrusher crusher) {
        long energyPerUnit = BEGasBurningGenerator.getFuelEnergyDensity(MekanismChemicals.HYDROGEN.asStack(1));
        test.assertTrue(energyPerUnit > 0, "Hydrogen lacks a fuel value");
        long requiredEnergy = crusher.getEnergyContainer().getEnergyPerTick();
        var hydrogen = MekanismChemicals.HYDROGEN.asStack(requiredEnergy / energyPerUnit + 1);
        test.assertTrue(hydrogen.getAmount() <= generator.getEnergyContainer().getMaxEnergy() / energyPerUnit,
                "Generator cannot buffer one crusher operation of " + requiredEnergy + " J");
        test.assertTrue(generator.getFuelTank().insert(hydrogen, Action.EXECUTE, AutomationType.MANUAL).isEmpty(),
                "Generator refused hydrogen");
        return hydrogen.getAmount() * energyPerUnit;
    }

    private static void addSandstone(GameTestHelper test, BEEnchantedCrusher crusher) {
        var sandstone = new ItemStack(Items.SANDSTONE);
        test.assertTrue(crusher.getInventorySlots(null).getFirst().insertItem(sandstone, Action.EXECUTE,
                AutomationType.MANUAL).isEmpty(), "Crusher rejected sandstone");
    }

    private static void assertSand(GameTestHelper test, BEEnchantedCrusher crusher) {
        var output = crusher.getInventorySlots(null).get(1).getStack();
        test.assertTrue(ItemStack.matches(output, new ItemStack(Items.SAND, 2)),
                "Crusher produced " + output + " from transferred energy: stored="
                        + crusher.getEnergyContainer().getEnergy() + ", cost=" + crusher.getEnergyContainer().getEnergyPerTick());
        test.assertTrue(crusher.getInventorySlots(null).getFirst().isEmpty(), "Crusher retained sandstone after operation");
    }
}
