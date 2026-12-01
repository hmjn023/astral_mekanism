package astral_mekanism.block.blockentity.elements.slot.paged;

import java.util.Objects;
import java.util.function.Predicate;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import astral_mekanism.block.container.slot.PagedInventoryContainerSlot;
import mekanism.api.IContentsListener;
import mekanism.api.functions.ConstantPredicates;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.common.inventory.slot.FluidInventorySlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

public class PagedFluidInventorySlot extends FluidInventorySlot implements IPagedSlot {

    private final int page;
    private final int x;
    private final int y;

    protected PagedFluidInventorySlot(IExtendedFluidTank fluidTank, Predicate<@NotNull ItemStack> canExtract,
            Predicate<@NotNull ItemStack> canInsert, Predicate<@NotNull ItemStack> validator,
            @Nullable IContentsListener listener, int x, int y, int page) {
        super(fluidTank, canExtract, canInsert, validator, listener, x, y);
        this.page = page;
        this.x = x;
        this.y = y;
    }

    public static PagedFluidInventorySlot input(IExtendedFluidTank fluidTank, @Nullable IContentsListener listener,
            int x, int y, int page) {
        Objects.requireNonNull(fluidTank, "Fluid tank cannot be null");
        return new PagedFluidInventorySlot(fluidTank, ConstantPredicates.alwaysFalse(), getInputPredicate(fluidTank),
                stack -> FluidUtil.getFluidHandler(stack).isPresent(), listener, x, y, page);
    }

    public static PagedFluidInventorySlot fill(IExtendedFluidTank fluidTank, @Nullable IContentsListener listener,
            int x, int y, int page) {
        Objects.requireNonNull(fluidTank, "Fluid tank cannot be null");
        return new PagedFluidInventorySlot(fluidTank, ConstantPredicates.alwaysFalse(), getFillPredicate(fluidTank),
                stack -> FluidUtil.getFluidHandler(stack).isPresent(), listener, x, y, page);
    }

    public static PagedFluidInventorySlot drain(IExtendedFluidTank fluidTank, @Nullable IContentsListener listener,
            int x,
            int y, int page) {
        Objects.requireNonNull(fluidTank, "Fluid handler cannot be null");
        return new PagedFluidInventorySlot(fluidTank, ConstantPredicates.alwaysFalse(), stack -> {
            IFluidHandlerItem handler = tryGetFluidHandlerUnstacked(stack);
            if (handler != null) {
                FluidStack fluidInTank = fluidTank.getFluid();
                return fluidInTank.isEmpty() || handler.fill(fluidInTank.copy(), FluidAction.SIMULATE) > 0;
            }
            return false;
        }, stack -> FluidUtil.getFluidHandler(stack).map(FluidInventorySlot::isNonFullFluidContainer).orElse(false),
                listener, x, y, page);
    }

    @Override
    public int getPage() {
        return page;
    }

    @Override
    public @Nullable PagedInventoryContainerSlot createContainerSlot() {
        return new PagedInventoryContainerSlot(this, x, y, getSlotType(), getSlotOverlay(), null,
                this::setStackUnchecked, page);
    }

}
