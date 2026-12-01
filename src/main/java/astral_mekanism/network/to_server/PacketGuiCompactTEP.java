package astral_mekanism.network.to_server;

import astral_mekanism.AMEConstants;
import astral_mekanism.block.blockentity.compact.BECompactTEP;
import astral_mekanism.network.MachineGuiAccess;
import mekanism.common.network.IMekanismPacket;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PacketGuiCompactTEP(BlockPos pos, long value) implements IMekanismPacket {
    public static final CustomPacketPayload.Type<PacketGuiCompactTEP> TYPE =
            new CustomPacketPayload.Type<>(AMEConstants.rl("set_compact_tep_energy"));
    public static final StreamCodec<ByteBuf, PacketGuiCompactTEP> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, PacketGuiCompactTEP::pos,
            ByteBufCodecs.VAR_LONG, PacketGuiCompactTEP::value,
            PacketGuiCompactTEP::new);

    @Override
    public CustomPacketPayload.Type<PacketGuiCompactTEP> type() {
        return TYPE;
    }

    @Override
    public void handle(IPayloadContext context) {
        if (MachineGuiAccess.getTarget(context.player(), pos) instanceof BECompactTEP tep) {
            tep.setEnergyUsageFromPacket(value);
        }
    }
}
