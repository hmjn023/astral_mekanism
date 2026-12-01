package astral_mekanism.util;

import me.ramidzkh.mekae2.ae2.MekanismKey;
import mekanism.api.chemical.ChemicalStack;

public class AMEKeyUtils {
    public static ChemicalStack getGas(MekanismKey key) {
        return key.getStack();
    }
}
