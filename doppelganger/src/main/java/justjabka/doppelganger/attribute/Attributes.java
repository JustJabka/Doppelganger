package justjabka.doppelganger.attribute;

import justjabka.doppelganger.Doppelganger;
import justjabka.doppelganger.DoppelgangerRegistries;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.UnknownNullability;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public class Attributes {

    public static final NamespacedKey ATTRIBUTES_KEY = new NamespacedKey(Doppelganger.NAMESPACE, "attributes");

    private final UUID uuid;
    private final AttributeMap attributes;

    public Attributes(UUID uuid) {
        this.uuid = uuid;
        this.attributes = createAttributes();
    }

    private LivingEntity entity() {
        Entity entity = Bukkit.getEntity(this.uuid);

        if (entity == null) {
            throw new RuntimeException("Invalid Entity or UUID");
        }

        return (LivingEntity) entity;
    }

    // TODO: create plugin config with per-entity attributes
    public AttributeMap createAttributes() {
        AttributeSupplier.Builder builder = AttributeSupplier.builder();
        for (Attribute attribute : DoppelgangerRegistries.ATTRIBUTES.values()) {
            builder.add(attribute);
        }

        return new AttributeMap(builder.build());
    }

    public @Nullable AttributeInstance getAttribute(final Attribute attribute) {
        return getAttributes().getInstance(attribute);
    }

    public double getAttributeValue(final Attribute attribute) {
        return getAttributes().getValue(attribute);
    }

    public double getAttributeBaseValue(final Attribute attribute) {
        return getAttributes().getBaseValue(attribute);
    }

    public AttributeMap getAttributes() {
        return this.attributes;
    }

    protected void readData() {
        PersistentDataContainer pdc = entity().getPersistentDataContainer();

        List<AttributeInstance.Packed> attributes = AttributeInstance.Packed.CODEC.readList(
                pdc.getOrDefault(ATTRIBUTES_KEY, PersistentDataType.LIST.dataContainers(), List.of())
        );

        if (attributes.isEmpty()) return;

        getAttributes().apply(attributes);
    }

    protected void writeData() {
        PersistentDataContainer pdc = entity().getPersistentDataContainer();

        AttributeInstance.Packed.CODEC.writeList(pdc, ATTRIBUTES_KEY, getAttributes().pack());
    }
}
