package justjabka.doppelganger.effect;

import justjabka.doppelganger.Doppelganger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Color;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.*;

public record PotionContents(List<EffectInstance> effects, Optional<String> customName, Optional<Color> customColor) {

    public static final NamespacedKey POTION_CONTENTS_KEY = Doppelganger.key("potion_contents");

    private static final DecimalFormat ATTRIBUTE_MODIFIER_FORMAT = new DecimalFormat("#.##", DecimalFormatSymbols.getInstance(Locale.ROOT));

    public PotionContents(List<EffectInstance> effects) {
        this(effects, Optional.empty(), Optional.empty());
    }

    public io.papermc.paper.datacomponent.item.PotionContents.Builder convertToVanilla() {
        io.papermc.paper.datacomponent.item.PotionContents.Builder builder = io.papermc.paper.datacomponent.item.PotionContents.potionContents();

        getName().ifPresent(builder::customName);
        getColor().ifPresent(builder::customColor);

        return builder;
    }

    public Optional<String> getName() {
        if (this.customName.isPresent()) return this.customName;
        return this.effects.size() == 1 ? Optional.of(this.effects.getFirst().getEffect().getPotionName()) : Optional.empty();
    }

    public Optional<Color> getColor() {
        if (this.customColor.isPresent()) return this.customColor;

        int red = 0;
        int green = 0;
        int blue = 0;
        int totalWeight = 0;

        for (EffectInstance effect : this.effects) {
            if (!effect.isVisible()) continue;

            Color color = effect.getEffect().getColor();
            int amplifier = effect.getAmplifier() + 1;

            red += amplifier * color.red();
            green += amplifier * color.green();
            blue += amplifier * color.blue();
            totalWeight += amplifier;
        }

        return totalWeight == 0 ? Optional.empty() : Optional.of(Color.fromRGB(red / totalWeight, green / totalWeight, blue / totalWeight));
    }

    public List<Component> getTooltip() {
        final List<Component> lines = new ArrayList<>();
        final List<Map.Entry<Attribute, AttributeModifier>> modifiers = new ArrayList<>();

        for (EffectInstance effect : this.effects) {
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
                Component.translatable(translateKey + operationId(entry.getValue().getOperation()))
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

    private static int operationId(final AttributeModifier.Operation operation) {
        return switch (operation) {
            case ADD_NUMBER -> 0; // vanilla: ADD_VALUE
            case ADD_SCALAR -> 1; // vanilla: ADD_MULTIPLIED_BASE
            case MULTIPLY_SCALAR_1 -> 2; // vanilla: ADD_MULTIPLIED_TOTAL
        };
    }
}
