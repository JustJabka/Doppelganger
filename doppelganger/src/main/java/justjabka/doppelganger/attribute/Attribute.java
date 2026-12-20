package justjabka.doppelganger.attribute;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.translation.Translatable;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public class Attribute implements Keyed, Translatable {
    private final double defaultValue;
    private final NamespacedKey key;
    private org.bukkit.attribute.Attribute.Sentiment sentiment = org.bukkit.attribute.Attribute.Sentiment.POSITIVE;

    protected Attribute(final NamespacedKey key, final double defaultValue) {
        this.defaultValue = defaultValue;
        this.key = key;
    }

    @Override
    public NamespacedKey getKey() {
        return this.key;
    }

    @Override
    public String translationKey() {
        return "attribute.name." + getKey().value();
    }

    public Attribute setSentiment(final org.bukkit.attribute.Attribute.Sentiment sentiment) {
        this.sentiment = sentiment;
        return this;
    }

    public double getDefaultValue() {
        return this.defaultValue;
    }

    public double sanitizeValue(final double value) {
        return value;
    }

    public Style getStyle(final boolean valueIncrease) {
        return switch (this.sentiment) {
            case org.bukkit.attribute.Attribute.Sentiment.POSITIVE -> valueIncrease ? Style.style(NamedTextColor.BLUE) : Style.style(NamedTextColor.RED);
            case org.bukkit.attribute.Attribute.Sentiment.NEUTRAL -> Style.style(NamedTextColor.GRAY);
            case org.bukkit.attribute.Attribute.Sentiment.NEGATIVE -> valueIncrease ? Style.style(NamedTextColor.RED) : Style.style(NamedTextColor.BLUE);
        };
    }

    // TODO: Codec
}
