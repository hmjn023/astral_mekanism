package astral_mekanism.block.blockentity.compact;

import com.jerry.genextras.common.config.GeneratorsExtraConfig;
import com.jerry.genextras.common.registries.GenExtraChemicals;
import com.jerry.mekextras.common.registries.ExtraChemicals;

import astral_mekanism.AMEConstants;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.MekanismAPI;
import mekanism.api.math.MathUtils;
import net.minecraft.core.Holder;
import mekanism.common.registries.MekanismChemicals;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class BECompactNaquadahReactor extends BECompactMixingReactor {

    public static final long ENERGY_CAPACITY = 10_000_000_000_000L;
    private static final TagKey<Chemical> RICH_NAQUADAH_FUEL = fuelTag("rich_naquadah_fuel");
    private static final TagKey<Chemical> RICH_URANIUM_FUEL = fuelTag("rich_uranium_fuel");
    private static final TagKey<Chemical> NAQUADAH_URANIUM_FUEL = fuelTag("naquadah_uranium_fuel");

    public BECompactNaquadahReactor(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state,
                GeneratorsExtraConfig.extraGenerators.reactorCasingThermalConductivity,
                GeneratorsExtraConfig.extraGenerators.reactorThermocoupleEfficiency,
                GeneratorsExtraConfig.extraGenerators.energyPerReactorFuel,
                GeneratorsExtraConfig.extraGenerators.reactorWaterHeatingRatio);
    }

    @Override
    protected Holder<Chemical> mixedFuel() {
        return ExtraChemicals.NAQUADAH_URANIUM_FUEL;
    }

    @Override
    protected double initBurnTemperature() {
        return 400000000;
    }

    @Override
    public ResourceLocation getJEICategoryName() {
        return AMEConstants.rl("astral_compact_naquadah_reactor");
    }

    @Override
    protected double getInverseConductionCoefficient() {
        return 1 / GeneratorsExtraConfig.extraGenerators.reactorCasingThermalConductivity.get();
    }

    @Override
    protected long initEnergyCapacity() {
        return ENERGY_CAPACITY;
    }

    @Override
    protected boolean isLeftFuel(ChemicalStack gas) {
        return gas.is(RICH_NAQUADAH_FUEL);
    }

    @Override
    protected boolean isRightFuel(ChemicalStack gas) {
        return gas.is(RICH_URANIUM_FUEL);
    }

    @Override
    protected boolean isMixedFuel(ChemicalStack gas) {
        return gas.is(NAQUADAH_URANIUM_FUEL);
    }

    private static TagKey<Chemical> fuelTag(String path) {
        return TagKey.create(MekanismAPI.CHEMICAL_REGISTRY_NAME,
                ResourceLocation.fromNamespaceAndPath("mekanism_extras", path));
    }

    @Override
    protected ChemicalStack steamOutput(int waterToSteam) {
        if (lastBurnedFuel > 0) {
            return GenExtraChemicals.POLONIUM_CONTAINING_STEAM.asStack(
                    Math.min(MathUtils.multiplyClamped(lastBurnedFuel, 1_000_000), waterToSteam));
        }
        return MekanismChemicals.STEAM.asStack(waterToSteam);
    }

}
