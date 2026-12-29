package astral_mekanism.patterns.block.gui.appliedmachine;

import static astral_mekanism.patterns.block.container.prefab.ContainerAppliedPatternMachine.Patterns.PLAYER_TOP;
import static astral_mekanism.patterns.block.container.prefab.ContainerAppliedPatternMachine.Patterns.RETURN_TOP;

import java.util.ArrayList;
import java.util.function.Supplier;

import appeng.api.client.AEKeyRendering;
import appeng.api.stacks.AmountFormat;
import appeng.api.stacks.GenericStack;
import appeng.client.gui.Icon;
import appeng.client.gui.me.common.StackSizeRenderer;
import appeng.client.gui.widgets.IconButton;
import appeng.core.localization.ButtonToolTips;
import appeng.core.localization.Tooltips;
import astral_mekanism.patterns.block.blockentity.appliedmachine.prefab.BEAppliedPatternMachine;
import astral_mekanism.patterns.block.container.prefab.ContainerAppliedPatternMachine;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class GuiAppliedPatternSlots extends AbstractContainerScreen<ContainerAppliedPatternMachine.Patterns> {
    private static final ResourceLocation EXTENDED_PROVIDER =
            ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/ex_pattern_provider.png");
    private static final int EXTENDED_PROVIDER_HEIGHT = 245;
    private static final int INK = 0x404040;
    private static final int BORDER = 0xFF413F54;
    private static final int HIGHLIGHT = 0xFFF2F2F2;
    private static final int PANEL = 0xFFCBCCD4;
    private static final int SHADOW = 0xFF878FA5;
    private static final int SLOT = 0xFFAFB2C3;
    private static final int SLOT_EDGE = 0xFF9A9FB4;

    private boolean hasExtendedBackground;

    public GuiAppliedPatternSlots(ContainerAppliedPatternMachine.Patterns menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = ContainerAppliedPatternMachine.Patterns.HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        hasExtendedBackground = minecraft.getResourceManager().getResource(EXTENDED_PROVIDER).isPresent();
        addRenderableWidget(new MachineTab(leftPos + imageWidth - 1, topPos + GuiAppliedPatternMachine.PATTERN_TAB_Y));
        addIcon(leftPos + 152, topPos + 2, "gui.ae2.Priority", () -> Icon.PRIORITY,
                ContainerAppliedPatternMachine.OPEN_PRIORITY);
        addIcon(leftPos - 18, topPos + 8, "gui.ae2.PatternAccessTerminal",
                () -> menu.isTerminalVisible() ? Icon.PATTERN_ACCESS_SHOW : Icon.PATTERN_ACCESS_HIDE,
                ContainerAppliedPatternMachine.TOGGLE_TERMINAL);
        addIcon(leftPos - 18, topPos + 28, "gui.astral_mekanism.cancel_pattern_batches", () -> Icon.CLEAR,
                ContainerAppliedPatternMachine.CANCEL_PENDING_BATCHES)
                .setTooltip(Tooltip.create(Component.translatable("gui.astral_mekanism.cancel_pattern_batches_tooltip")));
    }

    private IconButton addIcon(int x, int y, String label, Supplier<Icon> icon, int action) {
        var widget = new IconButton(button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action)) {
            @Override
            protected Icon getIcon() {
                return icon.get();
            }
        };
        widget.setPosition(x, y);
        widget.setMessage(Component.translatable(label));
        widget.setTooltip(Tooltip.create(widget.getMessage()));
        addRenderableWidget(widget);
        return widget;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        for (int i = 0; i < ContainerAppliedPatternMachine.Patterns.RETURN_SLOTS; i++) {
            if (isHovering(8 + i * 18, RETURN_TOP, 16, 16, mouseX, mouseY)) {
                var pending = GenericStack.unwrapItemStack(menu.getPendingReturn(i));
                if (pending != null) {
                    var tooltips = new ArrayList<>(AEKeyRendering.getTooltip(pending.what()));
                    tooltips.add(Tooltips.getAmountTooltip(ButtonToolTips.Amount, pending));
                    graphics.renderComponentTooltip(font, tooltips, mouseX, mouseY);
                }
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        if (hasExtendedBackground) {
            // Skip the unused strip below the title to fit the full menu at the minimum GUI height of 240.
            int header = 16;
            graphics.blit(EXTENDED_PROVIDER, leftPos, topPos, 0, 0, imageWidth, header);
            graphics.blit(EXTENDED_PROVIDER, leftPos, topPos + header, 0, header + EXTENDED_PROVIDER_HEIGHT - imageHeight,
                    imageWidth, imageHeight - header);
        } else {
            fill(graphics, 0, 0, imageWidth, imageHeight, BORDER);
            fill(graphics, 1, 1, imageWidth - 1, imageHeight - 1, HIGHLIGHT);
            fill(graphics, 2, 2, imageWidth - 2, imageHeight - 3, PANEL);
            fill(graphics, 1, imageHeight - 3, imageWidth - 1, imageHeight - 1, SHADOW);
            drawGrid(graphics, BEAppliedPatternMachine.PATTERN_TOP, BEAppliedPatternMachine.PATTERN_ROWS);
            drawGrid(graphics, RETURN_TOP, 1);
            drawGrid(graphics, PLAYER_TOP, 3);
            drawGrid(graphics, PLAYER_TOP + 58, 1);
        }
        for (int i = 0; i < ContainerAppliedPatternMachine.Patterns.RETURN_SLOTS; i++) {
            var pending = GenericStack.unwrapItemStack(menu.getPendingReturn(i));
            if (pending != null) {
                int x = leftPos + 8 + i * 18;
                int y = topPos + RETURN_TOP;
                AEKeyRendering.drawInGui(minecraft, graphics, x, y, pending.what());
                if (Tooltips.shouldShowAmountTooltip(pending.what(), pending.amount())) {
                    StackSizeRenderer.renderSizeLabel(graphics, font, x, y,
                            pending.what().formatAmount(pending.amount(), AmountFormat.SLOT));
                }
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        GuiAppliedPatternMachine.drawFittedTitle(graphics, font, title, 8, 6, imageWidth - 36, INK);
        graphics.drawString(font, Component.translatable("gui.ae2.Patterns"), 8, BEAppliedPatternMachine.PATTERN_TOP - 11, INK, false);
        graphics.drawString(font, Component.translatable("gui.ae2.ReturnInventory"), 8, RETURN_TOP - 11, INK, false);
        graphics.drawString(font, playerInventoryTitle, 8, PLAYER_TOP - 11, INK, false);
    }

    private void drawGrid(GuiGraphics graphics, int top, int rows) {
        for (int row = 0; row < rows; row++) {
            int y = top + row * 18;
            for (int col = 0; col < BEAppliedPatternMachine.PATTERN_COLUMNS; col++) {
                int x = 8 + col * 18;
                fill(graphics, x - 1, y - 1, x + 17, y + 17, HIGHLIGHT);
                fill(graphics, x, y, x + 17, y + 17, PANEL);
                fill(graphics, x, y, x + 16, y + 16, SLOT_EDGE);
                fill(graphics, x + 1, y + 1, x + 16, y + 16, SLOT);
            }
        }
    }

    private void fill(GuiGraphics graphics, int x1, int y1, int x2, int y2, int color) {
        graphics.fill(leftPos + x1, topPos + y1, leftPos + x2, topPos + y2, color);
    }

    private final class MachineTab extends Button {
        private MachineTab(int x, int y) {
            super(x, y, 23, 22, Component.translatable("gui.astral_mekanism.machine_view"),
                    button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                            ContainerAppliedPatternMachine.SWITCH_VIEW), DEFAULT_NARRATION);
            setTooltip(Tooltip.create(getMessage()));
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int x = getX();
            int y = getY();
            graphics.fill(x, y, x + width, y + height, BORDER);
            graphics.fill(x, y + 1, x + width - 1, y + height - 1, isHoveredOrFocused() ? HIGHLIGHT : SHADOW);
            graphics.fill(x, y + 2, x + width - 2, y + height - 2, PANEL);
            graphics.renderItem(menu.getTileEntity().getMainMenuIcon(), x + 3, y + 3);
        }
    }
}
