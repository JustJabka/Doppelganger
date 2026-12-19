package justjabka.mimic.effect;

import justjabka.doppelganger.effect.Effect;
import justjabka.mimic.Mimic;
import org.bukkit.Color;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.LivingEntity;
import org.bukkit.potion.PotionEffectType;
import org.jspecify.annotations.NullMarked;

@NullMarked
public class FreezingEffect extends Effect {

    @Override
    public NamespacedKey getKey() {
        return Mimic.key("freezing");
    }

    @Override
    public Color getColor() {
        return Color.TEAL;
    }

    @Override
    public PotionEffectType.Category getCategory() {
        return PotionEffectType.Category.HARMFUL;
    }

    @Override
    protected void onStart(LivingEntity entity, int amplifier) {}

    @Override
    protected void onTick(LivingEntity entity, int amplifier) {
        final int amount = 3 + amplifier;
        entity.setFreezeTicks(entity.getFreezeTicks() + amount);
    }

    @Override
    protected void onMobRemoved(LivingEntity entity) {}
}
