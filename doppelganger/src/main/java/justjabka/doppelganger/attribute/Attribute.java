package justjabka.doppelganger.attribute;

import justjabka.doppelganger.common.Feature;
import justjabka.doppelganger.common.Util;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.Style;
import org.bukkit.NamespacedKey;

public class Attribute implements Feature {
    private final double defaultValue;
    private final NamespacedKey key;
    private final String descriptionId;
    private org.bukkit.attribute.Attribute.Sentiment sentiment = org.bukkit.attribute.Attribute.Sentiment.POSITIVE;

    public Attribute(final NamespacedKey key, final double defaultValue) {
        this.key = key;
        this.descriptionId = Util.makeDescriptionId("attribute.name", getKey());
        this.defaultValue = defaultValue;
    }

    @Override
    public NamespacedKey getKey() {
        return this.key;
    }

    @Override
    public String getDescriptionId() {
        return this.descriptionId;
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
}
