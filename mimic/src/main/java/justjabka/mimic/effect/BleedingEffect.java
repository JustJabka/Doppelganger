package justjabka.mimic.effect;

import justjabka.doppelganger.effect.Effect;
import justjabka.mimic.Mimic;
import org.bukkit.Color;
import org.bukkit.NamespacedKey;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.potion.PotionEffectType;
import org.jspecify.annotations.NullMarked;

@NullMarked
public class BleedingEffect extends Effect {

    public BleedingEffect(NamespacedKey key) {
        super(key, PotionEffectType.Category.HARMFUL, Color.RED);
    }

    @Override
    public void onTick(final LivingEntity entity, final int amplifier) {
        if (entity.getServer().getCurrentTick() % 20 != 0) return;
        if (entity.getHealth() <= 1) return;

        final double damage = 2 * (1 + amplifier);

        entity.damage(damage, DamageSource.builder(DamageType.GENERIC)
                .withDirectEntity(entity)
                .withCausingEntity(entity)
                .build()
        );
    }
}
