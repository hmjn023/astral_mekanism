package dev.useminecraft;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(value = "useminecraft", dist = Dist.CLIENT)
public final class UseMinecraftClient {
    private static final Logger LOGGER = LogUtils.getLogger();
    private Path queue;
    private boolean failed;

    public UseMinecraftClient() {
        if (Boolean.getBoolean("useminecraft.enabled")) {
            NeoForge.EVENT_BUS.addListener(this::tick);
        }
    }

    private void tick(ClientTickEvent.Post event) {
        if (failed) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        try {
            if (queue == null) {
                Path root = client.gameDirectory.toPath().resolve("useminecraft");
                String session = UUID.randomUUID().toString();
                Path newQueue = Files.createDirectories(root.resolve(session));
                writeAtomically(root.resolve("endpoint"), session);
                queue = newQueue;
                LOGGER.info("UseMinecraft ready at {}", root.toAbsolutePath());
            }
            Path request;
            try (var files = Files.list(queue)) {
                request = files.filter(path -> path.getFileName().toString().endsWith(".request"))
                        .findFirst().orElse(null);
            }
            if (request != null) {
                handle(client, request);
            }
        } catch (IOException exception) {
            failed = true;
            LOGGER.error("UseMinecraft file bridge stopped", exception);
        }
    }

    private void handle(Minecraft client, Path request) throws IOException {
        String fileName = request.getFileName().toString();
        String id = fileName.substring(0, fileName.length() - ".request".length());
        Path processing = queue.resolve(id + ".processing");
        try {
            Files.move(request, processing, StandardCopyOption.ATOMIC_MOVE);
        } catch (NoSuchFileException cancelled) {
            return;
        }
        String result;
        try {
            if (Files.size(processing) > 4096) {
                throw new IllegalArgumentException("Request exceeds 4096 bytes");
            }
            result = "OK\n" + ClientActions.run(client, queue, Files.readAllLines(processing));
        } catch (IOException | RuntimeException exception) {
            result = "ERROR\n" + exception.getMessage();
        } finally {
            Files.deleteIfExists(processing);
        }
        writeAtomically(queue.resolve(id + ".response"), result);
    }

    private static void writeAtomically(Path path, String content) throws IOException {
        Path temporary = Files.createTempFile(path.getParent(), "useminecraft-", ".tmp");
        try {
            Files.writeString(temporary, content);
            Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
