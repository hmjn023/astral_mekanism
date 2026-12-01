package astral_mekanism.block.blockentity.compact;

import astral_mekanism.AMEConstants;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalStack;
import net.minecraft.core.Holder;
import mekanism.common.registries.MekanismChemicals;
import mekanism.generators.common.GeneratorTags;
import mekanism.generators.common.config.MekanismGeneratorsConfig;
import mekanism.generators.common.registries.GeneratorsChemicals;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class BECompactFusionReactor extends BECompactMixingReactor {

    public static final long ENERGY_CAPACITY = 10_000_000_000L;

    public BECompactFusionReactor(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state,
                MekanismGeneratorsConfig.generators.fusionCasingThermalConductivity,
                MekanismGeneratorsConfig.generators.fusionThermocoupleEfficiency,
                MekanismGeneratorsConfig.generators.energyPerFusionFuel,
                MekanismGeneratorsConfig.generators.fusionWaterHeatingRatio);
    }

    @Override
    protected Holder<Chemical> mixedFuel() {
        return GeneratorsChemicals.FUSION_FUEL;
    }

    @Override
    protected double initBurnTemperature() {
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

    @Override
    protected long initEnergyCapacity() {
        return ENERGY_CAPACITY;
    }

    @Override
    protected boolean isLeftFuel(ChemicalStack gas) {
        return gas.is(GeneratorTags.Chemicals.DEUTERIUM);
    }

    @Override
    protected boolean isRightFuel(ChemicalStack gas) {
        return gas.is(GeneratorTags.Chemicals.TRITIUM);
    }

    @Override
    protected boolean isMixedFuel(ChemicalStack gas) {
        return gas.is(GeneratorTags.Chemicals.FUSION_FUEL);
    }

    @Override
    protected ChemicalStack steamOutput(int waterToSteam) {
        return MekanismChemicals.STEAM.asStack(waterToSteam);
    }

}
