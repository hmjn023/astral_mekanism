package astral_mekanism.network.to_server;

import astral_mekanism.AMEConstants;
import astral_mekanism.block.blockentity.interf.IAMEFormulaicAssemblicator;
import astral_mekanism.network.MachineGuiAccess;
import mekanism.common.network.IMekanismPacket;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PacketGuiAstralFAssemblicator(BlockPos pos, ResourceLocation id) implements IMekanismPacket {
    public static final CustomPacketPayload.Type<PacketGuiAstralFAssemblicator> TYPE =
            new CustomPacketPayload.Type<>(AMEConstants.rl("set_assemblicator_recipe"));
    public static final StreamCodec<ByteBuf, PacketGuiAstralFAssemblicator> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, PacketGuiAstralFAssemblicator::pos,
            ResourceLocation.STREAM_CODEC, PacketGuiAstralFAssemblicator::id,
            PacketGuiAstralFAssemblicator::new);

    @Override
    public CustomPacketPayload.Type<PacketGuiAstralFAssemblicator> type() {
        return TYPE;
    }

    @Override
    public void handle(IPayloadContext context) {
        var player = context.player();
        if (MachineGuiAccess.getTarget(player, pos) instanceof IAMEFormulaicAssemblicator assemblicator) {
            RecipeHolder<?> recipe = player.level().getRecipeManager().byKey(id).orElse(null);
            if (recipe != null && recipe.value() instanceof CraftingRecipe) {
                assemblicator.setSavedRecipe(id);
            }
        }
    }
}
