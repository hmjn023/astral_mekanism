package astral_mekanism.tag;

import java.util.concurrent.CompletableFuture;

import javax.annotation.Nullable;

import appeng.core.definitions.BlockDefinition;
import astral_mekanism.AMEConstants;
import astral_mekanism.registries.AMEBlockDefinitions;
import astral_mekanism.registries.AMEBlocks;
import astral_mekanism.registries.AMEMachines;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredHolder;

public class AstralMekanismBlockTags extends BlockTagsProvider {

    public AstralMekanismBlockTags(PackOutput output, CompletableFuture<Provider> lookupProvider,
            @Nullable ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, AMEConstants.MODID, existingFileHelper);
    }

    @Override
    protected void addTags(Provider provider) {
        tag(BlockTags.MINEABLE_WITH_PICKAXE)
                .add(AMEMachines.MACHINES.getAllMachines().stream().map(machine -> machine.getBlock())
                        .toArray(Block[]::new))
                .add(AMEBlocks.BLOCKS.getPrimaryEntries().stream().map(DeferredHolder::get).toArray(Block[]::new))
                .add(AMEBlockDefinitions.INSTANCE.getBlocks().stream().map(BlockDefinition::block)
                        .toArray(Block[]::new));
    }

}
