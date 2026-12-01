package astral_mekanism.network.to_server;

import astral_mekanism.AMEConstants;
import astral_mekanism.block.blockentity.interf.AMEPriorityHost;
import astral_mekanism.network.MachineGuiAccess;
import mekanism.common.network.IMekanismPacket;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PacketGuiSetPriority(BlockPos pos, int value) implements IMekanismPacket {
    public static final CustomPacketPayload.Type<PacketGuiSetPriority> TYPE =
            new CustomPacketPayload.Type<>(AMEConstants.rl("set_priority"));
    public static final StreamCodec<ByteBuf, PacketGuiSetPriority> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, PacketGuiSetPriority::pos,
            ByteBufCodecs.INT, PacketGuiSetPriority::value,
            PacketGuiSetPriority::new);

    @Override
    public CustomPacketPayload.Type<PacketGuiSetPriority> type() {
        return TYPE;
    }

    @Override
    public void handle(IPayloadContext context) {
        if (MachineGuiAccess.getTarget(context.player(), pos) instanceof AMEPriorityHost<?> priorityHost) {
            priorityHost.setPriority(value);
        }
    }
}
