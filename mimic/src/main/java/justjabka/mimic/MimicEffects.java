package justjabka.mimic;

import justjabka.doppelganger.DoppelgangerRegistries;
import justjabka.doppelganger.effect.Effect;
import justjabka.mimic.effect.*;

public class MimicEffects {

    public static void initialize() {
        Mimic.LOGGER.info("Initializing Effects");

        registerEffect(new BleedingEffect());
        registerEffect(new IronSkinEffect());
        registerEffect(new FreezingEffect());
        registerEffect(new GrowthEffect());
        registerEffect(new ShrinkEffect());
    }

    private static void registerEffect(final Effect effect) {
        DoppelgangerRegistries.EFFECTS.register(effect.getKey(), effect);
    }
}
