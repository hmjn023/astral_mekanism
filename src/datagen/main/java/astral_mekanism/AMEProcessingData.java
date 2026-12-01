package astral_mekanism;


import java.util.List;

import fixdol.mekanismelements.common.registries.MSGases;
import com.jerry.mekextras.common.registries.ExtraBlocks;
import com.jerry.mekextras.common.registries.ExtraItems;
import com.jerry.mekextras.common.resource.ExtraResource;
import com.jerry.mekextras.common.resource.ore.ExtraOreType;

import appeng.core.definitions.AEItems;
import astral_mekanism.recipe.builder.ReconstructionRecipeBuilder;
import astral_mekanism.registries.AMEBlocks;
import astral_mekanism.registries.AMEFluids;
import astral_mekanism.registries.AMEGases;
import astral_mekanism.registries.AMEInfuseTypes;
import astral_mekanism.registries.AMEItems;
import astral_mekanism.registries.AMESlurries;
import astral_mekanism.registryenum.AMEProcessableMaterialType;
import astral_mekanism.registryenum.AMEProcessingItemStates;
import mekanism.api.datagen.recipe.builder.ChemicalCrystallizerRecipeBuilder;
import mekanism.api.datagen.recipe.builder.ChemicalDissolutionRecipeBuilder;
import mekanism.api.datagen.recipe.builder.FluidChemicalToChemicalRecipeBuilder;
import mekanism.api.datagen.recipe.builder.ItemStackChemicalToItemStackRecipeBuilder;
import mekanism.api.datagen.recipe.builder.ItemStackToItemStackRecipeBuilder;
import mekanism.api.datagen.recipe.builder.NucleosynthesizingRecipeBuilder;
import mekanism.api.recipes.ingredients.FluidStackIngredient;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import mekanism.api.recipes.ingredients.ChemicalStackIngredient;
import mekanism.api.recipes.ingredients.creator.IChemicalStackIngredientCreator;
import mekanism.api.recipes.ingredients.creator.IFluidStackIngredientCreator;
import mekanism.api.recipes.ingredients.creator.IItemStackIngredientCreator;
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.registries.MekanismItems;
import mekanism.common.resource.PrimaryResource;
import mekanism.common.resource.ResourceType;
import mekanism.common.resource.ore.OreType;
import mekanism.generators.common.registries.GeneratorsChemicals;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

public enum AMEProcessingData {
    IRON(AMEProcessableMaterialType.IRON, PrimaryResource.IRON, Items.IRON_INGOT, Items.IRON_ORE),
    GOLD(AMEProcessableMaterialType.GOLD, PrimaryResource.GOLD, Items.GOLD_INGOT, Items.GOLD_ORE),
    COPPER(AMEProcessableMaterialType.COPPER, PrimaryResource.COPPER, Items.COPPER_INGOT, Items.COPPER_ORE),
    NETHERITE(AMEProcessableMaterialType.NETHERITE, MekanismItems.NETHERITE_DUST, Items.NETHERITE_INGOT,
            AMEBlocks.NETHERITE_ORE),
    OSMIUM(AMEProcessableMaterialType.OSMIUM, PrimaryResource.OSMIUM),
    TIN(AMEProcessableMaterialType.TIN, PrimaryResource.TIN),
    LEAD(AMEProcessableMaterialType.LEAD, PrimaryResource.LEAD),
    URANIUM(AMEProcessableMaterialType.URANIUM, PrimaryResource.URANIUM),
    NAQUADAH(AMEProcessableMaterialType.NAQUADAH,
            ExtraItems.PROCESSED_RESOURCES.get(ResourceType.DUST, ExtraResource.NAQUADAH),
            ExtraItems.PROCESSED_RESOURCES.get(ResourceType.INGOT, ExtraResource.NAQUADAH),
            ExtraBlocks.ORES.get(ExtraOreType.NAQUADAH).stone()),
    COAL(AMEProcessableMaterialType.COAL, MekanismItems.COAL_DUST, Items.COAL, Items.COAL_ORE),
    DIAMOND(AMEProcessableMaterialType.DIAMOND, MekanismItems.DIAMOND_DUST, Items.DIAMOND, Items.DIAMOND_ORE),
    EMERALD(AMEProcessableMaterialType.EMERALD, MekanismItems.EMERALD_DUST, Items.EMERALD, Items.EMERALD_ORE),
    REDSTONE(AMEProcessableMaterialType.REDSTONE, Items.REDSTONE, Items.REDSTONE, Items.REDSTONE_ORE),
    LAPIS_LAZULI(AMEProcessableMaterialType.LAPIS_LAZULI, MekanismItems.LAPIS_LAZULI_DUST, Items.LAPIS_LAZULI,
            Items.LAPIS_ORE),
    QUARTZ(AMEProcessableMaterialType.QUARTZ, MekanismItems.QUARTZ_DUST, Items.QUARTZ, Items.NETHER_QUARTZ_ORE),
    FLUORITE(AMEProcessableMaterialType.FLUORITE, MekanismItems.FLUORITE_DUST, MekanismItems.FLUORITE_GEM,
            MekanismBlocks.ORES.get(OreType.FLUORITE).stone()),
    AMETHYST(AMEProcessableMaterialType.AMETHYST, AMEItems.AMETHYST_DUST, Items.AMETHYST_SHARD, AMEBlocks.AMETHYST_ORE),
    CERTUS_QUARTZ(AMEProcessableMaterialType.CERTUS_QUARTZ, AEItems.CERTUS_QUARTZ_DUST, AEItems.CERTUS_QUARTZ_CRYSTAL,
            AMEBlocks.CERTUS_QUARTS_ORE),
            ;

