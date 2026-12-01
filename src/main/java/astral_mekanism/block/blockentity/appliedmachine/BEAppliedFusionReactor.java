package astral_mekanism.block.blockentity.appliedmachine;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.storage.MEStorage;
import astral_mekanism.AMEConstants;
import astral_mekanism.block.blockentity.appliedmachine.prefab.BEAbstractAppliedMixingReactor;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import net.minecraft.core.Holder;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.util.HeatUtils;
import mekanism.generators.common.config.MekanismGeneratorsConfig;
import mekanism.generators.common.registries.GeneratorsChemicals;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class BEAppliedFusionReactor extends BEAbstractAppliedMixingReactor {

    public BEAppliedFusionReactor(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);
    }

    @Override
    protected MekanismKey getMixedFuelKey() {
        return MekanismKey.of(GeneratorsChemicals.FUSION_FUEL.asStack(1));
    }

    @Override
    protected MekanismKey getLeftFuelKey() {
        return MekanismKey.of(GeneratorsChemicals.DEUTERIUM.asStack(1));
    }

    @Override
    protected MekanismKey getRightFuelKey() {
        return MekanismKey.of(GeneratorsChemicals.TRITIUM.asStack(1));
    }

    @Override
    protected MekanismKey getSteamKey() {
        return MekanismKey.of(MekanismChemicals.STEAM.asStack(1));
    }

    @Override
    protected void heat(long burned) {
        heatCapacitor.handleHeat(
                (double) MekanismGeneratorsConfig.generators.energyPerFusionFuel.get() * burned);
    }

    @Override
    protected void generateSteam(long usedFuel) {
        MEStorage storage = getMeStorage();
        if (storage == null) {
            return;
        }
        IActionSource source = IActionSource.ofMachine(this);
        if (heatCapacitor.getTemperature() > workableTemp()) {
            long steam = (long) ((heatCapacitor.getHeat() - workableTemp() * heatCapacitor.getHeatCapacity())
                    / HeatUtils.getWaterThermalEnthalpy());
            steam = storage.extract(waterKey, steam, Actionable.SIMULATE, source);
            steam = storage.insert(steamKey, steam, Actionable.SIMULATE, source);
            heatCapacitor.handleHeat(-steam * heatCapacitor.getHeatCapacity());
            storage.extract(waterKey, steam, Actionable.MODULATE, source);
            storage.insert(steamKey, steam, Actionable.MODULATE, source);
        }
    }

    @Override
    protected double workableTemp() {
        return 100000000;
    }

    @Override
    public ResourceLocation getJEICategoryName() {
        return AMEConstants.rl("astral_compact_fusion_reactor");
    }

    @Override
    protected double getInverseConductionCoefficient() {
        return 1 / MekanismGeneratorsConfig.generators.fusionCasingThermalConductivity.get();
    }
}
