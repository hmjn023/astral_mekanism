package astral_mekanism.patterns.block.blockentity.appliedmachine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.LongSupplier;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.config.CondenserOutput;
import appeng.core.definitions.AEItems;
import appeng.recipes.AERecipeTypes;
import astral_mekanism.patterns.block.blockentity.appliedmachine.prefab.BEAppliedPatternMachine;
import astral_mekanism.block.blockentity.basemachine.BEAbstractMekanicalComposter;
import astral_mekanism.block.blockentity.normalmachine.BEInterstellarAntineutronicMatterReconstructionApparatus;
import astral_mekanism.config.AMEConfig;
import astral_mekanism.registries.AMEInfuseTypes;
import astral_mekanism.registries.AMERecipeTypes;
import astral_mekanism.recipes.recipe.AstralCraftingRecipe;
import astral_mekanism.util.RecipeTypeUtils;
import fixdol.mekanismelements.common.config.MSConfig;
import fr.iglee42.evolvedmekanism.config.EMConfig;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.math.MathUtils;
import mekanism.api.recipes.ChemicalChemicalToChemicalRecipe;
import mekanism.api.recipes.ChemicalCrystallizerRecipe;
import mekanism.api.recipes.ChemicalToChemicalRecipe;
import mekanism.api.recipes.ElectrolysisRecipe;
import mekanism.api.recipes.ItemStackChemicalToObjectRecipe;
import mekanism.api.recipes.ItemStackToChemicalRecipe;
import mekanism.api.recipes.ItemStackToItemStackRecipe;
import mekanism.api.recipes.SawmillRecipe;
import mekanism.api.recipes.ingredients.InputIngredient;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.block.attribute.AttributeEnergy;
import mekanism.common.config.MekanismConfig;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.util.ChemicalUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;

public class BEAppliedPatternProcessor extends BEAppliedPatternMachine {
    protected final Kind kind;

    public BEAppliedPatternProcessor(Holder<Block> block, BlockPos pos, BlockState state, Kind kind) {
        super(block, pos, state, kind.energyUsage());
        this.kind = kind;
    }

    @Override
    public int getInputSlotCount() {
        return kind.inputs;
    }

    @Override
    public int getOutputSlotCount() {
        return kind.outputs;
    }

    @Override
    public int getMachineInventoryOffset() {
        return kind == Kind.ESSENTIAL_CRAFTER ? 42 : 0;
    }

    @Override
    protected boolean usesProcessingEnergy() {
        return kind.usesProcessingEnergy();
    }

    @Override
    protected long processingOperationsPerTick() {
        return kind.isAvailable() ? super.processingOperationsPerTick() : 0;
    }

    @Override
    protected Batch findBatch(Map<AEKey, Long> inputs, Map<AEKey, Long> declaredOutputs) {
        if (kind == Kind.MATTER_CONDENSER) {
            return condenseMatter(inputs, declaredOutputs);
        }
        if (kind.inputs == 2) {
            return fromPair(inputs, declaredOutputs);
        }
        var entry = inputs.entrySet().iterator().next();
        return switch (entry.getKey()) {
            case AEItemKey item -> fromItem(item, entry.getValue(), declaredOutputs);
            case MekanismKey chemical -> fromChemical(chemical, entry.getValue(), declaredOutputs);
            case AEFluidKey fluid -> fromFluid(fluid, entry.getValue(), declaredOutputs);
            default -> null;
        };
    }

    private static Batch condenseMatter(Map<AEKey, Long> inputs, Map<AEKey, Long> declared) {
        var output = declared.entrySet().iterator().next();
        int requiredPower;
        if (AEItemKey.of(AEItems.MATTER_BALL).equals(output.getKey())) {
            requiredPower = CondenserOutput.MATTER_BALLS.requiredPower;
        } else if (AEItemKey.of(AEItems.SINGULARITY).equals(output.getKey())) {
            requiredPower = CondenserOutput.SINGULARITY.requiredPower;
        } else {
            return null;
        }
        long operations = output.getValue();
        long remainingPower = requiredPower;
        var perOperation = new LinkedHashMap<AEKey, Long>();
        for (var input : inputs.entrySet()) {
            if (input.getValue() % operations != 0) {
                return null;
            }
            long amount = input.getValue() / operations;
            int perUnit = switch (input.getKey()) {
                case AEItemKey ignored -> 1;
                case AEFluidKey fluid -> fluid.getAmountPerOperation();
                default -> 0;
            };
            if (amount <= 0 || perUnit <= 0 || amount % perUnit != 0 || amount / perUnit > remainingPower) {
                return null;
            }
            remainingPower -= amount / perUnit;
            perOperation.put(input.getKey(), amount);
        }
        return remainingPower == 0
                ? matchBatch(inputs, perOperation, List.of(new GenericStack(output.getKey(), 1L)), declared, 0)
                : null;
    }

