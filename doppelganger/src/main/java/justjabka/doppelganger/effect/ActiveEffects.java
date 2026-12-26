package justjabka.doppelganger.effect;

import com.github.retrooper.packetevents.manager.player.PlayerManager;
import com.github.retrooper.packetevents.protocol.potion.PotionType;
import com.github.retrooper.packetevents.protocol.potion.PotionTypes;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityEffect;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerRemoveEntityEffect;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.tag.TagKey;
import justjabka.doppelganger.Doppelganger;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

import java.util.*;

public class ActiveEffects {

    public static final NamespacedKey ACTIVE_EFFECTS_KEY = Doppelganger.key("active_effects");

    private final UUID uuid;
    private final Map<Effect, EffectInstance> activeEffects;
    private @Nullable LivingEntity entity;

    public ActiveEffects(UUID uuid) {
        this.uuid = uuid;
        this.activeEffects = new HashMap<>();
    }

    private LivingEntity entity() {
        if (this.entity == null) {
            if (!(Bukkit.getEntity(this.uuid) instanceof LivingEntity livingEntity)) {
                throw new RuntimeException("Invalid Entity or UUID");
            }

            this.entity = livingEntity;
        }

        return this.entity;
    }

    // Data Storage
    protected Map<Effect, EffectInstance> getActiveEffectsMap() {
        return this.activeEffects;
    }

    protected void readData() {
        PersistentDataContainer pdc = entity().getPersistentDataContainer();

        List<EffectInstance> activeEffects = EffectInstance.CODEC.readList(
                pdc.getOrDefault(ACTIVE_EFFECTS_KEY, PersistentDataType.LIST.dataContainers(), List.of())
        );
        removeAllEffectsNoUpdate();

        for (EffectInstance effect : activeEffects) {
            this.activeEffects.put(effect.getEffect(), effect);
            showEffectIconPacket(effect);
        }
    }

    protected void writeData() {
        PersistentDataContainer pdc = entity().getPersistentDataContainer();

        if (this.activeEffects.isEmpty()) {
            pdc.remove(ACTIVE_EFFECTS_KEY);
            return;
        }

        EffectInstance.CODEC.writeList(pdc, ACTIVE_EFFECTS_KEY, List.copyOf(this.getActiveEffects()));
    }

    // API
    public @Nullable EffectInstance getActiveEffect(final Effect effect) {
        return this.activeEffects.get(effect);
    }

    public Collection<EffectInstance> getActiveEffects() {
        return this.activeEffects.values();
    }

    public boolean hasEffect(final Effect effect) {
        return getActiveEffect(effect) != null;
    }

    public boolean addEffect(final EffectInstance newEffect) {
        if (!canBeAffected(newEffect.getEffect())) return false;

        EffectInstance currentEffect = getActiveEffect(newEffect.getEffect());

        boolean changed = false;
        if (currentEffect == null) {
            this.activeEffects.put(newEffect.getEffect(), newEffect);
            onEffectAdded(newEffect);
            newEffect.onEffectAdded(entity());
            changed = true;
        } else if (currentEffect.update(newEffect)) {
            onEffectUpdated(currentEffect, true);
            changed = true;
        }

        newEffect.onEffectStarted(entity());
        return changed;
    }

    public void addEffects(final List<EffectInstance> effects) {
        for (EffectInstance effect : effects) {
            addEffect(effect);
        }
    }

    public boolean addEffect(final EffectInstance newEffect, final double intensity) {
        final int duration = newEffect.isFinite()
                ? Math.max((int) (newEffect.getDuration() * intensity), 1)
                : newEffect.getDuration();
        return addEffect(newEffect.withDuration(duration));
    }

    public boolean removeEffect(final Effect effect) {
        EffectInstance effectInstance = removeEffectNoUpdate(effect);

        if (effectInstance != null) {
            onEffectsRemoved(List.of(effectInstance));
            return true;
        }

        return false;
    }

    public @Nullable EffectInstance removeEffectNoUpdate(final Effect effect) {
        return this.activeEffects.remove(effect);
    }

