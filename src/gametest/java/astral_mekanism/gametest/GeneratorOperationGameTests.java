package astral_mekanism.gametest;

import java.util.ArrayList;
import java.util.List;

import com.jerry.mekextras.common.registries.ExtraChemicals;

import astral_mekanism.AMETier;
import astral_mekanism.block.blockentity.astralmachine.BEAstralAPT;
import astral_mekanism.block.blockentity.compact.BECompactAPT;
import astral_mekanism.block.blockentity.compact.BECompactFissionReactor;
import astral_mekanism.block.blockentity.compact.BECompactMixingReactor;
import astral_mekanism.block.blockentity.compact.BECompactTEP;
import astral_mekanism.block.blockentity.enchantedmachine.BEEnchantedAPT;
import astral_mekanism.block.blockentity.generator.AstralMekGeneratorTier;
import astral_mekanism.block.blockentity.generator.BEGasBurningGenerator;
import astral_mekanism.block.blockentity.generator.BEHeatGenerator;
import astral_mekanism.block.blockentity.prefab.BEGasToGasMachine;
import astral_mekanism.registries.AMEMachines;
import fr.iglee42.evolvedmekanism.registries.EMBlocks;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.energy.IEnergyContainer;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.registries.MekanismFluids;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.generators.common.registries.GeneratorsChemicals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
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
public final class GeneratorOperationGameTests {
    @GameTest(template = "empty")
    public static void compactEvaporationMakesBrineAtEveryTier(GameTestHelper test) {
        var machines = new ArrayList<BECompactTEP>();
        for (var tier : AMETier.values()) {
            BECompactTEP plant = place(test, tier.ordinal(), AMEMachines.COMPACT_TEP.get(tier).getBlock());
            startEvaporation(test, plant, new FluidStack(Fluids.WATER, 100));
            machines.add(plant);
        }
        test.succeedWhen(() -> {
            for (var plant : machines) {
                var output = plant.getOutputTank().getFluid();
                var name = plant.getBlockState().getBlock().toString();
                test.assertTrue(output.is(MekanismFluids.BRINE.get()), name + " did not make brine");
                test.assertValueEqual(output.getAmount(), 10, name + " brine amount");
                test.assertTrue(plant.getInputTank().isEmpty(), name + " retained its water input");
                test.assertTrue(plant.getEnergyContainer().getEnergy() < plant.getEnergyContainer().getMaxEnergy(),
                        name + " did not use energy while heating");
            }
        });
    }

    @GameTest(template = "empty")
    public static void compactEvaporationProcessesEveryLoadedRecipe(GameTestHelper test) {
        var recipes = MekanismRecipeType.EVAPORATING.getRecipes(test.getLevel());
        test.assertFalse(recipes.isEmpty(), "No evaporation recipes loaded");
        var sequence = test.startSequence();
        for (var holder : recipes) {
            var recipe = holder.value();
            var input = recipe.getInput().getRepresentations().getFirst();
            var expected = recipe.getOutput(input);
            sequence.thenExecute(() -> {
                test.setBlock(position(0), Blocks.AIR);
                BECompactTEP plant = place(test, 0, AMEMachines.COMPACT_TEP.get(AMETier.ESSENTIAL).getBlock());
                startEvaporation(test, plant, input);
            }).thenWaitUntil(() -> {
                BECompactTEP plant = test.getBlockEntity(position(0));
                test.assertTrue(FluidStack.matches(plant.getOutputTank().getFluid(), expected),
                        holder.id() + " did not produce " + expected);
                test.assertTrue(plant.getInputTank().isEmpty(), holder.id() + " retained its fluid input");
            });
        }
        sequence.thenSucceed();
    }

