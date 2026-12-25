package justjabka.doppelganger.common;

import org.bukkit.NamespacedKey;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Set;

public interface Registry<T> {

    T register(NamespacedKey key, T value);

    @Nullable T get(NamespacedKey key);
    T getOrThrow(NamespacedKey key);

    @Nullable NamespacedKey getKey(T thing);
    NamespacedKey getKeyOrThrow(T thing);

    Collection<T> values();
    Set<NamespacedKey> keys();
}
