package astral_mekanism.block.gui.storage;

import java.util.List;

import org.jetbrains.annotations.NotNull;

import astral_mekanism.block.blockentity.storage.BEAbstractStorage;
import astral_mekanism.block.container.prefab.ContainerPagedMachine;
import astral_mekanism.block.gui.element.PagedGuiEnergyGauge;
import astral_mekanism.block.gui.element.PagedGuiFluidGauge;
import astral_mekanism.block.gui.element.PagedGuiChemicalGauge;
import astral_mekanism.block.gui.prefab.GuiPagedMachine;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.client.gui.element.tab.GuiHeatTab;
import mekanism.common.MekanismLang;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.UnitDisplayUtils.TemperatureUnit;
import mekanism.common.util.text.EnergyDisplay;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class GuiUniversalStorage<BE extends BEAbstractStorage>
        extends GuiPagedMachine<BE> {

    public GuiUniversalStorage(ContainerPagedMachine<BE> container, Inventory inv, Component title) {
        super(container, inv, title);
        dynamicSlots = true;
    }

    @Override
    protected int getMaxPage() {
        return tile.getPagesForItem() + 6;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        int pageBase = tile.getPagesForItem();
        for (int index = 0; index < BEAbstractStorage.TANKS; index++) {
            int value = index;
            addRenderableWidget(new PagedGuiFluidGauge(
                    () -> tile.getFluidTank(value), () -> tile.getFluidTanks(null),
                    GaugeType.STANDARD, this, 13 + 36 * index, 15, pageBase) {
                @Override
                public void renderContents(GuiGraphics guiGraphics) {
                    if (!tile.tankCapacityChanged) {
                        super.renderContents(guiGraphics);
                    }
                }
            });
            for (int chemicalPage = 0; chemicalPage < 4; chemicalPage++) {
                int tankIndex = chemicalPage * BEAbstractStorage.TANKS + index;
                addRenderableWidget(new PagedGuiChemicalGauge(
                        () -> tile.getChemicalTank(tankIndex), () -> tile.getChemicalTanks(null),
                        GaugeType.STANDARD, this, 13 + 36 * index, 15, pageBase + 1 + chemicalPage) {
                    @Override
                    public void renderContents(GuiGraphics guiGraphics) {
                        if (!tile.tankCapacityChanged) {
                            super.renderContents(guiGraphics);
                        }
                    }
                });
            }
        }
        addRenderableWidget(new PagedGuiEnergyGauge(tile.getEnergyContainer(),
                GaugeType.WIDE, this, 55, 18, pageBase + 5) {
            @Override
            public void renderContents(GuiGraphics guiGraphics) {
                if (!tile.tankCapacityChanged) {
                    super.renderContents(guiGraphics);
                }
            }
        });
        addRenderableWidget(new GuiEnergyTab(this, () -> {
            return List.of(MekanismLang.NEEDED.translate(EnergyDisplay.of(tile.getEnergyContainer().getNeeded())));
        }));
        addRenderableWidget(new GuiHeatTab(this, () -> {
            Component temp = MekanismUtils.getTemperatureDisplay(tile.getTotalTemperature(),
                    TemperatureUnit.KELVIN, true);
            Component transfer = MekanismUtils.getTemperatureDisplay(tile.getLastTransferLoss(),
                    TemperatureUnit.KELVIN, false);
            Component environment = MekanismUtils.getTemperatureDisplay(tile.getLastEnvironmentLoss(),
                    TemperatureUnit.KELVIN, false);
            return List.of(MekanismLang.TEMPERATURE.translate(temp), MekanismLang.TRANSFERRED_RATE.translate(transfer),
                    MekanismLang.DISSIPATED_RATE.translate(environment));
        }));
    }

    @Override
    protected void drawForegroundText(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY) {
        renderTitleText(guiGraphics);
        renderInventoryText(guiGraphics);
        super.drawForegroundText(guiGraphics, mouseX, mouseY);
        guiGraphics.drawString(font(), getPageDescription(), 100, -30, 0xffffff, false);
    }

    private Component getPageDescription() {
        int storagePage = page - tile.getPagesForItem();
        return switch (storagePage) {
            case 0 -> MekanismLang.FLUIDS.translate();
            case 1, 2, 3, 4 -> MekanismLang.CHEMICALS.translate().append(" " + storagePage + " / 4");
            case 5 -> MekanismLang.ENERGY.translate();
            default -> MekanismLang.ITEMS.translate();
        };
    }

}
