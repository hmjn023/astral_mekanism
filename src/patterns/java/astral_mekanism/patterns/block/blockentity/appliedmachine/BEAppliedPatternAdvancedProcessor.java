package astral_mekanism.patterns.block.blockentity.appliedmachine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

import com.buuz135.industrial.config.machine.core.DissolutionChamberConfig;
import com.buuz135.industrial.module.ModuleCore;
import com.buuz135.industrial.recipe.DissolutionChamberRecipe;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.recipes.AERecipeTypes;
import appeng.recipes.handlers.InscriberProcessType;
import astral_mekanism.config.AMEConfig;
import astral_mekanism.block.blockentity.normalmachine.BEAstralCrafter;
import astral_mekanism.block.blockentity.normalmachine.BEInterstellarAntineutronicMatterReconstructionApparatus;
import astral_mekanism.enums.AMEUpgrade;
import astral_mekanism.generalrecipe.AMERecipeConstants;
import astral_mekanism.recipes.recipe.AstralCraftingRecipe;
import astral_mekanism.registries.AMERecipeTypes;
import fixdol.mekanismelements.common.recipe.MSRecipeType;
import fr.iglee42.evolvedmekanism.registries.EMRecipeType;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.math.MathUtils;
import mekanism.api.recipes.ingredients.ChemicalStackIngredient;
import mekanism.api.recipes.ingredients.FluidStackIngredient;
import mekanism.api.recipes.ingredients.InputIngredient;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess;
import mekanism.common.config.MekanismConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.pedroksl.advanced_ae.recipes.ReactionChamberRecipe;

class BEAppliedPatternAdvancedProcessor extends BEAppliedPatternProcessor {
    BEAppliedPatternAdvancedProcessor(Holder<Block> block, BlockPos pos, BlockState state, Kind kind) {
        super(block, pos, state, kind);
    }

    @Override
    protected int processingTicks(int recipeTicks) {
        if (kind == Kind.MATTER_RECONSTRUCTION) {
            int upgrades = upgradeComponent.getUpgrades(AMEUpgrade.STARDUST_SPEED.getValue());
            return Math.max(1, recipeTicks / (1 << upgrades));
        }
        return recipeTicks;
    }

