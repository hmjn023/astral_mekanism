package astral_mekanism.block.gui.element;

import mekanism.client.render.IFancyFontRenderer;
import mekanism.client.render.IFancyFontRenderer.TextAlignment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class AMEGuiText {
    private AMEGuiText() {
    }

    public static void drawFitted(IFancyFontRenderer renderer, GuiGraphics graphics, Component text,
            float x, int y, int color, float width) {
        if (width <= 0) {
            return;
        }
        int length = Math.max(1, renderer.font().width(text));
        float scale = Math.min(1, width / length);
        renderer.drawScaledScrollingString(graphics, text, (int) x, y, TextAlignment.LEFT, color,
                Math.round(width), 0, false, scale);
    }
}
