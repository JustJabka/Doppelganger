package justjabka.doppelganger.effect;

import io.papermc.paper.persistence.PersistentDataContainerView;
import justjabka.doppelganger.Doppelganger;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.*;

@NullMarked
public final class EffectManager {

    private EffectManager() {}

    private static final Map<UUID, Map<Effect, EffectInstance>> ACTIVE_EFFECTS = new HashMap<>();

    // Keys
    public static final NamespacedKey ACTIVE_EFFECTS_KEY = Doppelganger.key("active_effects");
    public static final NamespacedKey POTION_CONTENTS_KEY = Doppelganger.key("potion_contents");

    public static final NamespacedKey ID_KEY = Doppelganger.key("id");

    public static final NamespacedKey DURATION_KEY = Doppelganger.key("duration");
    public static final NamespacedKey AMPLIFIER_KEY = Doppelganger.key("amplifier");
    public static final NamespacedKey SHOW_PARTICLES_KEY = Doppelganger.key("show_particles");

    // Constants
    public static final int DEFAULT_DURATION = 90 * 20;
    public static final int DEFAULT_AMPLIFIER = 0;

    public static final boolean DEFAULT_SHOW_PARTICLES = true;
    public static final int INFINITE_DURATION = -1;

    public static final int MAX_DURATION = Integer.MAX_VALUE;
    public static final int MAX_AMPLIFIER = 255;

    // Active Effects
    private static Map<Effect, EffectInstance> getActiveEffectsMap(LivingEntity entity) {
        return ACTIVE_EFFECTS.computeIfAbsent(entity.getUniqueId(), _ -> new HashMap<>());
    }

    public static Collection<EffectInstance> getActiveEffects(LivingEntity entity) {
        return getActiveEffectsMap(entity).values();
    }

    public static @Nullable EffectInstance getActiveEffect(LivingEntity entity, Effect effect) {
        return getActiveEffectsMap(entity).get(effect);
    }

    // Some internal shit😎✨
    static void tickEffects() {
        for (var entry : ACTIVE_EFFECTS.entrySet()) {
            if (!(Bukkit.getEntity(entry.getKey()) instanceof LivingEntity entity)) continue;

            Iterator<Effect> iterator = entry.getValue().keySet().iterator();

            try {
                while (iterator.hasNext()) {
                    Effect effectType = iterator.next();
                    EffectInstance effectInstance = entry.getValue().get(effectType);

                    if (!effectInstance.tick(entity)) {
                        iterator.remove();
                    }
                }

                writeData(entity);
            } catch (ConcurrentModificationException _) {}
        }
    }

    static void triggerOnDeathEffects(LivingEntity entity) {
        // TODO: implement onDeath trigger to the EffectType
        clearAllEffects(entity);
    }

    static void readData(LivingEntity entity) {
        PersistentDataContainer pdc = entity.getPersistentDataContainer();

        List<EffectInstance> activeEffects = EffectInstance.Codec.readList(
                pdc.getOrDefault(ACTIVE_EFFECTS_KEY, PersistentDataType.LIST.dataContainers(), List.of())
        );
        getActiveEffectsMap(entity).clear();

        for (EffectInstance effect : activeEffects) {
            getActiveEffectsMap(entity).put(effect.getEffect(), effect);
        }
    }

     static void writeData(LivingEntity entity) {
        PersistentDataContainer pdc = entity.getPersistentDataContainer();

        EffectInstance.Codec.writeList(pdc, ACTIVE_EFFECTS_KEY, List.copyOf(getActiveEffects(entity)));
    }

    public static boolean applyEffect(LivingEntity entity, EffectInstance newEffect) {
        EffectInstance currentEffect = getActiveEffect(entity, newEffect.getEffect());

        if (currentEffect == null) {
            getActiveEffectsMap(entity).put(newEffect.getEffect(), newEffect);
            newEffect.start(entity);
            return true;
        }

        return currentEffect.update(entity, newEffect);
    }

    public static void applyEffects(LivingEntity entity, List<EffectInstance> effects) {
        for (EffectInstance effect : effects) {
            applyEffect(entity, effect);
        }
    }

    public static boolean applyEffect(LivingEntity entity, EffectInstance newEffect, double intensity) {
        final int duration = newEffect.isFinite()
                ? (int) (newEffect.getDuration() * intensity)
                : newEffect.getDuration();
        return applyEffect(entity, newEffect.withDuration(duration));
    }

    public static boolean clearEffect(LivingEntity entity, Effect effect) {
        EffectInstance effectInstance = clearEffectNoUpdate(entity, effect);

        if (effectInstance != null) {
            effectInstance.end(entity);
            return true;
        }

        return false;
    }

    public static void clearEffectsNoUpdate(LivingEntity entity) {
        getActiveEffectsMap(entity).clear();
    }

    public static @Nullable EffectInstance clearEffectNoUpdate(LivingEntity entity, Effect effect) {
        return getActiveEffectsMap(entity).remove(effect);
    }

    public static boolean clearAllEffects(LivingEntity entity) {
        Map<Effect, EffectInstance> activeEffects = getActiveEffectsMap(entity);
        if (activeEffects.isEmpty()) return false;

        for (Effect effect : activeEffects.keySet()) {
            clearEffect(entity, effect);
        }

        return true;
    }

    // Potion Contents
    static List<PersistentDataContainer> getPotionContentsContainer(PersistentDataContainerView pdc) {
        return pdc.getOrDefault(POTION_CONTENTS_KEY, PersistentDataType.LIST.dataContainers(), new ArrayList<>());
    }

    public static List<EffectInstance> getPotionContents(ItemStack item) {
        return getPotionContents(item.getPersistentDataContainer());
    }

    public static List<EffectInstance> getPotionContents(Entity entity) {
        return getPotionContents(entity.getPersistentDataContainer());
    }

    public static List<EffectInstance> getPotionContents(PersistentDataContainerView pdc) {
        List<PersistentDataContainer> container = getPotionContentsContainer(pdc);

        return EffectInstance.Codec.readList(container);
    }
}
