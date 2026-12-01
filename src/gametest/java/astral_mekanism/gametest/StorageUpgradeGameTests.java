package astral_mekanism.gametest;

import java.util.List;

import astral_mekanism.block.blockentity.astralmachine.BEAstralEnergizedSmelter;
import astral_mekanism.block.blockentity.normalmachine.BEInterstellarAntineutronicMatterReconstructionApparatus;
import astral_mekanism.block.blockentity.other.BEUpgradeExtractor;
import astral_mekanism.block.blockentity.storage.BEUniversalStorage;
import astral_mekanism.enums.AMEUpgrade;
import astral_mekanism.registries.AMEInfuseTypes;
import astral_mekanism.registries.AMEItems;
import astral_mekanism.registries.AMEMachines;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.common.content.miner.MinerItemStackFilter;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.registries.MekanismDataComponents;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.machine.TileEntityDigitalMiner;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class StorageUpgradeGameTests {
    private static final BlockPos FIRST_MACHINE = new BlockPos(2, 1, 2);
    private static final BlockPos SECOND_MACHINE = new BlockPos(5, 1, 2);

    private StorageUpgradeGameTests() {
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void capacityUpgradesAcceptAndPersistLargeContents(GameTestHelper test) {
        var block = AMEMachines.UNIVERSAL_STORAGE.getBlock();
        test.setBlock(FIRST_MACHINE, block);
        BEUniversalStorage storage = test.getBlockEntity(FIRST_MACHINE);
        var water = new FluidStack(Fluids.WATER, 1_000_000);
        var oxygen = MekanismChemicals.OXYGEN.asStack(3_000_000_000L);
        test.assertTrue(!storage.getFluidTank(0).insert(water, Action.SIMULATE, AutomationType.MANUAL).isEmpty(),
                "An unupgraded fluid tank accepted the entire test payload");
        test.assertTrue(!storage.getChemicalTank(0).insert(oxygen, Action.SIMULATE, AutomationType.MANUAL).isEmpty(),
                "An unupgraded chemical tank accepted the entire test payload");

        int standardMax = AMEUpgrade.TANK_CAPACITY.getValue().getMax();
        int advancedMax = AMEUpgrade.ADVANCED_TANK_CAPACITY.getValue().getMax();
        queueUpgrade(test, storage, new ItemStack(AMEItems.TANK_CAPACITY_UPGRADE.get(), standardMax));
        test.startSequence()
                .thenWaitUntil(() -> assertInstalled(test, storage, AMEUpgrade.TANK_CAPACITY, standardMax))
                .thenExecute(() -> {
                    test.assertTrue(storage.getFluidTank(0).getCapacity() > water.getAmount(),
                            "Tank Capacity Upgrade did not enlarge the fluid tank");
                    queueUpgrade(test, storage,
                            new ItemStack(AMEItems.ADVANCED_TANK_CAPACITY_UPGRADE.get(), advancedMax));
                })
                .thenWaitUntil(() -> assertInstalled(test, storage, AMEUpgrade.ADVANCED_TANK_CAPACITY, advancedMax))
                .thenExecute(() -> {
                    test.assertValueEqual(storage.getFluidTank(0).getCapacity(), Integer.MAX_VALUE,
                            "Maximum upgraded fluid capacity");
                    test.assertValueEqual(storage.getChemicalTank(0).getCapacity(), Long.MAX_VALUE,
                            "Maximum upgraded chemical capacity");
                    test.assertTrue(storage.getFluidTank(0).insert(water, Action.EXECUTE, AutomationType.MANUAL).isEmpty(),
                            "Upgraded fluid tank did not accept the full payload");
                    test.assertTrue(storage.getChemicalTank(0)
                            .insert(oxygen, Action.EXECUTE, AutomationType.MANUAL).isEmpty(),
                            "Upgraded chemical tank did not accept the full payload");
                    var registries = test.getLevel().registryAccess();
                    var saved = storage.saveWithoutMetadata(registries);
                    test.setBlock(FIRST_MACHINE, Blocks.AIR);
                    test.setBlock(FIRST_MACHINE, block);
                    BEUniversalStorage reloaded = test.getBlockEntity(FIRST_MACHINE);
                    reloaded.loadWithComponents(saved, registries);
                    assertInstalled(test, reloaded, AMEUpgrade.TANK_CAPACITY, standardMax);
                    assertInstalled(test, reloaded, AMEUpgrade.ADVANCED_TANK_CAPACITY, advancedMax);
                    test.assertValueEqual(reloaded.getFluidTank(0).getFluidAmount(), water.getAmount(),
                            "Reloaded fluid amount");
                    test.assertValueEqual(reloaded.getChemicalTank(0).getStored(), oxygen.getAmount(),
                            "Reloaded chemical amount");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void upgradeExtractorReturnsInstalledUpgradesAndMachine(GameTestHelper test) {
        var storageBlock = AMEMachines.UNIVERSAL_STORAGE.getBlock();
        test.setBlock(FIRST_MACHINE, storageBlock);
        test.setBlock(SECOND_MACHINE, AMEMachines.UPGRADE_EXTRACTOR.getBlock());
        BEUniversalStorage storage = test.getBlockEntity(FIRST_MACHINE);
        BEUpgradeExtractor extractor = test.getBlockEntity(SECOND_MACHINE);
        var extractorSlots = extractor.getInventorySlots(null);
        var machineInput = extractorSlots.get(0);
        var machineOutput = extractorSlots.get(1);
        var upgradeOutput = extractorSlots.get(2);
        var name = Component.literal("Upgraded storage");
        storage.setCustomName(name);
        queueUpgrade(test, storage, new ItemStack(AMEItems.TANK_CAPACITY_UPGRADE.get(), 2));
        test.startSequence()
                .thenWaitUntil(() -> assertInstalled(test, storage, AMEUpgrade.TANK_CAPACITY, 2))
                .thenExecute(() -> queueUpgrade(test, storage,
                        new ItemStack(AMEItems.ADVANCED_TANK_CAPACITY_UPGRADE.get())))
                .thenWaitUntil(() -> assertInstalled(test, storage, AMEUpgrade.ADVANCED_TANK_CAPACITY, 1))
                .thenExecute(() -> {
                    var drops = Block.getDrops(storage.getBlockState(), test.getLevel(), storage.getBlockPos(), storage);
                    var machine = drops.stream().filter(stack -> stack.is(storageBlock.asItem())).findFirst()
                            .orElse(ItemStack.EMPTY);
                    test.assertTrue(!machine.isEmpty(), "The upgraded Universal Storage did not drop itself");
                    var upgrades = machine.get(MekanismDataComponents.UPGRADES);
                    test.assertTrue(upgrades != null, "The machine drop did not preserve upgrades");
                    test.assertValueEqual(upgrades.getUpgradeCount(AMEUpgrade.TANK_CAPACITY.getValue()), 2,
                            "Standard upgrades on the machine drop");
                    test.assertValueEqual(upgrades.getUpgradeCount(AMEUpgrade.ADVANCED_TANK_CAPACITY.getValue()), 1,
                            "Advanced upgrades on the machine drop");
                    test.assertTrue(machineInput.insertItem(machine, Action.EXECUTE, AutomationType.MANUAL).isEmpty(),
                            "Upgrade Extractor rejected the machine drop");
                })
                .thenWaitUntil(() -> test.assertTrue(!upgradeOutput.isEmpty(), "First upgrade type was not returned"))
                .thenExecute(() -> {
                    var returned = upgradeOutput.extractItem(64, Action.EXECUTE, AutomationType.MANUAL);
                    assertStack(test, returned, new ItemStack(AMEItems.TANK_CAPACITY_UPGRADE.get(), 2),
                            "The extractor returned the wrong standard upgrade stack");
                })
                .thenWaitUntil(() -> test.assertTrue(!upgradeOutput.isEmpty(), "Second upgrade type was not returned"))
                .thenExecute(() -> {
                    var returned = upgradeOutput.extractItem(64, Action.EXECUTE, AutomationType.MANUAL);
                    assertStack(test, returned, new ItemStack(AMEItems.ADVANCED_TANK_CAPACITY_UPGRADE.get()),
                            "The extractor returned the wrong advanced upgrade stack");
                })
                .thenWaitUntil(() -> {
                    ItemStack machine = machineOutput.getStack();
                    test.assertTrue(machine.is(storageBlock.asItem()), "The extractor did not return the machine");
                    test.assertValueEqual(machine.getHoverName().getString(), name.getString(), "Returned machine name");
                    var upgrades = machine.get(MekanismDataComponents.UPGRADES);
                    test.assertTrue(upgrades == null || upgrades.upgrades().isEmpty(),
                            "The returned machine still has installed upgrades");
                    test.assertTrue(machineInput.isEmpty(), "The input machine was not consumed");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void stardustUpgradeFinishesReconstructionAheadOfBaseMachine(GameTestHelper test) {
        var block = AMEMachines.INTERSTELLAR_POSITRONIC_MATTER_RECONSTRUCTION_APPARATUS.getBlock();
        test.setBlock(FIRST_MACHINE, block);
        test.setBlock(SECOND_MACHINE, block);
        BEInterstellarAntineutronicMatterReconstructionApparatus base = test.getBlockEntity(FIRST_MACHINE);
        BEInterstellarAntineutronicMatterReconstructionApparatus upgraded = test.getBlockEntity(SECOND_MACHINE);
        var baseOutput = base.getInventorySlots(null).get(1);
        var upgradedOutput = upgraded.getInventorySlots(null).get(1);

        queueUpgrade(test, upgraded, new ItemStack(AMEItems.STARDUST_SPEED_UPGRADE.get()));
        test.startSequence()
                .thenWaitUntil(() -> assertInstalled(test, upgraded, AMEUpgrade.STARDUST_SPEED, 1))
                .thenExecute(() -> {
                    supplyReconstructionInputs(test, base);
                    supplyReconstructionInputs(test, upgraded);
                })
                .thenWaitUntil(() -> assertStack(test, upgradedOutput.getStack(),
                        new ItemStack(Items.NETHER_WART, 3), "The upgraded apparatus did not finish the recipe"))
                .thenExecute(() -> test.assertTrue(baseOutput.isEmpty(),
                        "The standard apparatus finished before the Stardust upgrade could make a difference"))
                .thenWaitUntil(() -> {
                    assertStack(test, baseOutput.getStack(), new ItemStack(Items.NETHER_WART, 3),
                            "The standard apparatus did not produce the expected output");
                    test.assertValueEqual(upgraded.getOutputGasTank().getStored(), 100L, "Upgraded oxygen yield");
                    test.assertValueEqual(base.getOutputGasTank().getStored(), 100L, "Base oxygen yield");
                    test.assertTrue(upgraded.getInputGasTank().isEmpty() && upgraded.getFluidTank().isEmpty(),
                            "The upgraded apparatus did not consume the chemical and fluid inputs");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 65)
    public static void xpUpgradeMultipliesChemicalYield(GameTestHelper test) {
        var block = AMEMachines.ASTRAL_ENERGIZED_SMELTER.getBlock();
        test.setBlock(FIRST_MACHINE, block);
        test.setBlock(SECOND_MACHINE, block);
        BEAstralEnergizedSmelter base = test.getBlockEntity(FIRST_MACHINE);
        BEAstralEnergizedSmelter upgraded = test.getBlockEntity(SECOND_MACHINE);
        queueUpgrade(test, upgraded, new ItemStack(AMEItems.XP_UPGRADE.get()));
        test.startSequence()
                .thenWaitUntil(() -> assertInstalled(test, upgraded, AMEUpgrade.XP, 1))
                .thenExecute(() -> {
                    for (var machine : List.of(base, upgraded)) {
                        test.assertTrue(machine.getInventorySlots(null).get(0)
                                .insertItem(new ItemStack(Items.RAW_GOLD), Action.EXECUTE, AutomationType.MANUAL)
                                .isEmpty(), "Energized Smelter rejected raw gold");
                        var energy = machine.getEnergyContainer();
                        energy.insert(energy.getEnergyPerTick(), Action.EXECUTE, AutomationType.INTERNAL);
                    }
                })
                .thenWaitUntil(() -> {
                    assertStack(test, base.getInventorySlots(null).get(1).getStack(), new ItemStack(Items.GOLD_INGOT),
                            "Base smelting result");
                    assertStack(test, upgraded.getInventorySlots(null).get(1).getStack(),
                            new ItemStack(Items.GOLD_INGOT), "XP-upgraded smelting result");
                    test.assertTrue(base.getInfusionTank().getStack().is(AMEInfuseTypes.XP.get()),
                            "Base smelter did not produce XP");
                    test.assertTrue(upgraded.getInfusionTank().getStack().is(AMEInfuseTypes.XP.get()),
                            "Upgraded smelter did not produce XP");
                    test.assertValueEqual(base.getInfusionTank().getStored(), 100L, "Base XP yield");
                    test.assertValueEqual(upgraded.getInfusionTank().getStored(), 400L, "Upgraded XP yield");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 250)
    public static void advancedStoneUpgradeSuppliesDigitalMinerReplacement(GameTestHelper test) {
        var ore = FIRST_MACHINE.offset(2, 0, 0);
        test.setBlock(FIRST_MACHINE, MekanismBlocks.DIGITAL_MINER.defaultState());
        test.setBlock(ore, Blocks.IRON_ORE);
        TileEntityDigitalMiner miner = test.getBlockEntity(FIRST_MACHINE);
        int oreY = test.absolutePos(ore).getY();
        miner.setRadiusFromPacket(2);
        miner.setMinYFromPacket(oreY);
        miner.setMaxYFromPacket(oreY);
        var filter = new MinerItemStackFilter();
        filter.setItemStack(new ItemStack(Items.IRON_ORE));
        filter.replaceTarget = Items.DIRT;
        filter.requiresReplacement = true;
        test.assertTrue(miner.getFilterManager().addFilter(filter), "Digital Miner rejected the ore filter");
        var energy = miner.getEnergyContainer();
        energy.insert(energy.getMaxEnergy(), Action.EXECUTE, AutomationType.INTERNAL);
        test.onEachTick(() -> energy.insert(energy.getNeeded(), Action.EXECUTE, AutomationType.INTERNAL));
        miner.start();

        test.startSequence()
                .thenWaitUntil(() -> {
                    test.assertTrue(miner.missingStack.is(Items.DIRT), "Miner did not wait for replacement material");
                    test.assertBlockPresent(Blocks.IRON_ORE, ore);
                })
                .thenExecute(() -> {
                    miner.stop();
                    queueUpgrade(test, miner, new ItemStack(AMEItems.ADVANCED_STONE_GENERATOR_UPGRADE.get()));
                })
                .thenWaitUntil(() -> assertInstalled(test, miner, AMEUpgrade.ADVANCED_STONE_GENERATOR, 1))
                .thenExecute(miner::start)
                .thenWaitUntil(() -> {
                    var expected = oreY > 4 ? Blocks.STONE : Blocks.DEEPSLATE;
                    test.assertTrue(test.getBlockState(ore).is(expected),
                            "The upgraded Digital Miner did not place " + expected + " (queued blocks: "
                                    + miner.getToMine() + ", active: " + miner.getActive() + ", stored energy: "
                                    + energy.getEnergy() + ", missing replacement: " + miner.missingStack + ")");
                    test.assertTrue(miner.getInventorySlots(null).stream()
                            .anyMatch(slot -> slot.getStack().is(Items.RAW_IRON)),
                            "The miner did not collect the raw iron");
                })
                .thenExecute(miner::stop)
                .thenSucceed();
    }

    private static void queueUpgrade(GameTestHelper test, TileEntityMekanism machine, ItemStack stack) {
        test.assertTrue(machine.getComponent().getUpgradeSlot()
                .insertItem(stack, Action.EXECUTE, AutomationType.MANUAL).isEmpty(),
                "Machine rejected the upgrade stack " + stack);
    }

    private static void assertInstalled(GameTestHelper test, TileEntityMekanism machine, AMEUpgrade upgrade, int count) {
        test.assertValueEqual(machine.getComponent().getUpgrades(upgrade.getValue()), count, "Installed " + upgrade);
        test.assertTrue(machine.getComponent().getUpgradeSlot().isEmpty(), "Upgrade input slot still contains items");
    }

    private static void assertStack(GameTestHelper test, ItemStack actual, ItemStack expected, String message) {
        test.assertTrue(actual.is(expected.getItem()) && actual.getCount() == expected.getCount(),
                message + " (expected " + expected + ", got " + actual + ")");
    }

    private static void supplyReconstructionInputs(GameTestHelper test,
            BEInterstellarAntineutronicMatterReconstructionApparatus machine) {
        test.assertTrue(machine.getInventorySlots(null).get(0)
                .insertItem(new ItemStack(Items.WHEAT), Action.EXECUTE, AutomationType.MANUAL).isEmpty(),
                "Apparatus rejected wheat");
        test.assertTrue(machine.getFluidTank()
                .insert(new FluidStack(Fluids.LAVA, 500), Action.EXECUTE, AutomationType.MANUAL).isEmpty(),
                "Apparatus rejected lava");
        test.assertTrue(machine.getInputGasTank()
                .insert(MekanismChemicals.HYDROGEN_CHLORIDE.asStack(250), Action.EXECUTE, AutomationType.MANUAL).isEmpty(),
                "Apparatus rejected hydrogen chloride");
        test.assertValueEqual(machine.getEnergyContainer().insert(16_000_000_000L, Action.EXECUTE,
                AutomationType.INTERNAL), 0L, "Apparatus rejected processing energy");
    }
}
