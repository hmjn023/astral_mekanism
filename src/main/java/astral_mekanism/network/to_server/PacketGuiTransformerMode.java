package astral_mekanism.network.to_server;

import astral_mekanism.AMEConstants;
import astral_mekanism.block.blockentity.basemachine.BEAbstractTransformer;
import astral_mekanism.network.MachineGuiAccess;
import mekanism.common.network.IMekanismPacket;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PacketGuiTransformerMode(BlockPos pos) implements IMekanismPacket {
    public static final CustomPacketPayload.Type<PacketGuiTransformerMode> TYPE =
            new CustomPacketPayload.Type<>(AMEConstants.rl("change_transformer_mode"));
    public static final StreamCodec<ByteBuf, PacketGuiTransformerMode> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, PacketGuiTransformerMode::pos,
            PacketGuiTransformerMode::new);

    @Override
    public CustomPacketPayload.Type<PacketGuiTransformerMode> type() {
        return TYPE;
    }

    @Override
    public void handle(IPayloadContext context) {
        if (MachineGuiAccess.getTarget(context.player(), pos) instanceof BEAbstractTransformer transformer) {
            transformer.changeMode();
        }
    }
}
