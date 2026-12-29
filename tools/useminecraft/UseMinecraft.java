import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Arrays;
import java.util.UUID;

public final class UseMinecraft {
    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(15);

    public static void main(String[] args) {
        if (args.length < 2 || args[0].equals("--help")) {
            System.out.println("java UseMinecraft.java GAME_DIR COMMAND [ARGS]");
            System.out.println("Commands: inspect, screenshot NAME.png, hover X Y, click X Y [BUTTON] [shift], use, key NAME, type TEXT, wait-screen CLASS_FRAGMENT");
            if (args.length > 0 && args[0].equals("--help")) {
                return;
            }
            System.exit(2);
        }
        try {
            Path root = Path.of(args[0]).resolve("useminecraft");
            String[] command = Arrays.copyOfRange(args, 1, args.length);
            long deadline = System.nanoTime() + DEFAULT_TIMEOUT.toNanos();
            if (command[0].equals("wait-screen")) {
                if (command.length != 2 || !command[1].matches("[a-zA-Z0-9_.$]+")) {
                    throw new IllegalArgumentException("Usage: wait-screen CLASS_FRAGMENT");
                }
                System.out.println(waitForScreen(root, command[1], deadline));
            } else {
                System.out.println(request(root, command, deadline));
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            System.err.println("UseMinecraft: interrupted");
            System.exit(130);
        } catch (IOException | IllegalArgumentException exception) {
            System.err.println("UseMinecraft: " + exception.getMessage());
            System.exit(1);
        }
    }

    private static String waitForScreen(Path root, String fragment, long deadline)
            throws IOException, InterruptedException {
        while (System.nanoTime() < deadline) {
            String screen = request(root, new String[]{"screen"}, deadline);
            if (screen.contains(fragment)) {
                return screen;
            }
            Thread.sleep(100);
        }
        throw new IOException("Timed out waiting for a screen containing " + fragment);
    }

    private static String request(Path root, String[] args, long deadline) throws IOException, InterruptedException {
        for (String arg : args) {
            if (arg.contains("\n") || arg.contains("\r")) {
                throw new IllegalArgumentException("Arguments must fit on a single line");
            }
        }
        Path endpoint = root.resolve("endpoint");
        while (!Files.isRegularFile(endpoint)) {
            if (System.nanoTime() >= deadline) {
                throw new IOException("No client endpoint at " + endpoint + ". Start Minecraft with -Duseminecraft.enabled=true.");
            }
            Thread.sleep(50);
        }
        Path queue = root.resolve(UUID.fromString(Files.readString(endpoint).strip()).toString());
        String id = UUID.randomUUID().toString();
        Path request = queue.resolve(id + ".request");
        Path response = queue.resolve(id + ".response");
        Path temporary = Files.createTempFile(queue, "command-", ".tmp");
        try {
            Files.writeString(temporary, String.join("\n", args) + "\n");
            Files.move(temporary, request, StandardCopyOption.ATOMIC_MOVE);
            while (!Files.isRegularFile(response)) {
                if (System.nanoTime() >= deadline) {
                    throw new IOException("Client did not answer " + args[0] + " before the timeout");
                }
                Thread.sleep(50);
            }
            String reply = Files.readString(response);
            if (reply.startsWith("ERROR\n")) {
                throw new IOException(reply.substring("ERROR\n".length()));
            }
            if (!reply.startsWith("OK\n")) {
                throw new IOException("Invalid client response");
            }
            return reply.substring("OK\n".length());
        } finally {
            Files.deleteIfExists(temporary);
            Files.deleteIfExists(request);
            Files.deleteIfExists(response);
        }
    }
}
