package justjabka.doppelganger.effect;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;

import java.util.ArrayList;
import java.util.List;

public final class EffectHolderItems {

    private EffectHolderItems() {}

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

        PotionContents potionContents = new PotionContents(effects);

        item.setData(DataComponentTypes.POTION_CONTENTS, potionContents.convertToVanilla().addCustomEffects(tempEffects).build());
        item.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay()
                .addHiddenComponents(DataComponentTypes.POTION_CONTENTS)
                .build()
        );

        item.setData(DataComponentTypes.LORE, ItemLore.lore().addLines(potionContents.getTooltip()));

        storeEffectHolder(effects, item);

        return item;
    }

    private static void storeEffectHolder(List<EffectInstance> effects, ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        EffectInstance.Codec.writeList(meta.getPersistentDataContainer(), PotionContents.POTION_CONTENTS_KEY, effects);
        item.setItemMeta(meta);
    }
}
