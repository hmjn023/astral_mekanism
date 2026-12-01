package astral_mekanism.block.gui.compact;

import astral_mekanism.block.gui.element.GuiRecipeCategories;
import java.util.List;

import org.jetbrains.annotations.NotNull;

import astral_mekanism.AstralMekanism;
import astral_mekanism.block.blockentity.compact.BECompactMixingReactor;
import astral_mekanism.AMELang;
import astral_mekanism.network.to_server.PacketGuiSetLong;
import mekanism.api.text.EnumColor;
import mekanism.client.gui.GuiConfigurableTile;
import mekanism.client.gui.element.GuiInnerScreen;
import mekanism.client.gui.element.bar.GuiHorizontalPowerBar;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiFluidGauge;
import mekanism.client.gui.element.gauge.GuiChemicalGauge;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.client.gui.element.tab.GuiHeatTab;
import mekanism.client.gui.element.text.GuiTextField;
import mekanism.common.MekanismLang;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.UnitDisplayUtils.TemperatureUnit;
import mekanism.common.util.text.EnergyDisplay;
import mekanism.common.util.text.InputValidator;
import mekanism.generators.common.GeneratorsLang;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class GuiCompactMixingReactor<BE extends BECompactMixingReactor>
        extends GuiConfigurableTile<BE, MekanismTileContainer<BE>> {

    private GuiTextField field;

    public GuiCompactMixingReactor(MekanismTileContainer<BE> container, Inventory inv,
            Component title) {
        super(container, inv, title);
        dynamicSlots = true;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        addRenderableWidget(new GuiHorizontalPowerBar(this, tile.getEnergyContainer(), 115, 75));
        addRenderableWidget(new GuiChemicalGauge(tile::getLeftFuelTank, () -> tile.getChemicalTanks(null),
                GaugeType.STANDARD, this, 7, 4))
                .setLabel(AMELang.LABEL_LEFT_FUEL.translateColored(EnumColor.RED));
        addRenderableWidget(new GuiChemicalGauge(tile::getMixedFuelTank, () -> tile.getChemicalTanks(null),
                GaugeType.STANDARD, this, 25, 4))
                .setLabel(AMELang.LABEL_MIXED_FUEL.translateColored(EnumColor.PURPLE));
        addRenderableWidget(new GuiChemicalGauge(tile::getRightFuelTank, () -> tile.getChemicalTanks(null),
                GaugeType.STANDARD, this, 43, 4))
                .setLabel(AMELang.LABEL_RIGHT_FUEL.translateColored(EnumColor.BRIGHT_GREEN));
        addRenderableWidget(new GuiFluidGauge(tile::getWaterTank, () -> tile.getFluidTanks(null),
                GaugeType.SMALL, this, 115, 34))
                .setLabel(GeneratorsLang.FISSION_COOLANT_TANK.translateColored(EnumColor.AQUA));
        addRenderableWidget(new GuiChemicalGauge(tile::getSteamTank, () -> tile.getChemicalTanks(null),
                GaugeType.SMALL, this, 151, 34))
                .setLabel(GeneratorsLang.FISSION_HEATED_COOLANT_TANK.translateColored(EnumColor.WHITE));
        GuiRecipeCategories.attach(addRenderableWidget(new GuiInnerScreen(this, 61, 4, 108, 30, () -> {
            return List.of(
                    GeneratorsLang.REACTOR_PLASMA.translate(
                            MekanismUtils.getTemperatureDisplay(tile.getPlasmaTemp(), TemperatureUnit.KELVIN, true)),
                    GeneratorsLang.REACTOR_INJECTION_RATE.translate(tile.getInjectionRate()));
        })).clearFormat(), tile.getJEICategoryName());
        addRenderableWidget(new GuiHeatTab(this, () -> {
            Component temp = MekanismUtils.getTemperatureDisplay(tile.heatCapacitor.getTemperature(),
                    TemperatureUnit.KELVIN, true);
            Component transfer = MekanismUtils.getTemperatureDisplay(tile.getLastTransferLoss(),
                    TemperatureUnit.KELVIN, false);
            Component environment = MekanismUtils.getTemperatureDisplay(tile.getLastEnvironmentLoss(),
                    TemperatureUnit.KELVIN, false);
            return List.of(MekanismLang.TEMPERATURE.translate(temp), MekanismLang.TRANSFERRED_RATE.translate(transfer),
                    MekanismLang.DISSIPATED_RATE.translate(environment));
        }));
        addRenderableWidget(new GuiEnergyTab(this, () -> List.of(
                GeneratorsLang.PRODUCING_AMOUNT.translate(
                        EnergyDisplay.of(Math.min(tile.energyGeneration, tile.getEnergyContainer().getMaxEnergy()))),
                MekanismLang.MAX_OUTPUT.translate(EnergyDisplay.of(tile.getEnergyContainer().getMaxEnergy())))));

        addRenderableWidget(new GuiInnerScreen(this, 61, 34, 54, 12));
        field = addRenderableWidget(new GuiTextField(this, 61, 34, 54, 12));
        field.setMaxLength(19);
        field.setInputValidator(InputValidator.DIGIT).configureDigitalInput(this::setEfficiency);
        field.setFocused(true);
    }

    @Override
    protected void drawForegroundText(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY) {
        renderInventoryText(guiGraphics);
        super.drawForegroundText(guiGraphics, mouseX, mouseY);
    }

    private void setEfficiency() {
        if (!field.getText().isEmpty()) {
            try {
                AstralMekanism.packetHandler().sendToServer(new PacketGuiSetLong(0, Long.parseLong(field.getText()), tile.getBlockPos()));
            } catch (NumberFormatException ignored) {
            }
            field.setText("");
        }
    }

}
