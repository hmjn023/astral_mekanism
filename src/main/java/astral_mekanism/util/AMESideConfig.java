package astral_mekanism.util;

import java.util.List;

import mekanism.api.RelativeSide;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;

/** Sets the initial side assignments for AME machines after Mekanism registers their slots. */
public final class AMESideConfig {

    private AMESideConfig() {
    }

    public static ConfigInfo setupInputConfig(TileComponentConfig component, TransmissionType type, Object input) {
        ConfigInfo config = component.setupInputConfig(type, input);
        if (config != null) {
            fill(config, DataType.INPUT);
            config.setCanEject(false);
        }
        return config;
    }

    public static ConfigInfo setupOutputConfig(TileComponentConfig component, TransmissionType type, Object output,
            RelativeSide... outputSides) {
        ConfigInfo config = component.setupOutputConfig(type, output, outputSides);
        if (config != null) {
            for (RelativeSide side : outputSides) {
                config.setDataType(DataType.OUTPUT, side);
            }
            config.setEjecting(true);
        }
        return config;
    }

    public static ConfigInfo setupIOConfig(TileComponentConfig component, TransmissionType type, Object container,
            RelativeSide outputSide) {
        return setupIOConfig(component, type, container, outputSide, false);
    }

    public static ConfigInfo setupIOConfig(TileComponentConfig component, TransmissionType type, Object container,
            RelativeSide outputSide, boolean allowEither) {
        return setIOSides(component.setupIOConfig(type, container, outputSide, allowEither), outputSide);
    }

    public static ConfigInfo setupIOConfig(TileComponentConfig component, TransmissionType type, Object input,
            Object output, RelativeSide outputSide) {
        return setupIOConfig(component, type, input, output, outputSide, false, false);
    }

    public static ConfigInfo setupIOConfig(TileComponentConfig component, TransmissionType type, Object input,
            Object output, RelativeSide outputSide, boolean allowEither) {
        return setupIOConfig(component, type, input, output, outputSide, allowEither, allowEither);
    }

    public static ConfigInfo setupIOConfig(TileComponentConfig component, TransmissionType type, Object input,
            Object output, RelativeSide outputSide, boolean allowInputInOutput, boolean allowOutputInInput) {
        return setIOSides(component.setupIOConfig(type, input, output, outputSide, allowInputInOutput,
                allowOutputInInput), outputSide);
    }

    public static ConfigInfo setupItemIOConfig(TileComponentConfig component, IInventorySlot input,
            IInventorySlot output, IInventorySlot energy) {
        return setItemDefaults(component.setupItemIOConfig(input, output, energy));
    }

    public static ConfigInfo setupItemIOConfig(TileComponentConfig component, List<IInventorySlot> inputs,
            List<IInventorySlot> outputs, IInventorySlot energy, boolean allowEither) {
        return setItemDefaults(component.setupItemIOConfig(inputs, outputs, energy, allowEither));
    }

    public static ConfigInfo setupItemIOExtraConfig(TileComponentConfig component, IInventorySlot input,
            IInventorySlot output, IInventorySlot extra, IInventorySlot energy) {
        return setItemDefaults(component.setupItemIOExtraConfig(input, output, extra, energy));
    }

    public static ConfigInfo setItemDefaults(ConfigInfo config) {
        if (config != null) {
            if (config.supports(DataType.INPUT)) {
                fill(config, DataType.INPUT);
            }
            setIfSupported(config, DataType.OUTPUT, RelativeSide.RIGHT);
            setIfSupported(config, DataType.EXTRA, RelativeSide.BOTTOM);
            setIfSupported(config, DataType.ENERGY, RelativeSide.BACK);
        }
        return config;
    }

    private static ConfigInfo setIOSides(ConfigInfo config, RelativeSide outputSide) {
        if (config != null) {
            fill(config, DataType.INPUT);
            config.setDataType(DataType.OUTPUT, outputSide);
        }
        return config;
    }

    private static void setIfSupported(ConfigInfo config, DataType type, RelativeSide side) {
        if (config.supports(type)) {
            config.setDataType(type, side);
        }
    }

    private static void fill(ConfigInfo config, DataType type) {
        for (RelativeSide side : RelativeSide.values()) {
            config.setDataType(type, side);
        }
    }
}
