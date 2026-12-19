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
public class IronSkinEffect extends Effect {

    public IronSkinEffect() {
        addAttributeModifier(Attribute.ARMOR, 3, AttributeModifier.Operation.ADD_NUMBER);
    }

    @Override
    public NamespacedKey getKey() {
        return Mimic.key("iron_skin");
    }

    @Override
    public Color getColor() {
        return Color.YELLOW;
    }

    @Override
    public PotionEffectType.Category getCategory() {
        return PotionEffectType.Category.BENEFICIAL;
    }

    @Override
    protected void onStart(LivingEntity entity, int amplifier) {}

    @Override
    protected void onTick(LivingEntity entity, int amplifier) {}

    @Override
    protected void onMobRemoved(LivingEntity entity) {}
}