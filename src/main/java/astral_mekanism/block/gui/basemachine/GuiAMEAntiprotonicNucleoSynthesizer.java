package astral_mekanism.block.gui.basemachine;

import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mekanism.client.recipe_viewer.type.RecipeViewerRecipeType;
import astral_mekanism.block.blockentity.basemachine.BEAMEAntiprotonicNucleosynthesizer;
import astral_mekanism.block.gui.prefab.GuiItemGasToItemMachine;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class GuiAMEAntiprotonicNucleoSynthesizer<BE extends BEAMEAntiprotonicNucleosynthesizer<BE>> extends GuiItemGasToItemMachine<BE> {

    public GuiAMEAntiprotonicNucleoSynthesizer(
            MekanismTileContainer<BE> container, Inventory inv, Component title) {
        super(container, inv, title);
    }

    @Override
    public IRecipeViewerRecipeType<?> jei() {
        return RecipeViewerRecipeType.NUCLEOSYNTHESIZING;
    }
    
}
