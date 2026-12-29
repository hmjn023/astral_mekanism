package dev.useminecraft;

import com.google.gson.Gson;
import com.mojang.blaze3d.platform.InputConstants;
import dev.useminecraft.mixin.KeyboardInput;
import dev.useminecraft.mixin.MouseInput;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

public final class ClientActions {
    private static final Gson GSON = new Gson();
    private static final ThreadLocal<Boolean> SHIFT_CLICK = ThreadLocal.withInitial(() -> false);

    private ClientActions() {
    }

    public static boolean isShiftClick() {
        return SHIFT_CLICK.get();
    }

    static String run(Minecraft client, Path queue, List<String> args) throws IOException {
        if (args.isEmpty()) {
            throw new IllegalArgumentException("Expected a command");
        }
        return switch (args.getFirst()) {
            case "screen" -> {
                requireArguments(args, 1, 1, "screen");
                yield screenClass(client.screen);
            }
            case "inspect" -> {
                requireArguments(args, 1, 1, "inspect");
                yield inspect(client);
            }
            case "screenshot" -> {
                requireArguments(args, 2, 2, "screenshot NAME.png");
                yield screenshot(client, queue, args.get(1));
            }
            case "hover" -> {
                requireArguments(args, 3, 3, "hover X Y");
                move(client, args);
                yield "hovered";
            }
            case "click" -> {
                requireArguments(args, 3, 5, "click X Y [left|right|middle] [shift]");
                int button = args.size() >= 4 ? button(args.get(3)) : GLFW.GLFW_MOUSE_BUTTON_LEFT;
                boolean shift = args.size() == 5;
                if (shift && !args.get(4).equals("shift")) {
                    throw new IllegalArgumentException("Expected 'shift' as the last argument");
                }
                move(client, args);
                click(client, button, shift);
                yield "clicked";
            }
            case "use" -> {
                requireArguments(args, 1, 1, "use");
                if (client.player == null || client.screen != null) {
                    throw new IllegalStateException("Use requires an open world and no active screen");
                }
                click(client, GLFW.GLFW_MOUSE_BUTTON_RIGHT, false);
                yield "used";
            }
            case "key" -> {
                requireArguments(args, 2, 2, "key NAME");
                key(client, args.get(1));
                yield "pressed";
            }
            case "type" -> {
                requireArguments(args, 2, 2, "type TEXT");
                if (client.screen == null) {
                    throw new IllegalStateException("Typing requires an open screen");
                }
                long window = client.getWindow().getWindow();
                KeyboardInput keyboard = (KeyboardInput) client.keyboardHandler;
                args.get(1).codePoints().forEach(codePoint -> keyboard.useminecraft$type(window, codePoint, 0));
                yield "typed";
            }
            default -> throw new IllegalArgumentException("Unknown command " + args.getFirst());
        };
    }

    private static void requireArguments(List<String> args, int minimum, int maximum, String usage) {
        if (args.size() < minimum || args.size() > maximum) {
            throw new IllegalArgumentException("Usage: " + usage);
        }
    }

    private static String inspect(Minecraft client) {
        Screen screen = client.screen;
        List<Widget> widgets = screen == null ? List.of() : screen.children().stream()
                .filter(AbstractWidget.class::isInstance).map(AbstractWidget.class::cast)
                .map(widget -> new Widget(widget.getMessage().getString(), widget.getX(), widget.getY(),
                        widget.getWidth(), widget.getHeight(), widget.active, widget.visible))
                .toList();
        var target = client.getMainRenderTarget();
        var window = client.getWindow();
        return GSON.toJson(new Snapshot(screenClass(screen),
                screen == null ? "" : screen.getTitle().getString(), client.level != null,
                target.width, target.height, window.getGuiScaledWidth(), window.getGuiScaledHeight(), widgets));
    }

    private static String screenClass(Screen screen) {
        return screen == null ? "" : screen.getClass().getName();
    }

    private static String screenshot(Minecraft client, Path queue, String name) throws IOException {
        if (!name.matches("[a-zA-Z0-9][a-zA-Z0-9._-]*\\.png")) {
            throw new IllegalArgumentException("Expected a PNG file name, without directory components");
        }
        Path path = queue.resolve(name).toAbsolutePath();
        try (var image = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
            image.writeToFile(path);
        }
        return path.toString();
    }

    private static void move(Minecraft client, List<String> args) {
        if (client.screen == null) {
            throw new IllegalStateException("Pixel coordinates require an open screen. Use 'use' in a world.");
        }
        int x = Integer.parseInt(args.get(1));
        int y = Integer.parseInt(args.get(2));
        var target = client.getMainRenderTarget();
        if (x < 0 || y < 0 || x >= target.width || y >= target.height) {
            throw new IllegalArgumentException("Pixel outside the framebuffer");
        }
        var window = client.getWindow();
        ((MouseInput) client.mouseHandler).useminecraft$move(window.getWindow(),
                (double) x * window.getScreenWidth() / target.width,
                (double) y * window.getScreenHeight() / target.height);
    }

    private static int button(String name) {
        return switch (name) {
            case "left" -> GLFW.GLFW_MOUSE_BUTTON_LEFT;
            case "right" -> GLFW.GLFW_MOUSE_BUTTON_RIGHT;
            case "middle" -> GLFW.GLFW_MOUSE_BUTTON_MIDDLE;
            default -> throw new IllegalArgumentException("Expected left, right or middle");
        };
    }

    private static void click(Minecraft client, int button, boolean shift) {
        long window = client.getWindow().getWindow();
        MouseInput input = (MouseInput) client.mouseHandler;
        int modifiers = shift ? GLFW.GLFW_MOD_SHIFT : 0;
        SHIFT_CLICK.set(shift);
        try {
            try {
                input.useminecraft$button(window, button, GLFW.GLFW_PRESS, modifiers);
            } finally {
                input.useminecraft$button(window, button, GLFW.GLFW_RELEASE, modifiers);
            }
        } finally {
            SHIFT_CLICK.remove();
        }
    }

    private static void key(Minecraft client, String name) {
        var key = InputConstants.getKey("key.keyboard." + name.toLowerCase(Locale.ROOT));
        if (key.getValue() == GLFW.GLFW_KEY_UNKNOWN) {
            throw new IllegalArgumentException("Unknown key " + name);
        }
        long window = client.getWindow().getWindow();
        int code = key.getValue();
        client.keyboardHandler.keyPress(window, code, 0, GLFW.GLFW_PRESS, 0);
        client.keyboardHandler.keyPress(window, code, 0, GLFW.GLFW_RELEASE, 0);
    }

    private record Snapshot(String screen, String title, boolean inWorld, int width, int height,
                            int guiWidth, int guiHeight, List<Widget> widgets) {
    }

    private record Widget(String text, int x, int y, int width, int height, boolean active, boolean visible) {
    }
}
