package justjabka.doppelganger.effect;

import org.bukkit.scheduler.BukkitRunnable;

public class EffectRunnable extends BukkitRunnable {

    @Override
    public void run() {
        EffectManager.tickEffects();
    }
}
