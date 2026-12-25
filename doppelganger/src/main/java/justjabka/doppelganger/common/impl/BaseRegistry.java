package justjabka.doppelganger.common.impl;

import justjabka.doppelganger.Doppelganger;
import justjabka.doppelganger.common.Registry;
import org.bukkit.NamespacedKey;
import org.jspecify.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public abstract class BaseRegistry<T> implements Registry<T> {
    protected final Map<NamespacedKey, T> storage = new ConcurrentHashMap<>();

    @Override
    public T register(NamespacedKey key, T thing) {
        if (storage.containsKey(key)) {
            Doppelganger.LOGGER.warn("Value with {} is already registered", key);
        }

        storage.put(key, thing);

        return thing;
    }

    @Override
    public @Nullable T get(NamespacedKey key) {
        return storage.get(key);
    }

    @Override
    public T getOrThrow(NamespacedKey thing) {
        T value = get(thing);

        if (value == null) {
            throw new NoSuchElementException("No value for %s".formatted(thing));
        }

        return value;
    }

    @Override
    public @Nullable NamespacedKey getKey(T thing) {
        for (Map.Entry<NamespacedKey, T> entry : storage.entrySet()) {
            if (!thing.equals(entry.getValue())) continue;
            return entry.getKey();
        }

        return null;
    }

    @Override
    public NamespacedKey getKeyOrThrow(T thing) {
        NamespacedKey key = getKey(thing);

        if (key == null) {
            throw new NoSuchElementException("No key for %s".formatted(thing));
        }

        return key;
    }

    @Override
    public Set<NamespacedKey> keys() {
        return Collections.unmodifiableSet(storage.keySet());
    }

    @Override
    public Collection<T> values() {
        return Collections.unmodifiableCollection(storage.values());
    }
}
