package astral_mekanism.jei.transferHandler;

import java.util.Optional;

import javax.annotation.Nullable;

import astral_mekanism.AstralMekanism;
import astral_mekanism.block.blockentity.interf.IAMEFormulaicAssemblicator;
import astral_mekanism.block.blockentity.interf.IHasCustomSizeContainer;
import astral_mekanism.block.container.prefab.ContainerAMEFormulaicAssemblicator;
import astral_mekanism.network.to_server.PacketGuiAstralFAssemblicator;
import astral_mekanism.registration.MachineRegistryObject;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;

public class AMEFormulaicAssemblicatorTransferHandler<BE extends TileEntityConfigurableMachine & IAMEFormulaicAssemblicator & IHasCustomSizeContainer, CONTAINER extends ContainerAMEFormulaicAssemblicator<BE>>
        implements IRecipeTransferHandler<CONTAINER, RecipeHolder<CraftingRecipe>> {

    private final MachineRegistryObject<BE, ?, CONTAINER, ?> machine;
    private final Class<CONTAINER> clazz;

    public AMEFormulaicAssemblicatorTransferHandler(
            MachineRegistryObject<BE, ?, CONTAINER, ?> machine, Class<CONTAINER> clazz) {
        this.machine = machine;
        this.clazz = clazz;
    }

    @Override
    public Class<CONTAINER> getContainerClass() {
        return clazz;
    }

    @Override
    public Optional<MenuType<CONTAINER>> getMenuType() {
        return Optional.of(machine.getContainer().get());
    }

    @Override
    public RecipeType<RecipeHolder<CraftingRecipe>> getRecipeType() {
        return RecipeTypes.CRAFTING;
    }

    @Override
    public @Nullable IRecipeTransferError transferRecipe(
            CONTAINER container,
            RecipeHolder<CraftingRecipe> recipe,
            IRecipeSlotsView recipeSlots,
            Player player,
            boolean maxTransfer,
            boolean doTransfer) {
        if (doTransfer) {
            AstralMekanism.packetHandler().sendToServer(
                    new PacketGuiAstralFAssemblicator(container.getTileEntity().getBlockPos(), recipe.id()));
        }
        return null;
    }

}
