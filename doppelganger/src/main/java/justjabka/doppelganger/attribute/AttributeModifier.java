package justjabka.doppelganger.attribute;

import justjabka.doppelganger.Doppelganger;
import justjabka.doppelganger.common.SerializationCodec;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

// This class is probably gonna be used only for Codec
public class AttributeModifier {
    public static final Codec CODEC = new Codec();

    public static class Codec implements SerializationCodec<org.bukkit.attribute.AttributeModifier> {

        public static final NamespacedKey ID_KEY = Doppelganger.key("id");
        public static final NamespacedKey AMOUNT_KEY = Doppelganger.key("amount");
        public static final NamespacedKey OPERATION_KEY = Doppelganger.key("operation");
        public static final NamespacedKey SLOT_KEY = Doppelganger.key("slot");

        @Override
        public org.bukkit.attribute.@Nullable AttributeModifier read(PersistentDataContainer pdc) {
            if (pdc.isEmpty()) return null;

            final String idStr = pdc.get(ID_KEY, PersistentDataType.STRING);
            if (idStr == null) return null;

            NamespacedKey id = NamespacedKey.fromString(idStr);
            if (id == null) return null;
            
            final double amount = pdc.getOrDefault(AMOUNT_KEY, PersistentDataType.DOUBLE, 0.0);

            final org.bukkit.attribute.AttributeModifier.Operation operation = getOperation(pdc);
            if (operation == null) return null;

            final EquipmentSlotGroup slot = getSlot(pdc);

            if (slot != null) {
                return new org.bukkit.attribute.AttributeModifier(id, amount, operation, slot);
            }

            return new org.bukkit.attribute.AttributeModifier(id, amount, operation);
        }

        @Override
        public void write(PersistentDataContainer pdc, org.bukkit.attribute.AttributeModifier instance) {
            pdc.set(ID_KEY, PersistentDataType.STRING, instance.getKey().toString());
            pdc.set(AMOUNT_KEY, PersistentDataType.DOUBLE, instance.getAmount());
            pdc.set(OPERATION_KEY, PersistentDataType.STRING, Operation.name(instance.getOperation()));
            pdc.set(SLOT_KEY, PersistentDataType.STRING, instance.getSlotGroup().toString());
        }
        
        private org.bukkit.attribute.AttributeModifier.@Nullable Operation getOperation(PersistentDataContainer pdc) {
            String opStr = pdc.get(OPERATION_KEY, PersistentDataType.STRING);
            
            Operation op = Operation.fromName(opStr);
            if (op == null) return null;

            return op.toNative(); 
        }

        private @Nullable EquipmentSlotGroup getSlot(PersistentDataContainer pdc) {
            final String slotStr = pdc.get(SLOT_KEY, PersistentDataType.STRING);
            if (slotStr == null) return null;

            return EquipmentSlotGroup.getByName(slotStr); // idc about internal only
        }
    }
}
