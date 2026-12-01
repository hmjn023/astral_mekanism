package astral_mekanism.recipes.output;

import mekanism.api.chemical.ChemicalStack;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;

public record ItemInfuseOutput(ItemStack itemStack, ChemicalStack infusionStack) {
    public ItemInfuseOutput copy() {
        return new ItemInfuseOutput(this.itemStack, this.infusionStack);
    }

    public void write(RegistryFriendlyByteBuf buf) {
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, itemStack);
        ChemicalStack.OPTIONAL_STREAM_CODEC.encode(buf, infusionStack);
    }

    public static ItemInfuseOutput read(RegistryFriendlyByteBuf buf) {
        return new ItemInfuseOutput(ItemStack.OPTIONAL_STREAM_CODEC.decode(buf), ChemicalStack.OPTIONAL_STREAM_CODEC.decode(buf));
    }
}
