package justjabka.doppelganger;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import io.papermc.paper.datacomponent.item.PotionContents;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import justjabka.doppelganger.common.EffectHolder;
import justjabka.doppelganger.effect.Effect;
import justjabka.doppelganger.effect.EffectInstance;
import justjabka.doppelganger.effect.EffectManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class DoppelgangerItems {

    private DoppelgangerItems() {}

    public static final NamespacedKey EFFECT_HOLDER_KEY = Doppelganger.key("effect_holder");
    public static final NamespacedKey ID_KEY = Doppelganger.key("id");
    public static final NamespacedKey TYPE_KEY = Doppelganger.key("type");

    public static ItemStack createEffectHolder(EffectInstance effect, EffectHolder holder) {
        ItemStack item = new ItemStack(holder.getMaterial());

        Effect effectType = effect.getEffect();

        // Add potion contents
        List<PotionEffect> tempEffects = new ArrayList<>(1);
        if (holder.requiresTempEffect()) {
            tempEffects.add(EffectHolder.TEMP_EFFECT.withDuration(effect.getDuration()));
        }

        item.setData(DataComponentTypes.POTION_CONTENTS, PotionContents.potionContents()
                .addCustomEffects(tempEffects)
                .customColor(effectType.getColor())
                .customName(effectType.getPotionName())
                .build()
        );

        item.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay()
                .addHiddenComponents(DataComponentTypes.POTION_CONTENTS)
                .build()
        );

        item.setData(DataComponentTypes.LORE, ItemLore.lore().addLine(getEffectTooltip(effect)).build());

        storeEffectHolder(effect, holder, item);

        return item;
    }

    private static void storeEffectHolder(EffectInstance effect, EffectHolder holder, ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        PersistentDataContainer container = pdc.getOrDefault(EFFECT_HOLDER_KEY, PersistentDataType.TAG_CONTAINER, pdc.getAdapterContext().newPersistentDataContainer());

        // Store effect holder
        NamespacedKey markerKey = Doppelganger.key(holder.toString());
        container.set(TYPE_KEY, PersistentDataType.STRING, markerKey.asString());

        // Store effect instance
        container.set(ID_KEY, PersistentDataType.STRING, effect.getKey().asString());
        container.set(EffectManager.DURATION_KEY, PersistentDataType.INTEGER, effect.getDuration());
        container.set(EffectManager.AMPLIFIER_KEY, PersistentDataType.INTEGER, effect.getAmplifier());
        container.set(EffectManager.PARTICLES_KEY, PersistentDataType.BOOLEAN, effect.isVisible());

        pdc.set(EFFECT_HOLDER_KEY, PersistentDataType.TAG_CONTAINER, container);
        item.setItemMeta(meta);
    }

    private static Component getEffectTooltip(EffectInstance instance) {
        Effect effect = instance.getEffect();
        int amplifier = instance.getAmplifier();

        Component displayName = effect.getDisplayName();
        Component line = amplifier > 0
                ? Component.translatable("potion.withAmplifier", displayName, Component.translatable("potion.potency." + amplifier))
                : displayName;

        if (!instance.endsWithin(20)) {
            line = Component.translatable("potion.withDuration").arguments(line, formatDuration(instance));
        }

        return line.decoration(TextDecoration.ITALIC, false).color(effect.getCategory().getColor());
    }

    private static Component formatDuration(final EffectInstance instance) {
        final float scale = 1f;

        if (instance.isInfinite()) {
            return Component.translatable("effect.duration.infinite");
        }

        int duration = (int) Math.floor(instance.getDuration() * scale);
        return Component.text(formatTickDuration(duration));
    }

    private static String formatTickDuration(final int ticks) {
        final float tickrate = 20.0f;

        int seconds = (int) Math.floor(ticks / tickrate);
        int minutes = seconds / 60;
        seconds %= 60;
        int hours = minutes / 60;
        minutes %= 60;
        return hours > 0 ? String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, seconds) : String.format(Locale.ROOT, "%02d:%02d", minutes, seconds);
    }
}
