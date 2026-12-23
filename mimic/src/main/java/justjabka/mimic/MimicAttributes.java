package justjabka.mimic;

import justjabka.doppelganger.DoppelgangerRegistries;
import justjabka.doppelganger.attribute.Attribute;
import justjabka.doppelganger.attribute.RangedAttribute;
import org.bukkit.NamespacedKey;

public class MimicAttributes {

    public static final Attribute DODGE = register(
            "dodge", 0, 0, 1
    );
    public static final Attribute DAMAGE_RESISTANCE = register(
            "damage_resistance", 0, 0, 1
    );

    public static void initialize() {
        Mimic.LOGGER.info("Initializing Attributes");
    }

    private static Attribute register(final String name, final double defaultValue, final double minValue, final double maxValue) {
        NamespacedKey key = Mimic.key(name);
        Attribute attribute = new RangedAttribute(
                key,
                defaultValue,
                minValue,
                maxValue
        );

        return DoppelgangerRegistries.ATTRIBUTES.register(key, attribute);
    }
}
