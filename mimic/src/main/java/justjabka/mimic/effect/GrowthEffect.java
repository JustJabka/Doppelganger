package justjabka.mimic.effect;

import justjabka.doppelganger.effect.Effect;
import justjabka.mimic.Mimic;
import org.bukkit.Color;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.LivingEntity;
import org.bukkit.potion.PotionEffectType;
import org.jspecify.annotations.NullMarked;

@NullMarked
public class GrowthEffect extends Effect {

    public GrowthEffect() {
        addAttributeModifier(Attribute.SCALE, 0.25, AttributeModifier.Operation.ADD_SCALAR);
    }

    @Override
    public NamespacedKey getKey() {
        return Mimic.key("growth");
    }

    @Override
    public Color getColor() {
        return Color.PURPLE;
    }

    @Override
    public PotionEffectType.Category getCategory() {
        return PotionEffectType.Category.NEUTRAL;
    }

    @Override
    protected void onStart(LivingEntity entity, int amplifier) {}

    @Override
    protected void onTick(LivingEntity entity, int amplifier) {}

    @Override
    protected void onMobRemoved(LivingEntity entity) {}
}
