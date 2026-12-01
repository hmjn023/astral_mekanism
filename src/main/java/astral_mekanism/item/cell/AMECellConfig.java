package astral_mekanism.item.cell;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import appeng.api.ids.AEComponents;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.AEKeySlotFilter;
import appeng.util.ConfigInventory;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import mekanism.api.MekanismAPI;
import mekanism.api.chemical.ChemicalStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.Nullable;

public final class AMECellConfig {
    private AMECellConfig() {
    }

    public static ConfigInventory create(ItemStack stack, int slots, Set<AEKeyType> types, AEKeySlotFilter filter) {
        return new StoredConfig(stack, slots, types, filter).inventory;
    }

    public static ConfigInventory create(ItemStack stack, int slots, Set<AEKeyType> types) {
        return create(stack, slots, types, (slot, key) -> true);
    }

    @Nullable
    public static AEKey readLegacyKey(CompoundTag tag) {
        return switch (tag.getString("#t")) {
            case "ae2:i" -> readLegacyItem(tag);
            case "ae2:f" -> readLegacyFluid(tag);
            case "appmek:chemical" -> readLegacyChemical(tag);
            default -> null;
        };
    }

    @Nullable
    private static AEItemKey readLegacyItem(CompoundTag tag) {
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("id"));
        if (id == null || !tag.getCompound("tag").isEmpty() || !tag.getCompound("caps").isEmpty()) {
            return null;
        }
        return BuiltInRegistries.ITEM.getOptional(id).map(AEItemKey::of).orElse(null);
    }

    @Nullable
    private static AEFluidKey readLegacyFluid(CompoundTag tag) {
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("id"));
        if (id == null || !tag.getCompound("tag").isEmpty()) {
            return null;
        }
        return BuiltInRegistries.FLUID.getOptional(id).map(AEFluidKey::of).orElse(null);
    }

    @Nullable
    private static MekanismKey readLegacyChemical(CompoundTag tag) {
        String field = switch (tag.getByte("t")) {
            case 0 -> "gasName";
            case 1 -> "infuseTypeName";
            case 2 -> "pigmentName";
            case 3 -> "slurryName";
            default -> "";
        };
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(field));
        if (id == null) {
            return null;
        }
        return MekanismAPI.CHEMICAL_REGISTRY.getOptional(id)
                .filter(chemical -> !chemical.isEmptyType())
                .map(chemical -> MekanismKey.of(new ChemicalStack(chemical, 1)))
                .orElse(null);
    }

    private static List<GenericStack> readLegacyConfig(ItemStack stack) {
        var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        var list = tag.getList("list", Tag.TAG_COMPOUND);
        List<GenericStack> result = new ArrayList<>(list.size());
        for (int slot = 0; slot < list.size(); slot++) {
            CompoundTag entry = list.getCompound(slot);
            AEKey key = readLegacyKey(entry);
            result.add(key == null ? null : new GenericStack(key, entry.getLong("#")));
        }
        return result;
    }

    private static final class StoredConfig {
        private final ItemStack stack;
        private final ConfigInventory inventory;

        private StoredConfig(ItemStack stack, int slots, Set<AEKeyType> types, AEKeySlotFilter filter) {
            this.stack = stack;
            inventory = ConfigInventory.configTypes(slots)
                    .supportedTypes(types)
                    .slotFilter(filter)
                    .changeListener(this::save)
                    .build();
            var contents = stack.get(AEComponents.STORAGE_CELL_CONFIG_INV);
            inventory.beginBatch();
            try {
                inventory.readFromList(contents == null ? readLegacyConfig(stack) : contents);
            } finally {
                inventory.endBatchSuppressed();
            }
        }

        private void save() {
            stack.set(AEComponents.STORAGE_CELL_CONFIG_INV, inventory.toList());
        }
    }
}
