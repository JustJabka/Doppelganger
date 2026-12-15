package justjabka.doppelganger.effect;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import io.papermc.paper.datacomponent.item.PotionContents;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import justjabka.doppelganger.Doppelganger;
import justjabka.doppelganger.common.EffectHolder;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class EffectHolderItems {

    private EffectHolderItems() {}

    public static final NamespacedKey POTION_CONTENTS_KEY = Doppelganger.key("potion_contents");
    public static final NamespacedKey ID_KEY = Doppelganger.key("id");
    public static final NamespacedKey TYPE_KEY = Doppelganger.key("type");

    private static final DecimalFormat ATTRIBUTE_MODIFIER_FORMAT = new DecimalFormat("#.##", DecimalFormatSymbols.getInstance(Locale.ROOT));

    public static ItemStack createEffectHolder(EffectInstance effect, EffectHolder holder) {
        return createEffectHolder(List.of(effect), holder);
    }

    public static ItemStack createEffectHolder(List<EffectInstance> effects, EffectHolder holder) {
        ItemStack item = new ItemStack(holder.getMaterial());

        // Add potion contents
        List<PotionEffect> tempEffects = new ArrayList<>();
        for (EffectInstance effect : effects) {
            if (!holder.requiresTempEffect()) continue;
            tempEffects.add(EffectHolder.TEMP_EFFECT.withDuration(effect.getDuration()));
        }

        PotionContents.Builder potionContents = PotionContents.potionContents()
                .addCustomEffects(tempEffects);

        Color color = getColor(effects);
        if (color != null) {
            potionContents.customColor(color);
        }

        String name = getName(effects);
        if (name != null) {
            potionContents.customName(name);
        }

        item.setData(DataComponentTypes.POTION_CONTENTS, potionContents.build());

        item.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay()
                .addHiddenComponents(DataComponentTypes.POTION_CONTENTS)
                .build()
        );

        item.setData(DataComponentTypes.LORE, ItemLore.lore().addLines(getTooltip(effects)).build());

        storeEffectHolder(effects, holder, item);

        return item;
    }

    private static void storeEffectHolder(List<EffectInstance> effects, EffectHolder holder, ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        List<PersistentDataContainer> list = new ArrayList<>();

        for (EffectInstance effect : effects) {

            PersistentDataContainer container = pdc.getAdapterContext().newPersistentDataContainer();

            // Store potion contents
            NamespacedKey markerKey = Doppelganger.key(holder.toString());
            container.set(TYPE_KEY, PersistentDataType.STRING, markerKey.asString());

            // Store effect instance
            container.set(ID_KEY, PersistentDataType.STRING, effect.getKey().asString());
            container.set(EffectManager.DURATION_KEY, PersistentDataType.INTEGER, effect.getDuration());
            container.set(EffectManager.AMPLIFIER_KEY, PersistentDataType.INTEGER, effect.getAmplifier());
            container.set(EffectManager.PARTICLES_KEY, PersistentDataType.BOOLEAN, effect.isVisible());

            list.add(container);
        }

        pdc.set(POTION_CONTENTS_KEY, PersistentDataType.LIST.dataContainers(), list);
        item.setItemMeta(meta);
    }

    private static Color getColor(List<EffectInstance> effects) {
        int red = 0;
        int green = 0;
        int blue = 0;
        int totalWeight = 0;

        for (EffectInstance effect : effects) {
            if (!effect.isVisible()) continue;

            Color color = effect.getEffect().getColor();
            int amplifier = effect.getAmplifier() + 1;

            red += amplifier * color.red();
            green += amplifier * color.green();
            blue += amplifier * color.blue();
            totalWeight += amplifier;
        }

        return totalWeight == 0 ? null : Color.fromRGB(red / totalWeight, green / totalWeight, blue / totalWeight);
    }

    private static String getName(List<EffectInstance> effects) {
        if (effects.size() == 1) {
            return effects.getFirst().getEffect().getPotionName();
        }

        return null;
    }

    private static List<Component> getTooltip(List<EffectInstance> effects) {
        List<Map.Entry<Attribute, AttributeModifier>> modifiers = new ArrayList<>();

        final List<Component> lines = new ArrayList<>();
        for (EffectInstance effect : effects) {
            effect.getEffect().createModifiers(effect.getAmplifier(), (attribute, modifier) ->
                    modifiers.add(Map.entry(attribute, modifier))
            );
            lines.add(getEffectTooltip(effect));
        }

        if (!modifiers.isEmpty()) {
            lines.add(Component.empty());
            lines.add(Component.translatable("potion.whenDrank")
                    .color(NamedTextColor.DARK_PURPLE)
                    .decoration(TextDecoration.ITALIC, false)
            );

            for (var entry : modifiers) {
                AttributeModifier modifier = entry.getValue();
                double amount = modifier.getAmount();
                double displayAmount;
                if (modifier.getOperation() != AttributeModifier.Operation.ADD_SCALAR && modifier.getOperation() != AttributeModifier.Operation.MULTIPLY_SCALAR_1) {
                    displayAmount = amount;
                } else {
                    displayAmount = amount * 100.0;
                }

                if (amount > 0.0) {
                    addAttributeTooltip(entry, lines, displayAmount, true);
                } else if (amount < 0.0) {
                    displayAmount *= -1.0;
                    addAttributeTooltip(entry, lines, displayAmount, false);
                }
            }
        }

        return lines;
    }

    private static void addAttributeTooltip(Map.Entry<Attribute, AttributeModifier> entry, List<Component> lines, double displayAmount, boolean positive) {
        final String translateKey = positive ? "attribute.modifier.plus." : "attribute.modifier.take.";

        lines.add(
                Component.translatable(translateKey + entry.getValue().getOperation().ordinal()) // bad solution, but it works
                        .arguments(
                                Component.text(ATTRIBUTE_MODIFIER_FORMAT.format(displayAmount)),
                                Component.translatable(entry.getKey().translationKey())
                        )
                        .color(positive ? NamedTextColor.BLUE : NamedTextColor.RED)
                        .decoration(TextDecoration.ITALIC, false)
        );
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
