package astral_mekanism.gametest;

import java.util.Optional;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import astral_mekanism.block.blockentity.normalmachine.BETransformer;
import astral_mekanism.network.to_server.PacketGuiTransformerMode;
import astral_mekanism.registries.AMEMachines;
import mekanism.api.RelativeSide;
import mekanism.api.security.SecurityMode;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.block.attribute.AttributeGui;
import mekanism.common.lib.frequency.FrequencyType;
import mekanism.common.lib.security.SecurityFrequency;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.network.IMekanismPacket;
import mekanism.common.network.MekClickType;
import mekanism.common.network.PacketUtils;
import mekanism.common.network.to_server.PacketGuiInteract;
import mekanism.common.network.to_server.PacketGuiInteract.GuiInteraction;
import mekanism.common.network.to_server.configuration_update.PacketSideData;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.handling.ServerPayloadContext;

@GameTestHolder("astral_mekanism")
@PrefixGameTestTemplate(false)
public final class MachinePermissionGameTests {
    private static final BlockPos MACHINE = new BlockPos(2, 1, 2);
    private static final BlockPos OTHER_MACHINE = new BlockPos(5, 1, 2);

    @GameTest(template = "empty")
    public static void transformerControlRequiresAccessToTheOpenMachine(GameTestHelper test) {
        test.setBlock(MACHINE, AMEMachines.TRANSFORMER.getBlock());
        test.setBlock(OTHER_MACHINE, AMEMachines.TRANSFORMER.getBlock());
        BETransformer transformer = test.getBlockEntity(MACHINE);
        var owner = playerNear(test, transformer, "machine-owner");
        var visitor = playerNear(test, transformer, "machine-visitor");
        var stranger = playerNear(test, transformer, "machine-stranger");
        var security = transformer.getSecurity();
        MachineToolSecurityGameTests.loadPrivateOwner(transformer, owner);
        var packet = new PacketGuiTransformerMode(transformer.getBlockPos());
        boolean initial = transformer.getMode();

        handle(packet, owner);
        test.assertValueEqual(transformer.getMode(), initial, "Owner without a machine menu");
        openMenu(owner, test.getBlockEntity(OTHER_MACHINE));
        handle(packet, owner);
        test.assertValueEqual(transformer.getMode(), initial, "Owner viewing a different machine");

        openMenu(visitor, transformer);
        test.assertFalse(visitor.containerMenu.stillValid(visitor), "Private machine menu remained usable by a visitor");
        handle(packet, visitor);
        test.assertValueEqual(transformer.getMode(), initial, "Visitor at a private machine");

        openMenu(owner, transformer);
        test.assertTrue(owner.containerMenu.stillValid(owner), "Nearby owner could not use the machine menu");
        handle(packet, owner);
        test.assertValueEqual(transformer.getMode(), !initial, "Owner at their own machine");
        owner.setPos(owner.position().add(0, 10, 0));
        test.assertFalse(owner.containerMenu.stillValid(owner), "Machine menu remained usable out of reach");
        handle(packet, owner);
        test.assertValueEqual(transformer.getMode(), !initial, "Owner outside interaction range");

        security.setMode(SecurityMode.TRUSTED);
        handle(packet, visitor);
        test.assertValueEqual(transformer.getMode(), !initial, "Visitor outside the trust list");
        addTrustedPlayer(owner, visitor);
        test.assertTrue(visitor.containerMenu.stillValid(visitor), "Trusted player could not use the machine menu");
        handle(packet, visitor);
        test.assertValueEqual(transformer.getMode(), initial, "Trusted visitor at the machine");

        security.setMode(SecurityMode.PUBLIC);
        openMenu(stranger, transformer);
        handle(packet, stranger);
        test.assertValueEqual(transformer.getMode(), !initial, "Stranger at a public machine");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void inheritedMekanismControlsUseTheSameMachinePermission(GameTestHelper test) {
        test.setBlock(MACHINE, AMEMachines.TRANSFORMER.getBlock());
        verifyInheritedControls(test, test.getBlockEntity(MACHINE), TransmissionType.ITEM);
        test.succeed();
    }

    public static void verifyInheritedControls(GameTestHelper test, TileEntityConfigurableMachine machine,
            TransmissionType transmission) {
        var owner = playerNear(test, machine, "controls-owner");
        var visitor = playerNear(test, machine, "controls-visitor");
        MachineToolSecurityGameTests.loadPrivateOwner(machine, owner);
        var redstone = new PacketGuiInteract(GuiInteraction.NEXT_REDSTONE_CONTROL, machine);
        var sideData = new PacketSideData(machine.getBlockPos(), MekClickType.LEFT, RelativeSide.LEFT, transmission);
        var config = machine.getConfig().getConfig(transmission);
        var originalRedstone = machine.getControlType();
        var originalSide = config.getDataType(RelativeSide.LEFT);
        handle(redstone, owner);
        test.assertValueEqual(machine.getControlType(), originalRedstone, "Owner without a menu");
        openMenu(owner, machine);
        openMenu(visitor, machine);
        test.assertFalse(visitor.containerMenu.stillValid(visitor), "Private menu remained usable by a visitor");
        handle(redstone, visitor);
        handle(sideData, visitor);
        test.assertValueEqual(machine.getControlType(), originalRedstone, "Visitor's Mekanism redstone request");
        test.assertValueEqual(config.getDataType(RelativeSide.LEFT), originalSide, "Visitor's Mekanism side request");

        handle(redstone, owner);
        handle(sideData, owner);
        test.assertTrue(machine.getControlType() != originalRedstone, "Owner could not change redstone mode");
        test.assertTrue(config.getDataType(RelativeSide.LEFT) != originalSide, "Owner could not change side configuration");
        var changed = machine.getControlType();
        owner.setPos(owner.position().add(0, 10, 0));
        handle(redstone, owner);
        test.assertValueEqual(machine.getControlType(), changed, "Out-of-range owner");
        machine.getSecurity().setMode(SecurityMode.TRUSTED);
        handle(redstone, visitor);
        test.assertValueEqual(machine.getControlType(), changed, "Untrusted visitor");
        addTrustedPlayer(owner, visitor);
        handle(redstone, visitor);
        test.assertTrue(machine.getControlType() != changed, "Trusted visitor could not use the machine");
        var stranger = playerNear(test, machine, "controls-guest");
        machine.getSecurity().setMode(SecurityMode.PUBLIC);
        openMenu(stranger, machine);
        test.assertTrue(stranger.containerMenu.stillValid(stranger), "Public menu is inaccessible");
    }

    private static ServerPlayer playerNear(GameTestHelper test, TileEntityMekanism tile, String name) {
        var player = new FakePlayer(test.getLevel(), new GameProfile(UUID.randomUUID(), name));
        player.setPos(Vec3.atBottomCenterOf(tile.getBlockPos().south()));
        return player;
    }

    private static void openMenu(ServerPlayer player, TileEntityMekanism tile) {
        var gui = Attribute.getOrThrow(tile.getBlockState(), AttributeGui.class);
        player.containerMenu = gui.getProvider(tile, false).createMenu(1, player.getInventory(), player);
    }

    private static void handle(IMekanismPacket packet, ServerPlayer player) {
        packet.handle(new ServerPayloadContext(player.connection, packet.type().id()));
    }

    private static void addTrustedPlayer(ServerPlayer owner, ServerPlayer visitor) {
        // The GameTest server does not have a player profile cache. Supply the names with the frequency.
        var buffer = Unpooled.buffer();
        try {
            ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC).encode(buffer, Optional.of(owner.getUUID()));
            ByteBufCodecs.stringUtf8(PacketUtils.LAST_USERNAME_LENGTH).encode(buffer, owner.getGameProfile().getName());
            SecurityMode.STREAM_CODEC.encode(buffer, SecurityMode.PUBLIC);
            ByteBufCodecs.BOOL.encode(buffer, false);
            ByteBufCodecs.VAR_INT.encode(buffer, 0);
            var frequency = SecurityFrequency.STREAM_CODEC.decode(buffer);
            frequency.addTrusted(visitor.getUUID(), visitor.getGameProfile().getName());
            FrequencyType.SECURITY.getManager(null, SecurityMode.PUBLIC).addFrequency(frequency);
        } finally {
            buffer.release();
        }
    }
}
