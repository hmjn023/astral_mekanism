package astral_mekanism.generalrecipe.recipe;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import astral_mekanism.AMEConstants;
import astral_mekanism.generalrecipe.AMEFakeRecipeType;
import astral_mekanism.registries.AMEFluids;
import mekanism.api.recipes.ingredients.FluidStackIngredient;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess;
import mekanism.common.registries.MekanismFluids;
import net.darkhax.botanypots.common.api.context.BotanyPotContext;
import net.darkhax.botanypots.common.api.data.itemdrops.ItemDropProvider;
import net.darkhax.botanypots.common.api.data.recipes.crop.Crop;
import net.darkhax.botanypots.common.api.data.recipes.soil.Soil;
import net.darkhax.botanypots.common.impl.BotanyPotsMod;
import net.darkhax.botanypots.common.impl.data.recipe.crop.BasicCrop;
import net.darkhax.botanypots.common.impl.data.recipe.soil.BasicSoil;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.crafting.IntersectionIngredient;
import net.neoforged.neoforge.common.util.TriPredicate;
import net.neoforged.neoforge.fluids.FluidStack;

public class CropSoilRecipe implements Recipe<CropSoilRecipe.Input>, TriPredicate<ItemStack, ItemStack, FluidStack> {

    private final BasicCrop crop;
    private final BasicSoil soil;
    private final ResourceLocation id;
    public final int requiredTicks;
    private final int outputMultiplier;
    private final ItemStackIngredient cropIngredient;
    private final ItemStackIngredient soilIngredient;
    private final FluidStackIngredient waterIngredient;
    private final List<ItemDropProvider> drops;

    private CropSoilRecipe(ResourceLocation cropId, BasicCrop crop, ResourceLocation soilId, BasicSoil soil,
            Ingredient compatibleSoil, FluidStack fluidStack, int requiredTicks, int outputMultiplier) {
        this.crop = crop;
        this.soil = soil;
        ResourceLocation fluidId = BuiltInRegistries.FLUID.getKey(fluidStack.getFluid());
        id = AMEConstants.rl("cropsoil/" + cropId.getNamespace() + "/" + cropId.getPath()
                + "/" + soilId.getNamespace() + "/" + soilId.getPath() + "/" + fluidId.getPath());
        this.requiredTicks = Math.max(1, requiredTicks);
        this.outputMultiplier = outputMultiplier;
        cropIngredient = IngredientCreatorAccess.item().from(crop.getBasicProperties().input());
        soilIngredient = IngredientCreatorAccess.item().from(compatibleSoil);
        waterIngredient = IngredientCreatorAccess.fluid().from(fluidStack);
        drops = crop.getBasicProperties().drops();
    }

    @Override
    public boolean matches(Input input, Level level) {
        return test(input.crop(), input.soil(), input.fluid());
    }

    @Override
    public ItemStack assemble(Input input, HolderLookup.Provider lookup) {
        return getResultItem(lookup).copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider lookup) {
        return drops.stream().flatMap(drop -> drop.getDisplayItems().stream())
                .filter(stack -> !stack.isEmpty()).findFirst().orElse(ItemStack.EMPTY);
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(Ingredient.EMPTY, cropIngredient.ingredient().ingredient(), soilIngredient.ingredient().ingredient());
    }

    @Override
    public boolean isIncomplete() {
        return cropIngredient.hasNoMatchingInstances() || soilIngredient.hasNoMatchingInstances() || drops.isEmpty();
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return null;
    }

    @Override
    public RecipeType<?> getType() {
        return AMEFakeRecipeType.CROP_SOIL_FLUID;
    }

    @Override
    public boolean test(ItemStack cropStack, ItemStack soilStack, FluidStack fluidStack) {
        return cropIngredient.test(cropStack) && soilIngredient.test(soilStack) && waterIngredient.test(fluidStack);
    }

    public boolean emptyableTest(ItemStack cropStack, ItemStack soilStack, FluidStack fluidStack) {
        return (cropStack.isEmpty() || cropIngredient.testType(cropStack))
                && (soilStack.isEmpty() || soilIngredient.testType(soilStack))
                && (fluidStack.isEmpty() || waterIngredient.testType(fluidStack));
    }

    public ItemStackIngredient getCrop() {
        return cropIngredient;
    }

    public ItemStackIngredient getSoil() {
        return soilIngredient;
    }

    public FluidStackIngredient getWater() {
        return waterIngredient;
    }

    public List<ItemStack> getOutput() {
        return drops.stream().flatMap(drop -> drop.getDisplayItems().stream())
                .filter(stack -> !stack.isEmpty()).map(ItemStack::copy).toList();
    }

