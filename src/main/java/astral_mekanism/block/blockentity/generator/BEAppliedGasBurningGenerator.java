package astral_mekanism.block.blockentity.generator;

import org.jetbrains.annotations.NotNull;

import com.glodblock.github.appflux.common.me.key.FluxKey;
import com.glodblock.github.appflux.common.me.key.type.EnergyType;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.storage.MEStorage;
import appeng.util.ConfigInventory;
import astral_mekanism.block.blockentity.base.BENetworkMekanismMachine;
import astral_mekanism.block.blockentity.interf.IPacketReceiverSetLong;
import astral_mekanism.item.recipecard.FuelCardItem;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import mekanism.api.IContentsListener;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.energy.IEnergyConversionHelper;
import mekanism.common.CommonWorldTickHandler;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.inventory.slot.BasicInventorySlot;
import mekanism.common.util.NBTUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class BEAppliedGasBurningGenerator extends BENetworkMekanismMachine implements IPacketReceiverSetLong {

    private BasicInventorySlot fuelCardSlot;
    private long efficiency;
    public final FluxKey energyKey;
    private MekanismKey fuelKey;
    private long fePerFuel;

    public BEAppliedGasBurningGenerator(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);
        energyKey = FluxKey.of(EnergyType.FE);
    }

    @NotNull
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = InventorySlotHelper.forSide(this::getDirection);
        builder.addSlot(fuelCardSlot = BasicInventorySlot.at(stack -> stack.getItem() instanceof FuelCardItem, () -> {
            listener.onContentsChanged();
            recalculateFuelData();
        }, 64, 53));
        return builder.build();
    }

    private void recalculateFuelData() {
        ItemStack card = fuelCardSlot.getStack();
        if (card.getItem() instanceof FuelCardItem cardItem) {
            ConfigInventory config = cardItem.getConfigInventory(card);
            if (config.getKey(0) instanceof MekanismKey mekanismKey) {
                long energy = getForgeEnergyPerFuel(mekanismKey.getStack());
                if (energy > 0) {
                    fuelKey = mekanismKey;
                    fePerFuel = energy;
                    return;
                }
            }
        }
        fuelKey = null;
        fePerFuel = 0;
    }

    public static long getForgeEnergyPerFuel(ChemicalStack stack) {
        return IEnergyConversionHelper.INSTANCE.feConversion().convertTo(BEGasBurningGenerator.getFuelEnergyDensity(stack));
    }

    @Override
    public void onReady() {
        super.onReady();
        recalculateFuelData();
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdate = super.onUpdateServer();
        if (CommonWorldTickHandler.flushTagAndRecipeCaches) {
            recalculateFuelData();
        }
        setActive(burnFuel());
        return sendUpdate;
    }

    private boolean burnFuel() {
        if (!canFunction() || fePerFuel <= 0 || efficiency <= 0) {
            return false;
        }
        MEStorage storage = getMeStorage();
        if (storage == null) {
            return false;
        }
        IActionSource source = IActionSource.ofMachine(this);
        long burnLimit = Math.min(efficiency, Long.MAX_VALUE / fePerFuel);
        long availableFuel = storage.extract(fuelKey, burnLimit, Actionable.SIMULATE, source);
        if (availableFuel == 0) {
            return false;
        }
        long availableOutput = storage.insert(energyKey, availableFuel * fePerFuel, Actionable.SIMULATE, source);
        long burnable = Math.min(availableFuel, availableOutput / fePerFuel);
        if (burnable == 0) {
            return false;
        }
        long burned = storage.extract(fuelKey, burnable, Actionable.MODULATE, source);
        if (burned == 0) {
            return false;
        }
        storage.insert(energyKey, burned * fePerFuel, Actionable.MODULATE, source);
        return true;
    }

    @Override
    public void receive(int num, long value) {
        if (num == 0 && value >= 0 && value != efficiency) {
            efficiency = value;
            markForSave();
        }
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag nbt, HolderLookup.Provider registries) {
        super.loadAdditional(nbt, registries);
        NBTUtils.setLongIfPresent(nbt, "efficiency", value -> efficiency = Math.max(0L, value));
    }

    @Override
    public void saveAdditional(@NotNull CompoundTag nbtTags, HolderLookup.Provider registries) {
        super.saveAdditional(nbtTags, registries);
        nbtTags.putLong("efficiency", efficiency);
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableLong.create(this::getEfficiency, v -> efficiency = v));
    }

    public long getEfficiency() {
        return efficiency;
    }

    public MekanismKey getFuelKey() {
        return fuelKey;
    }
}
