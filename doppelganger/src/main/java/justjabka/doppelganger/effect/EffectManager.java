package justjabka.doppelganger.effect;

import io.papermc.paper.persistence.PersistentDataContainerView;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.*;

@NullMarked
public final class EffectManager {

    private EffectManager() {}

    private static final Map<UUID, ActiveEffects> ACTIVE_EFFECTS = new HashMap<>();

    // Active Effects
    private static ActiveEffects getActiveEffectsObject(final LivingEntity entity) {
        return ACTIVE_EFFECTS.computeIfAbsent(entity.getUniqueId(), _ -> new ActiveEffects(entity.getUniqueId()));
    }

    // Wrapper around ActiveEffects object because static maps are worse than Hitler
    public static @Nullable EffectInstance getActiveEffect(final LivingEntity entity, final Effect effect) {
        return getActiveEffectsObject(entity).getActiveEffect(effect);
    }

    public static Collection<EffectInstance> getActiveEffects(final LivingEntity entity) {
        return getActiveEffectsObject(entity).getActiveEffects();
    }

    public static boolean hasEffect(final LivingEntity entity, final Effect effect) {
        return getActiveEffectsObject(entity).hasEffect(effect);
    }

    public static boolean addEffect(final LivingEntity entity, final EffectInstance newEffect) {
        return getActiveEffectsObject(entity).addEffect(newEffect);
    }

    public static void addEffects(final LivingEntity entity, final List<EffectInstance> effects) {
        getActiveEffectsObject(entity).addEffects(effects);
    }

    public static boolean addEffect(final LivingEntity entity, final EffectInstance newEffect, final double intensity) {
        return getActiveEffectsObject(entity).addEffect(newEffect, intensity);
    }

    public static boolean removeEffect(final LivingEntity entity, final Effect effect) {
        return getActiveEffectsObject(entity).removeEffect(effect);
    }

    public static @Nullable EffectInstance removeEffectNoUpdate(final LivingEntity entity, final Effect effect) {
        return getActiveEffectsObject(entity).removeEffectNoUpdate(effect);
    }

    public static boolean removeAllEffects(final LivingEntity entity) {
        return getActiveEffectsObject(entity).removeAllEffects();
    }

    public static void removeAllEffectsNoUpdate(final LivingEntity entity) {
        getActiveEffectsObject(entity).removeAllEffectsNoUpdate();
    }

    // Internal API
    static void readData(final LivingEntity entity) {
        getActiveEffectsObject(entity).readData();
    }

    static void tickEffects() {
        var it = ACTIVE_EFFECTS.entrySet().iterator();

        while (it.hasNext()) {
            UUID uuid = it.next().getKey();

            if (Bukkit.getEntity(uuid) instanceof LivingEntity entity) {
                getActiveEffectsObject(entity).tickEffects();
            } else {
                it.remove();
            }
        }
    }

    static void triggerOnDeathEffects(final LivingEntity entity, final EntityRemoveEvent.Cause cause) {
        getActiveEffectsObject(entity).triggerOnDeathEffects(cause);
    }

    // Potion Contents
    // TODO: give the same treatment as for ActiveEffects
    static List<PersistentDataContainer> getPotionContentsContainer(PersistentDataContainerView pdc) {
        return pdc.getOrDefault(PotionContents.POTION_CONTENTS_KEY, PersistentDataType.LIST.dataContainers(), new ArrayList<>());
    }

    public static List<EffectInstance> getPotionContents(ItemStack item) {
        return getPotionContents(item.getPersistentDataContainer());
    }

    public static List<EffectInstance> getPotionContents(Entity entity) {
        return getPotionContents(entity.getPersistentDataContainer());
    }

    public static List<EffectInstance> getPotionContents(PersistentDataContainerView pdc) {
        List<PersistentDataContainer> container = getPotionContentsContainer(pdc);

        return EffectInstance.CODEC.readList(container);
    }
}
