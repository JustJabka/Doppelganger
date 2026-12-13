package justjabka.mimic.attribute;

import justjabka.doppelganger.attribute.generic.BaseAttribute;
import justjabka.mimic.Mimic;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.jspecify.annotations.NonNull;

public class DodgeAttribute extends BaseAttribute {

    @Override
    public @NonNull NamespacedKey getKey() {
        return Mimic.key("dodge");
    }

    @Override
    public @NonNull String translationKey() {
        return "attribute.test.dodge";
    }

    @Override
    public Attribute.@NonNull Sentiment getSentiment() {
        return Attribute.Sentiment.POSITIVE;
    }

    @Override
    public double getDefaultValue() {
        return 0;
    }
}