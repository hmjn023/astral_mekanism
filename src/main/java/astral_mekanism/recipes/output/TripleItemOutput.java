package astral_mekanism.recipes.output;

import org.jetbrains.annotations.NotNull;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;

public record TripleItemOutput(@NotNull ItemStack itemA, @NotNull ItemStack itemB, @NotNull ItemStack itemC) {
    public TripleItemOutput {
    };

    public TripleItemOutput copy() {
        return new TripleItemOutput(itemA.copy(), itemB.copy(), itemC.copy());
    }

    public void write(RegistryFriendlyByteBuf buf) {
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, itemA);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, itemB);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, itemC);
    }

    public static TripleItemOutput readFromBuf(RegistryFriendlyByteBuf buf) {
        ItemStack a = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        ItemStack b = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        ItemStack c = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        return new TripleItemOutput(a, b, c);
    }

    public boolean isEmpty() {
        return itemA.isEmpty() && itemB.isEmpty() && itemC.isEmpty();
    }
}
