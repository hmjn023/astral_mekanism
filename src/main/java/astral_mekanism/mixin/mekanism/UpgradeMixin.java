package astral_mekanism.mixin.mekanism;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.IntFunction;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.serialization.Codec;

import astral_mekanism.AMEConstants;
import astral_mekanism.enums.AMEUpgrade;
import io.netty.buffer.ByteBuf;
import mekanism.api.Upgrade;
import mekanism.api.text.EnumColor;
import mekanism.api.text.ILangEntry;
import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

@Mixin(value = Upgrade.class, remap = false)
public class UpgradeMixin {
    @Shadow
    @Final
    @Mutable
    @SuppressWarnings("target")
    static Upgrade[] $VALUES;

    @Shadow
    @Final
    @Mutable
    public static Codec<Upgrade> CODEC;

    @Shadow
    @Final
    @Mutable
    public static IntFunction<Upgrade> BY_ID;

    @Shadow
    @Final
    @Mutable
    public static StreamCodec<ByteBuf, Upgrade> STREAM_CODEC;

    @Invoker("<init>")
    private static Upgrade astral_mekanism$invokeInit(String string, int i, String name, ILangEntry langKey,
            ILangEntry descLangKey,
            int maxStack, EnumColor color) {
        return null;
    }

    @Unique
    private static Upgrade astral_mekanism$createNew(String name, int maxStack, EnumColor color) {
        String translationKey = Util.makeDescriptionId("upgrade", AMEConstants.rl(name));
        int index = $VALUES.length;
        Upgrade result = astral_mekanism$invokeInit(name.toUpperCase(Locale.ROOT), index, name,
                () -> translationKey, () -> translationKey + ".description", maxStack, color);
        Upgrade[] newValues = Arrays.copyOf($VALUES, index + 1);
        newValues[index] = result;
        $VALUES = newValues;
        return result;
    }

    // Keep existing Mekanism Extras ordinals before rebuilding the codecs.
    @Inject(method = "<clinit>", at = @At("TAIL"), order = 1100)
    private static void astral_mekanism$clinitInject(CallbackInfo ci) {
        AMEUpgrade.COBBLESTONE_SUPPLY.setValue(astral_mekanism$createNew("cobblestone_supply", 32, EnumColor.GRAY));
        AMEUpgrade.WATER_SUPPLY.setValue(astral_mekanism$createNew("water_supply", 1, EnumColor.AQUA));
        AMEUpgrade.XP.setValue(astral_mekanism$createNew("xp", 4, EnumColor.BRIGHT_GREEN));
        AMEUpgrade.RADIOACTIVE_SEALING.setValue(astral_mekanism$createNew("radioactive_sealing", 1, EnumColor.RED));
        AMEUpgrade.AIR_INTAKE.setValue(astral_mekanism$createNew("air_intake", 1, EnumColor.DARK_BLUE));
        AMEUpgrade.HYPER_SPEED.setValue(astral_mekanism$createNew("hyper_speed", 8, EnumColor.PURPLE));
        AMEUpgrade.STARDUST_SPEED.setValue(astral_mekanism$createNew("stardust_speed", 16, EnumColor.WHITE));
        AMEUpgrade.ADVANCED_STONE_GENERATOR.setValue(astral_mekanism$createNew("advanced_stone_generator", 1, EnumColor.ORANGE));
        AMEUpgrade.TANK_CAPACITY.setValue(astral_mekanism$createNew("tank_capacity", 8, EnumColor.INDIGO));
        AMEUpgrade.ADVANCED_TANK_CAPACITY.setValue(astral_mekanism$createNew("advanced_tank_capacity", 8, EnumColor.BRIGHT_GREEN));
        AMEUpgrade.initializeMap();
        var lookup = StringRepresentable.createNameLookup($VALUES, Function.identity());
        CODEC = new StringRepresentable.EnumCodec<>($VALUES, name -> "gas".equals(name) ? Upgrade.CHEMICAL : lookup.apply(name));
        BY_ID = ByIdMap.continuous(Upgrade::ordinal, $VALUES, ByIdMap.OutOfBoundsStrategy.WRAP);
        STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, Upgrade::ordinal);
    }

    @ModifyReturnValue(method = "buildMap", at = @At("RETURN"))
    private static Map<Upgrade, Integer> astral_mekanism$buildMapModify(Map<Upgrade, Integer> upgrades,
            @Local(argsOnly = true) @Nullable CompoundTag nbtTags) {
        return AMEUpgrade.buildMap(upgrades, nbtTags);
    }

    @ModifyExpressionValue(method = "saveMap", at = @At(value = "INVOKE", target = "Ljava/util/Map;entrySet()Ljava/util/Set;"))
    private static Set<Map.Entry<Upgrade, Integer>> astral_mekanism$saveMapModify(
            Set<Map.Entry<Upgrade, Integer>> original, @Local(argsOnly = true) CompoundTag nbtTags) {
        return AMEUpgrade.saveMap(original, nbtTags);
    }
}
