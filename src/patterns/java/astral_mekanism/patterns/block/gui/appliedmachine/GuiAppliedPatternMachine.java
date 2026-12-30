package astral_mekanism.patterns.block.gui.appliedmachine;

import java.util.List;

import appeng.core.definitions.AEItems;
import astral_mekanism.patterns.block.blockentity.appliedmachine.prefab.BEAppliedPatternMachine;
import astral_mekanism.patterns.block.container.prefab.ContainerAppliedPatternMachine;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.client.SpecialColors;
import mekanism.client.gui.GuiMekanismTile;
import mekanism.client.gui.element.GuiInsetElement;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiChemicalGauge;
import mekanism.client.gui.element.gauge.GuiFluidGauge;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.slot.GuiSlot;
import mekanism.client.gui.element.slot.SlotType;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mekanism.client.render.MekanismRenderer;
import mekanism.common.capabilities.fluid.BasicFluidTank;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class GuiAppliedPatternMachine
        extends GuiMekanismTile<BEAppliedPatternMachine, ContainerAppliedPatternMachine> {
    static final int PATTERN_TAB_Y = 32;
    private static final int SLOT_Y = 34;
    private final IRecipeViewerRecipeType<?>[] recipeCategories;

    public GuiAppliedPatternMachine(ContainerAppliedPatternMachine menu, Inventory inventory, Component title,
            IRecipeViewerRecipeType<?>... recipeCategories) {
        super(menu, inventory, title);
        this.recipeCategories = recipeCategories;
        dynamicSlots = true;
        int inventoryOffset = tile.getMachineInventoryOffset();
        imageHeight += inventoryOffset;
        inventoryLabelY += inventoryOffset;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        addProcessingElements();
        addRenderableWidget(new GuiInsetElement<>(null, this, tile, imageWidth, PATTERN_TAB_Y, 26, 16, false) {
            @Override
            protected void colorTab(GuiGraphics graphics) {
                MekanismRenderer.color(graphics, SpecialColors.TAB_CONFIGURATION);
            }

            @Override
            protected void drawBackgroundOverlay(GuiGraphics graphics) {
                graphics.renderItem(AEItems.PROCESSING_PATTERN.stack(), getButtonX(), getButtonY());
            }

            @Override
            public void onClick(double mouseX, double mouseY, int button) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ContainerAppliedPatternMachine.SWITCH_VIEW);
            }
        }).setTooltip(Tooltip.create(Component.translatable("gui.astral_mekanism.pattern_view")));
    }

    protected void addProcessingElements() {
        int extraInputs = tile.getInputSlotCount() - 1;
        int firstInputX = 53 - 11 * extraInputs;
        int lastInputX = 53 + 11 * extraInputs;
        for (int x = firstInputX; x <= lastInputX; x += 22) {
            addDisabledItemSlot(x, SLOT_Y);
        }
        addDisabledItemSlot(lastInputX + 52, SLOT_Y);
        addProgressArrow(ProgressType.BAR, lastInputX + 23, SLOT_Y + 4);
    }

    protected void addDisabledItemSlot(int x, int y) {
        addRenderableWidget(new GuiSlot(SlotType.NORMAL, this, x, y).setRenderHover(false));
    }

    protected void addFluidGauge(int x) {
        addFluidGauge(x, 28);
    }

    protected void addFluidGauge(int x, int y) {
        addFluidGauge(GaugeType.SMALL, x, y);
    }

    // Recipe viewers query the tank even for display-only gauges. Keep it out of the dropper's tank list.
    protected void addFluidGauge(GaugeType type, int x, int y) {
        var tank = BasicFluidTank.create(0, null);
        addRenderableWidget(new GuiFluidGauge(() -> tank, List::of, type, this, x, y));
    }

    protected void addChemicalGauge(GaugeType type, int x, int y) {
        var tank = BasicChemicalTank.create(0, null);
        addRenderableWidget(new GuiChemicalGauge(() -> tank, List::of, type, this, x, y));
    }

    protected void addProgressArrow(ProgressType type, int x, int y) {
        addRenderableWidget(new GuiProgress(tile::getActive, type, this, x, y).recipeViewerCategories(recipeCategories));
    }

    @Override
    protected void drawForegroundText(GuiGraphics graphics, int mouseX, int mouseY) {
        int titleWidth = Math.min(font().width(title), imageWidth - 12);
        drawFittedTitle(graphics, font(), title, (imageWidth - titleWidth) / 2, titleLabelY, titleWidth, titleTextColor());
        renderInventoryText(graphics);
        super.drawForegroundText(graphics, mouseX, mouseY);
    }

    static void drawFittedTitle(GuiGraphics graphics, Font font, Component title, int x, int y, int width, int color) {
        int textWidth = font.width(title);
        if (textWidth <= width) {
            graphics.drawString(font, title, x, y, color, false);
            return;
        }
        float scale = (float) width / textWidth;
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, title, 0, 0, color, false);
        graphics.pose().popPose();
    }
}
