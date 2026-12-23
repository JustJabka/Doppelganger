package justjabka.doppelganger.attribute;

import org.bukkit.Bukkit;
import org.bukkit.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class AttributeManager {

    private AttributeManager() {}

    private static final Map<UUID, Attributes> ATTRIBUTES = new HashMap<>();

    private static Attributes getAttributesObject(final LivingEntity entity) {
        return ATTRIBUTES.computeIfAbsent(entity.getUniqueId(), Attributes::new);
    }

    public static @Nullable AttributeInstance getAttribute(final LivingEntity entity, final Attribute attribute) {
        return getAttributesObject(entity).getAttribute(attribute);
    }

    public static double getAttributeValue(final LivingEntity entity, final Attribute attribute) {
        return getAttributesObject(entity).getAttributeValue(attribute);
    }

    public static double getAttributeBaseValue(final LivingEntity entity, final Attribute attribute) {
        return getAttributesObject(entity).getAttributeBaseValue(attribute);
    }

    public static AttributeMap getAttributes(final LivingEntity entity) {
        return getAttributesObject(entity).getAttributes();
    }

    // Internal API
    public static void readData(final LivingEntity entity) {
        getAttributesObject(entity).readData();
    }

    public static void tickAttributes() {
        var it = ATTRIBUTES.entrySet().iterator();

        while (it.hasNext()) {
            UUID uuid = it.next().getKey();

            if (Bukkit.getEntity(uuid) instanceof LivingEntity entity) {
                getAttributesObject(entity).writeData();
            } else {
                it.remove();
            }
        }
    }

    public static void removeAllAttributesNoUpdate(final LivingEntity entity) {
        ATTRIBUTES.remove(entity.getUniqueId());
    }
}