    private Batch fromItem(AEItemKey key, long amount, Map<AEKey, Long> declared) {
        var sample = key.toStack((int) Math.min(amount, Integer.MAX_VALUE));
        return switch (kind) {
            case ENRICHMENT_CHAMBER -> single(MekanismRecipeType.ENRICHING.getRecipeType(), key, amount, sample,
                    ItemStackToItemStackRecipe::getInput, (recipe, input) -> itemOutput(recipe.getOutput(input)), declared);
            case ITEM_COMPRESSOR -> single(AMERecipeTypes.ITEM_COMPRESSING.getRecipeType(), key, amount, sample,
                    ItemStackToItemStackRecipe::getInput, (recipe, input) -> itemOutput(recipe.getOutput(input)), declared);
            case ITEM_UNZIPPER -> single(AMERecipeTypes.ITEM_UNZIPPING.getRecipeType(), key, amount, sample,
                    ItemStackToItemStackRecipe::getInput, (recipe, input) -> itemOutput(recipe.getOutput(input)), declared);
            case CHEMICAL_OXIDIZER -> single(MekanismRecipeType.OXIDIZING.getRecipeType(), key, amount, sample,
                    ItemStackToChemicalRecipe::getInput, (recipe, input) -> chemicalOutput(recipe.getOutput(input)), declared);
            case GAS_SYNTHESIZER, INFUSE_SYNTHESIZER -> synthesize(key, amount, sample, declared);
            case CHARGER -> charge(key, amount, declared);
            case SMELTER -> smelt(key, amount, declared);
            case PRECISION_SAWMILL -> saw(key, amount, sample, declared);
            case COMPOSTER -> {
                int required = BEAbstractMekanicalComposter.getRecipeInputAmount(sample);
                yield required > 0 ? matchBatch(Map.of(key, amount), Map.of(key, (long) required),
                        Items.BONE_MEAL.getDefaultInstance(), declared) : null;
            }
            default -> null;
        };
    }

    private Batch fromPair(Map<AEKey, Long> inputs, Map<AEKey, Long> declared) {
        if (kind == Kind.CHEMICAL_INFUSER) {
            if (inputs.size() == 1 && inputs.keySet().iterator().next() instanceof MekanismKey only) {
                return infuse(inputs, declared, only, only);
            }
            var keys = inputs.keySet().iterator();
            if (inputs.size() == 2 && keys.next() instanceof MekanismKey left && keys.next() instanceof MekanismKey right) {
                var batch = infuse(inputs, declared, left, right);
                return batch != null ? batch : infuse(inputs, declared, right, left);
            }
            return null;
        }
        if (inputs.size() != 2) {
            return null;
        }
        var keys = inputs.keySet().iterator();
        var first = keys.next();
        var second = keys.next();
        if (first instanceof MekanismKey) {
            var chemical = first;
            first = second;
            second = chemical;
        }
        if (!(second instanceof MekanismKey chemical)) {
            return null;
        }
        if (first instanceof AEFluidKey fluid && kind == Kind.CHEMICAL_WASHER) {
            return wash(inputs, declared, fluid, chemical);
        }
        if (!(first instanceof AEItemKey item)) {
            return null;
        }
        return switch (kind) {
            case CHEMICAL_INJECTION_CHAMBER -> itemChemical(MekanismRecipeType.INJECTING.getRecipeType(), inputs, declared,
                    item, chemical, 20, BEAppliedPatternProcessor::itemOutput);
            case OSMIUM_COMPRESSOR -> itemChemical(MekanismRecipeType.COMPRESSING.getRecipeType(), inputs, declared,
                    item, chemical, 200, BEAppliedPatternProcessor::itemOutput);
            case PURIFICATION_CHAMBER -> itemChemical(MekanismRecipeType.PURIFYING.getRecipeType(), inputs, declared,
                    item, chemical, 20, BEAppliedPatternProcessor::itemOutput);
            case METALLURGIC_INFUSER -> itemChemical(MekanismRecipeType.METALLURGIC_INFUSING.getRecipeType(), inputs, declared,
                    item, chemical, 1, BEAppliedPatternProcessor::itemOutput);
            case DISSOLUTION_CHAMBER -> itemChemical(MekanismRecipeType.DISSOLUTION.getRecipeType(), inputs, declared,
                    item, chemical, 10, BEAppliedPatternProcessor::chemicalOutput);
            case ANTIPROTONIC_NUCLEOSYNTHESIZER -> itemChemical(MekanismRecipeType.NUCLEOSYNTHESIZING.getRecipeType(), inputs, declared,
                    item, chemical, 1, BEAppliedPatternProcessor::itemOutput);
            case PAINTING_MACHINE -> itemChemical(MekanismRecipeType.PAINTING.getRecipeType(), inputs, declared,
                    item, chemical, 1, BEAppliedPatternProcessor::itemOutput);
            default -> null;
        };
    }

