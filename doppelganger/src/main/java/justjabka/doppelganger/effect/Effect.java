package justjabka.doppelganger.effect;

import io.papermc.paper.registry.tag.TagKey;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import justjabka.doppelganger.common.Feature;
import justjabka.doppelganger.common.Util;
import org.bukkit.Color;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.potion.PotionEffectType;

import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;

public class Effect implements Feature {
    private final Map<Attribute, AttributeTemplate> attributeModifiers = new Object2ObjectOpenHashMap<>();
    private final PotionEffectType.Category category;
    private final Color color;
    private final NamespacedKey key;
    private final String descriptionId;
    private Optional<Sound> soundOnAdded = Optional.empty();
    private Optional<TagKey<EntityType>> unaffectedEntities = Optional.empty();

    public Effect(NamespacedKey key, PotionEffectType.Category category, Color color) {
        this.key = key;
        this.descriptionId = Util.makeDescriptionId("effect", this.key);
        this.category = category;
        this.color = color;
    }

    @Override
    public NamespacedKey getKey() {
        return this.key;
    }

    @Override
    public String getDescriptionId() {
        return this.descriptionId;
    }

    public String getPotionName() {
        return getKey().value();
    }

    public PotionEffectType.Category getCategory() {
        return this.category;
    }

    public Optional<TagKey<EntityType>> getUnaffectedEntities() {
        return this.unaffectedEntities;
    }

    public Color getColor() {
        return this.color;
    }

    public void onAdd(final LivingEntity entity, final int amplifier) {
        this.soundOnAdded.ifPresent(sound -> {
            if (entity.isSilent()) return;
            entity.getWorld().playSound(entity, sound, entity.getSoundCategory(), 1f, 1f);
        });
    }

    public void onStart(final LivingEntity entity, final int amplifier) {}
    public void onTick(final LivingEntity entity, final int amplifier) {}
    public void onMobRemoved(final LivingEntity entity, final int amplifier, final EntityRemoveEvent.Cause cause) {}
    public void onMobHurt(final LivingEntity entity, final int amplifier, final DamageSource source, final double damage) {}

    public boolean isBeneficial() {
        return this.category == PotionEffectType.Category.BENEFICIAL;
    }

    public Effect addAttributeModifier(final Attribute attribute, final double amount, final AttributeModifier.Operation operation) {
        NamespacedKey id = new NamespacedKey(
                getKey().namespace(),
                "effect." + getKey().value()
        );
        this.attributeModifiers.put(attribute, new AttributeTemplate(id, amount, operation));

        return this;
    }

    public void addAttributeModifiers(final LivingEntity entity, final int amplifier) {
        for (var entry : this.attributeModifiers.entrySet()) {
            AttributeInstance instance = entity.getAttribute(entry.getKey());
            if (instance == null) continue;

            instance.removeModifier(entry.getValue().id());
            instance.addModifier(entry.getValue().create(amplifier));
        }
    }


    public void removeAttributeModifiers(final LivingEntity entity) {
        for (var entry : this.attributeModifiers.entrySet()) {
            AttributeInstance instance = entity.getAttribute(entry.getKey());
            if (instance == null) continue;

            instance.removeModifier(entry.getValue().id());
        }
    }

    public void createModifiers(final int amplifier, final BiConsumer<Attribute, AttributeModifier> consumer) {
        this.attributeModifiers.forEach((attribute, template) -> consumer.accept(attribute, template.create(amplifier)));
    }

    public Effect withSoundOnAdded(final Sound sound) {
        this.soundOnAdded = Optional.of(sound);
        return this;
    }

    public Effect withUnaffectedEntities(final TagKey<EntityType> entities) {
        this.unaffectedEntities = Optional.of(entities);
        return this;
    }

    private record AttributeTemplate(NamespacedKey id, double amount, AttributeModifier.Operation operation) {
        public AttributeModifier create(final int amplifier) {
            return new AttributeModifier(this.id, this.amount * (amplifier + 1), this.operation);
        }
    }
}
