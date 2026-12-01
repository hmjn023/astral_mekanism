package astral_mekanism.block.blockentity.elements.slot.paged;

import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import astral_mekanism.block.container.slot.PagedInventoryContainerSlot;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.chemical.ChemicalStack;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.inventory.slot.chemical.ChemicalInventorySlot;
import mekanism.common.inventory.warning.ISupportsWarning;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class PagedChemicalInventorySlot extends ChemicalInventorySlot implements IPagedSlot {

    private final int page;
    private @Nullable Consumer<ISupportsWarning<?>> warningAdder;
    private final int x;
    private final int y;

    private PagedChemicalInventorySlot(IChemicalTank chemicalTank, Supplier<Level> worldSupplier,
            Predicate<@NotNull ItemStack> canExtract, Predicate<@NotNull ItemStack> canInsert,
            Predicate<@NotNull ItemStack> validator, @Nullable IContentsListener listener, int x, int y, int page) {
        super(chemicalTank, worldSupplier, canExtract, canInsert, validator, listener, x, y);
        this.page = page;
        this.x = x;
        this.y = y;
    }

    private PagedChemicalInventorySlot(IChemicalTank chemicalTank,
            Predicate<@NotNull ItemStack> canExtract, Predicate<@NotNull ItemStack> canInsert,
            Predicate<@NotNull ItemStack> validator, @Nullable IContentsListener listener, int x, int y, int page) {
        this(chemicalTank, () -> null, canExtract, canInsert, validator, listener, x, y, page);
    }

    public static PagedChemicalInventorySlot fillOrConvert(IChemicalTank tank, Supplier<Level> worldSupplier,
            @Nullable IContentsListener listener, int x, int y, int page) {
        Predicate<ItemStack> canExtractChemical = getFillExtractPredicate(tank);
        return new PagedChemicalInventorySlot(tank, worldSupplier,
                stack -> {
                    if (!canExtractChemical.test(stack)) {
                        return false;
                    }
                    ChemicalStack conversion = getPotentialConversion(worldSupplier.get(), stack);
                    return conversion.isEmpty() || !tank.isValid(conversion);
                },
                stack -> {
                    if (fillInsertCheck(tank, stack)) {
                        return true;
                    }
                    ChemicalStack conversion = getPotentialConversion(worldSupplier.get(), stack);
                    if (conversion.isEmpty()) {
                        return false;
                    }
                    return tank.insert(conversion, Action.SIMULATE, AutomationType.INTERNAL).getAmount()
                            < conversion.getAmount()
                            || (tank.getNeeded() == 0 && tank.isTypeEqual(conversion) && tank.isValid(conversion));
                },
                stack -> {
                    if (hasChemicalHandler(stack)) {
                        return true;
                    }
                    ChemicalStack conversion = getPotentialConversion(worldSupplier.get(), stack);
                    return !conversion.isEmpty() && tank.isValid(conversion);
                }, listener, x, y, page);
    }

    public static PagedChemicalInventorySlot drain(IChemicalTank tank, @Nullable IContentsListener listener,
            int x, int y, int page) {
        Predicate<ItemStack> canInsert = getDrainInsertPredicate(tank);
        return new PagedChemicalInventorySlot(tank, canInsert.negate(), canInsert,
                PagedChemicalInventorySlot::hasChemicalHandler, listener, x, y, page);
    }

    private static boolean hasChemicalHandler(ItemStack stack) {
        return Capabilities.CHEMICAL.getCapability(stack) != null;
    }

    @Override
    public int getPage() {
        return page;
    }

    @Override
    public void tracksWarnings(@Nullable Consumer<ISupportsWarning<?>> warningAdder) {
        super.tracksWarnings(warningAdder);
        this.warningAdder = warningAdder;
    }

    @Override
    public @Nullable PagedInventoryContainerSlot createContainerSlot() {
        return new PagedInventoryContainerSlot(this, x, y, getSlotType(), getSlotOverlay(), warningAdder,
                this::setStackUnchecked, page);
    }

}