    private <T, R extends ItemStackChemicalToObjectRecipe<T>> Batch itemChemical(RecipeType<R> type,
            Map<AEKey, Long> inputs, Map<AEKey, Long> declared, AEItemKey itemKey, MekanismKey chemicalKey,
            int chemicalMultiplier, Function<T, List<GenericStack>> products) {
        var item = itemKey.toStack((int) Math.min(inputs.get(itemKey), Integer.MAX_VALUE));
        var chemical = chemicalKey.withAmount(inputs.get(chemicalKey));
        for (var holder : level.getRecipeManager().getAllRecipesFor(type)) {
            var recipe = holder.value();
            var matchedItem = recipe.getItemInput().getMatchingInstance(item);
            var matchedChemical = recipe.getChemicalInput().getMatchingInstance(chemical);
            if (matchedItem.isEmpty() || matchedChemical.isEmpty() || matchedChemical.getAmount() > chemical.getAmount() / chemicalMultiplier) {
                continue;
            }
            long chemicalAmount = matchedChemical.getAmount() * chemicalMultiplier;
            var batch = matchBatch(inputs, Map.of(itemKey, (long) matchedItem.getCount(), chemicalKey, chemicalAmount),
                    products.apply(recipe.getOutput(matchedItem, chemicalKey.withAmount(chemicalAmount))), declared, 0);
            if (batch != null) {
                return batch;
            }
        }
        return null;
    }

    private Batch infuse(Map<AEKey, Long> inputs, Map<AEKey, Long> declared, MekanismKey leftKey, MekanismKey rightKey) {
        for (var holder : level.getRecipeManager().getAllRecipesFor(MekanismRecipeType.CHEMICAL_INFUSING.getRecipeType())) {
            ChemicalChemicalToChemicalRecipe recipe = holder.value();
            var left = recipe.getLeftInput().getMatchingInstance(leftKey.withAmount(inputs.get(leftKey)));
            var right = recipe.getRightInput().getMatchingInstance(rightKey.withAmount(inputs.get(rightKey)));
            if (left.isEmpty() || right.isEmpty()) {
                continue;
            }
            Map<AEKey, Long> required;
            if (leftKey.equals(rightKey)) {
                if (left.getAmount() > Long.MAX_VALUE - right.getAmount()) {
                    continue;
                }
                required = Map.of(leftKey, left.getAmount() + right.getAmount());
            } else {
                required = Map.of(leftKey, left.getAmount(), rightKey, right.getAmount());
            }
            var batch = matchBatch(inputs, required, chemicalOutput(recipe.getOutput(left, right)), declared, 0);
            if (batch != null) {
                return batch;
            }
        }
        return null;
    }

    private Batch wash(Map<AEKey, Long> inputs, Map<AEKey, Long> declared, AEFluidKey fluidKey, MekanismKey chemicalKey) {
        FluidStack fluid = fluidKey.toStack((int) Math.min(inputs.get(fluidKey), Integer.MAX_VALUE));
        var chemical = chemicalKey.withAmount(inputs.get(chemicalKey));
        for (var holder : level.getRecipeManager().getAllRecipesFor(MekanismRecipeType.WASHING.getRecipeType())) {
            var recipe = holder.value();
            var matchedFluid = recipe.getFluidInput().getMatchingInstance(fluid);
            var matchedChemical = recipe.getChemicalInput().getMatchingInstance(chemical);
            if (matchedFluid.isEmpty() || matchedChemical.isEmpty()) {
                continue;
            }
            var batch = matchBatch(inputs, Map.of(fluidKey, (long) matchedFluid.getAmount(), chemicalKey, matchedChemical.getAmount()),
                    chemicalOutput(recipe.getOutput(matchedFluid, matchedChemical)), declared, 0);
            if (batch != null) {
                return batch;
            }
        }
        return null;
    }

