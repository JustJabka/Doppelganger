package justjabka.doppelganger.common;

import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.List;

@NullMarked
public interface SerializationCodec<T> {

    @Nullable T read(PersistentDataContainer pdc);

    void write(PersistentDataContainer pdc, T instance);

    List<T> readList(List<PersistentDataContainer> pdc);

    void writeList(PersistentDataContainer pdc, NamespacedKey key, List<T> instances);
}