    @GameTest(template = "empty")
    public static void allThreeSpsMachinesProduceAntimatter(GameTestHelper test) {
        var machines = new ArrayList<BEGasToGasMachine>();
        for (var block : List.of(AMEMachines.COMPACT_SPS, AMEMachines.ENCHANTED_SPS, AMEMachines.ASTRAL_SPS)) {
            BEGasToGasMachine sps = place(test, machines.size(), block.getBlock());
            charge(sps.getEnergyContainer());
            insert(test, sps.getInputTank(), MekanismChemicals.POLONIUM.asStack(1_000));
            machines.add(sps);
        }
        test.succeedWhen(() -> {
            for (var sps : machines) {
                var name = sps.getBlockState().getBlock().toString();
                test.assertTrue(sps.getOutputTank().isTypeEqual(MekanismChemicals.ANTIMATTER), name + " missing antimatter");
                test.assertValueEqual(sps.getOutputTank().getStored(), 1L, name + " antimatter output");
                test.assertTrue(sps.getInputTank().isEmpty(), name + " retained its polonium input");
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 250)
    public static void compactAptRunsAllThreeGoldConversions(GameTestHelper test) {
        var cases = List.of(
                new GoldConversion(Items.GOLD_INGOT.getDefaultInstance(), "ingot_better_gold"),
                new GoldConversion(item("mekanism:dust_gold"), "dust_better_gold"),
                new GoldConversion(Items.GOLD_BLOCK.getDefaultInstance(), "block_better_gold"));
        var machines = new ArrayList<BECompactAPT>();
        for (var recipe : cases) {
            BECompactAPT apt = place(test, machines.size(), AMEMachines.COMPACT_APT.getBlock());
            var inventory = apt.getInventorySlots(null);
            var superchargers = new ItemStack(EMBlocks.SUPERCHARGING_ELEMENT.asItem(), 25);
            test.assertTrue(inventory.get(3).insertItem(superchargers, Action.EXECUTE,
                    AutomationType.MANUAL).isEmpty(), "Load APT supercharging elements");
            test.assertTrue(inventory.getFirst().insertItem(recipe.input(), Action.EXECUTE, AutomationType.MANUAL)
                    .isEmpty(), "Load " + recipe.input());
            insert(test, apt.getInputTank(), MekanismChemicals.SPENT_NUCLEAR_WASTE.asStack(1_000_000));
            charge(apt.getEnergyContainer());
            machines.add(apt);
        }
        test.onEachTick(() -> machines.forEach(apt -> charge(apt.getEnergyContainer())));
        test.succeedWhen(() -> {
            for (int index = 0; index < cases.size(); index++) {
                var apt = machines.get(index);
                var expected = item("evolvedmekanism:" + cases.get(index).output());
                var inventory = apt.getInventorySlots(null);
                test.assertTrue(ItemStack.matches(inventory.get(1).getStack(), expected), "Missing " + expected);
                test.assertTrue(inventory.getFirst().isEmpty(), "APT retained its item input");
                test.assertTrue(apt.getInputTank().getStored() < 1_000_000L, "APT retained all spent nuclear waste");
            }
        });
    }

    @GameTest(template = "empty")
    public static void enchantedAndAstralAptsProduceBetterGold(GameTestHelper test) {
        BEEnchantedAPT enchanted = place(test, 0, AMEMachines.ENCHANTED_APT.getBlock());
        BEAstralAPT astral = place(test, 1, AMEMachines.ASTRAL_APT.getBlock());
        startApt(test, enchanted, enchanted.getInputTank(), enchanted.getEnergyContainer());
        startApt(test, astral, astral.getInputTank(), astral.getEnergyContainer());
        var expected = item("evolvedmekanism:ingot_better_gold");
        test.startSequence().thenWaitUntil(() -> {
            for (var apt : List.of(enchanted, astral)) {
                var name = apt.getBlockState().getBlock().toString();
                test.assertTrue(apt.getInventorySlots(null).getFirst().isEmpty(), name + " retained the ingot input");
                test.assertTrue(ItemStack.matches(apt.getInventorySlots(null).get(1).getStack(), expected),
                        name + " missing " + expected);
            }
            test.assertTrue(enchanted.getInputTank().getStored() < 100_000L, "Enchanted APT used no spent waste");
            test.assertTrue(astral.getInputTank().getStored() < 100_000L, "Astral APT used no spent waste");
        }).thenExecute(() -> enchanted.onCachedRecipeChanged(null, 0)).thenSucceed();
    }

    @GameTest(template = "empty")
    public static void compactFissionProducesWasteAtEveryTier(GameTestHelper test) {
        var reactors = new ArrayList<BECompactFissionReactor>();
        for (var tier : AMETier.values()) {
            BECompactFissionReactor reactor = place(test, tier.ordinal(), AMEMachines.COMPACT_FIR.get(tier).getBlock());
            reactor.receive(0, 8L);
            insert(test, reactor.getFuelTank(), MekanismChemicals.FISSILE_FUEL.asStack(8));
            reactors.add(reactor);
        }
        test.succeedWhen(() -> {
            for (var reactor : reactors) {
                var name = reactor.getBlockState().getBlock().toString();
                test.assertTrue(reactor.getWasteTank().isTypeEqual(MekanismChemicals.NUCLEAR_WASTE), name + " missing waste");
                test.assertValueEqual(reactor.getWasteTank().getStored(), 8L, name + " waste amount");
                test.assertTrue(reactor.getFuelTank().isEmpty(), name + " retained its fuel");
            }
        });
    }

    @GameTest(template = "empty")
    public static void compactFusionBurnsItsFuelAtEveryTier(GameTestHelper test) {
        var reactors = new ArrayList<BECompactMixingReactor>();
        for (var tier : AMETier.values()) {
            BECompactMixingReactor reactor = place(test, tier.ordinal(), AMEMachines.COMPACT_FUSION_REACTOR.get(tier).getBlock());
            primeMixingReactor(test, reactor, GeneratorsChemicals.FUSION_FUEL.asStack(32), 100_001_000);
            reactors.add(reactor);
        }
        assertMixingReactorsProduceEnergy(test, reactors);
    }

    @GameTest(template = "empty")
    public static void compactNaquadahBurnsItsFuelAtEveryTier(GameTestHelper test) {
        var reactors = new ArrayList<BECompactMixingReactor>();
        for (var tier : AMETier.values()) {
            BECompactMixingReactor reactor = place(test, tier.ordinal(), AMEMachines.COMPACT_NAQUADAH_REACTOR.get(tier).getBlock());
            primeMixingReactor(test, reactor, ExtraChemicals.NAQUADAH_URANIUM_FUEL.asStack(32), 400_001_000);
            reactors.add(reactor);
        }
        assertMixingReactorsProduceEnergy(test, reactors);
    }

    @GameTest(template = "empty")
    public static void gasBurningGeneratorsProduceEnergyAtEveryTier(GameTestHelper test) {
        var generators = new ArrayList<BEGasBurningGenerator>();
        for (var tier : AstralMekGeneratorTier.values()) {
            BEGasBurningGenerator generator = place(test, tier.ordinal(), AMEMachines.GAS_BURNING_GENERATORS.get(tier).getBlock());
            insert(test, generator.getFuelTank(), MekanismChemicals.HYDROGEN.asStack(1));
            generators.add(generator);
        }
        test.succeedWhen(() -> {
            long expected = BEGasBurningGenerator.getFuelEnergyDensity(MekanismChemicals.HYDROGEN.asStack(1));
            for (var generator : generators) {
                test.assertTrue(generator.getFuelTank().isEmpty(), generator.getTier() + " retained its hydrogen");
                test.assertValueEqual(generator.getEnergyContainer().getEnergy(), expected, generator.getTier() + " energy output");
            }
        });
    }

    @GameTest(template = "empty")
    public static void heatGeneratorsConvertLavaHeatToEnergyAtEveryTier(GameTestHelper test) {
        var generators = new ArrayList<BEHeatGenerator>();
        for (var tier : AstralMekGeneratorTier.values()) {
            BEHeatGenerator generator = place(test, tier.ordinal(), AMEMachines.HEAT_GENERATORS.get(tier).getBlock());
            test.setBlock(position(tier.ordinal()).north(), Blocks.LAVA);
            generators.add(generator);
        }
        test.succeedWhen(() -> {
            for (var generator : generators) {
                test.assertTrue(generator.getEnergyContainer().getEnergy() > 0, generator.getTier() + " did not turn lava heat into energy");
            }
        });
    }

    private static void primeMixingReactor(GameTestHelper test, BECompactMixingReactor reactor, ChemicalStack fuel,
            double ignitionTemperature) {
        insert(test, reactor.getMixedFuelTank(), fuel);
        reactor.setPlasmaTemp(ignitionTemperature);
        reactor.updateTemperatures();
        test.assertValueEqual(reactor.getEnergyContainer().getEnergy(), 0L, "Newly placed reactor must start uncharged");
    }

    private static void startEvaporation(GameTestHelper test, BECompactTEP plant, FluidStack input) {
        plant.setEnergyUsageFromPacket(100L);
        charge(plant.getEnergyContainer());
        test.assertTrue(plant.getInputTank().insert(input.copy(), Action.EXECUTE, AutomationType.MANUAL).isEmpty(),
                "Evaporation plant rejected " + input);
        plant.heatCapacitor.handleHeat(10_000 * plant.heatCapacitor.getHeatCapacity());
    }

    private static void assertMixingReactorsProduceEnergy(GameTestHelper test, List<BECompactMixingReactor> reactors) {
        test.succeedWhen(() -> {
            for (var reactor : reactors) {
                var name = reactor.getBlockState().getBlock().toString();
                test.assertTrue(reactor.getMixedFuelTank().isEmpty(), name + " retained its mixed fuel");
                test.assertTrue(reactor.getEnergyContainer().getEnergy() > 0, name + " did not produce energy");
            }
        });
    }

    private static void insert(GameTestHelper test, IChemicalTank tank, ChemicalStack chemical) {
        test.assertTrue(tank.insert(chemical, Action.EXECUTE, AutomationType.MANUAL).isEmpty(), "Rejected " + chemical);
    }

    private static void startApt(GameTestHelper test, TileEntityMekanism apt, IChemicalTank tank, IEnergyContainer energy) {
        var gold = Items.GOLD_INGOT.getDefaultInstance();
        test.assertTrue(apt.getInventorySlots(null).getFirst().insertItem(gold, Action.EXECUTE, AutomationType.MANUAL)
                .isEmpty(), "APT rejected a gold ingot");
        insert(test, tank, MekanismChemicals.SPENT_NUCLEAR_WASTE.asStack(100_000));
        charge(energy);
    }

    private static void charge(IEnergyContainer energy) {
        energy.insert(energy.getNeeded(), Action.EXECUTE, AutomationType.INTERNAL);
    }

    private static <T extends TileEntityMekanism> T place(GameTestHelper test, int index, Block block) {
        var position = position(index);
        test.setBlock(position, block);
        return test.getBlockEntity(position);
    }

    private static BlockPos position(int index) {
        return new BlockPos(1 + 2 * (index % 5), 1, 2 + 4 * (index / 5));
    }

    private static ItemStack item(String id) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElseThrow().getDefaultInstance();
    }

    private record GoldConversion(ItemStack input, String output) { }
}