    private Batch saw(AEItemKey key, long amount, ItemStack sample, Map<AEKey, Long> declared) {
        for (var holder : level.getRecipeManager().getAllRecipesFor(MekanismRecipeType.SAWING.getRecipeType())) {
            SawmillRecipe recipe = holder.value();
            var ingredient = recipe.getInput();
            if (!ingredient.test(sample)) {
                continue;
            }
            double chance = recipe.getSecondaryChance();
            int multiplier = chance > 0 ? (int) Math.ceil(1 / chance) : 1;
            long required = (long) ingredient.getNeededAmount(sample) * multiplier;
            if (required > sample.getCount()) {
                continue;
            }
            var products = new ArrayList<GenericStack>(2);
            var main = recipe.getOutput(key.toStack((int) required)).getMainOutput();
            if (!main.isEmpty()) {
                products.add(new GenericStack(AEItemKey.of(main), (long) main.getCount() * multiplier));
            }
            var extras = recipe.getSecondaryOutputDefinition();
            if (!extras.isEmpty() && !extras.getFirst().isEmpty()) {
                var extra = GenericStack.fromItemStack(extras.getFirst());
                if (!products.isEmpty() && products.getFirst().what().equals(extra.what())) {
                    products.set(0, new GenericStack(extra.what(), products.getFirst().amount() + extra.amount()));
                } else {
                    products.add(extra);
                }
            }
            var batch = matchBatch(Map.of(key, amount), Map.of(key, required), products, declared, 0);
            if (batch != null) {
                return batch;
            }
        }
        return null;
    }

    private Batch fromChemical(MekanismKey key, long amount, Map<AEKey, Long> declared) {
        var sample = key.withAmount(amount);
        return switch (kind) {
            case CRYSTALLIZER -> single(MekanismRecipeType.CRYSTALLIZING.getRecipeType(), key, amount, sample,
                    ChemicalCrystallizerRecipe::getInput, (recipe, input) -> itemOutput(recipe.getOutput(input)), declared);
            case ISOTOPIC_CENTRIFUGE -> chemicalConversion(MekanismRecipeType.CENTRIFUGING.getRecipeType(), key, amount,
                    sample, declared);
            case NEUTRON_ACTIVATOR -> chemicalConversion(MekanismRecipeType.ACTIVATING.getRecipeType(), key, amount,
                    sample, declared);
            case SPS -> chemicalConversion(AMERecipeTypes.SPS_RECIPE.getRecipeType(), key, amount, sample, declared);
            case GAS_CONVERTER -> chemicalConversion(AMERecipeTypes.GAS_CONVERSION.getRecipeType(), key, amount, sample, declared);
            case ROTARY_CONDENSENTRATOR -> single(MekanismRecipeType.ROTARY.getRecipeType(), key, amount, sample,
                    recipe -> recipe.hasChemicalToFluid() ? recipe.getChemicalInput() : null,
                    (recipe, input) -> {
                        var fluid = recipe.getFluidOutput(input);
                        return fluid.isEmpty() ? List.of() : List.of(new GenericStack(AEFluidKey.of(fluid), fluid.getAmount()));
                    }, declared);
            default -> null;
        };
    }

    private Batch synthesize(AEItemKey key, long amount, ItemStack sample, Map<AEKey, Long> declared) {
        var recipe = RecipeTypeUtils.findChemicalConversion(level, sample, kind == Kind.INFUSE_SYNTHESIZER, true);
        if (recipe == null) {
            return null;
        }
        var matched = recipe.getInput().getMatchingInstance(sample);
        return matched.isEmpty() ? null : matchBatch(Map.of(key, amount), Map.of(key, (long) matched.getCount()),
                chemicalOutput(recipe.getOutput(matched)), declared, 0);
    }