    @Override
    protected Batch findBatch(Map<AEKey, Long> inputs, Map<AEKey, Long> declaredOutputs) {
        return switch (kind) {
            case FLUID_INFUSER -> firstMatch(AMERecipeTypes.FLUID_INFUSER_RECIPE.getRecipeType(), inputs, declaredOutputs,
                    recipe -> new RecipePorts(List.of(fluidPort(recipe.getInputA()), fluidPort(recipe.getInputB())),
                            parts -> fluidOutput(recipe.getOutput(fluid(parts, 0), fluid(parts, 1))), 0));
            case INFUSING_CONDENSENTRATOR -> firstMatch(AMERecipeTypes.INFUSING_CONDENSE.getRecipeType(), inputs, declaredOutputs,
                    recipe -> new RecipePorts(List.of(chemicalPort(recipe.getGasInput(), 1), chemicalPort(recipe.getInfusionInput(), 1)),
                            parts -> fluidOutput(recipe.getOutput()), 0));
            case ALLOYER -> firstMatch(EMRecipeType.ALLOYING.getRecipeType(), inputs, declaredOutputs,
                    recipe -> new RecipePorts(List.of(itemPort(recipe.getMainInput()), itemPort(recipe.getExtraInput()),
                            itemPort(recipe.getTertiaryExtraInput())),
                            parts -> itemOutput(recipe.getOutput(item(parts, 0), item(parts, 1), item(parts, 2))), 0));
            case CHEMIXER -> firstMatch(EMRecipeType.CHEMIXING.getRecipeType(), inputs, declaredOutputs,
                    recipe -> new RecipePorts(List.of(itemPort(recipe.getInputMain()), itemPort(recipe.getInputExtra()),
                            chemicalPort(recipe.getInputGas(), 1)),
                            parts -> itemOutput(recipe.getOutput(item(parts, 0), item(parts, 1), chemical(parts, 2))), 0));
            case APT -> firstMatch(EMRecipeType.APT.getRecipeType(), inputs, declaredOutputs,
                    recipe -> new RecipePorts(List.of(itemPort(recipe.getItemInput()), chemicalPort(recipe.getChemicalInput(), 1)),
                            parts -> itemOutput(recipe.getOutput(item(parts, 0), chemical(parts, 1))), 0));
            case RADIATION_IRRADIATOR -> firstMatch(MSRecipeType.RADIATION_IRRADIATING.getMSRecipeType(), inputs, declaredOutputs,
                    recipe -> new RecipePorts(List.of(itemPort(recipe.getItemInput()), chemicalPort(recipe.getGasInput(), 25)),
                            parts -> chemicalOutput(recipe.getOutput(item(parts, 0), chemical(parts, 1))), 0));
            case SOLIDIFICATION_CHAMBER -> firstMatch(EMRecipeType.SOLIDIFICATION.getRecipeType(), inputs, declaredOutputs,
                    recipe -> new RecipePorts(List.of(itemPort(recipe.getInputSolid()), fluidPort(recipe.getInputFluid()),
                            fluidPort(recipe.getFluidInputExtra())), parts -> {
                                var result = itemOutput(recipe.getOutput(item(parts, 0), fluid(parts, 1), fluid(parts, 2)));
                                return recipe.shouldKeepItem() && !result.isEmpty()
                                        ? appendProduct(result, parts.getFirst()) : result;
                            }, forgeEnergy(MathUtils.addClamped(MekanismConfig.usage.pressurizedReactionBase.get(),
                                    recipe.getEnergyRequired()))));
            case MEKANICAL_INSCRIBER -> firstMatch(AERecipeTypes.INSCRIBER, inputs, declaredOutputs, recipe -> {
                var ports = new ArrayList<InputPort>(3);
                var ingredientFactory = IngredientCreatorAccess.item();
                ports.add(itemPort(ingredientFactory.from(recipe.getMiddleInput())));
                if (!recipe.getTopOptional().isEmpty()) {
                    ports.add(itemPort(ingredientFactory.from(recipe.getTopOptional())));
                }
                if (!recipe.getBottomOptional().isEmpty()) {
                    ports.add(itemPort(ingredientFactory.from(recipe.getBottomOptional())));
                }
                return new RecipePorts(ports, parts -> {
                    var result = itemOutput(recipe.getResultItem());
                    if (!result.isEmpty() && recipe.getProcessType() != InscriberProcessType.PRESS) {
                        for (int slot = 1; slot < parts.size(); slot++) {
                            result = appendProduct(result, parts.get(slot));
                        }
                    }
                    return result;
                }, 0);
            });
            case REACTION_CHAMBER -> firstMatch(ReactionChamberRecipe.TYPE, inputs, declaredOutputs,
                    recipe -> {
                        var ports = new ArrayList<InputPort>(recipe.getInputs().size() + 1);
                        for (var input : recipe.getInputs()) {
                            ports.add(itemPort(IngredientCreatorAccess.item().from(input.getIngredient(), input.getAmount())));
                        }
                        var fluid = recipe.getFluid();
                        if (!fluid.isEmpty()) {
                            ports.add(fluidPort(IngredientCreatorAccess.fluid().from(fluid.getIngredient(), fluid.getAmount())));
                        }
                        var products = new ArrayList<>(itemOutput(recipe.getResultItem()));
                        products.addAll(fluidOutput(recipe.getResultFluid()));
                        if (products.size() != declaredOutputs.size()
                                || products.stream().anyMatch(product -> !declaredOutputs.containsKey(product.what()))) {
                            return null;
                        }
                        long energy = MathUtils.addClamped(AMEConfig.usage.aaeReactionChamber.get(),
                                MathUtils.multiplyClamped(recipe.getEnergy(), 5));
                        return new RecipePorts(ports, parts -> products, forgeEnergy(energy));
                    });
            case IF_DISSOLUTION_CHAMBER -> kind.isAvailable()
                    ? IndustrialForegoing.findBatch(this, inputs, declaredOutputs) : null;
            case TRANSFORMER -> transform(inputs, declaredOutputs);
            case ESSENTIAL_CRAFTER -> assembleAstralRecipe(inputs, declaredOutputs);
            case MATTER_RECONSTRUCTION -> firstMatch(AMERecipeTypes.RECONSTRUCTION.getRecipeType(), inputs, declaredOutputs,
                    recipe -> new RecipePorts(List.of(itemPort(recipe.getInputSolid()), fluidPort(recipe.getInputFluid()),
                            chemicalPort(recipe.getInputGas(), 1)), parts -> {
                                var output = recipe.getOutput(item(parts, 0), fluid(parts, 1), chemical(parts, 2));
                                var products = new ArrayList<>(itemOutput(output.item()));
                                products.addAll(chemicalOutput(output.chemical()));
                                return recipe.getItemNotConsumed() && !products.isEmpty()
                                        ? appendProduct(products, parts.getFirst()) : products;
                            }, forgeEnergy(MathUtils.addClamped(BEInterstellarAntineutronicMatterReconstructionApparatus.BASE_ENERGY_PER_TICK,
                                    recipe.getEnergyRequired())), Math.max(1, recipe.getDuration())));
            default -> null;
        };
    }

