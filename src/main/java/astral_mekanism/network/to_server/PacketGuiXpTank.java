package astral_mekanism.network.to_server;

import astral_mekanism.AMEConstants;
import astral_mekanism.block.blockentity.storage.BEXpTank;
import astral_mekanism.network.MachineGuiAccess;
import mekanism.common.network.IMekanismPacket;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PacketGuiXpTank(BlockPos pos, boolean withdraw, int amount) implements IMekanismPacket {
    public static final CustomPacketPayload.Type<PacketGuiXpTank> TYPE =
            new CustomPacketPayload.Type<>(AMEConstants.rl("use_xp_tank"));
    public static final StreamCodec<ByteBuf, PacketGuiXpTank> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, PacketGuiXpTank::pos,
            ByteBufCodecs.BOOL, PacketGuiXpTank::withdraw,
            ByteBufCodecs.INT, PacketGuiXpTank::amount,
            PacketGuiXpTank::new);

    @Override
    public CustomPacketPayload.Type<PacketGuiXpTank> type() {
        return TYPE;
    }

    @Override
    public void handle(IPayloadContext context) {
        if (amount <= 0 || amount > 1_000 || !(context.player() instanceof ServerPlayer player)) {
            return;
        }
        if (MachineGuiAccess.getTarget(player, pos) instanceof BEXpTank xpTank) {
            if (withdraw) {
                xpTank.giveXp(player, amount);
            } else {
                xpTank.receiveXP(player, amount);
            }
        }
    }
}
