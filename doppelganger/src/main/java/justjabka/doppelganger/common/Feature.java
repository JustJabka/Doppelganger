package justjabka.doppelganger.common;

import net.kyori.adventure.text.Component;
import org.bukkit.Keyed;
import org.jspecify.annotations.NonNull;

public interface Feature extends Keyed, net.kyori.adventure.translation.Translatable {

    @Override
    default @NonNull String translationKey() {
        return getDescriptionId();
    }

    String getDescriptionId();

    default Component getDisplayName() {
        return Component.translatable(translationKey());
    }
}
