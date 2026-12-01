package astral_mekanism.gametest;

import astral_mekanism.AMEConstants;
import astral_mekanism.block.blockentity.enchantedmachine.BEEnchantedAlloyer;
import astral_mekanism.block.blockentity.normalmachine.BEEssentialReactionChamber;
import astral_mekanism.registries.AMEGases;
import astral_mekanism.registries.AMEMachines;
import fr.iglee42.evolvedmekanism.recipes.AlloyerRecipe;
import fr.iglee42.evolvedmekanism.recipes.ChemixerRecipe;
import mekanism.api.Action;
import mekanism.api.RelativeSide;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.ItemStackToFluidRecipe;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.component.config.DataType;
import mekanism.generators.common.registries.GeneratorsChemicals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.pedroksl.advanced_ae.recipes.ReactionChamberRecipe;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class IntegrationRecipeGameTests {
    private static final BlockPos MACHINE = new BlockPos(2, 1, 2);

    private IntegrationRecipeGameTests() {
    }

    @GameTest(template = "empty")
    public static void evolvedChemixerRetainsIngredientCounts(GameTestHelper test) {
        assertChemixerCounts(test, "astral_diamond", 1, 16);
        assertChemixerCounts(test, "composite_alloy_ingot", 8, 2);
        assertChemixerCounts(test, "coodinate_alloy", 1, 16);
        assertChemixerCounts(test, "firmament_alloy_ingot", 64, 16);
        assertChemixerCounts(test, "origin_alloy_ingot", 64, 64);
        assertChemixerCounts(test, "starry_sky_alloy_ingot", 16, 16);

        var netherrack = loadedRecipe(test, "processing/netherite/netherrack/fluid", ItemStackToFluidRecipe.class);
        test.assertValueEqual(netherrack.getInput().ingredient().count(), 64, "Netherrack melting ingredient count");

        TileEntityMekanism machine = place(test, AMEMachines.ENCHANTED_CHEMIXER.getBlock());
        var input = capability(test, machine, RelativeSide.LEFT, Capabilities.ItemHandler.BLOCK);
        var extra = capability(test, machine, RelativeSide.BOTTOM, Capabilities.ItemHandler.BLOCK);
        var output = capability(test, machine, RelativeSide.RIGHT, Capabilities.ItemHandler.BLOCK);
        var ether = capability(test, machine, RelativeSide.LEFT, mekanism.common.capabilities.Capabilities.CHEMICAL.block());

        insert(test, input, 0, new ItemStack(Items.DIAMOND));
        insert(test, extra, 0, item("ae2:singularity", 16));
        test.assertTrue(ether.insertChemical(AMEGases.ASTRAL_ETHER.asStack(1000), Action.EXECUTE).isEmpty(),
                "Chemixer rejected astral ether");
        power(test, machine);

        test.succeedWhen(() -> {
            assertOutput(test, output, item("astral_mekanism:astral_diamond", 1));
            test.assertTrue(input.getStackInSlot(0).isEmpty() && extra.getStackInSlot(0).isEmpty()
                    && ether.getChemicalInTank(0).isEmpty(), "Chemixer retained a consumed input");
        });
    }

    @GameTest(template = "empty")
    public static void evolvedAlloyerProcessesThreeInputs(GameTestHelper test) {
        assertAlloyingCounts(test, "alloy/alloy_infuse", 16, 8, 8);
        assertAlloyingCounts(test, "alloy/alloy_infuse_2", 16, 8, 8);
        assertAlloyingCounts(test, "transmission/astral_universal_cable", 1, 8, 8);

        BEEnchantedAlloyer machine = place(test, AMEMachines.ENCHANTED_ALLOYER.getBlock());
        var config = machine.getConfig().getConfig(TransmissionType.ITEM);
        config.setDataType(DataType.INPUT, RelativeSide.LEFT);
        config.setDataType(DataType.EXTRA, RelativeSide.BOTTOM);
        config.setDataType(DataType.OUTPUT, RelativeSide.RIGHT);
        var input = capability(test, machine, RelativeSide.LEFT, Capabilities.ItemHandler.BLOCK);
        var extra = capability(test, machine, RelativeSide.BOTTOM, Capabilities.ItemHandler.BLOCK);
        var output = capability(test, machine, RelativeSide.RIGHT, Capabilities.ItemHandler.BLOCK);

        insert(test, input, 0, item("astral_mekanism:alloy_enchanted", 16));
        insert(test, extra, 0, item("evolvedmekanism:alloy_exoversal", 8));
        insert(test, extra, 1, item("mekanism_extras:alloy_spectrum", 8));
        power(test, machine);

        test.succeedWhen(() -> {
            assertOutput(test, output, item("astral_mekanism:alloy_infuse", 1));
            test.assertTrue(input.getStackInSlot(0).isEmpty(), "Alloyer retained the main input");
            test.assertTrue(extra.getStackInSlot(0).isEmpty() && extra.getStackInSlot(1).isEmpty(),
                    "Alloyer retained an alloy input");
        });
    }

    @GameTest(template = "empty")
    public static void elementsRadiationIrradiatorMakesTritium(GameTestHelper test) {
        TileEntityMekanism machine = place(test, AMEMachines.ENCHANTED_RADIATION_IRRADIATOR.getBlock());
        var input = capability(test, machine, RelativeSide.LEFT, Capabilities.ItemHandler.BLOCK);
        var chemical = mekanism.common.capabilities.Capabilities.CHEMICAL.block();
        var lithium = capability(test, machine, RelativeSide.LEFT, chemical);
        var tritium = capability(test, machine, RelativeSide.RIGHT, chemical);

        insert(test, input, 0, item("mekanismelements:pellet_neutron_source", 1));
        test.assertTrue(lithium.insertChemical(MekanismChemicals.LITHIUM.asStack(100), Action.EXECUTE).isEmpty(),
                "Radiation Irradiator rejected lithium");
        power(test, machine);

        test.succeedWhen(() -> {
            ChemicalStack result = tritium.extractChemical(Long.MAX_VALUE, Action.SIMULATE);
            test.assertTrue(ChemicalStack.isSameChemical(result, GeneratorsChemicals.TRITIUM.asStack(1)),
                    "Radiation Irradiator produced an unexpected chemical: " + result);
            test.assertValueEqual(result.getAmount(), 500L, "Tritium output");
            test.assertTrue(input.getStackInSlot(0).isEmpty() && lithium.getChemicalInTank(0).isEmpty(),
                    "Radiation Irradiator retained a consumed input");
        });
    }

    @GameTest(template = "empty")
    public static void advancedAeReactionChamberMakesAutonomyProcessors(GameTestHelper test) {
        BEEssentialReactionChamber machine = place(test, AMEMachines.ESSENTIAL_REACTION_CHAMBER.getBlock());
        var input = capability(test, machine, RelativeSide.LEFT, Capabilities.ItemHandler.BLOCK);
        var output = capability(test, machine, RelativeSide.RIGHT, Capabilities.ItemHandler.BLOCK);
        var water = capability(test, machine, RelativeSide.FRONT, Capabilities.FluidHandler.BLOCK);
        var energy = machine.getEnergyContainer();
        var recipe = loadedRecipe(test, "aae_reaction/autonomy_processor", ReactionChamberRecipe.class);
        long energyPerTick = energy.getBaseEnergyPerTick() + recipe.getEnergy() * 5L;

        insert(test, input, 0, item("astral_mekanism:printed_autonomy_processor", 4));
        insert(test, input, 1, item("ae2:printed_silicon", 4));
        insert(test, input, 2, new ItemStack(Items.REDSTONE, 4));
        test.assertValueEqual(water.fill(new FluidStack(Fluids.WATER, 100), FluidAction.EXECUTE), 100,
                "Reaction Chamber accepted water");
        power(test, machine);
        long startingEnergy = energy.getEnergy();

        test.succeedWhen(() -> {
            assertOutput(test, output, item("astral_mekanism:autonomy_processor", 4));
            test.assertTrue(input.getStackInSlot(0).isEmpty() && input.getStackInSlot(1).isEmpty()
                    && input.getStackInSlot(2).isEmpty() && water.getFluidInTank(0).isEmpty(),
                    "Reaction Chamber retained a consumed input");
            test.assertValueEqual(startingEnergy - energy.getEnergy(), energyPerTick * machine.getTicksRequired(),
                    "Reaction Chamber energy used for one recipe");
        });
    }

    private static <T extends TileEntityMekanism> T place(GameTestHelper test, Block block) {
        test.setBlock(MACHINE, block);
        T machine = test.getBlockEntity(MACHINE);
        test.assertTrue(machine != null, "Missing machine block entity");
        return machine;
    }

    private static <T> T capability(GameTestHelper test, TileEntityMekanism machine, RelativeSide side,
            BlockCapability<T, Direction> capability) {
        T handler = test.getLevel().getCapability(capability, machine.getBlockPos(),
                side.getDirection(machine.getDirection()));
        test.assertTrue(handler != null, "Missing " + capability.name() + " on " + side);
        return handler;
    }

    private static void power(GameTestHelper test, TileEntityMekanism machine) {
        var energy = capability(test, machine, RelativeSide.TOP, Capabilities.EnergyStorage.BLOCK);
        test.assertTrue(energy.receiveEnergy(Integer.MAX_VALUE, false) > 0, "The machine rejected Forge Energy");
    }

    private static ItemStack item(String id, int count) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElseThrow(), count);
    }

    private static void insert(GameTestHelper test, IItemHandler handler, int slot, ItemStack stack) {
        test.assertTrue(handler.insertItem(slot, stack, false).isEmpty(), "The machine rejected " + stack);
    }

    private static void assertOutput(GameTestHelper test, IItemHandler handler, ItemStack expected) {
        ItemStack output = handler.extractItem(0, Integer.MAX_VALUE, true);
        test.assertTrue(ItemStack.matches(output, expected), "Expected " + expected + ", found " + output);
    }

    private static void assertAlloyingCounts(GameTestHelper test, String path, int main, int extra, int tertiary) {
        AlloyerRecipe recipe = loadedRecipe(test, path, AlloyerRecipe.class);
        test.assertValueEqual(recipe.getMainInput().ingredient().count(), main, path + " main ingredient count");
        test.assertValueEqual(recipe.getExtraInput().ingredient().count(), extra, path + " extra ingredient count");
        test.assertValueEqual(recipe.getTertiaryExtraInput().ingredient().count(), tertiary,
                path + " second extra ingredient count");
    }

    private static void assertChemixerCounts(GameTestHelper test, String name, int main, int extra) {
        ChemixerRecipe recipe = loadedRecipe(test, "chemixing/" + name, ChemixerRecipe.class);
        test.assertValueEqual(recipe.getInputMain().ingredient().count(), main, name + " main ingredient count");
        test.assertValueEqual(recipe.getInputExtra().ingredient().count(), extra, name + " extra ingredient count");
    }

    private static <T> T loadedRecipe(GameTestHelper test, String path, Class<T> type) {
        var id = AMEConstants.rl(path);
        return type.cast(test.getLevel().getRecipeManager().byKey(id).orElseThrow().value());
    }
}
