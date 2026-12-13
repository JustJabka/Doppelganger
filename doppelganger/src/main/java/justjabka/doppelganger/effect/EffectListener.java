package justjabka.doppelganger.effect;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Consumable;
import io.papermc.paper.datacomponent.item.consumable.ConsumeEffect;
import io.papermc.paper.persistence.PersistentDataContainerView;
import justjabka.doppelganger.DoppelgangerItems;
import justjabka.doppelganger.DoppelgangerRegistries;
import justjabka.doppelganger.common.EffectHolder;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.jspecify.annotations.Nullable;

import java.util.List;

public class EffectListener implements Listener {

    @EventHandler(ignoreCancelled = true)
    public void onPlayerDeath(PlayerRespawnEvent event) {
        EffectManager.clearAllEffects(event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerClearAllStatusEffectsEvent(PlayerItemConsumeEvent event) {
        ItemStack item = event.getItem();

        Consumable consumable = item.getData(DataComponentTypes.CONSUMABLE);
        if (consumable == null) return;

        List<ConsumeEffect> consumeEffects = consumable.consumeEffects();
        if (!consumeEffects.contains(ConsumeEffect.clearAllStatusEffects())) return;

        EffectManager.clearAllEffects(event.getPlayer());
    }

    // Theoretically can remove someone's other effect if it's Unluck 255 false false false
    // But there is nothing we can do about ts
    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void onTempEffectReceived(EntityPotionEffectEvent event) {
        EntityPotionEffectEvent.Action action = event.getAction();
        if (action != EntityPotionEffectEvent.Action.ADDED && action != EntityPotionEffectEvent.Action.CHANGED) return;

        PotionEffect effect = event.getNewEffect();
        if (effect == null) return;

        PotionEffect tempEffect = EffectHolder.TEMP_EFFECT.withDuration(effect.getDuration());
        if (!effect.equals(tempEffect)) return;

        event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerDrinkCustomPotion(PlayerItemConsumeEvent event) {
        ItemStack item = event.getItem();

        PersistentDataContainerView pdc = item.getItemMeta().getPersistentDataContainer();

        EffectInstance instance = getEffectInstance(EffectHolder.POTION, pdc);
        if (instance == null) return;

        EffectManager.applyEffect(event.getPlayer(), instance);
    }

    @EventHandler(ignoreCancelled = true)
    public void onCustomPotionSplashEvent(PotionSplashEvent event) {
        ThrownPotion potion = event.getPotion();

        PersistentDataContainer pdc = potion.getItem().getItemMeta().getPersistentDataContainer();

        EffectInstance instance = getEffectInstance(EffectHolder.SPLASH_POTION, pdc);
        if (instance == null) return;

        for (LivingEntity target : event.getAffectedEntities()) {
            EffectManager.applyEffect(target, instance, event.getIntensity(target));
        }
    }

    // Stores data of the lingering potion to its area effect cloud
    // I fucking HATE Paper and all of its community
    // WHY ENTITY HAS `data.PublicBukkitValues` FIELD IF I CAN'T ACCESS IT THROUGH API?
    // WHY PAPER IS THAT FUCKING BLOATED PIECE OF SHIT MAINTAINING LEGACY CODE?
    // IT'S LITERALLY JUST A DEAD MAN WALKING THAT WANTS TO DIE ALREADY BUT CAN'T
    // WHY DO I NEED TO DO THIS BULLSHIT INSTEAD OF ACTUALLY CODING SOMETHING USEFUL?
    // HATE HATE HATE
    @EventHandler(ignoreCancelled = true)
    public void onCustomLingeringPotionSplashEvent(LingeringPotionSplashEvent event) {
        ThrownPotion potion = event.getEntity();

        PersistentDataContainer potionPDC = potion.getItem().getItemMeta().getPersistentDataContainer();
        PersistentDataContainer effectHolder = getEffectHolderContainer(potionPDC);
        if (effectHolder == null || effectHolder.isEmpty()) return;

        AreaEffectCloud areaEffectCloud = event.getAreaEffectCloud();
        areaEffectCloud.getPersistentDataContainer().set(
                DoppelgangerItems.EFFECT_HOLDER_KEY,
                PersistentDataType.TAG_CONTAINER,
                effectHolder
        );
    }

    @EventHandler(ignoreCancelled = true)
    public void onCustomPotionLingeringEvent(AreaEffectCloudApplyEvent event) {
        AreaEffectCloud entity = event.getEntity();

        PersistentDataContainer pdc = entity.getPersistentDataContainer();

        EffectInstance instance = getEffectInstance(EffectHolder.LINGERING_POTION, pdc);
        if (instance == null) return;

        EffectManager.applyEffect(event.getAffectedEntities(), instance);
    }

    @EventHandler
    public void onCustomTippedArrowHitEvent(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof Arrow arrow)) return;
        if (!(event.getHitEntity() instanceof LivingEntity livingEntity)) return;

        PersistentDataContainerView pdc = arrow.getItemStack().getPersistentDataContainer();

        EffectInstance instance = getEffectInstance(EffectHolder.TIPPED_ARROW, pdc);
        if (instance == null) return;

        EffectManager.applyEffect(livingEntity, instance);
    }

    private static @Nullable EffectInstance getEffectInstance(EffectHolder requiredHolder, PersistentDataContainerView pdc) {
        PersistentDataContainer container = getEffectHolderContainer(pdc);
        if (container == null || container.isEmpty()) return null;

        final EffectHolder effectHolder = getEffectHolder(container);
        if (!requiredHolder.equals(effectHolder)) return null;

        final Effect effect = getEffect(container);
        if (effect == null) return null;

        final int duration = container.getOrDefault(EffectManager.DURATION_KEY, PersistentDataType.INTEGER, EffectManager.DEFAULT_DURATION);
        final int amplifier = container.getOrDefault(EffectManager.AMPLIFIER_KEY, PersistentDataType.INTEGER, EffectManager.DEFAULT_AMPLIFIER);
        final boolean visibility = container.getOrDefault(EffectManager.PARTICLES_KEY, PersistentDataType.BOOLEAN, EffectManager.DEFAULT_VISIBILITY);

        return new EffectInstance(effect, duration, amplifier, visibility);
    }

    private static @Nullable EffectHolder getEffectHolder(PersistentDataContainer container) {
        String holderStr = container.get(DoppelgangerItems.TYPE_KEY, PersistentDataType.STRING);
        if (holderStr == null) return null;

        NamespacedKey holderKey = NamespacedKey.fromString(holderStr);
        if (holderKey == null) return null;

        try {
            return EffectHolder.valueOf(holderKey.value().toUpperCase());
        } catch (IllegalArgumentException _) {
            return null;
        }
    }

    private static @Nullable PersistentDataContainer getEffectHolderContainer(PersistentDataContainerView pdc) {
        return pdc.get(DoppelgangerItems.EFFECT_HOLDER_KEY, PersistentDataType.TAG_CONTAINER);
    }

    private static @Nullable Effect getEffect(PersistentDataContainer container) {
        String effectStr = container.get(DoppelgangerItems.ID_KEY, PersistentDataType.STRING);
        if (effectStr == null) return null;

        NamespacedKey effectKey = NamespacedKey.fromString(effectStr);
        if (effectKey == null) return null;

        return DoppelgangerRegistries.EFFECTS.get(effectKey);
    }
}
