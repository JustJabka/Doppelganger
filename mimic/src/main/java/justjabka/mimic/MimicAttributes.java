package justjabka.mimic;

import justjabka.doppelganger.DoppelgangerRegistries;
import justjabka.doppelganger.attribute.Attribute;
import justjabka.doppelganger.attribute.RangedAttribute;

public class MimicAttributes {

    public static final Attribute DODGE = new RangedAttribute(
            Mimic.key("dodge"), 0, 0, 1
    );
    public static final Attribute DAMAGE_RESISTANCE = new RangedAttribute(
            Mimic.key("damage_resistance"), 0, 0, 1
    );

    public static void initialize() {
        registerAttribute(DODGE);
        registerAttribute(DAMAGE_RESISTANCE);
    }

    private static void registerAttribute(final Attribute attribute) {
        DoppelgangerRegistries.ATTRIBUTES.register(attribute.getKey(), attribute);
    }
}