    private Batch fromFluid(AEFluidKey key, long amount, Map<AEKey, Long> declared) {
        var sample = key.toStack((int) Math.min(amount, Integer.MAX_VALUE));
        return switch (kind) {
            case ELECTROLYTIC_SEPARATOR -> single(MekanismRecipeType.SEPARATING.getRecipeType(), key, amount, sample,
                    ElectrolysisRecipe::getInput, (recipe, input) -> {
                        var products = recipe.getOutput(input);
                        return chemicalOutputs(products.left(), products.right());
                    }, declared);
            case ROTARY_CONDENSENTRATOR -> single(MekanismRecipeType.ROTARY.getRecipeType(), key, amount, sample,
                    recipe -> recipe.hasFluidToChemical() ? recipe.getFluidInput() : null,
                    (recipe, input) -> chemicalOutput(recipe.getChemicalOutput(input)), declared);
            default -> null;
        };
    }

    private Batch chemicalConversion(RecipeType<ChemicalToChemicalRecipe> type, MekanismKey key, long amount,
            ChemicalStack sample, Map<AEKey, Long> declared) {
        return single(type, key, amount, sample, ChemicalToChemicalRecipe::getInput,
                (recipe, input) -> chemicalOutput(recipe.getOutput(input)), declared);
    }

    private <I extends RecipeInput, R extends Recipe<I>, S> Batch single(RecipeType<R> type, AEKey key, long amount, S sample,
            Function<R, InputIngredient<S>> ingredientFor, BiFunction<R, S, List<GenericStack>> productsFor,
            Map<AEKey, Long> declared) {
        for (var holder : level.getRecipeManager().getAllRecipesFor(type)) {
            var recipe = holder.value();
            var ingredient = ingredientFor.apply(recipe);
            if (ingredient == null) {
                continue;
            }
            long required = ingredient.getNeededAmount(sample);
            if (required <= 0 || required > amount || !ingredient.test(sample)) {
                continue;
            }
            var batch = matchBatch(Map.of(key, amount), Map.of(key, required),
                    productsFor.apply(recipe, ingredient.getMatchingInstance(sample)), declared, 0);
            if (batch != null) {
                return batch;
            }
        }
        return null;
    }

    private Batch charge(AEItemKey key, long amount, Map<AEKey, Long> declared) {
        var sample = key.toStack();
        for (var holder : level.getRecipeManager().getAllRecipesFor(AERecipeTypes.CHARGER)) {
            var recipe = holder.value();
            if (recipe.getIngredient().test(sample)) {
                var batch = matchBatch(Map.of(key, amount), Map.of(key, 1L), recipe.getResultItem(), declared);
                if (batch != null) {
                    return batch;
                }
            }
        }
        return null;
    }

    private Batch smelt(AEItemKey key, long amount, Map<AEKey, Long> declared) {
        var sample = new SingleRecipeInput(key.toStack());
        for (var holder : level.getRecipeManager().getRecipesFor(RecipeType.SMELTING, sample, level)) {
            var recipe = holder.value();
            var item = recipe.getResultItem(level.registryAccess());
            if (item.isEmpty()) {
                continue;
            }
            var products = new ArrayList<GenericStack>(2);
            products.add(GenericStack.fromItemStack(item));
            long experience = (long) (recipe.getExperience() * 100);
            if (experience > 0) {
                products.add(new GenericStack(MekanismKey.of(AMEInfuseTypes.XP.asStack(1)), experience));
            }
            var batch = matchBatch(Map.of(key, amount), Map.of(key, 1L), products, declared, 0);
            if (batch != null) {
                return batch;
            }
        }
        return null;
    }

    protected static List<GenericStack> itemOutput(ItemStack item) {
        return item.isEmpty() ? List.of() : List.of(GenericStack.fromItemStack(item));
    }

    protected static List<GenericStack> chemicalOutput(ChemicalStack chemical) {
        return chemical.isEmpty() ? List.of() : List.of(new GenericStack(MekanismKey.of(chemical), chemical.getAmount()));
    }

    static List<GenericStack> chemicalOutputs(ChemicalStack first, ChemicalStack second) {
        if (first.isEmpty()) {
            return chemicalOutput(second);
        }
        if (second.isEmpty()) {
            return chemicalOutput(first);
        }
        var firstKey = MekanismKey.of(first);
        var secondKey = MekanismKey.of(second);
        if (firstKey.equals(secondKey)) {
            return first.getAmount() <= Long.MAX_VALUE - second.getAmount()
                    ? List.of(new GenericStack(firstKey, first.getAmount() + second.getAmount())) : List.of();
        }
        return List.of(new GenericStack(firstKey, first.getAmount()), new GenericStack(secondKey, second.getAmount()));
    }

