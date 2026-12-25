package justjabka.mimic;

import justjabka.doppelganger.DoppelgangerRegistries;
import justjabka.doppelganger.effect.Effect;
import justjabka.mimic.effect.*;
import org.bukkit.Color;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.potion.PotionEffectType;

import java.util.function.Function;

public class MimicEffects {

    public static final Effect BLEEDING = register("bleeding", BleedingEffect::new);
    public static final Effect IRON_SKIN = register("iron_skin", key -> new Effect(
                    key,
                    PotionEffectType.Category.BENEFICIAL,
                    Color.YELLOW
            ).addAttributeModifier(Attribute.ARMOR, 3, AttributeModifier.Operation.ADD_NUMBER)
    );
    public static final Effect FREEZING = register("freezing", FreezingEffect::new);
    public static final Effect GROWTH = register("growth", key -> new Effect(
            key,
            PotionEffectType.Category.NEUTRAL,
            Color.PURPLE
    ).addAttributeModifier(Attribute.SCALE, 0.25, AttributeModifier.Operation.ADD_SCALAR));
    public static final Effect SHRINK = register("shrink", key -> new Effect(
            key,
            PotionEffectType.Category.NEUTRAL,
            Color.LIME
    ).addAttributeModifier(Attribute.SCALE, -0.25, AttributeModifier.Operation.ADD_SCALAR));

    public static void initialize() {
        Mimic.LOGGER.info("Initializing Effects");
    }

    private static Effect register(final String name, final Function<NamespacedKey, Effect> factory) {
        NamespacedKey key = Mimic.key(name);
        return DoppelgangerRegistries.EFFECTS.register(key, factory.apply(key));
    }
}
