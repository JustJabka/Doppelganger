package justjabka.doppelganger.effect;

import justjabka.doppelganger.common.Translatable;
import org.bukkit.Color;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.LivingEntity;
import org.bukkit.potion.PotionEffectType;
import org.jspecify.annotations.NullMarked;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;

@NullMarked
public abstract class Effect implements Keyed, Translatable {
    private final Map<Attribute, AttributeTemplate> attributeModifiers = new HashMap<>();

    public abstract Color getColor();

    public String getPotionName() {
        return getKey().value();
    }

    @Override
    public String translationKey() {
        return "effect." + getKey().asString().replace(':', '.');
    }

    public abstract PotionEffectType.Category getCategory();

    protected abstract void onStart(LivingEntity entity, int amplifier);
    protected abstract void onTick(LivingEntity entity, int amplifier);
    protected abstract void onMobRemoved(LivingEntity entity);

    public void addAttributeModifier(final Attribute attribute, final double amount, final AttributeModifier.Operation operation) {
        NamespacedKey id = new NamespacedKey(
                getKey().namespace(),
                "effect." + getKey().value()
        );
        this.attributeModifiers.put(attribute, new AttributeTemplate(id, amount, operation));
    }

    public void addAttributeModifiers(LivingEntity entity, final int amplifier) {
        for (var entry : this.attributeModifiers.entrySet()) {
            AttributeInstance instance = entity.getAttribute(entry.getKey());
            if (instance == null) continue;

            instance.removeModifier(entry.getValue().id());
            instance.addModifier(entry.getValue().create(amplifier));
        }
    }


    public void removeAttributeModifiers(LivingEntity entity) {
        for (var entry : this.attributeModifiers.entrySet()) {
            AttributeInstance instance = entity.getAttribute(entry.getKey());
            if (instance == null) continue;

            instance.removeModifier(entry.getValue().id());
        }
    }

    public void createModifiers(final int amplifier, final BiConsumer<Attribute, AttributeModifier> consumer) {
        this.attributeModifiers.forEach((attribute, template) -> consumer.accept(attribute, template.create(amplifier)));
    }

    private record AttributeTemplate(NamespacedKey id, double amount, AttributeModifier.Operation operation) {
        public AttributeModifier create(final int amplifier) {
            return new AttributeModifier(this.id, this.amount * (amplifier + 1), this.operation);
        }
    }
}