    public enum Kind {
        CHARGER("mekanical_charger", () -> MathUtils.multiplyClamped(AMEConfig.usage.mekanicalCherger.get(), 60), 1),
        CHEMICAL_OXIDIZER("chemical_oxidizer", () -> MathUtils.multiplyClamped(MekanismConfig.usage.chemicalOxidizer.get(), 200), 1),
        CRYSTALLIZER("crystallizer", () -> MekanismConfig.usage.chemicalCrystallizer.get(), 1),
        ELECTROLYTIC_SEPARATOR("electrolytic_separator", () -> MathUtils.multiplyClamped(ChemicalUtil.hydrogenEnergyDensity(), 2), 2),
        ENRICHMENT_CHAMBER("enrichment_chamber", () -> MathUtils.multiplyClamped(MekanismConfig.usage.enrichmentChamber.get(), 200), 1),
        ISOTOPIC_CENTRIFUGE("isotopic_centrifuge", () -> MekanismConfig.usage.isotopicCentrifuge.get(), 1),
        NEUTRON_ACTIVATOR("neutron_activator", () -> 0, 1),
        ROTARY_CONDENSENTRATOR("rotary_condensentrator", () -> MekanismConfig.usage.rotaryCondensentrator.get(), 1),
        SMELTER("smelter", () -> MekanismConfig.usage.energizedSmelter.get(), 2),
        SPS("sps", () -> MathUtils.multiplyClamped(MekanismConfig.general.spsEnergyPerInput.get(), 1000), 1),
        CHEMICAL_INJECTION_CHAMBER("chemical_injection_chamber", () -> MekanismConfig.usage.chemicalInjectionChamber.get(), 2, 1),
        OSMIUM_COMPRESSOR("osmium_compressor", () -> MekanismConfig.usage.osmiumCompressor.get(), 2, 1),
        PURIFICATION_CHAMBER("purification_chamber", () -> MekanismConfig.usage.purificationChamber.get(), 2, 1),
        METALLURGIC_INFUSER("metallurgic_infuser", () -> MekanismConfig.usage.metallurgicInfuser.get(), 2, 1),
        CHEMICAL_INFUSER("chemical_infuser", () -> MekanismConfig.usage.chemicalInfuser.get(), 2, 1),
        CHEMICAL_WASHER("chemical_washer", () -> MekanismConfig.usage.chemicalWasher.get(), 2, 1),
        DISSOLUTION_CHAMBER("dissolution_chamber", () -> MekanismConfig.usage.chemicalDissolutionChamber.get(), 2, 1),
        ANTIPROTONIC_NUCLEOSYNTHESIZER("antiprotonic_nucleosynthesizer", () -> MekanismConfig.usage.antiprotonicNucleosynthesizer.get(), 2, 1),
        PRECISION_SAWMILL("precision_sawmill", () -> MekanismConfig.usage.precisionSawmill.get(), 2),
        FLUID_INFUSER("fluid_infuser", () -> AMEConfig.usage.fluidInfuser.get(), 2, 1),
        INFUSING_CONDENSENTRATOR("infusing_condensentrator", () -> AMEConfig.usage.greenHouse.get(), 2, 1),
        ALLOYER("alloyer", () -> MekanismConfig.usage.combiner.get(), 3, 1),
        CHEMIXER("chemixer", () -> MekanismConfig.usage.combiner.get(), 3, 1),
        APT("apt", () -> MathUtils.multiplyClamped(EMConfig.general.aptEnergyConsumption.get(), 100), 2, 1),
        SOLIDIFICATION_CHAMBER("solidification_chamber", () -> MekanismConfig.usage.pressurizedReactionBase.get(), 3, 2),
        RADIATION_IRRADIATOR("radiation_irradiator", () -> MSConfig.usageConfig.radiationIrradiator.get(), 2, 1),
        REACTION_CHAMBER("reaction_chamber", () -> AMEConfig.usage.aaeReactionChamber.get(), 10, 2),
        MEKANICAL_INSCRIBER("mekanical_inscriber", () -> AMEConfig.usage.mekanicalInscriber.get(), 3, 3),
        COMPOSTER("composter", () -> 0, 1),
        ITEM_COMPRESSOR("item_compressor", () -> 0, 1),
        ITEM_UNZIPPER("item_unzipper", () -> 0, 1),
        GAS_CONVERTER("gas_converter", () -> 0, 1),
        GAS_SYNTHESIZER("gas_synthesizer", () -> 0, 1),
        INFUSE_SYNTHESIZER("infuse_synthesizer", () -> 0, 1),
        TRANSFORMER("transformer", () -> AMEConfig.usage.transformer.get(), 5, 7),
        ESSENTIAL_CRAFTER("essential_crafter", () -> AMEConfig.usage.essentialCrafter.get(), AstralCraftingRecipe.SLOT_COUNT + 2, 1),
        MATTER_RECONSTRUCTION("matter_reconstruction",
                () -> BEInterstellarAntineutronicMatterReconstructionApparatus.BASE_ENERGY_PER_TICK, 3, 3),
        PAINTING_MACHINE("painting_machine", () -> MathUtils.multiplyClamped(MekanismConfig.usage.paintingMachine.get(), 200), 2, 1),
        MATTER_CONDENSER("matter_condenser", () -> 0, 27, 1),
        IF_DISSOLUTION_CHAMBER("if_dissolution_chamber", () -> 0, 9, 2),
        SQUEEZER("squeezer", "ame_dynamics", "astral_squeezer", 1, 4),
        DRYING_BASIN("drying_basin", "ame_dynamics", "astral_drying_basin", 2, 2),
        MOLECULAR_METAMORPHER("molecular_metamorpher", "ame_cognition", "astral_molecular_metamorpher", 4, 4),
        VALINE_REACTOR("valine_reactor", "ame_the_valine", "valine_reactor", 2, 3);