    public List<ItemStack> createHarvest(ServerLevel level, BlockEntity greenhouse, ItemStack cropStack, ItemStack soilStack) {
        BotanyPotContext context = new GreenhouseContext(level, greenhouse, cropStack, soilStack);
        List<ItemStack> harvest = new ArrayList<>();
        for (ItemDropProvider drop : drops) {
            drop.apply(context, level, stack -> {
                if (!stack.isEmpty()) {
                    int count = (int) Math.min(Integer.MAX_VALUE, (long) stack.getCount() * outputMultiplier);
                    harvest.add(stack.copyWithCount(count));
                }
            });
        }
        return harvest;
    }

    public static List<CropSoilRecipe> getAllRecipes(RecipeManager manager) {
        var crops = manager.getAllRecipesFor(Crop.TYPE.get());
        var soils = manager.getAllRecipesFor(Soil.TYPE.get());
        boolean antimatterAvailable = ModList.get().isLoaded("biggerstacks");
        List<CropSoilRecipe> result = new ArrayList<>();
        for (var cropHolder : crops) {
            if (!(cropHolder.value() instanceof BasicCrop crop) || crop.getBasicProperties().input().hasNoItems()
                    || crop.getBasicProperties().drops().isEmpty()) {
                continue;
            }
            for (var soilHolder : soils) {
                if (!(soilHolder.value() instanceof BasicSoil soil)) {
                    continue;
                }
                Ingredient cropSoil = crop.getBasicProperties().soil();
                Ingredient soilInput = soil.getProperties().input();
                if (cropSoil.isEmpty() || soilInput.isEmpty()) {
                    continue;
                }
                Ingredient compatibleSoil = IntersectionIngredient.of(cropSoil, soilInput);
                if (compatibleSoil.hasNoItems()) {
                    continue;
                }
                float growth = 1 + soil.getProperties().growthModifier();
                if (!(growth > 0)) {
                    continue;
                }
                result.add(new CropSoilRecipe(cropHolder.id(), crop, soilHolder.id(), soil, compatibleSoil,
                        new FluidStack(Fluids.WATER, 100), Math.round(800 / growth), 2));
                result.add(new CropSoilRecipe(cropHolder.id(), crop, soilHolder.id(), soil, compatibleSoil,
                        MekanismFluids.NUTRITIONAL_PASTE.asStack(25), Math.round(400 / growth), 6));
                if (antimatterAvailable) {
                    result.add(new CropSoilRecipe(cropHolder.id(), crop, soilHolder.id(), soil, compatibleSoil,
                            AMEFluids.ANTIMATTER_FERTILIZER.asStack(1), Math.round(200 / growth), 192000));
                }
            }
        }
        return List.copyOf(result);
    }

    public record Input(ItemStack crop, ItemStack soil, FluidStack fluid) implements RecipeInput {

        @Override
        public ItemStack getItem(int index) {
            return switch (index) {
                case 0 -> crop;
                case 1 -> soil;
                default -> throw new IndexOutOfBoundsException(index);
            };
        }

        @Override
        public int size() {
            return 2;
        }
    }

    private class GreenhouseContext implements BotanyPotContext {

        private final ServerLevel level;
        private final BlockEntity greenhouse;
        private final ItemStack seed;
        private final ItemStack soilItem;

        private GreenhouseContext(ServerLevel level, BlockEntity greenhouse, ItemStack seed, ItemStack soilItem) {
            this.level = level;
            this.greenhouse = greenhouse;
            this.seed = seed;
            this.soilItem = soilItem;
        }

        @Override
        public ItemStack getSoilItem() {
            return soilItem;
        }

        @Override
        public ItemStack getSeedItem() {
            return seed;
        }

        @Override
        public ItemStack getHarvestItem() {
            return ItemStack.EMPTY;
        }

        @Override
        public LootParams createLootParams(@Nullable BlockState state) {
            ItemStack tool = BotanyPotsMod.CONFIG.get().gameplay.default_harvest_tool.apply(level);
            return new LootParams.Builder(level)
                    .withParameter(LootContextParams.BLOCK_STATE, state == null ? greenhouse.getBlockState() : state)
                    .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(greenhouse.getBlockPos()))
                    .withParameter(LootContextParams.TOOL, tool)
                    .withParameter(LootContextParams.BLOCK_ENTITY, greenhouse)
                    .create(LootContextParamSets.BLOCK);
        }

        @Override
        public void runFunction(ResourceLocation function) {
        }

        @Override
        @Nullable
        public Player getPlayer() {
            return null;
        }

        @Override
        public ItemStack getInteractionItem() {
            return getHarvestItem();
        }

        @Override
        public int getRequiredGrowthTicks() {
            return requiredTicks;
        }

        @Override
        public boolean isServerThread() {
            return level.getServer().isSameThread();
        }

        @Override
        public Crop getCrop() {
            return crop;
        }

        @Override
        public Soil getSoil() {
            return soil;
        }

        @Override
        public ItemStack getItem(int index) {
            return switch (index) {
                case 0 -> soilItem;
                case 1 -> seed;
                case 2 -> getHarvestItem();
                default -> throw new IndexOutOfBoundsException(index);
            };
        }

        @Override
        public int size() {
            return 3;
        }
    }
}
