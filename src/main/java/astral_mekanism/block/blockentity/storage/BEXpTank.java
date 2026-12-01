package astral_mekanism.block.blockentity.storage;

import java.util.List;

import astral_mekanism.registries.AMEInfuseTypes;
import astral_mekanism.util.AMESideConfig;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.chemical.ChemicalStack;
import net.minecraft.core.Holder;
import mekanism.common.capabilities.holder.chemical.ChemicalTankHelper;
import mekanism.common.capabilities.holder.chemical.IChemicalTankHolder;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class BEXpTank extends TileEntityConfigurableMachine {

    private IChemicalTank infusionTank;

    public BEXpTank(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);

        AMESideConfig.setupIOConfig(configComponent, TransmissionType.CHEMICAL, infusionTank, infusionTank,
                RelativeSide.RIGHT, true);
        ejectorComponent = new TileComponentEjector(this, () -> Long.MAX_VALUE)
                .setOutputData(configComponent, TransmissionType.CHEMICAL);
    }

    @Override
    public IChemicalTankHolder getInitialChemicalTanks(
            IContentsListener listener) {
        ChemicalTankHelper builder = ChemicalTankHelper
                .forSideWithConfig(this);
        builder.addTank(infusionTank = BasicChemicalTank.create(Long.MAX_VALUE,
                type -> type == AMEInfuseTypes.XP.get(), listener));
        return builder.build();
    }

    @Override
    public void loadAdditional(CompoundTag nbt, HolderLookup.Provider registries) {
        super.loadAdditional(LegacyChemicalStorage.normalize(nbt), registries);
    }

    @Override
    public List<IChemicalTank> getLegacyGasTanks() {
        return List.of();
    }

    @Override
    public List<IChemicalTank> getLegacyPigmentTanks() {
        return List.of();
    }

    @Override
    public List<IChemicalTank> getLegacySlurryTanks() {
        return List.of();
    }

    // note:xp(infuseType) 100mB = 1 vanilla xp.
    public void giveXp(ServerPlayer player, int value) {
        if (value < 0) {
            value *= -1;
        }
        long playerXp = getTotalXpOfPlayer(player);
        long amount = Math.min(Math.min(getXpToIncreaseLevels(player, value), infusionTank.getStored() / 100),
                Long.MAX_VALUE - playerXp);
        setTotalXpOfPlayer(player, amount + playerXp);
        infusionTank.shrinkStack(amount * 100, Action.EXECUTE);
        markForSave();
    }

    public void receiveXP(ServerPlayer player, int value) {
        if (value < 0) {
            value *= -1;
        }
        long playerXp = getTotalXpOfPlayer(player);
        long amount = Math.min(Math.min(getXpToDecreaseLevels(player, value), infusionTank.getNeeded() / 100),
                playerXp);
        setTotalXpOfPlayer(player, playerXp - amount);
        infusionTank.insert(new ChemicalStack(AMEInfuseTypes.XP, amount * 100), Action.EXECUTE,
                AutomationType.MANUAL);
        markForSave();
    }

    public IChemicalTank getInfusionTank() {
        return infusionTank;
    }

    private static int getXpNeededForNextLevel(int level) {
        if (level >= 31) {
            return 9 * level - 158;
        } else if (level >= 16) {
            return 5 * level - 38;
        } else {
            return 2 * level + 7;
        }
    }

    private static long getXpToIncreaseLevels(ServerPlayer player, int deltaLevel) {
        int currentLevel = player.experienceLevel;
        float currentProgress = player.experienceProgress;
        long totalXp = (long) (-getXpNeededForNextLevel(currentLevel) * currentProgress);
        for (int level = currentLevel; level < currentLevel + deltaLevel; level++) {
            totalXp += getXpNeededForNextLevel(level);
        }
        return totalXp;
    }

    private static long getXpToDecreaseLevels(ServerPlayer player, int deltaLevel) {
        int currentLevel = player.experienceLevel;
        float currentProgress = player.experienceProgress;
        deltaLevel = Math.min(deltaLevel, currentLevel);
        long totalXp = (long) (getXpNeededForNextLevel(currentLevel) * currentProgress);
        for (int level = currentLevel - deltaLevel; level < currentLevel; level++) {
            totalXp += getXpNeededForNextLevel(level);
        }
        return totalXp;
    }

    private static long getTotalXpOfPlayer(ServerPlayer player) {
        int level = player.experienceLevel;
        float progress = player.experienceProgress;
        long totalXp = (long) (getXpNeededForNextLevel(level) * progress);
        for (int i = 0; i < level; i++) {
            totalXp += getXpNeededForNextLevel(i);
        }
        return totalXp;
    }

    private static void setTotalXpOfPlayer(ServerPlayer player, long totalXp) {
        int level = 0;
        long xp = 0;
        while (xp <= totalXp) {
            xp += getXpNeededForNextLevel(level);
            level++;
        }
        level--;
        xp -= getXpNeededForNextLevel(level);
        player.experienceLevel = level;
        player.experienceProgress = Math.min((float) (totalXp - xp) / getXpNeededForNextLevel(level), 0.999999f);
        player.totalExperience = (int) Math.min(totalXp, 0x7fffffff);
    }

}
