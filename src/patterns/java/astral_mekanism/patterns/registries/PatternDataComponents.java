package astral_mekanism.patterns.registries;

import java.util.List;

import astral_mekanism.AMEConstants;
import astral_mekanism.patterns.block.blockentity.appliedmachine.prefab.BEAppliedPatternMachine.PendingCraft;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class PatternDataComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, AMEConstants.MODID);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<PendingCraft>>> PENDING_PATTERN_CRAFT =
            COMPONENTS.registerComponentType("pending_pattern_craft", builder -> builder.persistent(PendingCraft.QUEUE_CODEC));

    private PatternDataComponents() {
    }
}