    public final AMEProcessableMaterialType type;
    public final ItemLike dustItem;
    public final ItemLike finalItem;
    public final ItemLike ore;

    private AMEProcessingData(AMEProcessableMaterialType type, ItemLike dustItem, ItemLike finalItem, ItemLike ore) {
        this.type = type;
        this.dustItem = dustItem;
        this.finalItem = finalItem;
        this.ore = ore;
    }

    private AMEProcessingData(AMEProcessableMaterialType type, PrimaryResource primaryResource,
            ItemLike finalItem, ItemLike ore) {
        this.type = type;
        this.dustItem = MekanismItems.PROCESSED_RESOURCES.get(ResourceType.DUST, primaryResource);
        this.finalItem = finalItem;
        this.ore = ore;
    }

    private AMEProcessingData(AMEProcessableMaterialType type, PrimaryResource primaryResource) {
        this.type = type;
        this.dustItem = MekanismItems.PROCESSED_RESOURCES.get(ResourceType.DUST, primaryResource);
        this.finalItem = MekanismItems.PROCESSED_RESOURCES.get(ResourceType.INGOT, primaryResource);
        this.ore = MekanismBlocks.ORES.get(OreType.get(primaryResource)).stone();
    }

    public static void buildRecipes(RecipeOutput consumer) {
        IItemStackIngredientCreator iCreator = IngredientCreatorAccess.item();
        IChemicalStackIngredientCreator chemicalCreator = IngredientCreatorAccess.chemicalStack();
        IFluidStackIngredientCreator fCreator = IngredientCreatorAccess.fluid();
        final ChemicalStackIngredient SINGULARITY_ACID = chemicalCreator.from(AMEGases.SINGULARITY_ACID.asStack(1));
        final FluidStackIngredient WISDOM_RIVULET = fCreator.from(AMEFluids.WISDOM_RIVULET.asStack(1));
        final FluidStackIngredient REFINED_ASTRAL_ETHER = fCreator
                .from(AMEFluids.REFINED_ASTRAL_ETHER.asStack(1));
        final ChemicalStackIngredient AQUA_REGIA = chemicalCreator.fromHolders(1L, MSGases.AQUA_REGIA, AMEGases.AQUA_REGIA);
        final ChemicalStackIngredient NITRIC_ACID = chemicalCreator.from(MSGases.NITRIC_ACID.asStack(1));
        final ChemicalStackIngredient SPARKLING_SINGULARITY_RIVULET = chemicalCreator
                .from(AMEGases.SPARKLING_SINGULARITY_RIVULET.asStack(5));
        final ChemicalStackIngredient ANTIMATTER = chemicalCreator.from(MekanismChemicals.ANTIMATTER.asStack(5));
        final ChemicalStackIngredient INTERSTELLER_ANTIMATTER = chemicalCreator.from(AMEGases.INTERSTELLAR_ANTIMATTER.asStack(1));
        for (AMEProcessingData pData : values()) {
            String processingLoc = "unique_processing/" + pData.type.name;
            String starlightLoc = "starlight/" + pData.type.name;
            TagKey<Item> feedstockTag = ItemTags.create(AMEConstants.rl("feedstocks/" + pData.type.name));
            ItemStackIngredient feedstock = iCreator.from(feedstockTag);
            ReconstructionRecipeBuilder.reconstruction(feedstock,
                    REFINED_ASTRAL_ETHER,
                    INTERSTELLER_ANTIMATTER,
                    1,
                    new ItemStack(AMEBlocks.RECONSTRUCTED_ORE.get(pData.type), 50),
                    GeneratorsChemicals.FUSION_FUEL.asStack(1000000))
                    .setItemNotConsumed(false)
                    .build(consumer, AMEConstants.rl(processingLoc + "/reconstruction"));
            NucleosynthesizingRecipeBuilder.nucleosynthesizing(iCreator.from(1, List.of(feedstockTag,
                    ItemTags.create(AMEConstants.rl("reconstructed_ores/" + pData.type.name)))),
                    ANTIMATTER,
                    new ItemStack(AMEBlocks.ENRICHED_ORE.get(pData.type), 25),
                    2, true)
                    .build(consumer, AMEConstants.rl(processingLoc + "/nucleosynthesizing"));
            ItemStackChemicalToItemStackRecipeBuilder.compressing(iCreator.from(1, List.of(feedstockTag,
                    ItemTags.create(AMEConstants.rl("enriched_ores/" + pData.type.name)))),
                    SPARKLING_SINGULARITY_RIVULET,
                    new ItemStack(AMEBlocks.SPARKLING_ORE.get(pData.type), 20), true)
                    .build(consumer, AMEConstants.rl(processingLoc + "/compressing"));
            ChemicalDissolutionRecipeBuilder.dissolution(iCreator.from(1, List.of(feedstockTag,
                    ItemTags.create(AMEConstants.rl("sparkling_ores/" + pData.type.name)))),
                    SINGULARITY_ACID,
                    AMESlurries.SPECIFIC_SLURRIES.get(pData.type).asStack(160), true)
                    .build(consumer, AMEConstants.rl(processingLoc + "/dissolution"));
            FluidChemicalToChemicalRecipeBuilder.washing(
                    WISDOM_RIVULET,
                    chemicalCreator.fromHolder(AMESlurries.SPECIFIC_SLURRIES.get(pData.type), 1),
                    AMESlurries.SHINING_SLURRIES.get(pData.type).asStack(10))
                    .build(consumer, AMEConstants.rl(processingLoc + "/washing"));
            ChemicalCrystallizerRecipeBuilder.crystallizing(
                    chemicalCreator.fromHolder(AMESlurries.SHINING_SLURRIES.get(pData.type), 100),
                    AMEItems.AME_MATERIAL_PROCESSING_ITEMS.get(pData.type)
                            .get(AMEProcessingItemStates.SHINING_CRYSTAL).asStack())
                    .build(consumer, AMEConstants.rl(processingLoc + "/crystallizing"));
            ItemStackChemicalToItemStackRecipeBuilder.injecting(iCreator.from(1, List.of(feedstockTag,
                    ItemTags.create(AMEConstants.rl("shining_crystals/" + pData.type.name)))),
                    AQUA_REGIA,
                    AMEItems.AME_MATERIAL_PROCESSING_ITEMS.get(pData.type)
                            .get(AMEProcessingItemStates.SHINING_SHARD).asStack(10), true)
                    .build(consumer, AMEConstants.rl(processingLoc + "/injecting"));
            ItemStackChemicalToItemStackRecipeBuilder.purifying(iCreator.from(1, List.of(feedstockTag,
                    ItemTags.create(AMEConstants.rl("shining_shards/" + pData.type.name)))),
                    NITRIC_ACID,
                    AMEItems.AME_MATERIAL_PROCESSING_ITEMS.get(pData.type)
                            .get(AMEProcessingItemStates.SHINING_CLUMP_GEM)
                            .asStack(pData.type.additionalMultiply), true)
                    .build(consumer, AMEConstants.rl(processingLoc + "/purifying"));
            ItemStackToItemStackRecipeBuilder.crushing(
                    iCreator.from(ItemTags.create(AMEConstants
                            .rl(pData.type.isMetal || pData.type == AMEProcessableMaterialType.REDSTONE
                                    ? "shining_clumps/" + pData.type.name
                                    : "shining_gems/" + pData.type.name))),
                    AMEItems.AME_MATERIAL_PROCESSING_ITEMS.get(pData.type)
                            .get(AMEProcessingItemStates.SHINING_DUST).asStack(8))
                    .build(consumer, AMEConstants.rl(processingLoc + "/crushing"));
            ItemStackToItemStackRecipeBuilder.enriching(
                    iCreator.from(ItemTags.create(AMEConstants.rl("shining_dusts/" + pData.type.name))),
                    pData.dustItem.asItem().getDefaultInstance().copyWithCount(6))
                    .build(consumer, AMEConstants.rl(processingLoc + "/enriching"));
            if (!pData.type.isMetal && pData.type != AMEProcessableMaterialType.REDSTONE) {
                ItemStackToItemStackRecipeBuilder.enriching(
                        iCreator.from(ItemTags.create(AMEConstants.rl("shining_gems/" + pData.type.name))),
                        pData.finalItem.asItem().getDefaultInstance().copyWithCount(48))
                        .build(consumer, AMEConstants.rl(processingLoc + "/final"));
            }

            ReconstructionRecipeBuilder.reconstruction(
                    iCreator.from(ItemTags.create(AMEConstants.rl("final_materials/" + pData.type.name))),
                    REFINED_ASTRAL_ETHER,
                    chemicalCreator.from(MekanismChemicals.ANTIMATTER.asStack(1)),
                    1,
                    ItemStack.EMPTY,
                    AMEGases.RECONSTRUCTED_MATERIALS.get(pData.type).asStack(1))
                    .setItemNotConsumed(false)
                    .build(consumer, AMEConstants.rl(starlightLoc + "/reconstructed"));
            ReconstructionRecipeBuilder.reconstruction(
                    iCreator.from(ItemTags.create(AMEConstants.rl("shining_crystals/" + pData.type.name))),
                    fCreator.from(AMEFluids.REFINED_ASTRAL_ETHER.asStack(480 * pData.type.additionalMultiply)),
                    chemicalCreator.from(MekanismChemicals.ANTIMATTER.asStack(480 * pData.type.additionalMultiply)),
                    1,
                    ItemStack.EMPTY,
                    AMEGases.RECONSTRUCTED_MATERIALS.get(pData.type).asStack(480 * pData.type.additionalMultiply))
                    .setItemNotConsumed(false)
                    .build(consumer, AMEConstants.rl(starlightLoc + "/reconstructed_from_crystal"));
            ReconstructionRecipeBuilder.reconstruction(
                    iCreator.from(AMEItems.SPARKLING_NOVA),
                    fCreator.from(AMEFluids.REFINED_ASTRAL_ETHER.asStack(2000000000)),
                    chemicalCreator.from(AMEGases.RECONSTRUCTED_MATERIALS.get(pData.type).asStack(50000000000000l)),
                    4000,
                    AMEItems.STARLIGHTS.get(pData.type).asStack(1),
                    MSGases.BERYLLIUM.asStack(1000000000))
                    .setItemNotConsumed(false)
                    .build(consumer, AMEConstants.rl(starlightLoc + "/starlight"));
            ReconstructionRecipeBuilder.reconstruction(
                    iCreator.from(AMEItems.STARLIGHTS.get(pData.type).asStack(1)),
                    pData != AMEProcessingData.NETHERITE
                            ? fCreator.from(new FluidStack(Fluids.LAVA, 1))
                            : fCreator.from(AMEFluids.MIXED_LAVA.asStack(1)),
                    chemicalCreator.from(AMEGases.ASTRAL_ETHER.asStack(1)),
                    1,
                    new ItemStack(AMEBlocks.COMPRESSED_ORE.get(pData.type), 64),
                    AMEGases.ASTRAL_ETHER.asStack(1))
                    .setItemNotConsumed(true)
                    .build(consumer, AMEConstants.rl(starlightLoc + "/compressed_ore"));
            ItemStackChemicalToItemStackRecipeBuilder.metallurgicInfusing(
                    iCreator.from(AMEBlocks.COMPRESSED_ORE.get(pData.type)),
                    chemicalCreator.from(AMEInfuseTypes.XP.asStack(100)),
                    new ItemStack(pData.ore, 64), false)
                    .build(consumer, AMEConstants.rl(starlightLoc + "/ore"));

        }
    }
}
