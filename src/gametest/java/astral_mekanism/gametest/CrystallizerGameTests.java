package astral_mekanism.gametest;

import astral_mekanism.block.blockentity.enchantedmachine.BEEnchantedCrystallizer;
import astral_mekanism.registries.AMEInfuseTypes;
import astral_mekanism.registries.AMEItems;
import astral_mekanism.registries.AMEMachines;
import mekanism.api.Action;
import mekanism.api.RelativeSide;
import mekanism.common.registries.MekanismChemicals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class CrystallizerGameTests {
    private static final BlockPos MACHINE = new BlockPos(2, 1, 2);

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void unupgradedCrystallizerMakesXpCrystal(GameTestHelper test) {
        test.setBlock(MACHINE, AMEMachines.ENCHANTED_CRYSTALLIZER.getBlock());
        BEEnchantedCrystallizer crystallizer = test.getBlockEntity(MACHINE);
        BlockPos position = test.absolutePos(MACHINE);
        var level = test.getLevel();
        var chemicals = level.getCapability(mekanism.common.capabilities.Capabilities.CHEMICAL.block(), position,
                Direction.UP);
        test.assertTrue(chemicals != null, "Enchanted Crystallizer has no chemical input");
        test.assertTrue(chemicals.insertChemical(0, AMEInfuseTypes.XP.asStack(128_000), Action.EXECUTE).isEmpty(),
                "The unupgraded Enchanted Crystallizer did not accept all XP for one crystal");
        test.assertValueEqual(chemicals.getChemicalTankCapacity(0), 5_000_000L, "Legacy infusion capacity");

        var energy = level.getCapability(Capabilities.EnergyStorage.BLOCK, position, Direction.DOWN);
        test.assertTrue(energy != null && energy.receiveEnergy(Integer.MAX_VALUE, false) > 0,
                "Enchanted Crystallizer did not accept Forge Energy");
        long chargedEnergy = crystallizer.getEnergyContainer().getEnergy();
        Direction outputSide = RelativeSide.RIGHT.getDirection(crystallizer.getDirection());
        var output = level.getCapability(Capabilities.ItemHandler.BLOCK, position, outputSide);
        test.assertTrue(output != null, "Enchanted Crystallizer has no item output");

        test.succeedWhen(() -> {
            var crystal = output.extractItem(0, 64, true);
            test.assertTrue(crystal.is(AMEItems.XP_CRYSTAL.get()) && crystal.getCount() == 1,
                    "The recipe did not produce exactly one XP Crystal");
            test.assertTrue(chemicals.getChemicalInTank(0).isEmpty(), "The recipe did not consume all 128,000 mB XP");
            test.assertTrue(crystallizer.getEnergyContainer().getEnergy() < chargedEnergy,
                    "The recipe did not consume energy");
        });
    }

    @GameTest(template = "empty")
    public static void crystallizerRetainsOrdinaryChemicalCapacity(GameTestHelper test) {
        test.setBlock(MACHINE, AMEMachines.ENCHANTED_CRYSTALLIZER.getBlock());
        var chemicals = test.getLevel().getCapability(mekanism.common.capabilities.Capabilities.CHEMICAL.block(),
                test.absolutePos(MACHINE), Direction.UP);
        test.assertTrue(chemicals != null, "Enchanted Crystallizer has no chemical input");
        var brine = MekanismChemicals.BRINE.asStack(8_000);
        test.assertValueEqual(chemicals.insertChemical(0, brine, Action.SIMULATE).getAmount(), 3_000L,
                "Simulated brine insertion remainder");
        test.assertTrue(chemicals.getChemicalInTank(0).isEmpty(), "A simulated insertion changed the tank");
        test.assertValueEqual(chemicals.insertChemical(0, brine, Action.EXECUTE).getAmount(), 3_000L,
                "Actual brine insertion remainder");
        test.assertValueEqual(chemicals.getChemicalInTank(0).getAmount(), 5_000L, "Stored brine");
        test.assertValueEqual(chemicals.getChemicalTankCapacity(0), 5_000L, "Ordinary chemical capacity");
        test.succeed();
    }
}
