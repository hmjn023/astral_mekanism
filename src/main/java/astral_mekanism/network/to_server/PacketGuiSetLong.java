package astral_mekanism.network.to_server;

import astral_mekanism.AMEConstants;
import astral_mekanism.block.blockentity.interf.IPacketReceiverSetLong;
import astral_mekanism.network.MachineGuiAccess;
import mekanism.common.network.IMekanismPacket;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PacketGuiSetLong(int num, long value, BlockPos pos) implements IMekanismPacket {
    public static final CustomPacketPayload.Type<PacketGuiSetLong> TYPE =
            new CustomPacketPayload.Type<>(AMEConstants.rl("set_long"));
    public static final StreamCodec<ByteBuf, PacketGuiSetLong> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, PacketGuiSetLong::num,
            ByteBufCodecs.VAR_LONG, PacketGuiSetLong::value,
            BlockPos.STREAM_CODEC, PacketGuiSetLong::pos,
            PacketGuiSetLong::new);

    @Override
    public CustomPacketPayload.Type<PacketGuiSetLong> type() {
        return TYPE;
    }

    @Override
    public void handle(IPayloadContext context) {
        if (MachineGuiAccess.getTarget(context.player(), pos) instanceof IPacketReceiverSetLong be) {
            be.receive(num, value);
        }
    }
}
