package justjabka.doppelganger.entity;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import justjabka.doppelganger.attribute.AttributeManager;
import justjabka.doppelganger.effect.EffectManager;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class EntityListener implements Listener {

    // This event also triggers when a player joins the world so `PlayerJoinEvent` is rudimentary
    @EventHandler(ignoreCancelled = true)
    public void onEntityAdded(EntityAddToWorldEvent event) {
        if (!(event.getEntity() instanceof LivingEntity entity)) return;

        EffectManager.readData(entity);
        AttributeManager.readData(entity);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityRemoved(EntityRemoveEvent event) {
        if (!(event.getEntity() instanceof LivingEntity entity)) return;

        if (event.getCause() == EntityRemoveEvent.Cause.DEATH || event.getCause() == EntityRemoveEvent.Cause.DISCARD) {
            EffectManager.triggerOnDeathEffects(entity, event.getCause());
            return;
        }

        EffectManager.removeAllEffectsNoUpdate(entity);
        AttributeManager.removeAllAttributesNoUpdate(entity);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        EffectManager.removeAllEffectsNoUpdate(player);
        AttributeManager.removeAllAttributesNoUpdate(player);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        EffectManager.triggerOnDeathEffects(event.getPlayer(), EntityRemoveEvent.Cause.DEATH);
    }
}