    // Keep the IF classes out of the processor's linkage when IF is absent.
    private static final class IndustrialForegoing {
        private static Batch findBatch(BEAppliedPatternAdvancedProcessor machine, Map<AEKey, Long> inputs,
                Map<AEKey, Long> declaredOutputs) {
            @SuppressWarnings("unchecked")
            var type = (RecipeType<DissolutionChamberRecipe>) ModuleCore.DISSOLUTION_TYPE.get();
            return machine.firstMatch(type, inputs, declaredOutputs, recipe -> {
                var products = new ArrayList<GenericStack>(2);
                recipe.output.ifPresent(output -> products.addAll(itemOutput(output)));
                recipe.outputFluid.ifPresent(output -> products.addAll(fluidOutput(output)));
                if (products.size() != declaredOutputs.size()
                        || products.stream().anyMatch(product -> !declaredOutputs.containsKey(product.what()))) {
                    return null;
                }
                var ports = new ArrayList<PrecomputedPort>(recipe.input.size() + 1);
                for (var ingredient : recipe.input) {
                    ports.add(precomputePort(inputs, (key, available) ->
                            key instanceof AEItemKey item && ingredient.test(item.toStack()) ? 1 : 0));
                }
                var fluid = recipe.inputFluid;
                ports.add(precomputePort(inputs, (key, available) ->
                        key instanceof AEFluidKey fluidKey && fluid.test(fluidKey.toStack(cappedInt(available)))
                                ? fluid.amount() : 0));
                ports.sort(Comparator.comparingInt(port -> port.candidates().size()));
                return new RecipePorts(List.copyOf(ports), parts -> products,
                        DissolutionChamberConfig.powerPerTick, Math.max(1, recipe.processingTime));
            });
        }
    }

    private Batch assembleAstralRecipe(Map<AEKey, Long> inputs, Map<AEKey, Long> declared) {
        for (var holder : level.getRecipeManager().getAllRecipesFor(AMERecipeTypes.ASTRAL_CRAFTING.getRecipeType())) {
            var recipe = holder.value();
            var output = GenericStack.fromItemStack(recipe.getOutput());
            if (output == null || !declared.containsKey(output.what())) {
                continue;
            }
            long totalOutput = declared.get(output.what());
            long operations = totalOutput / output.amount();
            if (operations == 0 || totalOutput % output.amount() != 0
                    || inputs.values().stream().anyMatch(amount -> amount % operations != 0)) {
                continue;
            }
            var singleOperation = new LinkedHashMap<AEKey, Long>();
            inputs.forEach((key, amount) -> singleOperation.put(key, amount / operations));
            var ports = new ArrayList<InputPort>(AstralCraftingRecipe.SLOT_COUNT + 2);
            for (int slot = 0; slot < AstralCraftingRecipe.SLOT_COUNT; slot++) {
                ports.add(itemPort(recipe.getInputItem(slot)));
            }
            ports.add(fluidPort(recipe.getInputFluid()));
            ports.add(chemicalPort(recipe.getInputGas(), 1));
            // A 5x5 recipe has a fixed output, so restrictive inputs can be matched first.
            var ordered = ports.stream().map(port -> precomputePort(singleOperation, port))
                    .sorted(Comparator.comparingInt(port -> port.candidates().size())).toList();
            if (ordered.getFirst().candidates().isEmpty()) {
                continue;
            }
            var products = List.of(output);
            var recipePorts = new RecipePorts(ordered.stream().<InputPort>map(port -> port).toList(),
                    parts -> products, 0, BEAstralCrafter.CRAFTING_TICKS);
            if (matchPorts(singleOperation, Map.of(output.what(), output.amount()), recipePorts,
                    new ArrayList<>(), new LinkedHashMap<>()) != null) {
                return matchBatch(inputs, singleOperation, products, declared, 0, BEAstralCrafter.CRAFTING_TICKS);
            }
        }
        return null;
    }

