package astral_mekanism.network.to_server;

import astral_mekanism.AMEConstants;
import astral_mekanism.block.blockentity.storage.BERatioSeparator;
import astral_mekanism.network.MachineGuiAccess;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.network.IMekanismPacket;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PacketGuiRatioSeparator(BlockPos pos, TransmissionType transmission, boolean isA, long value) implements IMekanismPacket {
    public static final CustomPacketPayload.Type<PacketGuiRatioSeparator> TYPE =
            new CustomPacketPayload.Type<>(AMEConstants.rl("set_ratio_separator"));
    public static final StreamCodec<ByteBuf, PacketGuiRatioSeparator> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, PacketGuiRatioSeparator::pos,
            TransmissionType.STREAM_CODEC, PacketGuiRatioSeparator::transmission,
            ByteBufCodecs.BOOL, PacketGuiRatioSeparator::isA,
            ByteBufCodecs.VAR_LONG, PacketGuiRatioSeparator::value,
            PacketGuiRatioSeparator::new);

    @Override
    public CustomPacketPayload.Type<PacketGuiRatioSeparator> type() {
        return TYPE;
    }

    @Override
    public void handle(IPayloadContext context) {
        if (MachineGuiAccess.getTarget(context.player(), pos) instanceof BERatioSeparator separator) {
            separator.setValue(transmission, isA, value);
        }
    }
}
