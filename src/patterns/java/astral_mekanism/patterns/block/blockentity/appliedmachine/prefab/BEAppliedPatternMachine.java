package astral_mekanism.patterns.block.blockentity.appliedmachine.prefab;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.implementations.blockentities.PatternContainerGroup;
import appeng.api.inventories.InternalInventory;
import appeng.api.networking.IGrid;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEItems;
import appeng.helpers.IPriorityHost;
import appeng.helpers.patternprovider.PatternContainer;
import appeng.menu.ISubMenu;
import astral_mekanism.block.blockentity.appliedmachine.prefab.BEAppliedEnergizedMachine;
import astral_mekanism.patterns.block.container.prefab.ContainerAppliedPatternMachine;
import astral_mekanism.patterns.integration.PatternRefundActionSource;
import astral_mekanism.patterns.registries.PatternDataComponents;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.common.CommonWorldTickHandler;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.slot.BasicInventorySlot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public abstract class BEAppliedPatternMachine extends BEAppliedEnergizedMachine
        implements ICraftingProvider, PatternContainer, IPriorityHost {
    public static final int PATTERN_COLUMNS = 9;
    public static final int PATTERN_ROWS = 4;
    public static final int PATTERN_TOP = 30;
    private static final int PATTERN_SLOTS = PATTERN_COLUMNS * PATTERN_ROWS;
    private static final String PENDING_CRAFT = "pending_craft";

    private List<BasicInventorySlot> patternSlots;
    private Map<IPatternDetails, Batch> patterns = Map.of();
    private final RunQueue<PendingCraft> pendingCrafts = new RunQueue<>();
    private final RunQueue<PendingCraft> pendingReturns = new RunQueue<>();
    private int patternPriority;
    private boolean hiddenFromPatternTerminal;
    private final InternalInventory terminalPatternInventory = new InternalInventory() {
        @Override
        public int size() {
            return PATTERN_SLOTS;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return isPatternTerminalOnline() ? patternSlots.get(slot).getStack().copy() : ItemStack.EMPTY;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isPatternTerminalOnline() && isValidPattern(stack);
        }

        @Override
        public void setItemDirect(int slot, ItemStack stack) {
            if (isPatternTerminalOnline()) {
                // AE2 also uses this method to restore the previous pattern after a rejected swap.
                patternSlots.get(slot).setStack(stack.copy());
            }
        }
    };

    protected BEAppliedPatternMachine(Holder<Block> block, BlockPos pos, BlockState state, long energyPerProcess) {
        super(block, pos, state, forgeEnergy(energyPerProcess));
        getMainNode().addService(ICraftingProvider.class, this);
    }

    protected boolean usesProcessingEnergy() {
        return true;
    }

    protected long processingOperationsPerTick() {
        return Long.MAX_VALUE;
    }

    protected int processingTicks(int recipeTicks) {
        return recipeTicks;
    }

    public abstract int getInputSlotCount();

    public int getOutputSlotCount() {
        return 1;
    }

    public int getMachineInventoryOffset() {
        return 0;
    }

    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        var builder = InventorySlotHelper.forSide(this::getDirection);
        patternSlots = new ArrayList<>(PATTERN_SLOTS);
        IContentsListener onPatternChange = () -> {
            listener.onContentsChanged();
            if (hasLevel() && !level.isClientSide) {
                recalculateRecipeInfo();
            }
        };
        for (int index = 0; index < PATTERN_SLOTS; index++) {
            int x = 8 + 18 * (index % PATTERN_COLUMNS);
            int y = PATTERN_TOP + 18 * (index / PATTERN_COLUMNS);
            var slot = new BasicInventorySlot(1, (stack, automation) -> automation == AutomationType.MANUAL,
                    (stack, automation) -> automation == AutomationType.MANUAL
                            && (level == null || level.isClientSide || isValidPattern(stack)),
                    stack -> stack.is(AEItems.PROCESSING_PATTERN.asItem()), onPatternChange, x, y) {
            };
            patternSlots.add(slot);
            builder.addSlot(slot);
        }
        return builder.build();
    }

    public boolean installPattern(ItemStack stack) {
        if (!isValidPattern(stack)) {
            return false;
        }
        for (var slot : patternSlots) {
            if (slot.isEmpty()) {
                slot.setStack(stack.copyWithCount(1));
                return true;
            }
        }
        return false;
    }

    private boolean isValidPattern(ItemStack stack) {
        return stack.is(AEItems.PROCESSING_PATTERN.asItem())
                && getBatch(PatternDetailsHelper.decodePattern(stack, level)) != null;
    }

    public ItemStack removePattern() {
        for (var slot : patternSlots) {
            if (!slot.isEmpty()) {
                ItemStack stack = slot.getStack();
                slot.setEmpty();
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public IGrid getGrid() {
        return getMainNode().getGrid();
    }

    @Override
    public boolean isVisibleInTerminal() {
        return !hiddenFromPatternTerminal;
    }

    public void togglePatternTerminalVisibility() {
        hiddenFromPatternTerminal = !hiddenFromPatternTerminal;
        setChanged();
    }

    @Override
    public int getPriority() {
        return patternPriority;
    }

    @Override
    public int getPatternPriority() {
        return patternPriority;
    }

    @Override
    public void setPriority(int priority) {
        if (patternPriority != priority) {
            patternPriority = priority;
            setChanged();
            ICraftingProvider.requestUpdate(getMainNode());
        }
    }

    @Override
    public ItemStack getMainMenuIcon() {
        return getBlockState().getBlock().asItem().getDefaultInstance();
    }

    @Override
    public void returnToMainMenu(Player player, ISubMenu from) {
        if (player instanceof ServerPlayer serverPlayer) {
            ContainerAppliedPatternMachine.openView(serverPlayer, this, true);
        }
    }

    @Override
    public InternalInventory getTerminalPatternInventory() {
        return terminalPatternInventory;
    }

    @Override
    public PatternContainerGroup getTerminalGroup() {
        Block block = getBlockState().getBlock();
        return new PatternContainerGroup(AEItemKey.of(block.asItem()), block.getName(), List.of());
    }

    private boolean isPatternTerminalOnline() {
        return level != null && !level.isClientSide && !isRemoved() && getMainNode().isActive();
    }

    @Override
    protected void recalculateRecipeInfo() {
        var decodedPatterns = new LinkedHashMap<IPatternDetails, Batch>();
        for (var slot : patternSlots) {
            if (!slot.isEmpty()) {
                var decoded = PatternDetailsHelper.decodePattern(slot.getStack(), level);
                var batch = getBatch(decoded);
                if (batch != null) {
                    decodedPatterns.putIfAbsent(decoded, batch);
                }
            }
        }
        if (!patterns.equals(decodedPatterns)) {
            patterns = Collections.unmodifiableMap(decodedPatterns);
            ICraftingProvider.requestUpdate(getMainNode());
        }
    }

    private Batch getBatch(IPatternDetails details) {
        if (details == null || details.getInputs().length == 0 || details.getInputs().length > getInputSlotCount()
                || details.getOutputs().isEmpty() || details.getOutputs().size() > getOutputSlotCount()) {
            return null;
        }
        var inputs = new LinkedHashMap<AEKey, Long>();
        for (var ingredient : details.getInputs()) {
            var choices = ingredient.getPossibleInputs();
            if (choices.length != 1 || choices[0].amount() <= 0 || ingredient.getMultiplier() <= 0) {
                return null;
            }
            var key = choices[0].what();
            long previous = inputs.getOrDefault(key, 0L);
            if (ingredient.getMultiplier() > (Long.MAX_VALUE - previous) / choices[0].amount()) {
                return null;
            }
            inputs.put(key, previous + choices[0].amount() * ingredient.getMultiplier());
        }
        var outputs = new LinkedHashMap<AEKey, Long>();
        for (var output : details.getOutputs()) {
            long previous = outputs.getOrDefault(output.what(), 0L);
            if (output.amount() <= 0 || output.amount() > Long.MAX_VALUE - previous) {
                return null;
            }
            outputs.put(output.what(), previous + output.amount());
        }
        return findBatch(inputs, outputs);
    }

    protected abstract Batch findBatch(Map<AEKey, Long> inputs, Map<AEKey, Long> declaredOutputs);

    protected static Batch matchBatch(Map<AEKey, Long> inputs, Map<AEKey, Long> required,
            ItemStack output, Map<AEKey, Long> declaredOutputs) {
        return output.isEmpty() ? null
                : matchBatch(inputs, required, List.of(GenericStack.fromItemStack(output)), declaredOutputs, 0);
    }

    protected static Batch matchBatch(Map<AEKey, Long> inputs, Map<AEKey, Long> required,
            List<GenericStack> outputs, Map<AEKey, Long> declaredOutputs, long fePerOperation) {
        return matchBatch(inputs, required, outputs, declaredOutputs, fePerOperation, 1);
    }

    protected static Batch matchBatch(Map<AEKey, Long> inputs, Map<AEKey, Long> required,
            List<GenericStack> outputs, Map<AEKey, Long> declaredOutputs, long fePerOperation, int processingTicks) {
        if (outputs.isEmpty() || outputs.size() != declaredOutputs.size()
                || !inputs.keySet().equals(required.keySet())) {
            return null;
        }
        var firstOutput = outputs.getFirst();
        long operations = declaredOutputs.getOrDefault(firstOutput.what(), 0L) / firstOutput.amount();
        if (operations == 0) {
            return null;
        }
        for (var output : outputs) {
            long each = output.amount();
            long total = declaredOutputs.getOrDefault(output.what(), 0L);
            if (total % each != 0 || total / each != operations) {
                return null;
            }
        }
        var inputsPerOperation = new ArrayList<GenericStack>(required.size());
        for (var entry : required.entrySet()) {
            long each = entry.getValue();
            long total = inputs.get(entry.getKey());
            if (each <= 0 || total % each != 0 || total / each != operations) {
                return null;
            }
            inputsPerOperation.add(new GenericStack(entry.getKey(), each));
        }
        return new Batch(Map.copyOf(inputs), List.copyOf(inputsPerOperation), List.copyOf(outputs), operations,
                fePerOperation, processingTicks);
    }

    @Override
    public List<IPatternDetails> getAvailablePatterns() {
        return List.copyOf(patterns.keySet());
    }

    @Override
    public boolean isBusy() {
        return !getMainNode().isActive() || !canFunction();
    }

    @Override
    public boolean pushPattern(IPatternDetails details, KeyCounter[] inputs) {
        var batch = patterns.get(details);
        if (batch == null || isBusy() || !batch.matchesInputs(inputs)) {
            return false;
        }
        // The CPU tracks the expected output after this call returns successfully.
        int ticks = Math.max(1, processingTicks(batch.processingTicks()));
        pendingCrafts.addLast(new PendingCraft(batch.inputsPerOperation(), prepareReturns(batch),
                batch.operations(), List.of(), batch.fePerOperation(), false, ticks, ticks));
        setChanged();
        return true;
    }

    protected List<GenericStack> prepareReturns(Batch batch) {
        return batch.outputsPerOperation();
    }

    public Cancellation cancelPendingCrafts() {
        long canceled = cancelPending(pendingReturns) + cancelPending(pendingCrafts);
        if (canceled > 0) {
            setChanged();
        }
        boolean hasLegacyBatches = !pendingCrafts.isEmpty()
                || pendingReturns.anyMatch(craft -> craft.operations() > 0);
        return new Cancellation((int) Math.min(Integer.MAX_VALUE, canceled), hasLegacyBatches);
    }

    private long cancelPending(RunQueue<PendingCraft> queue) {
        long canceled = 0;
        for (long count = queue.size(); count > 0;) {
            // New refunds may merge with the tail. Visit only the original requests.
            long copies = Math.min(count, queue.firstCount());
            var craft = queue.take(copies);
            count -= copies;
            if (craft.operations() == 0 || craft.inputsPerOperation().isEmpty()) {
                queue.addLast(craft, copies);
                continue;
            }
            var inputs = scaleStacks(craft.inputsPerOperation(), craft.operations());
            var refund = new PendingCraft(List.of(), List.of(), 0, inputs, 0, true, 1, 1);
            if (craft.toReturn().isEmpty()) {
                pendingReturns.addLast(refund, copies);
            } else {
                // Keep alternating partial products and refunds in their original order.
                var products = craft.withProgress(0, craft.toReturn());
                for (long i = 0; i < copies; i++) {
                    pendingReturns.addLast(products);
                    pendingReturns.addLast(refund);
                }
            }
            canceled += copies;
        }
        return canceled;
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdate = super.onUpdateServer();
        if (CommonWorldTickHandler.flushTagAndRecipeCaches) {
            recalculateRecipeInfo();
        }
        boolean active = false;
        if ((!pendingCrafts.isEmpty() || !pendingReturns.isEmpty()) && getMainNode().isActive()) {
            MEStorage storage = getMeStorage();
            active = storage != null && process(storage);
        }
        setActive(active);
        return sendUpdate;
    }

    private boolean process(MEStorage storage) {
        IActionSource source = IActionSource.ofMachine(this);
        boolean returned = false;
        for (long count = pendingReturns.size(); count > 0; count--) {
            var craft = pendingReturns.removeFirst();
            var returnSource = craft.refund() ? new PatternRefundActionSource(this) : source;
            var remaining = returnStacks(storage, returnSource, craft);
            returned |= remaining != craft;
            enqueue(remaining);
        }
        boolean processed = false;
        if (!pendingCrafts.isEmpty() && canFunction()) {
            boolean energized = usesProcessingEnergy();
            long remainingOperations = processingOperationsPerTick();
            long available = energized && remainingOperations > 0
                    ? storage.extract(feKey, Long.MAX_VALUE, Actionable.SIMULATE, source) : Long.MAX_VALUE;
            for (long count = pendingCrafts.size(); count > 0 && available > 0 && remainingOperations > 0; count--) {
                long sameState = Math.min(count, pendingCrafts.firstCount());
                var craft = pendingCrafts.removeFirst();
                long operations = Math.min(craft.operations(), remainingOperations);
                if (craft.processingTicks() > 1) {
                    // A timed batch has one operation in progress. Other batches advance independently.
                    operations = Math.min(operations, 1);
                }
                long energy = 0;
                if (energized) {
                    energy = craft.fePerOperation() == 0 ? getEnergyPerOperation()
                            : applyEnergyUpgrades(craft.fePerOperation());
                    operations = Math.min(operations, available / energy);
                }
                if (operations == 0) {
                    // The same FE budget cannot run any identical request either.
                    if (sameState > 1) {
                        pendingCrafts.take(sameState - 1);
                        count -= sameState - 1;
                    }
                    pendingCrafts.addLast(craft, sameState);
                    continue;
                }
                if (energized) {
                    consumeEnergy(storage, source, operations, energy);
                    available -= operations * energy;
                }
                if (remainingOperations != Long.MAX_VALUE) {
                    remainingOperations -= operations;
                }
                processed = true;
                if (craft.ticksRemaining() > 1) {
                    pendingCrafts.addLast(craft.advanceTick());
                    continue;
                }
                var produced = craft.completeOperations(operations, scaleStacks(craft.outputsPerOperation(), operations));
                enqueue(returnStacks(storage, source, produced));
            }
        }
        if (returned || processed) {
            setChanged();
        }
        return processed;
    }

    private static List<GenericStack> scaleStacks(List<GenericStack> stacks, long operations) {
        var scaled = new ArrayList<GenericStack>(stacks.size());
        for (var stack : stacks) {
            scaled.add(new GenericStack(stack.what(), stack.amount() * operations));
        }
        return scaled;
    }

    private static PendingCraft returnStacks(MEStorage storage, IActionSource source, PendingCraft craft) {
        var remaining = new ArrayList<GenericStack>(craft.toReturn().size());
        boolean changed = false;
        for (var output : craft.toReturn()) {
            long inserted = storage.insert(output.what(), output.amount(), Actionable.MODULATE, source);
            if (inserted == 0) {
                remaining.add(output);
            } else if (inserted < output.amount()) {
                remaining.add(new GenericStack(output.what(), output.amount() - inserted));
            }
            changed |= inserted > 0;
        }
        return changed ? craft.withProgress(craft.operations(), remaining) : craft;
    }

    private void enqueue(PendingCraft craft) {
        if (!craft.toReturn().isEmpty()) {
            pendingReturns.addLast(craft);
        } else if (craft.operations() > 0) {
            pendingCrafts.addLast(craft);
        }
    }

    public ItemStack getPendingReturnStack(int slot) {
        return pendingReturns.lookup(slot, craft -> craft.toReturn().size(),
                (craft, index) -> GenericStack.wrapInItemStack(craft.toReturn().get(index)), ItemStack.EMPTY);
    }

    private List<PendingCraft> snapshotPending() {
        var pending = new ArrayList<PendingCraft>();
        pendingCrafts.forEachRun((craft, copies) -> pending.add(craft.withCopies(copies)));
        pendingReturns.forEachRun((craft, copies) -> pending.add(craft.withCopies(copies)));
        return List.copyOf(pending);
    }

    private void restorePending(List<PendingCraft> saved) {
        pendingCrafts.clear();
        pendingReturns.clear();
        for (var craft : saved) {
            var queue = craft.toReturn().isEmpty() ? pendingCrafts : pendingReturns;
            if (!craft.toReturn().isEmpty() || craft.operations() > 0) {
                queue.addLast(craft.withCopies(1), craft.copies());
            }
        }
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("pattern_priority", patternPriority);
        tag.putBoolean("hide_pattern_terminal", hiddenFromPatternTerminal);
        if (!pendingCrafts.isEmpty() || !pendingReturns.isEmpty()) {
            var ops = registries.createSerializationContext(NbtOps.INSTANCE);
            tag.put(PENDING_CRAFT, PendingCraft.QUEUE_CODEC.encodeStart(ops, snapshotPending()).getOrThrow());
        }
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        patternPriority = tag.getInt("pattern_priority");
        hiddenFromPatternTerminal = tag.getBoolean("hide_pattern_terminal");
        restorePending(tag.contains(PENDING_CRAFT)
                ? PendingCraft.QUEUE_CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get(PENDING_CRAFT))
                        .getOrThrow()
                : List.of());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!pendingCrafts.isEmpty() || !pendingReturns.isEmpty()) {
            components.set(PatternDataComponents.PENDING_PATTERN_CRAFT, snapshotPending());
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        restorePending(components.getOrDefault(PatternDataComponents.PENDING_PATTERN_CRAFT, List.of()));
    }

    @Override
    public List<DataComponentType<?>> getRemapEntries() {
        var entries = new ArrayList<>(super.getRemapEntries());
        entries.add(PatternDataComponents.PENDING_PATTERN_CRAFT.get());
        return entries;
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove(PENDING_CRAFT);
    }

    public record Cancellation(int batches, boolean hasLegacyBatches) {
    }

    protected record Batch(Map<AEKey, Long> inputs, List<GenericStack> inputsPerOperation, List<GenericStack> outputsPerOperation,
                           long operations, long fePerOperation, int processingTicks) {
        public Batch withReturns(List<GenericStack> products) {
            for (var product : products) {
                if (product.amount() <= 0 || product.amount() > Long.MAX_VALUE / operations) {
                    return null;
                }
            }
            return new Batch(inputs, inputsPerOperation, List.copyOf(products), operations, fePerOperation, processingTicks);
        }

        boolean matchesInputs(KeyCounter[] supplied) {
            var remaining = new HashMap<>(inputs);
            for (var counter : supplied) {
                for (var entry : counter) {
                    if (entry.getLongValue() == 0) {
                        continue;
                    }
                    var key = entry.getKey();
                    long amount = entry.getLongValue();
                    long needed = remaining.getOrDefault(key, 0L);
                    if (amount < 0 || amount > needed) {
                        return false;
                    }
                    if (amount == needed) {
                        remaining.remove(key);
                    } else {
                        remaining.put(key, needed - amount);
                    }
                }
            }
            return remaining.isEmpty();
        }
    }

    public record PendingCraft(List<GenericStack> inputsPerOperation, List<GenericStack> outputsPerOperation, long operations,
                               List<GenericStack> toReturn, long fePerOperation, boolean refund,
                               int processingTicks, int ticksRemaining, long copies) {
        public PendingCraft(List<GenericStack> inputsPerOperation, List<GenericStack> outputsPerOperation, long operations,
                            List<GenericStack> toReturn, long fePerOperation, boolean refund,
                            int processingTicks, int ticksRemaining) {
            this(inputsPerOperation, outputsPerOperation, operations, toReturn, fePerOperation, refund,
                    processingTicks, ticksRemaining, 1);
        }

        private PendingCraft withCopies(long count) {
            return count == copies ? this : new PendingCraft(inputsPerOperation, outputsPerOperation, operations,
                    toReturn, fePerOperation, refund, processingTicks, ticksRemaining, count);
        }

        private static final Codec<PendingCraft> MULTI_OUTPUT_CODEC = RecordCodecBuilder.create(instance -> instance.group(
                GenericStack.CODEC.listOf().optionalFieldOf("inputs_per_operation", List.of())
                        .forGetter(PendingCraft::inputsPerOperation),
                GenericStack.CODEC.listOf().fieldOf("outputs_per_operation").forGetter(PendingCraft::outputsPerOperation),
                Codec.LONG.fieldOf("operations").forGetter(PendingCraft::operations),
                GenericStack.CODEC.listOf().fieldOf("to_return").forGetter(PendingCraft::toReturn),
                Codec.LONG.optionalFieldOf("fe_per_operation", 0L).forGetter(PendingCraft::fePerOperation),
                Codec.BOOL.optionalFieldOf("refund", false).forGetter(PendingCraft::refund),
                Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("processing_ticks", 1)
                        .forGetter(PendingCraft::processingTicks),
                Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("ticks_remaining", 1)
                        .forGetter(PendingCraft::ticksRemaining),
                Codec.LONG.validate(n -> n > 0 ? com.mojang.serialization.DataResult.success(n)
                        : com.mojang.serialization.DataResult.error(() -> "Invalid pending craft copies"))
                        .optionalFieldOf("copies", 1L).forGetter(PendingCraft::copies)
        ).apply(instance, PendingCraft::new));
        private static final Codec<PendingCraft> CODEC = Codec.withAlternative(MULTI_OUTPUT_CODEC,
                SingleOutputCraft.CODEC, old -> new PendingCraft(List.of(), List.of(old.outputPerOperation()), old.operations(),
                        old.toReturn() > 0 ? List.of(new GenericStack(old.outputPerOperation().what(), old.toReturn()))
                                : List.of(), 0, false, 1, 1));
        public static final Codec<List<PendingCraft>> QUEUE_CODEC = Codec.withAlternative(CODEC.listOf(), CODEC, List::of);

        private PendingCraft withProgress(long remaining, List<GenericStack> buffered) {
            return new PendingCraft(inputsPerOperation, outputsPerOperation, remaining, buffered, fePerOperation, refund,
                    processingTicks, ticksRemaining);
        }

        private PendingCraft advanceTick() {
            return new PendingCraft(inputsPerOperation, outputsPerOperation, operations, toReturn, fePerOperation, refund,
                    processingTicks, ticksRemaining - 1);
        }

        private PendingCraft completeOperations(long completed, List<GenericStack> products) {
            return new PendingCraft(inputsPerOperation, outputsPerOperation, operations - completed, products, fePerOperation,
                    refund, processingTicks, processingTicks);
        }
    }

    private record SingleOutputCraft(GenericStack outputPerOperation, long operations, long toReturn) {
        private static final Codec<SingleOutputCraft> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                GenericStack.CODEC.fieldOf("output_per_operation").forGetter(SingleOutputCraft::outputPerOperation),
                Codec.LONG.fieldOf("operations").forGetter(SingleOutputCraft::operations),
                Codec.LONG.fieldOf("to_return").forGetter(SingleOutputCraft::toReturn)
        ).apply(instance, SingleOutputCraft::new));
    }
}
