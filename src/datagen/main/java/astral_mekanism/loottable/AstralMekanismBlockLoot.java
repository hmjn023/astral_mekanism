package astral_mekanism.loottable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import appeng.core.definitions.BlockDefinition;
import astral_mekanism.registration.MachineRegistryObject;
import astral_mekanism.registries.AMEBlockDefinitions;
import astral_mekanism.registries.AMEBlocks;
import astral_mekanism.registries.AMEMachines;
import mekanism.api.annotations.NothingNullByDefault;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.block.attribute.Attributes.AttributeInventory;
import mekanism.common.registries.MekanismDataComponents;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.world.level.storage.loot.functions.CopyNameFunction;
import net.minecraft.world.level.storage.loot.functions.FunctionUserBuilder;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.predicates.ConditionUserBuilder;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

public class AstralMekanismBlockLoot extends BlockLootSubProvider {

    public AstralMekanismBlockLoot(HolderLookup.Provider lookup) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), lookup);
    }

    @Override
    protected void generate() {
        AMEMachines.MACHINES.getAllMachines().forEach(this::createMachineDrop);
        AMEBlocks.BLOCKS.getPrimaryEntries().forEach(block -> dropSelf(block.get()));
        AMEBlockDefinitions.INSTANCE.getBlocks().forEach(this::createLibBlockDrop);
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        List<Block> blocks = new ArrayList<>();
        AMEMachines.MACHINES.getAllMachines().forEach(machine -> blocks.add(machine.getBlock()));
        AMEBlocks.BLOCKS.getPrimaryEntries().forEach(block -> blocks.add(block.get()));
        AMEBlockDefinitions.INSTANCE.getBlocks().forEach(definition -> blocks.add(definition.block()));
        return blocks;
    }

    private void createLibBlockDrop(BlockDefinition<?> definition) {
        add(definition.block(), LootTable.lootTable().withPool(LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .add(LootItem.lootTableItem(definition))
                .when(ExplosionCondition.survivesExplosion())));
    }

    protected void createMachineDrop(MachineRegistryObject<?, ?, ?, ?> machine) {
        Block block = machine.getBlock();
        LootItem.Builder<?> item = LootItem.lootTableItem(block);
        if (block instanceof EntityBlock entityBlock
                && entityBlock.newBlockEntity(BlockPos.ZERO, block.defaultBlockState()) instanceof TileEntityMekanism tile) {
            if (tile.isNameable()) {
                item.apply(CopyNameFunction.copyName(CopyNameFunction.NameSource.BLOCK_ENTITY));
            }
            Set<DataComponentType<?>> components = new HashSet<>(tile.getRemapEntries());
            if (tile.supportsRedstone()) {
                components.add(MekanismDataComponents.REDSTONE_CONTROL.get());
            }
            DelayedLootItemBuilder customLoot = new DelayedLootItemBuilder();
            @SuppressWarnings("unchecked")
            AttributeInventory<DelayedLootItemBuilder> inventory = Attribute.get(block, AttributeInventory.class);
            if (inventory != null && inventory.applyLoot(customLoot)) {
                components.remove(MekanismDataComponents.ATTACHED_ITEMS.get());
            }
            if (!components.isEmpty()) {
                var copy = CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY);
                components.stream()
                        .sorted(Comparator.comparing(BuiltInRegistries.DATA_COMPONENT_TYPE::getKey))
                        .forEach(copy::include);
                item.apply(copy);
            }
            customLoot.functions.forEach(item::apply);
            customLoot.conditions.forEach(item::when);
        }
        add(block, LootTable.lootTable().withPool(LootPool.lootPool()
                .name("main")
                .setRolls(ConstantValue.exactly(1))
                .add(item)));
    }

    @NothingNullByDefault
    private static class DelayedLootItemBuilder
            implements ConditionUserBuilder<DelayedLootItemBuilder>, FunctionUserBuilder<DelayedLootItemBuilder> {
        private final List<LootItemFunction.Builder> functions = new ArrayList<>();
        private final List<LootItemCondition.Builder> conditions = new ArrayList<>();

        @Override
        public DelayedLootItemBuilder apply(LootItemFunction.Builder function) {
            functions.add(function);
            return this;
        }

        @Override
        public DelayedLootItemBuilder when(LootItemCondition.Builder condition) {
            conditions.add(condition);
            return this;
        }

        @Override
        public DelayedLootItemBuilder unwrap() {
            return this;
        }
    }
}
