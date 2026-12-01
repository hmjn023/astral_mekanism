package astral_mekanism.block.blockentity.interf;

import org.jetbrains.annotations.Nullable;

import mekanism.common.capabilities.energy.MachineEnergyContainer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.CraftingRecipe;

public interface IAMEFormulaicAssemblicator {
    MachineEnergyContainer<?> getEnergyContainer();

    void setSavedRecipe(@Nullable ResourceLocation recipeId);

    CraftingRecipe getSavedRecipe();

    double getScaledProgress();

    long getEnergyUsage();
}
