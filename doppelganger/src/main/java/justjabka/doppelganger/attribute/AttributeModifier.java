package justjabka.doppelganger.attribute;

import justjabka.doppelganger.Doppelganger;
import justjabka.doppelganger.common.SerializationCodec;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.jspecify.annotations.Nullable;

import java.util.List;

// This class is probably gonna be used only for Codec
public class AttributeModifier {
    public static final Codec CODEC = new Codec();

    public static class Codec implements SerializationCodec<org.bukkit.attribute.AttributeModifier> {

        public static final NamespacedKey ID_KEY = Doppelganger.key("id");
        public static final NamespacedKey AMOUNT_KEY = Doppelganger.key("amount");
        public static final NamespacedKey OPERATION_KEY = Doppelganger.key("operation");

        // TODO
        @Override
        public org.bukkit.attribute.@Nullable AttributeModifier read(PersistentDataContainer pdc) {
            if (pdc.isEmpty()) return null;


            return null;
        }

        @Override
        public void write(PersistentDataContainer pdc, org.bukkit.attribute.AttributeModifier instance) {

        }

        @Override
        public List<org.bukkit.attribute.AttributeModifier> readList(List<PersistentDataContainer> pdc) {
            return List.of();
        }

        @Override
        public void writeList(PersistentDataContainer pdc, NamespacedKey key, List<org.bukkit.attribute.AttributeModifier> instances) {

        }
    }
}
