package astral_mekanism.block.blockentity.enchantedmachine;

import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;

import com.jerry.mekextras.api.ExtraUpgrade;

import astral_mekanism.block.blockentity.basemachine.BEAMECrystallizer;
import astral_mekanism.integration.AMEEmpowered;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.Upgrade;
import mekanism.api.chemical.ChemicalBuilder;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.chemical.attribute.ChemicalAttributeValidator;
import net.minecraft.core.Holder;
import mekanism.common.capabilities.chemical.VariableCapacityChemicalTank;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.container.sync.SyncableLong;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class BEEnchantedCrystallizer extends BEAMECrystallizer {
    private static final ResourceLocation INFUSION_TEXTURE = ChemicalBuilder.infuseType().getTexture();
    private static final long BASE_TANK_CAPACITY = 5_000;
    private static final long INFUSION_CAPACITY_MULTIPLIER = 1_000;

    private int baselineMaxOperations = 1;
    private long inputTankCapacity = BASE_TANK_CAPACITY;

    public BEEnchantedCrystallizer(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);
    }

    @Override
    protected int getBaselineMaxOperations() {
        return baselineMaxOperations;
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableInt.create(this::getBaselineMaxOperations, v -> baselineMaxOperations = v));
        container.track(SyncableLong.create(this::getInputTankCapacity, v -> inputTankCapacity = v));
    }

    @Override
    public void recalculateUpgrades(Upgrade upgrade) {
        super.recalculateUpgrades(upgrade);
        if (AMEEmpowered.empoweredIsLoaded()) {
            if (AMEEmpowered.isEmpoweredSpeed(upgrade) || upgrade == Upgrade.SPEED || upgrade == ExtraUpgrade.STACK) {
                baselineMaxOperations = 1 * ((1 << upgradeComponent.getUpgrades(Upgrade.SPEED)) + (2 << AMEEmpowered
                        .getEmpoweredSpeeds(this))) << upgradeComponent.getUpgrades(ExtraUpgrade.STACK);
            }
        } else if (upgrade == Upgrade.SPEED || upgrade == ExtraUpgrade.STACK) {
            baselineMaxOperations = 1 << (upgradeComponent.getUpgrades(Upgrade.SPEED)
                    + upgradeComponent.getUpgrades(ExtraUpgrade.STACK));
        }
        inputTankCapacity = BASE_TANK_CAPACITY * baselineMaxOperations;
    }

    private long getInputTankCapacity() {
        return inputTankCapacity;
    }

    @Override
    protected IChemicalTank createChemicalTank(Predicate<ChemicalStack> validator, @Nullable IContentsListener listener) {
        return new VariableCapacityChemicalTank(this::getInputTankCapacity,
                (chemical, type) -> type == AutomationType.MANUAL,
                (chemical, type) -> validator.test(chemical),
                validator,
                ChemicalAttributeValidator.ALWAYS_ALLOW, listener) {
            @Override
            public long getCapacity() {
                long capacity = super.getCapacity();
                return isEmpty() || isLegacyInfusion(getStack()) ? capacity * INFUSION_CAPACITY_MULTIPLIER : capacity;
            }

            @Override
            public ChemicalStack insert(ChemicalStack stack, Action action, AutomationType automationType) {
                long capacity = super.getCapacity();
                if (!isEmpty() || stack.getAmount() <= capacity || isLegacyInfusion(stack)) {
                    return super.insert(stack, action, automationType);
                }
                // An empty tank advertises the largest capacity, so limit a smaller-capacity chemical's first fill.
                ChemicalStack remainder = super.insert(stack.copyWithAmount(capacity), action, automationType);
                return stack.copyWithAmount(stack.getAmount() - capacity + remainder.getAmount());
            }
        };
    }

    private static boolean isLegacyInfusion(ChemicalStack stack) {
        // The unified registry retains the default infusion texture assigned by registerInfuse.
        return INFUSION_TEXTURE.equals(stack.getChemical().getIcon());
    }
}
