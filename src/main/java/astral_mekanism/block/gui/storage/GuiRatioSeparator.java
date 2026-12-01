package astral_mekanism.block.gui.storage;

import java.util.List;
import java.util.function.LongSupplier;

import org.jetbrains.annotations.NotNull;

import astral_mekanism.AstralMekanism;
import astral_mekanism.block.blockentity.storage.BERatioSeparator;
import astral_mekanism.block.container.prefab.ContainerPagedMachine;
import astral_mekanism.block.gui.element.PagedGuiFluidGauge;
import astral_mekanism.block.gui.element.PagedGuiChemicalGauge;
import astral_mekanism.block.gui.element.PagedGuiInnerScreen;
import astral_mekanism.block.gui.element.PagedGuiTextField;
import astral_mekanism.block.gui.prefab.GuiPagedMachine;
import astral_mekanism.network.to_server.PacketGuiRatioSeparator;
import mekanism.api.math.MathUtils;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.text.BackgroundType;
import mekanism.common.MekanismLang;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.util.text.InputValidator;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class GuiRatioSeparator extends GuiPagedMachine<BERatioSeparator> {

    public GuiRatioSeparator(ContainerPagedMachine<BERatioSeparator> container, Inventory inv, Component title) {
        super(container, inv, title);
    }

    @Override
    protected int getMaxPage() {
        return 3;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        addRenderableWidget(new PagedGuiFluidGauge(() -> tile.inputFluidTank, () -> tile.getFluidTanks(null),
                GaugeType.STANDARD, this, 7, 13, 1));
        addRenderableWidget(new PagedGuiFluidGauge(() -> tile.outputFluidTankA, () -> tile.getFluidTanks(null),
                GaugeType.SMALL, this, 88, 13, 1));
        addRenderableWidget(new PagedGuiFluidGauge(() -> tile.outputFluidTankB, () -> tile.getFluidTanks(null),
                GaugeType.SMALL, this, 88, 43, 1));
        addRenderableWidget(new PagedGuiChemicalGauge(() -> tile.inputChemicalTank, () -> tile.getChemicalTanks(null),
                GaugeType.STANDARD, this, 7, 13, 2));
        addRenderableWidget(new PagedGuiChemicalGauge(() -> tile.outputChemicalTankA, () -> tile.getChemicalTanks(null),
                GaugeType.SMALL, this, 88, 13, 2));
        addRenderableWidget(new PagedGuiChemicalGauge(() -> tile.outputChemicalTankB, () -> tile.getChemicalTanks(null),
                GaugeType.SMALL, this, 88, 43, 2));

        addRateControls(TransmissionType.ITEM, 0, 10, () -> tile.itemAValue, () -> tile.itemBValue);
        addRateControls(TransmissionType.FLUID, 1, 10, () -> tile.fluidAValue, () -> tile.fluidBValue);
        addRateControls(TransmissionType.CHEMICAL, 2, 19, () -> tile.chemicalAValue, () -> tile.chemicalBValue);
    }

    private void addRateControls(TransmissionType type, int page, int maxLength,
            LongSupplier rateA, LongSupplier rateB) {
        addRenderableWidget(new PagedGuiInnerScreen(this, 25, 13, 63, 9,
                () -> List.of(Component.literal("Total:" + MathUtils.addClamped(rateA.getAsLong(), rateB.getAsLong()))), page));
        addRateControls(type, page, maxLength, true, rateA, 13);
        addRateControls(type, page, maxLength, false, rateB, 43);
    }

    private void addRateControls(TransmissionType type, int page, int maxLength, boolean first,
            LongSupplier rate, int y) {
        addRenderableWidget(new PagedGuiInnerScreen(this, 106, y, 63, 9,
                () -> List.of(Component.literal("Rate:" + rate.getAsLong())), page));
        addRenderableWidget(new PagedGuiTextField(this, 106, y + 9, 63, 9, page))
                .configureDigitalInput(value -> sendPacket(type, first, value))
                .setInputValidator(InputValidator.DIGIT)
                .setBackground(BackgroundType.INNER_SCREEN)
                .setMaxLength(maxLength);
    }

    @Override
    protected void drawForegroundText(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY) {
        renderTitleText(guiGraphics);
        renderInventoryText(guiGraphics);
        guiGraphics.drawString(font(), getPageDescription(), 100, -30, 0xffffff, false);
        super.drawForegroundText(guiGraphics, mouseX, mouseY);
    }

    private Component getPageDescription() {
        return switch (page) {
            case 1 -> MekanismLang.FLUIDS.translate();
            case 2 -> MekanismLang.CHEMICALS.translate();
            default -> MekanismLang.ITEMS.translate();
        };
    }

    private void sendPacket(TransmissionType type, boolean isA, String value) {
        try {
            long ratio = Long.parseLong(value);
            if (ratio >= 0) {
                AstralMekanism.packetHandler().sendToServer(new PacketGuiRatioSeparator(tile.getBlockPos(), type, isA, ratio));
            }
        } catch (NumberFormatException ignored) {
        }
    }

}
