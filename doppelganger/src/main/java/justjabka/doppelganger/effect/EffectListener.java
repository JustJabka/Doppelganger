package justjabka.doppelganger.effect;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Consumable;
import io.papermc.paper.datacomponent.item.consumable.ConsumeEffect;
import io.papermc.paper.persistence.PersistentDataContainerView;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;

import java.util.Collection;
import java.util.List;

public class EffectListener implements Listener {

    // This event also triggers when a player joins the world so `PlayerJoinEvent` is rudimentary
    @EventHandler(ignoreCancelled = true)
    public void onEntityAdded(EntityAddToWorldEvent event) {
        if (!(event.getEntity() instanceof LivingEntity entity)) return;
        EffectManager.readData(entity);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityRemoved(EntityRemoveEvent event) {
        if (!(event.getEntity() instanceof LivingEntity entity)) return;

        if (event.getCause() == EntityRemoveEvent.Cause.DEATH || event.getCause() == EntityRemoveEvent.Cause.DISCARD) {
            EffectManager.triggerOnDeathEffects(entity, event.getCause());
            return;
        }

        EffectManager.removeAllEffectsNoUpdate(entity);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof LivingEntity entity)) return;

        double damage = event.getFinalDamage();
        if (damage <= 0) return;

        Collection<EffectInstance> activeEffects = EffectManager.getActiveEffects(entity);
        for (EffectInstance effect : List.copyOf(activeEffects)) {
            effect.onMobHurt(entity, event.getDamageSource(), damage);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerQuit(PlayerQuitEvent event) {
        EffectManager.removeAllEffectsNoUpdate(event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        EffectManager.triggerOnDeathEffects(event.getPlayer(), EntityRemoveEvent.Cause.DEATH);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerClearAllStatusEffects(PlayerItemConsumeEvent event) {
        ItemStack item = event.getItem();

        Consumable consumable = item.getData(DataComponentTypes.CONSUMABLE);
        if (consumable == null) return;

        List<ConsumeEffect> consumeEffects = consumable.consumeEffects();
        if (!consumeEffects.contains(ConsumeEffect.clearAllStatusEffects())) return;

        EffectManager.removeAllEffects(event.getPlayer());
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

        List<EffectInstance> effects = EffectManager.getPotionContents(item);

        EffectManager.addEffects(event.getPlayer(), effects);
    }

    @EventHandler(ignoreCancelled = true)
    public void onCustomPotionSplash(PotionSplashEvent event) {
        ThrownPotion potion = event.getPotion();

        List<EffectInstance> effects = EffectManager.getPotionContents(potion.getItem());

        for (LivingEntity target : event.getAffectedEntities()) {
            double intensity = event.getIntensity(target);

            for (EffectInstance effect : effects) {
                EffectManager.addEffect(target, effect, intensity);
            }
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
    public void onCustomLingeringPotionSplash(LingeringPotionSplashEvent event) {
        ThrownPotion potion = event.getEntity();

        PersistentDataContainerView pdc = potion.getItem().getPersistentDataContainer();
        List<PersistentDataContainer> list = EffectManager.getPotionContentsContainer(pdc);
        if (list.isEmpty()) return;

        AreaEffectCloud cloud = event.getAreaEffectCloud();
        cloud.getPersistentDataContainer().set(
                PotionContents.POTION_CONTENTS_KEY,
                PersistentDataType.LIST.dataContainers(),
                list
        );
    }

    @EventHandler(ignoreCancelled = true)
    public void onCustomPotionLingering(AreaEffectCloudApplyEvent event) {
        AreaEffectCloud entity = event.getEntity();

        List<EffectInstance> effects = EffectManager.getPotionContents(entity.getPersistentDataContainer());

        for (LivingEntity target : event.getAffectedEntities()) {
            EffectManager.addEffects(target, effects);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCustomTippedArrowHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof Arrow arrow)) return;
        if (!(event.getHitEntity() instanceof LivingEntity target)) return;

        // For some fucking reason (probably because of Legacy Code Gods) arrow stores it's PDC in item
        // NOT IN THE ENTITY PDC. WHY? JUST WHY?
        List<EffectInstance> effects = EffectManager.getPotionContents(arrow.getItemStack());

        EffectManager.addEffects(target, effects);
    }
}