    private static PrecomputedPort precomputePort(Map<AEKey, Long> inputs, InputPort port) {
        var candidates = new LinkedHashMap<AEKey, Long>();
        inputs.forEach((key, amount) -> {
            long required = port.amount(key, amount);
            if (required > 0 && required <= amount) {
                candidates.put(key, required);
            }
        });
        return new PrecomputedPort(candidates);
    }

    private Batch transform(Map<AEKey, Long> inputs, Map<AEKey, Long> declared) {
        var aeBatch = firstMatch(AERecipeTypes.TRANSFORM, inputs, declared, recipe -> {
            if (recipe.ingredients.isEmpty() || recipe.ingredients.size() > 3) {
                return null;
            }
            var ports = new ArrayList<InputPort>(recipe.ingredients.size() + 1);
            for (var ingredient : recipe.ingredients) {
                ports.add(itemPort(IngredientCreatorAccess.item().from(ingredient)));
            }
            ports.add(fluidPort(AMERecipeConstants.TRANSFORM_FLUID_EXTRACTOR.apply(recipe)));
            return new RecipePorts(ports, parts -> itemOutput(recipe.getResultItem()), 0);
        });
        if (aeBatch != null) {
            return aeBatch;
        }
        return firstMatch(AMERecipeTypes.MEKANICAL_TRAMSFORM.getRecipeType(), inputs, declared,
                recipe -> new RecipePorts(List.of(itemPort(recipe.getInputItemA()), itemPort(recipe.getInputItemB()),
                        itemPort(recipe.getInputItemC()), fluidPort(recipe.getInputFluidA()), fluidPort(recipe.getInputFluidB())),
                        parts -> {
                            var output = recipe.getOutput();
                            List<GenericStack> products = new ArrayList<>(itemOutput(output.item()));
                            products.addAll(fluidOutput(output.fluid()));
                            var catalysts = List.of(recipe.isItemACatalyst(), recipe.isItemBCatalyst(), recipe.isItemCCatalyst(),
                                    recipe.isFluidACatalyst(), recipe.isFluidBCatalyst());
                            for (int slot = 0; slot < catalysts.size(); slot++) {
                                if (catalysts.get(slot)) {
                                    products = appendProduct(products, parts.get(slot));
                                }
                            }
                            return products;
                        }, 0));
    }

    final <I extends RecipeInput, R extends Recipe<I>> Batch firstMatch(RecipeType<R> type, Map<AEKey, Long> inputs,
            Map<AEKey, Long> declared, Function<R, RecipePorts> portsFor) {
        for (var holder : level.getRecipeManager().getAllRecipesFor(type)) {
            var recipe = holder.value();
            var ports = portsFor.apply(recipe);
            if (ports == null || inputs.size() > ports.inputs().size() || ports.inputs().size() > getInputSlotCount()) {
                continue;
            }
            var batch = matchPorts(inputs, declared, ports, new ArrayList<>(), new LinkedHashMap<>());
            if (batch != null) {
                return batch;
            }
        }
        return null;
    }

