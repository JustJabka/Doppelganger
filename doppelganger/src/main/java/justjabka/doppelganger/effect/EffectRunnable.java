package justjabka.doppelganger.effect;

import org.bukkit.scheduler.BukkitRunnable;

public class EffectRunnable extends BukkitRunnable {

    // TODO: Optimize this shit😭
    @Override
    public void run() {
        EffectManager.tickEffects();
    }
}
