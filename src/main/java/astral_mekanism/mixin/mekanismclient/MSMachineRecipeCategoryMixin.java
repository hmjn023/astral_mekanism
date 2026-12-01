package astral_mekanism.mixin.mekanismclient;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

import mekanism.client.recipe_viewer.jei.BaseRecipeCategory;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mezz.jei.api.helpers.IGuiHelper;

@Pseudo
@Mixin(targets = {
        "fixdol.mekanismelements.client.jei.machine.AdsorptionSeparatorRecipeCategory",
        "fixdol.mekanismelements.client.jei.machine.RadiationIrradiatorRecipeCategory"
}, remap = false)
public abstract class MSMachineRecipeCategoryMixin extends BaseRecipeCategory<Object> {

    protected MSMachineRecipeCategoryMixin(IGuiHelper helper, IRecipeViewerRecipeType<Object> recipeType) {
        super(helper, recipeType);
    }

    @Override
    public int getGuiLeft() {
        return astral_mekanism$hasLegacyBounds() ? -3 : super.getGuiLeft();
    }

    @Override
    public int getGuiTop() {
        return astral_mekanism$hasLegacyBounds() ? -3 : super.getGuiTop();
    }

    @Override
    public int getHeight() {
        return astral_mekanism$hasLegacyBounds() ? 81 : super.getHeight();
    }

    @Unique
    private boolean astral_mekanism$hasLegacyBounds() {
        return super.getGuiLeft() == 3 && super.getGuiTop() == 3
                && super.getWidth() == 170 && super.getHeight() == 79;
    }
}
