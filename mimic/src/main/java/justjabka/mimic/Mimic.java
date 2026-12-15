package justjabka.mimic;

import justjabka.doppelganger.DoppelgangerRegistries;
import justjabka.doppelganger.attribute.generic.BaseAttribute;
import justjabka.doppelganger.effect.Effect;
import justjabka.mimic.attribute.DodgeAttribute;
import justjabka.mimic.effect.*;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.NonNull;

public final class Mimic extends JavaPlugin {

    public static final String NAMESPACE = "mimic";

    @Override
    public void onEnable() {
        // Showcase effects
        registerEffect(new BleedingEffect());
        registerEffect(new IronSkinEffect());
        registerEffect(new FreezingEffect());
        registerEffect(new GrowthEffect());
        registerEffect(new ShrinkEffect());

        // Showcase attributes
        registerAttribute(new DodgeAttribute());
    }

    private void registerEffect(Effect effect) {
        DoppelgangerRegistries.EFFECTS.register(effect.getKey(), effect);
    }

    private void registerAttribute(BaseAttribute attribute) {
        DoppelgangerRegistries.ATTRIBUTES.register(attribute.getKey(), attribute);
    }

    @NonNull
    public static NamespacedKey key(@NonNull String value) {
        return new NamespacedKey(NAMESPACE, value);
    }
}