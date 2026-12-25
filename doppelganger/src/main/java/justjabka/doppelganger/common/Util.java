package justjabka.doppelganger.common;

import org.bukkit.NamespacedKey;
import org.jspecify.annotations.Nullable;

public final class Util {

    private Util() {}

    public static String makeDescriptionId(final String prefix, final @Nullable NamespacedKey location) {
        return location == null ? prefix + ".unregistered_sadface" : prefix + "." + location.namespace() + "." + location.value().replace('/', '.');
    }
}
