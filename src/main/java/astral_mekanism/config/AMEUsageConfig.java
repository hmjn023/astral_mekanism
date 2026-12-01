package astral_mekanism.config;

import mekanism.common.config.BaseMekanismConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.fml.config.ModConfig.Type;

public class AMEUsageConfig extends BaseMekanismConfig {
    private final ModConfigSpec configSpec;
    public final AMEEnergyConfigValue greenHouse;
    public final AMEEnergyConfigValue mekanicalCherger;
    public final AMEEnergyConfigValue mekanicalInscriber;
    public final AMEEnergyConfigValue transformer;
    public final AMEEnergyConfigValue essentialCrafter;
    public final AMEEnergyConfigValue fluidInfuser;
    public final AMEEnergyConfigValue aaeReactionChamber;

    AMEUsageConfig() {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("Machine Energy Usage Config. This config is synced from server to client.").push("usage");
        greenHouse = AMEEnergyConfigValue.define(this, builder, "Energy per operation tick (Joules).",
                "greenHouse", 50L);
        mekanicalCherger = AMEEnergyConfigValue.define(this, builder, "Energy per operation tick (Joules).",
                "mekanicalCherger", 50L);
        mekanicalInscriber = AMEEnergyConfigValue.define(this, builder, "Energy per operation tick (Joules).",
                "mekanicalInscriber", 50L);
        transformer = AMEEnergyConfigValue.define(this, builder, "Energy per operation tick (Joules).",
                "transformer", 50L);
        essentialCrafter = AMEEnergyConfigValue.define(this, builder, "Energy per operation tick (Joules).",
                "essentialCrafter", 50L);
        fluidInfuser = AMEEnergyConfigValue.define(this, builder, "Energy per operation tick (Joules).",
                "fluidInfuser", 200L);
        aaeReactionChamber = AMEEnergyConfigValue.define(this, builder,
                "Energy per operation tick (Joules). Recipe require energy will added to Actual consumption. ",
                "aaeReactionChamber", 1L);

        builder.pop();
        configSpec = builder.build();
    }

    @Override
    public String getFileName() {
        return "astral-mekanism-machine-usage";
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
        return "Machine Energy Usage";
    }

}
