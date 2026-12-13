package justjabka.doppelganger.common;

import org.bukkit.Material;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public enum EffectHolder {
    POTION(Material.POTION),
    SPLASH_POTION(Material.SPLASH_POTION),
    LINGERING_POTION(Material.LINGERING_POTION, true),
    TIPPED_ARROW(Material.TIPPED_ARROW);

    public static final PotionEffect TEMP_EFFECT = new PotionEffect(PotionEffectType.UNLUCK, 0, 255, false, false, false);

    private final Material material;
    private final boolean tempEffect;

    EffectHolder(Material holder, boolean tempEffect) {
        this.material = holder;
        this.tempEffect = tempEffect;
    }

    EffectHolder(Material holder) {
        this.material = holder;
        this.tempEffect = false;
    }

    public Material getMaterial() {
        return material;
    }

    public boolean requiresTempEffect() {
        return this.tempEffect;
    }

    @Override
    public String toString() {
        return this.name().toLowerCase();
    }
}
