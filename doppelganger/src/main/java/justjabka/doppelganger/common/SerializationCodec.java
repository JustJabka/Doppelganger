package justjabka.doppelganger.common;

import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@NullMarked
public interface SerializationCodec<T> {

    @Nullable T read(PersistentDataContainer pdc);

    void write(PersistentDataContainer pdc, T instance);

    default List<T> readList(List<PersistentDataContainer> pdc) {
        List<T> list = new ArrayList<>();
        if (pdc.isEmpty()) return list;

        for (PersistentDataContainer container : pdc) {
            if (container.isEmpty()) continue;

            T instance = read(container);
            if (instance == null) continue;

            list.add(instance);
        }

        return List.copyOf(list);
    }

    default void writeList(PersistentDataContainer pdc, NamespacedKey key, List<T> instances) {
        List<PersistentDataContainer> list = new ArrayList<>();

        for (T instance : instances) {
            PersistentDataContainer container = pdc.getAdapterContext().newPersistentDataContainer();
            write(container, instance);
            list.add(container);
        }

        pdc.set(key, PersistentDataType.LIST.dataContainers(), list);
    }
}
