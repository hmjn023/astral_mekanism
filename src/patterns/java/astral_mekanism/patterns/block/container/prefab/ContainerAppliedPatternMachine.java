package astral_mekanism.patterns.block.container.prefab;

import java.util.Arrays;

import appeng.menu.MenuOpener;
import appeng.menu.implementations.PriorityMenu;
import appeng.menu.locator.MenuLocators;
import astral_mekanism.patterns.block.blockentity.appliedmachine.prefab.BEAppliedPatternMachine;
import astral_mekanism.patterns.registries.PatternMachines;
import mekanism.api.security.IBlockSecurityUtils;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.block.attribute.AttributeGui;
import mekanism.common.inventory.container.slot.InventoryContainerSlot;
import mekanism.common.inventory.container.slot.VirtualInventoryContainerSlot;
import mekanism.common.inventory.container.sync.SyncableBoolean;
import mekanism.common.inventory.container.sync.SyncableItemStack;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class ContainerAppliedPatternMachine extends MekanismTileContainer<BEAppliedPatternMachine> {
    public static final int SWITCH_VIEW = 0;
    public static final int TOGGLE_TERMINAL = 1;
    public static final int OPEN_PRIORITY = 2;
    public static final int CANCEL_PENDING_BATCHES = 3;

    public ContainerAppliedPatternMachine(ContainerTypeRegistryObject<?> type, int id, Inventory inventory,
            BEAppliedPatternMachine machine) {
        super(type, id, inventory, machine);
    }

    @Override
    protected Slot addSlot(Slot slot) {
        if (slot instanceof InventoryContainerSlot && !(slot instanceof VirtualInventoryContainerSlot)
                && !showsPatterns()) {
            return slot;
        }
        return super.addSlot(slot);
    }

    protected boolean showsPatterns() {
        return false;
    }

    @Override
    protected int getInventoryYOffset() {
        return super.getInventoryYOffset() + tile.getMachineInventoryOffset();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(player instanceof ServerPlayer serverPlayer) || player.containerMenu != this
                || !stillValid(player) || !canUseMachine(player, tile)) {
            return false;
        }
        if (id == SWITCH_VIEW) {
            return openView(serverPlayer, tile, !showsPatterns());
        }
        if (showsPatterns() && id == TOGGLE_TERMINAL) {
            tile.togglePatternTerminalVisibility();
            return true;
        }
        if (showsPatterns() && id == CANCEL_PENDING_BATCHES) {
            var result = tile.cancelPendingCrafts();
            if (result.batches() > 0) {
                player.displayClientMessage(Component.translatable("message.astral_mekanism.pattern_batches_canceled",
                        result.batches()), false);
            }
            if (result.hasLegacyBatches()) {
                player.displayClientMessage(Component.translatable("message.astral_mekanism.pattern_legacy_batches"), false);
            } else if (result.batches() == 0) {
                player.displayClientMessage(Component.translatable("message.astral_mekanism.pattern_no_batches"), false);
            }
            return true;
        }
        return showsPatterns() && id == OPEN_PRIORITY
                && MenuOpener.open(PriorityMenu.TYPE, player, MenuLocators.forBlockEntity(tile));
    }

    public static boolean openView(ServerPlayer player, BEAppliedPatternMachine machine, boolean patterns) {
        if (!canUseMachine(player, machine)) {
            return false;
        }
        var provider = patterns
                ? PatternMachines.APPLIED_PATTERN_MACHINE_PATTERNS.getProvider(machine.getDisplayName(), machine, true)
                : Attribute.getOrThrow(machine.getBlockState(), AttributeGui.class).getProvider(machine, true);
        return player.openMenu(provider,
                buffer -> buffer.writeBlockPos(machine.getBlockPos())).isPresent();
    }

    private static boolean canUseMachine(Player player, BEAppliedPatternMachine machine) {
        return player.level() == machine.getLevel() && !machine.isRemoved()
                && player.canInteractWithBlock(machine.getBlockPos(), 4)
                && IBlockSecurityUtils.INSTANCE.canAccess(player, player.level(), machine.getBlockPos(), machine);
    }

    public static final class Patterns extends ContainerAppliedPatternMachine {
        public static final int RETURN_TOP = BEAppliedPatternMachine.PATTERN_TOP + 18 * BEAppliedPatternMachine.PATTERN_ROWS + 13;
        public static final int PLAYER_TOP = RETURN_TOP + 34;
        public static final int HEIGHT = PLAYER_TOP + 84;
        public static final int RETURN_SLOTS = BEAppliedPatternMachine.PATTERN_COLUMNS;
        private final ItemStack[] pendingReturns = new ItemStack[RETURN_SLOTS];
        private boolean terminalVisible = true;

        public Patterns(ContainerTypeRegistryObject<?> type, int id, Inventory inventory,
                BEAppliedPatternMachine machine) {
            super(type, id, inventory, machine);
            Arrays.fill(pendingReturns, ItemStack.EMPTY);
        }

        @Override
        protected boolean showsPatterns() {
            return true;
        }

        @Override
        protected int getInventoryYOffset() {
            return PLAYER_TOP;
        }

        @Override
        protected void addSlots() {
            for (var slot : tile.getInventorySlots(null)) {
                addSlot(slot.createContainerSlot());
            }
        }

        @Override
        protected void addContainerTrackers() {
            super.addContainerTrackers();
            for (int i = 0; i < RETURN_SLOTS; i++) {
                int slot = i;
                track(SyncableItemStack.create(() -> tile.getPendingReturnStack(slot), item -> pendingReturns[slot] = item));
            }
            track(SyncableBoolean.create(tile::isVisibleInTerminal, visible -> terminalVisible = visible));
        }

        public ItemStack getPendingReturn(int slot) {
            return pendingReturns[slot];
        }

        public boolean isTerminalVisible() {
            return terminalVisible;
        }
    }
}
