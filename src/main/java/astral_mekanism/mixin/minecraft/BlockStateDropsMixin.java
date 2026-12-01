package astral_mekanism.mixin.minecraft;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import astral_mekanism.enums.AMEUpgrade;
import mekanism.api.chemical.ChemicalStack;
import mekanism.common.attachments.component.UpgradeAware;
import mekanism.common.attachments.containers.chemical.AttachedChemicals;
import mekanism.common.block.BlockMekanism;
import mekanism.common.registries.MekanismDataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.storage.loot.LootParams;

@Mixin(BlockBehaviour.BlockStateBase.class)
public class BlockStateDropsMixin {

    @Inject(method = "getDrops", at = @At("RETURN"))
    private void astral_mekanism$removeUnsealedRadioactiveChemicals(LootParams.Builder builder,
            CallbackInfoReturnable<List<ItemStack>> callback) {
        if (!(((BlockBehaviour.BlockStateBase) (Object) this).getBlock() instanceof BlockMekanism)) {
            return;
        }
        for (ItemStack drop : callback.getReturnValue()) {
            AttachedChemicals chemicals = drop.get(MekanismDataComponents.ATTACHED_CHEMICALS);
            if (chemicals == null || chemicals.containers().stream().noneMatch(ChemicalStack::isRadioactive)) {
                continue;
            }
            UpgradeAware upgrades = drop.getOrDefault(MekanismDataComponents.UPGRADES, UpgradeAware.EMPTY);
            if (upgrades.getUpgradeCount(AMEUpgrade.RADIOACTIVE_SEALING.getValue()) == 0) {
                drop.set(MekanismDataComponents.ATTACHED_CHEMICALS, new AttachedChemicals(
                        chemicals.containers().stream()
                                .map(stack -> stack.isRadioactive() ? ChemicalStack.EMPTY : stack)
                                .toList()));
            }
        }
    }
}
