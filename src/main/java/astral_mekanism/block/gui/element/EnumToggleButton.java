package astral_mekanism.block.gui.element;

import java.util.Map;
import java.util.function.Supplier;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.button.MekanismButton;
import mekanism.client.gui.tooltip.TooltipUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class EnumToggleButton<T extends Enum<T>> extends MekanismButton {

    private final Supplier<T> stateSupplier;
    private final Map<T, ResourceLocation> textureMap;
    private final int textureWidth;
    private final int textureHeight;
    private final Supplier<Component> tooltipSupplier;

    public EnumToggleButton(IGuiWrapper gui, int x, int y, int width, int height,
            int textureWidth, int textureHeight,
            Supplier<T> stateSupplier, Map<T, ResourceLocation> textureMap,
            @NotNull IClickable onLeftClick, @Nullable IClickable onRightClick,
            Supplier<Component> tooltipSupplier) {
        super(gui, x, y, width, height, Component.empty(), onLeftClick, onRightClick);
        this.stateSupplier = stateSupplier;
        this.textureMap = textureMap;
        this.textureWidth = textureWidth;
        this.textureHeight = textureHeight;
        this.tooltipSupplier = tooltipSupplier;
    }

    @Override
    public void drawBackground(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.drawBackground(guiGraphics, mouseX, mouseY, partialTicks);
        ResourceLocation r = getTexture();
        if (r != null) {
            guiGraphics.blit(r, getButtonX(), getButtonY(),
                    getButtonWidth(), getButtonHeight(), 0, 0,
                    textureWidth, textureHeight, textureWidth, textureHeight);

        }
    }

    protected ResourceLocation getTexture() {
        return textureMap.get(stateSupplier.get());
    }

    @Override
    public void updateTooltip(int mouseX, int mouseY) {
        setTooltip(TooltipUtils.create(tooltipSupplier.get()));
    }
}
