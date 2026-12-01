package astral_mekanism.network.to_server;

import astral_mekanism.AMEConstants;
import astral_mekanism.block.blockentity.base.BlockEntityProgressFactory;
import astral_mekanism.network.MachineGuiAccess;
import mekanism.common.network.IMekanismPacket;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PacketGuiProgressFactory(BlockPos pos) implements IMekanismPacket {
    public static final CustomPacketPayload.Type<PacketGuiProgressFactory> TYPE =
            new CustomPacketPayload.Type<>(AMEConstants.rl("toggle_progress_factory_sorting"));
    public static final StreamCodec<ByteBuf, PacketGuiProgressFactory> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, PacketGuiProgressFactory::pos,
            PacketGuiProgressFactory::new);

    @Override
    public CustomPacketPayload.Type<PacketGuiProgressFactory> type() {
        return TYPE;
    }

    @Override
    public void handle(IPayloadContext context) {
        if (MachineGuiAccess.getTarget(context.player(), pos) instanceof BlockEntityProgressFactory factory) {
            factory.toggleSorting();
        }
    }
}
