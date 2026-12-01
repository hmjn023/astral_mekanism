package astral_mekanism.block.gui.appliedmachine;

import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mekanism.client.recipe_viewer.type.RecipeViewerRecipeType;
import astral_mekanism.block.blockentity.appliedmachine.BEAppliedRotaryCondensentrator;
import astral_mekanism.block.gui.appliedmachine.prefab.GuiAppliedSingleToSingleEnergizedMachine;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class GuiAppliedRotaryCondensentrator
        extends GuiAppliedSingleToSingleEnergizedMachine<BEAppliedRotaryCondensentrator> {

    public GuiAppliedRotaryCondensentrator(MekanismTileContainer<BEAppliedRotaryCondensentrator> container,
            Inventory inv, Component title) {
        super(container, inv, title);
        dynamicSlots = true;
    }

    @Override
    protected IRecipeViewerRecipeType<?>[] getJEIJeiRecipeTypes() {
        return new IRecipeViewerRecipeType[] { RecipeViewerRecipeType.CONDENSENTRATING,
                RecipeViewerRecipeType.DECONDENSENTRATING };
    }

}
