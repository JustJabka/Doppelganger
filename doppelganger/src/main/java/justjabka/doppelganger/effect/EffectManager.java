package justjabka.doppelganger.effect;

import com.github.retrooper.packetevents.manager.player.PlayerManager;
import com.github.retrooper.packetevents.protocol.potion.PotionType;
import com.github.retrooper.packetevents.protocol.potion.PotionTypes;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityEffect;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerRemoveEntityEffect;
import io.papermc.paper.persistence.PersistentDataContainerView;
import justjabka.doppelganger.Doppelganger;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffectType;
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

    public static boolean hasEffect(LivingEntity entity, Effect effect) {
        return getActiveEffect(entity, effect) != null;
    }

    // Some internal shit😎✨
    static void tickEffects() {
        for (var entry : ACTIVE_EFFECTS.entrySet()) {

            if (!(Bukkit.getEntity(entry.getKey()) instanceof LivingEntity entity)) continue;

            Iterator<Effect> iterator = entry.getValue().keySet().iterator();

            try {
                while (iterator.hasNext()) {
                    EffectInstance effect = entry.getValue().get(iterator.next());

                    if (!effect.tick(entity)) {
                        iterator.remove();
                        onEffectsRemoved(entity, List.of(effect));
                    }  else if (effect.getDuration() % 600 == 0) {
                        onEffectUpdated(entity, effect, false);
                    }
                }

                writeData(entity);
            } catch (ConcurrentModificationException _) {}
        }
    }

    static void readData(LivingEntity entity) {
        PersistentDataContainer pdc = entity.getPersistentDataContainer();

        List<EffectInstance> activeEffects = EffectInstance.Codec.readList(
                pdc.getOrDefault(ACTIVE_EFFECTS_KEY, PersistentDataType.LIST.dataContainers(), List.of())
        );
        getActiveEffectsMap(entity).clear();

        for (EffectInstance effect : activeEffects) {
            getActiveEffectsMap(entity).put(effect.getEffect(), effect);
            if (entity instanceof Player player) addClientSideEffect(player, effect);
        }
    }

     static void writeData(LivingEntity entity) {
        PersistentDataContainer pdc = entity.getPersistentDataContainer();

        Map<Effect, EffectInstance> activeEffects = getActiveEffectsMap(entity);
        EffectInstance.Codec.writeList(pdc, ACTIVE_EFFECTS_KEY, List.copyOf(activeEffects.values()));
    }

    // Events
    private static void onEffectAdded(LivingEntity entity, EffectInstance effect) {
        effect.getEffect().addAttributeModifiers(entity, effect.getAmplifier());

        if (entity instanceof Player player) {
            addClientSideEffect(player, effect);
        }
    }

    private static void onEffectUpdated(LivingEntity entity, EffectInstance effect, boolean refreshAttributes) {
        if (refreshAttributes) {
            Effect effectType = effect.getEffect();

            effectType.removeAttributeModifiers(entity);
            effectType.addAttributeModifiers(entity, effect.getAmplifier());
        }

        if (entity instanceof Player player) {
            addClientSideEffect(player, effect);
        }
    }

    private static void onEffectsRemoved(LivingEntity entity, Collection<EffectInstance> removedEffects) {
        for (EffectInstance effect : removedEffects) {
            effect.getEffect().removeAttributeModifiers(entity);

            if (entity instanceof Player player) {
                removeClientSideEffect(player, effect);
            }
        }
    }

    static void triggerOnDeathEffects(LivingEntity entity, EntityRemoveEvent.Cause cause) {
        for (EffectInstance effect : List.copyOf(getActiveEffects(entity))) {
            effect.onMobRemoved(entity, cause);
        }

        removeAllEffects(entity);
    }

    public static boolean addEffect(LivingEntity entity, EffectInstance newEffect) {
        // TODO: implement effect immunity

        EffectInstance currentEffect = getActiveEffect(entity, newEffect.getEffect());

        boolean changed = false;
        if (currentEffect == null) {
            getActiveEffectsMap(entity).put(newEffect.getEffect(), newEffect);
            onEffectAdded(entity, newEffect);
            newEffect.onEffectAdded(entity);
            changed = true;
        } else if (currentEffect.update(newEffect)) {
            onEffectUpdated(entity, currentEffect, true);
            changed = true;
        }

        newEffect.onEffectStarted(entity);
        return changed;
    }

    public static void addEffects(LivingEntity entity, List<EffectInstance> effects) {
        for (EffectInstance effect : effects) {
            addEffect(entity, effect);
        }
    }

    public static boolean addEffect(LivingEntity entity, EffectInstance newEffect, double intensity) {
        final int duration = newEffect.isFinite()
                ? (int) (newEffect.getDuration() * intensity)
                : newEffect.getDuration();
        return addEffect(entity, newEffect.withDuration(duration));
    }

    public static boolean removeEffect(LivingEntity entity, Effect effect) {
        EffectInstance effectInstance = removeEffectNoUpdate(entity, effect);

        if (effectInstance != null) {
            onEffectsRemoved(entity, List.of(effectInstance));
            return true;
        }

        return false;
    }

    public static void removeAllEffectsNoUpdate(LivingEntity entity) {
        ACTIVE_EFFECTS.remove(entity.getUniqueId());
    }

    public static @Nullable EffectInstance removeEffectNoUpdate(LivingEntity entity, Effect effect) {
        return getActiveEffectsMap(entity).remove(effect);
    }

    public static boolean removeAllEffects(LivingEntity entity) {
        Map<Effect, EffectInstance> activeEffects = getActiveEffectsMap(entity);
        if (activeEffects.isEmpty()) return false;

        Map<Effect, EffectInstance> copy = new HashMap<>(activeEffects);
        removeAllEffectsNoUpdate(entity);
        onEffectsRemoved(entity, copy.values());
        entity.getPersistentDataContainer().remove(ACTIVE_EFFECTS_KEY);

        return true;
    }

    private static void addClientSideEffect(Player player, EffectInstance effect) {
        PlayerManager pm = Doppelganger.getPlayerManager();

        WrapperPlayServerEntityEffect packet = new WrapperPlayServerEntityEffect(
                player.getEntityId(),
                getEffectRowByCategory(effect.getEffect()),
                effect.getAmplifier(),
                effect.getDuration(),
                (byte) 0b11
        );

        packet.setShowIcon(true);
        packet.setAmbient(false);

        pm.sendPacket(player, packet);
    }

    private static void removeClientSideEffect(Player player, EffectInstance effect) {
        PlayerManager pm = Doppelganger.getPlayerManager();

        WrapperPlayServerRemoveEntityEffect removePacket =
                new WrapperPlayServerRemoveEntityEffect(player.getEntityId(), getEffectRowByCategory(effect.getEffect()));
        pm.sendPacket(player, removePacket);
    }

    // Minecraft renders effects in hud in two rows
    // First row is only for beneficial effects
    // Seconds is for negative and neutral effects
    private static PotionType getEffectRowByCategory(Effect effect) {
        return effect.getCategory() == PotionEffectType.Category.BENEFICIAL ? PotionTypes.LUCK : PotionTypes.UNLUCK;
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
