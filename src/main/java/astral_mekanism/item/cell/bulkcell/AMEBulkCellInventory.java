package astral_mekanism.item.cell.bulkcell;

import java.math.BigInteger;
import java.util.function.Function;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.ISaveProvider;
import appeng.api.storage.cells.StorageCell;
import astral_mekanism.item.cell.AMECellConfig;
import astral_mekanism.registries.AMEDataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public class AMEBulkCellInventory<AEKEY extends AEKey> implements StorageCell {

    private static final String KEY = "key";
    private static final String UNIT_COUNT = "smallestUnitCount";

    private static final long STACK_LIMIT = 1l << 42;

    private final ISaveProvider container;
    private final ItemStack stack;
    private final Function<AEKey, AEKEY> caster;

    private AEKEY sortedKey;
    private final AEKEY filterKey;
    private final boolean hasUnreadableContents;
    private BigInteger unitCount;
    private boolean isPersisted = true;

    public AMEBulkCellInventory(ItemStack stack, ISaveProvider container, Function<AEKey, AEKEY> caster) {
        this.container = container;
        this.stack = stack;
        this.caster = caster;
        AMEBulkCellItem<?> item = (AMEBulkCellItem<?>) stack.getItem();
        filterKey = caster.apply(item.getConfigInventory(stack).getKey(0));
        Contents contents = stack.get(AMEDataComponents.BULK_CELL_CONTENTS.get());
        if (contents == null) {
            CompoundTag legacyTag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            sortedKey = caster.apply(AMECellConfig.readLegacyKey(legacyTag.getCompound(KEY)));
            unitCount = parseQuantity(legacyTag.getString(UNIT_COUNT)).result().orElse(BigInteger.ZERO);
        } else {
            sortedKey = caster.apply(contents.key());
            unitCount = contents.quantity();
        }
        hasUnreadableContents = unitCount.signum() > 0 && sortedKey == null;
        if (unitCount.signum() <= 0 || sortedKey == null) {
            sortedKey = null;
            unitCount = BigInteger.ZERO;
        }
    }

    private static DataResult<BigInteger> parseQuantity(String value) {
        try {
            BigInteger parsed = new BigInteger(value);
            if (parsed.signum() > 0) {
                return DataResult.success(parsed);
            }
        } catch (NumberFormatException ignored) {
            return DataResult.error(() -> "Invalid bulk cell quantity");
        }
        return DataResult.error(() -> "Bulk cell quantity must be positive");
    }

    public record Contents(AEKey key, BigInteger quantity) {
        private static final Codec<BigInteger> QUANTITY_CODEC =
                Codec.STRING.comapFlatMap(AMEBulkCellInventory::parseQuantity, BigInteger::toString);
        public static final Codec<Contents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                AEKey.CODEC.fieldOf(KEY).forGetter(Contents::key),
                QUANTITY_CODEC.fieldOf(UNIT_COUNT).forGetter(Contents::quantity)).apply(instance, Contents::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Contents> STREAM_CODEC = StreamCodec.composite(
                AEKey.STREAM_CODEC, Contents::key,
                ByteBufCodecs.STRING_UTF8.map(BigInteger::new, BigInteger::toString), Contents::quantity,
                Contents::new);
    }

    private long clampedLong(BigInteger toClamp, long limit) {
        return toClamp.min(BigInteger.valueOf(limit)).longValue();
    }

    @Override
    public CellState getStatus() {
        if (hasUnreadableContents) {
            return CellState.FULL;
        }
        if (sortedKey == null || unitCount.signum() < 1) {
            return CellState.EMPTY;
        }

        if (!sortedKey.equals(filterKey)) {
            return CellState.FULL;
        }

        return CellState.NOT_EMPTY;
    }

    public AEKEY getSortedKey() {
        return sortedKey;
    }

    public long getStoredQuantity() {
        return clampedLong(unitCount, Long.MAX_VALUE);
    }

    public AEKEY getFilterKey() {
        return filterKey;
    }

    @Override
    public double getIdleDrain() {
        return 5.0f;
    }

    @Override
    public long insert(AEKey what, long amount, Actionable mode, IActionSource source) {
        AEKEY key = caster.apply(what);
        if (hasUnreadableContents || amount <= 0 || key == null) {
            return 0;
        }
        if (filterKey == null) {
            return 0;
        }
        if (!what.equals(filterKey)) {
            return 0;
        }
        if (sortedKey != null && !filterKey.equals(sortedKey)) {
            return 0;
        }
        var units = BigInteger.valueOf(amount);
        if (mode == Actionable.MODULATE) {
            if (sortedKey == null) {
                sortedKey = filterKey;
            }

            unitCount = unitCount.add(units);
            saveChanges();
        }
        return amount;
    }

    @Override
    public long extract(AEKey what, long amount, Actionable mode, IActionSource source) {
        AEKEY key = caster.apply(what);
        if (hasUnreadableContents || amount <= 0 || key == null) {
            return 0;
        }
        if (filterKey == null) {
            return 0;
        }
        if (!what.equals(filterKey)) {
            return 0;
        }
        if (sortedKey != null && !filterKey.equals(sortedKey)) {
            return 0;
        }
        var units = BigInteger.valueOf(amount);
        var currentUnitCount = unitCount;
        if (currentUnitCount.compareTo(units) <= 0) {
            if (mode == Actionable.MODULATE) {
                sortedKey = null;
                unitCount = BigInteger.ZERO;
                saveChanges();
            }
            return clampedLong(currentUnitCount, amount);
        } else {
            if (mode == Actionable.MODULATE) {
                unitCount = unitCount.subtract(units);
                saveChanges();
            }
            return amount;
        }
    }

    private void saveChanges() {
        isPersisted = false;
        if (container != null) {
            container.saveChanges();
        } else {
            persist();
        }
    }

    @Override
    public void persist() {
        if (isPersisted) {
            return;
        }
        if (sortedKey == null || unitCount.signum() < 1) {
            stack.remove(AMEDataComponents.BULK_CELL_CONTENTS.get());
        } else {
            stack.set(AMEDataComponents.BULK_CELL_CONTENTS.get(), new Contents(sortedKey, unitCount));
        }
        CustomData legacy = stack.get(DataComponents.CUSTOM_DATA);
        if (legacy != null && (legacy.contains(KEY) || legacy.contains(UNIT_COUNT))) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
                tag.remove(KEY);
                tag.remove(UNIT_COUNT);
            });
        }
        isPersisted = true;
    }

    @Override
    public void getAvailableStacks(KeyCounter out) {
        if (sortedKey != null) {
            out.add(sortedKey, clampedLong(unitCount, STACK_LIMIT));
        }
    }

    @Override
    public boolean isPreferredStorageFor(AEKey what, IActionSource source) {
        AEKEY key = caster.apply(what);
        return key != null
                ? key.equals(sortedKey) || key.equals(filterKey)
                : false;
    }

    @Override
    public boolean canFitInsideCell() {
        return !hasUnreadableContents && filterKey == null && sortedKey == null && unitCount.signum() < 1;
    }

    @Override
    public Component getDescription() {
        return stack.getHoverName();
    }

}
