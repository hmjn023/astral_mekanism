package astral_mekanism.gametest;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.mojang.logging.LogUtils;

import astral_mekanism.AMEConstants;
import astral_mekanism.block.blockentity.normalmachine.BEAstralCrafter;
import astral_mekanism.block.blockentity.normalmachine.BEInfusingCondensentrator;
import astral_mekanism.recipes.recipe.AstralCraftingRecipe;
import astral_mekanism.registries.AMEFluids;
import astral_mekanism.registries.AMEMachines;
import mekanism.api.Action;
import mekanism.api.RelativeSide;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.component.config.DataType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class ExtendedRecipeGameTests {
    private static final BlockPos MACHINE = new BlockPos(2, 1, 2);

    @GameTest(template = "empty", timeoutTicks = 140)
    public static void essentialCrafterCompletesAllLoadedRecipes(GameTestHelper test) {
        var recipes = test.getLevel().getRecipeManager().getRecipes().stream()
                .filter(holder -> AMEConstants.MODID.equals(holder.id().getNamespace()))
                .filter(holder -> holder.value() instanceof AstralCraftingRecipe)
                .sorted(Comparator.comparing(holder -> holder.id().getPath()))
                .toList();
        test.assertTrue(!recipes.isEmpty() && recipes.size() <= 81,
                "Essential Crafter recipe count must fit the 9×9 test area: " + recipes.size());
        List<Runnable> outputChecks = new ArrayList<>();
        for (int index = 0; index < recipes.size(); index++) {
            var holder = recipes.get(index);
            var machine = new BlockPos(1 + index % 9, 1, 1 + index / 9);
            outputChecks.add(prepareCrafter(test, machine, holder.id(), (AstralCraftingRecipe) holder.value()));
        }
        test.startSequence().thenWaitUntil(() -> outputChecks.forEach(Runnable::run))
                .thenExecute(() -> LogUtils.getLogger().info("Completed all {} AME Essential Crafter recipes in-world",
                        outputChecks.size()))
                .thenSucceed();
    }

    private static Runnable prepareCrafter(GameTestHelper test, BlockPos relativePosition, ResourceLocation recipeId,
            AstralCraftingRecipe recipe) {
        var level = test.getLevel();
        var position = test.absolutePos(relativePosition);
        test.setBlock(relativePosition, AMEMachines.ASTRAL_CRAFTER.getBlock());
        BEAstralCrafter machine = test.getBlockEntity(relativePosition);
        Direction front = RelativeSide.FRONT.getDirection(machine.getDirection());
        Direction right = RelativeSide.RIGHT.getDirection(machine.getDirection());
        var input = level.getCapability(Capabilities.ItemHandler.BLOCK, position, front);
        var output = level.getCapability(Capabilities.ItemHandler.BLOCK, position, right);
        var fluid = level.getCapability(Capabilities.FluidHandler.BLOCK, position, front);
        var chemical = level.getCapability(mekanism.common.capabilities.Capabilities.CHEMICAL.block(), position, front);
        test.assertTrue(input != null && input.getSlots() == 25 && output != null && fluid != null && chemical != null,
                recipeId + " is missing a configured capability");

        for (int slot = 0; slot < AstralCraftingRecipe.SLOT_COUNT; slot++) {
            var stack = recipe.getInputItem(slot).getRepresentations().getFirst().copy();
            test.assertTrue(input.insertItem(slot, stack, false).isEmpty(), recipeId + " rejected slot " + slot);
        }
        var fluidInput = recipe.getInputFluid().getRepresentations().getFirst();
        test.assertValueEqual(fluid.fill(fluidInput, FluidAction.EXECUTE), fluidInput.getAmount(),
                recipeId + " crafting fluid accepted");
        var chemicalInput = recipe.getInputGas().getRepresentations().getFirst();
        test.assertTrue(chemical.insertChemical(chemicalInput, Action.EXECUTE).isEmpty(),
                recipeId + " crafting chemical accepted");
        charge(test, machine);
        long energyBefore = machine.getEnergyContainer().getEnergy();
        ItemStack expected = recipe.getOutput();
        return () -> {
            test.assertTrue(ItemStack.matches(output.getStackInSlot(0), expected),
                    "Essential Crafter did not finish " + recipeId + ": " + output.getStackInSlot(0));
            for (int slot = 0; slot < AstralCraftingRecipe.SLOT_COUNT; slot++) {
                test.assertTrue(input.getStackInSlot(slot).isEmpty(), recipeId + " retained input in slot " + slot);
            }
            test.assertTrue(machine.getFluidTank().isEmpty() && machine.getGasTank().isEmpty(),
                    recipeId + " retained a consumed fluid or chemical");
            test.assertTrue(machine.getEnergyContainer().getEnergy() < energyBefore,
                    recipeId + " did not consume energy");
        };
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void infusingCondensentratorConsumesBothChemicalInputs(GameTestHelper test) {
        var level = test.getLevel();
        var position = test.absolutePos(MACHINE);
        test.setBlock(MACHINE, AMEMachines.INFUSING_CONDENSENTRATOR.getBlock());
        BEInfusingCondensentrator machine = test.getBlockEntity(MACHINE);
        var config = machine.getConfig().getConfig(TransmissionType.CHEMICAL);
        config.setDataType(DataType.INPUT_1, RelativeSide.LEFT);
        config.setDataType(DataType.INPUT_2, RelativeSide.RIGHT);
        Direction left = RelativeSide.LEFT.getDirection(machine.getDirection());
        Direction right = RelativeSide.RIGHT.getDirection(machine.getDirection());
        var capability = mekanism.common.capabilities.Capabilities.CHEMICAL.block();
        var first = level.getCapability(capability, position, left);
        var second = level.getCapability(capability, position, right);
        var output = level.getCapability(Capabilities.FluidHandler.BLOCK, position, Direction.UP);
        test.assertTrue(first != null && second != null && output != null, "Missing a condenser capability");
        test.assertTrue(first.insertChemical(MekanismChemicals.ANTIMATTER.asStack(1), Action.EXECUTE).isEmpty(),
                "Condenser rejected antimatter");
        test.assertTrue(second.insertChemical(MekanismChemicals.BIO.asStack(5), Action.EXECUTE).isEmpty(),
                "Condenser rejected bio");
        charge(test, machine);
        test.succeedWhen(() -> {
            var result = output.drain(2, FluidAction.SIMULATE);
            test.assertTrue(result.getAmount() == 1
                    && FluidStack.isSameFluidSameComponents(result, AMEFluids.ANTIMATTER_FERTILIZER.asStack(1)),
                    "Condenser produced " + result + ", expected 1 mB of antimatter fertilizer");
            test.assertTrue(first.getChemicalInTank(0).isEmpty() && second.getChemicalInTank(0).isEmpty(),
                    "Condenser did not consume both inputs");
        });
    }

    private static void charge(GameTestHelper test, TileEntityMekanism machine) {
        var storage = test.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, machine.getBlockPos(), Direction.DOWN);
        test.assertTrue(storage != null && storage.receiveEnergy(Integer.MAX_VALUE, false) > 0,
                "Machine did not accept Forge Energy");
    }
}