        public final String id;
        private final LongSupplier energy;
        private final int inputs;
        private final int outputs;
        public final ResourceLocation addonBase;

        Kind(String id, LongSupplier energy, int outputs) {
            this(id, energy, 1, outputs);
        }

        Kind(String id, LongSupplier energy, int inputs, int outputs) {
            this(id, energy, inputs, outputs, null);
        }

        Kind(String id, String addon, String machine, int inputs, int outputs) {
            this(id, () -> 0, inputs, outputs, ResourceLocation.fromNamespaceAndPath(addon, machine));
        }

        Kind(String id, LongSupplier energy, int inputs, int outputs, ResourceLocation addonBase) {
            this.id = id;
            this.energy = energy;
            this.inputs = inputs;
            this.outputs = outputs;
            this.addonBase = addonBase;
        }

        public BEAppliedPatternProcessor create(Holder<Block> block, BlockPos pos, BlockState state) {
            return switch (this) {
                case SQUEEZER, DRYING_BASIN -> new BEAppliedPatternDynamics(block, pos, state, this);
                case MOLECULAR_METAMORPHER -> new BEAppliedPatternMetamorpher(block, pos, state);
                case VALINE_REACTOR -> new BEAppliedPatternValineReactor(block, pos, state);
                case FLUID_INFUSER, INFUSING_CONDENSENTRATOR, ALLOYER, CHEMIXER, APT,
                        SOLIDIFICATION_CHAMBER, RADIATION_IRRADIATOR, REACTION_CHAMBER, MEKANICAL_INSCRIBER, TRANSFORMER,
                        ESSENTIAL_CRAFTER, MATTER_RECONSTRUCTION, IF_DISSOLUTION_CHAMBER ->
                    new BEAppliedPatternAdvancedProcessor(block, pos, state, this);
                default -> new BEAppliedPatternProcessor(block, pos, state, this);
            };
        }

        public boolean isAvailable() {
            return addonBase != null ? ModList.get().isLoaded(addonBase.getNamespace())
                    : this != IF_DISSOLUTION_CHAMBER || ModList.get().isLoaded("industrialforegoing");
        }

        long energyUsage() {
            if (addonBase != null && usesProcessingEnergy()) {
                // Use the configured Astral machine cost, in joules, including server overrides.
                return Attribute.get(BuiltInRegistries.BLOCK.get(addonBase), AttributeEnergy.class).getUsage();
            }
            return energy.getAsLong();
        }

        public boolean usesProcessingEnergy() {
            return switch (this) {
                case NEUTRON_ACTIVATOR, COMPOSTER, ITEM_COMPRESSOR, ITEM_UNZIPPER, GAS_CONVERTER,
                        GAS_SYNTHESIZER, INFUSE_SYNTHESIZER, MATTER_CONDENSER, MOLECULAR_METAMORPHER, VALINE_REACTOR -> false;
                default -> true;
            };
        }
    }
}