    private Batch matchPorts(Map<AEKey, Long> inputs, Map<AEKey, Long> declared, RecipePorts recipe,
            List<GenericStack> parts, Map<AEKey, Long> totals) {
        int remainingPorts = recipe.inputs().size() - parts.size();
        if (remainingPorts == 0) {
            if (inputs.size() != totals.size()) {
                return null;
            }
            return matchProducts(inputs, totals, recipe.outputs().apply(parts), declared, recipe);
        }
        var port = recipe.inputs().get(parts.size());
        boolean mustUseNewKey = inputs.size() - totals.size() == remainingPorts;
        for (var entry : inputs.entrySet()) {
            var key = entry.getKey();
            long used = totals.getOrDefault(key, 0L);
            if (mustUseNewKey && used > 0) {
                continue;
            }
            long remaining = entry.getValue() - used;
            long amount = port.amount(key, remaining);
            if (amount <= 0 || amount > remaining) {
                continue;
            }
            parts.add(new GenericStack(key, amount));
            totals.put(key, used + amount);
            var match = matchPorts(inputs, declared, recipe, parts, totals);
            if (match != null) {
                return match;
            }
            parts.removeLast();
            if (used == 0) {
                totals.remove(key);
            } else {
                totals.put(key, used);
            }
        }
        return null;
    }

    Batch matchProducts(Map<AEKey, Long> inputs, Map<AEKey, Long> required, List<GenericStack> products,
            Map<AEKey, Long> declared, RecipePorts recipe) {
        return matchBatch(inputs, required, products, declared, recipe.energy(), recipe.processingTicks());
    }

    private static InputPort itemPort(ItemStackIngredient ingredient) {
        return typedPort(AEItemKey.class, (key, amount) -> key.toStack(cappedInt(amount)), ingredient, 1);
    }

    private static InputPort fluidPort(FluidStackIngredient ingredient) {
        return typedPort(AEFluidKey.class, (key, amount) -> key.toStack(cappedInt(amount)), ingredient, 1);
    }

    static InputPort chemicalPort(ChemicalStackIngredient ingredient, int multiplier) {
        return typedPort(MekanismKey.class, MekanismKey::withAmount, ingredient, multiplier);
    }

    private static <K extends AEKey, S> InputPort typedPort(Class<K> type, BiFunction<K, Long, S> sample,
            InputIngredient<S> ingredient, int multiplier) {
        return (key, available) -> {
            if (available < multiplier || !type.isInstance(key)) {
                return 0;
            }
            S candidate = sample.apply(type.cast(key), available);
            long required = ingredient.getNeededAmount(candidate);
            return required > 0 && required <= available / multiplier && ingredient.test(candidate)
                    ? required * multiplier : 0;
        };
    }

    private static int cappedInt(long amount) {
        return (int) Math.min(amount, Integer.MAX_VALUE);
    }

    private static ItemStack item(List<GenericStack> parts, int slot) {
        var part = parts.get(slot);
        return ((AEItemKey) part.what()).toStack(cappedInt(part.amount()));
    }

    private static FluidStack fluid(List<GenericStack> parts, int slot) {
        var part = parts.get(slot);
        return ((AEFluidKey) part.what()).toStack(cappedInt(part.amount()));
    }

    private static ChemicalStack chemical(List<GenericStack> parts, int slot) {
        var part = parts.get(slot);
        return ((MekanismKey) part.what()).withAmount(part.amount());
    }

    static List<GenericStack> fluidOutput(FluidStack output) {
        return output.isEmpty() ? List.of() : List.of(new GenericStack(AEFluidKey.of(output), output.getAmount()));
    }

    static List<GenericStack> appendProduct(List<GenericStack> primary, GenericStack extra) {
        var products = new ArrayList<>(primary);
        for (int index = 0; index < products.size(); index++) {
            var product = products.get(index);
            if (product.what().equals(extra.what())) {
                products.set(index, new GenericStack(product.what(), Math.addExact(product.amount(), extra.amount())));
                return products;
            }
        }
        products.add(extra);
        return products;
    }

    @FunctionalInterface
    interface InputPort {
        long amount(AEKey key, long available);
    }

    private record PrecomputedPort(Map<AEKey, Long> candidates) implements InputPort {
        @Override
        public long amount(AEKey key, long available) {
            return candidates.getOrDefault(key, 0L);
        }
    }

    record RecipePorts(List<InputPort> inputs, Function<List<GenericStack>, List<GenericStack>> outputs,
                               long energy, int processingTicks) {
        RecipePorts(List<InputPort> inputs, Function<List<GenericStack>, List<GenericStack>> outputs, long energy) {
            this(inputs, outputs, energy, 1);
        }
    }
}
