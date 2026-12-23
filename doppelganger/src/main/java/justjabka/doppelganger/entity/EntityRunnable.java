package justjabka.doppelganger.entity;

import justjabka.doppelganger.attribute.AttributeManager;
import justjabka.doppelganger.effect.EffectManager;
import org.bukkit.scheduler.BukkitRunnable;

public class EntityRunnable extends BukkitRunnable {

    @Override
    public void run() {
        EffectManager.tickEffects();
        AttributeManager.tickAttributes();
    }
}