    public boolean removeAllEffects() {
        if (this.activeEffects.isEmpty()) return false;

        Map<Effect, EffectInstance> copy = new HashMap<>(this.activeEffects);
        removeAllEffectsNoUpdate();
        onEffectsRemoved(copy.values());
        entity().getPersistentDataContainer().remove(ACTIVE_EFFECTS_KEY);

        return true;
    }

    public void removeAllEffectsNoUpdate() {
        activeEffects.clear();
    }

    @SuppressWarnings("UnstableApiUsage")
    public boolean canBeAffected(Effect effect) {
        if (effect.getUnaffectedEntities().isEmpty()) return true;

        TagKey<EntityType> key = effect.getUnaffectedEntities().get();
        Registry<EntityType> registry = RegistryAccess.registryAccess().getRegistry(RegistryKey.ENTITY_TYPE);

        if (!registry.hasTag(key)) return true;
        Collection<EntityType> unaffectedEntities = registry.getTag(key).resolve();

        return !unaffectedEntities.contains(entity().getType());
    }

    // Events
    protected void tickEffects() {
        if (this.activeEffects.isEmpty()) return;

        Iterator<Effect> iterator = this.activeEffects.keySet().iterator();

        try {
            while (iterator.hasNext()) {
                EffectInstance effect = this.activeEffects.get(iterator.next());

                if (!effect.tick(entity())) {
                    iterator.remove();
                    onEffectsRemoved(List.of(effect));
                }  else if (effect.getDuration() % 600 == 0) {
                    onEffectUpdated(effect, false);
                }
            }

            writeData();
        } catch (ConcurrentModificationException _) {}
    }

    private void onEffectAdded(final EffectInstance effect) {
        effect.getEffect().addAttributeModifiers(entity(), effect.getAmplifier());
        showEffectIconPacket(effect);
    }

    private void onEffectUpdated(final EffectInstance effect, final boolean refreshAttributes) {
        if (refreshAttributes) {
            final Effect effectType = effect.getEffect();

            effectType.removeAttributeModifiers(entity());
            effectType.addAttributeModifiers(entity(), effect.getAmplifier());
        }

        showEffectIconPacket(effect);
    }

    private void onEffectsRemoved(final Collection<EffectInstance> removedEffects) {
        for (EffectInstance effect : removedEffects) {
            effect.getEffect().removeAttributeModifiers(entity());

            hideEffectIconPacket(effect);
        }
    }

    protected void triggerOnDeathEffects(final EntityRemoveEvent.Cause cause) {
        for (EffectInstance effect : List.copyOf(getActiveEffects())) {
            effect.onMobRemoved(entity(), cause);
        }

        removeAllEffects();
    }

    // Icon Display
    // TODO: somehow trick vanilla client to display more than 2 icons of luck and unluck (shaders crutches go brrrr)
    private void showEffectIconPacket(final EffectInstance effect) {
        if (!(entity() instanceof Player player)) return;

        PlayerManager pm = Doppelganger.getPlayerManager();

        WrapperPlayServerEntityEffect packet = new WrapperPlayServerEntityEffect(
                player.getEntityId(),
                getEffectRowByCategory(effect.getEffect()),
                effect.getAmplifier(),
                effect.getDuration(),
                (byte) 0b11
        );

        packet.setShowIcon(effect.showIcon());
        packet.setAmbient(effect.isAmbient());

        pm.sendPacket(player, packet);
    }

    private void hideEffectIconPacket(final EffectInstance effect) {
        if (!(entity() instanceof Player player)) return;

        PlayerManager pm = Doppelganger.getPlayerManager();

        WrapperPlayServerRemoveEntityEffect removePacket =
                new WrapperPlayServerRemoveEntityEffect(player.getEntityId(), getEffectRowByCategory(effect.getEffect()));
        pm.sendPacket(player, removePacket);
    }

    // Minecraft renders effects in hud in two rows
    // First row is only for beneficial effects
    // Seconds is for negative and neutral effects
    private PotionType getEffectRowByCategory(final Effect effect) {
        return effect.isBeneficial() ? PotionTypes.LUCK : PotionTypes.UNLUCK;
    }
}
