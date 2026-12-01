package astral_mekanism.config;

import mekanism.common.config.BaseMekanismConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.fml.config.ModConfig.Type;

public class AMEStorageConfig extends BaseMekanismConfig {

    private final ModConfigSpec configSpec;
    public final AMEEnergyConfigValue greenHouse;
    public final AMEEnergyConfigValue mekanicalCherger;
    public final AMEEnergyConfigValue mekanicalInscriber;
    public final AMEEnergyConfigValue transformer;
    public final AMEEnergyConfigValue essentialCrafter;
    public final AMEEnergyConfigValue fluidInfuser;
    public final AMEEnergyConfigValue aaeReactionChamber;

    AMEStorageConfig() {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("Machine Energy Storage Config. This config is synced from server to client.").push("storage");
        greenHouse = AMEEnergyConfigValue.define(this, builder, "Base energy storage (Joules).",
                "greenHouse", 20000L);
        mekanicalCherger = AMEEnergyConfigValue.define(this, builder, "Base energy storage (Joules).",
                "mekanicalCherger", 20000L);
        mekanicalInscriber = AMEEnergyConfigValue.define(this, builder, "Base energy storage (Joules).",
                "mekanicalInscriber", 20000L);
        transformer = AMEEnergyConfigValue.define(this, builder, "Base energy storage (Joules).",
                "transformer", 2000000L);
        essentialCrafter = AMEEnergyConfigValue.define(this, builder, "Base energy storage (Joules).",
                "essentialCrafter", 20000L);
        fluidInfuser = AMEEnergyConfigValue.define(this, builder, "Base energy storage (Joules).",
                "fluidInfuser", 80000L);
        aaeReactionChamber = AMEEnergyConfigValue.define(this, builder,
                "Base energy storage (Joules).",
                "aaeReactionChamber", 8000000000L);
        builder.pop();
        configSpec = builder.build();
    }

    @Override
    public String getFileName() {
        return "astral-mekanism-machine-storage";
    }

    @Override
    public ModConfigSpec getConfigSpec() {
        return configSpec;
    }

    @Override
    public Type getConfigType() {
        return Type.SERVER;
    }

    @Override
    public String getTranslation() {
        return "Machine Energy Storage";
    }

}
