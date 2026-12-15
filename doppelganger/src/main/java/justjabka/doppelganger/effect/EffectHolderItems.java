package justjabka.doppelganger.effect;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import justjabka.doppelganger.Doppelganger;
import justjabka.doppelganger.common.EffectHolder;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;

import java.util.ArrayList;
import java.util.List;

public final class EffectHolderItems {

    private EffectHolderItems() {}

    public static final NamespacedKey POTION_CONTENTS_KEY = Doppelganger.key("potion_contents");
    public static final NamespacedKey ID_KEY = Doppelganger.key("id");
    public static final NamespacedKey TYPE_KEY = Doppelganger.key("type");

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
            container.set(EffectManager.SHOW_PARTICLES_KEY, PersistentDataType.BOOLEAN, effect.isVisible());

            list.add(container);
        }

        pdc.set(POTION_CONTENTS_KEY, PersistentDataType.LIST.dataContainers(), list);
        item.setItemMeta(meta);
    }
}
