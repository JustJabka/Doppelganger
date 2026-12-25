package justjabka.mimic.effect;

import justjabka.doppelganger.effect.Effect;
import org.bukkit.Color;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.LivingEntity;
import org.bukkit.potion.PotionEffectType;
import org.jspecify.annotations.NullMarked;

@NullMarked
public class FreezingEffect extends Effect {

    public FreezingEffect(NamespacedKey key) {
        super(key, PotionEffectType.Category.HARMFUL, Color.TEAL);
    }

    @Override
    public void onTick(final LivingEntity entity, final int amplifier) {
        final int amount = 3 + amplifier;
        entity.setFreezeTicks(entity.getFreezeTicks() + amount);
    }
}
