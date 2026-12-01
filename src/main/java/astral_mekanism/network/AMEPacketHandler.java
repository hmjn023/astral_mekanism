package astral_mekanism.network;

import astral_mekanism.network.to_server.PacketGuiAstralFAssemblicator;
import astral_mekanism.network.to_server.PacketGuiCompactTEP;
import astral_mekanism.network.to_server.PacketGuiProgressFactory;
import astral_mekanism.network.to_server.PacketGuiRatioSeparator;
import astral_mekanism.network.to_server.PacketGuiSetLong;
import astral_mekanism.network.to_server.PacketGuiTransformerMode;
import astral_mekanism.network.to_server.PacketGuiXpTank;
import mekanism.common.lib.Version;
import mekanism.common.network.BasePacketHandler;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;

public class AMEPacketHandler extends BasePacketHandler {

    public AMEPacketHandler(IEventBus modEventBus, Version version) {
        super(modEventBus, version);
    }

    @Override
    protected void registerClientToServer(PacketRegistrar registrar) {
        registrar.play(PacketGuiSetLong.TYPE, PacketGuiSetLong.STREAM_CODEC);
        registrar.play(PacketGuiCompactTEP.TYPE, PacketGuiCompactTEP.STREAM_CODEC);
        registrar.play(PacketGuiProgressFactory.TYPE, PacketGuiProgressFactory.STREAM_CODEC);
        registrar.play(PacketGuiTransformerMode.TYPE, PacketGuiTransformerMode.STREAM_CODEC);
        registrar.play(PacketGuiXpTank.TYPE, PacketGuiXpTank.STREAM_CODEC);
        registrar.play(PacketGuiAstralFAssemblicator.TYPE, PacketGuiAstralFAssemblicator.STREAM_CODEC);
        registrar.play(PacketGuiRatioSeparator.TYPE, PacketGuiRatioSeparator.STREAM_CODEC);
    }

    @Override
    protected void registerServerToClient(PacketRegistrar registrar) {
    }

    public void sendToServer(CustomPacketPayload packet) {
        PacketDistributor.sendToServer(packet);
    }
}
