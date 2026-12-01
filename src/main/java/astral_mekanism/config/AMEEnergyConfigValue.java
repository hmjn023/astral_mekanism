package astral_mekanism.config;

import java.math.BigDecimal;
import java.util.function.LongSupplier;

import mekanism.common.config.IMekanismConfig;
import mekanism.common.config.value.CachedValue;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class AMEEnergyConfigValue extends CachedValue<Object> implements LongSupplier {
    private static final BigDecimal MAX_ENERGY = BigDecimal.valueOf(Long.MAX_VALUE);

    private long cachedValue = -1;

    private AMEEnergyConfigValue(IMekanismConfig config, ModConfigSpec.ConfigValue<Object> internal) {
        super(config, internal);
    }

    static AMEEnergyConfigValue define(IMekanismConfig config, ModConfigSpec.Builder builder,
            String comment, String path, long defaultValue) {
        return new AMEEnergyConfigValue(config, builder.comment(comment)
                .define(path, defaultValue, value -> parse(value) >= 0));
    }

    @Override
    public long getAsLong() {
        return get();
    }

    public long get() {
        if (!isLoaded()) {
            return parse(internal.getDefault());
        }
        if (cachedValue < 0) {
            cachedValue = parse(internal.get());
        }
        return cachedValue;
    }

    @Override
    protected boolean clearCachedValue(boolean checkChanged) {
        long previous = cachedValue;
        cachedValue = -1;
        return checkChanged && previous >= 0 && previous != get();
    }

    private static long parse(Object value) {
        if (value instanceof Integer integer) {
            return integer;
        }
        if (value instanceof Long integer) {
            return integer;
        }
        // 1.20.1 stored the previous FloatingLong values in TOML strings.
        if (value instanceof String string) {
            return parseLegacyEnergy(string);
        }
        return -1;
    }

    public static long parseLegacyEnergy(String value) {
        try {
            BigDecimal joules = new BigDecimal(value);
            return joules.signum() < 0 ? -1 : joules.min(MAX_ENERGY).longValue();
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }
}
