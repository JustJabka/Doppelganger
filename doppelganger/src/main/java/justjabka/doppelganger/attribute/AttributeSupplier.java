package justjabka.doppelganger.attribute;

import com.google.common.collect.ImmutableMap;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.AttributeModifier;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.function.Consumer;

public class AttributeSupplier {
    private final Map<Attribute, AttributeInstance> instances;

    private AttributeSupplier(final Map<Attribute, AttributeInstance> instances) {
        this.instances = instances;
    }

    private AttributeInstance getAttributeInstance(final Attribute attribute) {
        AttributeInstance instance = this.instances.get(attribute);
        if (instance == null) {
            throw new IllegalArgumentException("Can't find attribute " + attribute.getKey());
        } else {
            return instance;
        }
    }

    public double getValue(final Attribute attribute) {
        return this.getAttributeInstance(attribute).getValue();
    }

    public double getBaseValue(final Attribute attribute) {
        return this.getAttributeInstance(attribute).getBaseValue();
    }

    public double getModifierValue(final Attribute attribute, final NamespacedKey id) {
        AttributeModifier modifier = this.getAttributeInstance(attribute).getModifier(id);
        if (modifier == null) {
            throw new IllegalArgumentException("Can't find modifier " + id + " on attribute " + attribute.getKey());
        } else {
            return modifier.getAmount();
        }
    }

    public @Nullable AttributeInstance createInstance(final Consumer<AttributeInstance> onDirty, final Attribute attribute) {
        AttributeInstance template = this.instances.get(attribute);
        if (template == null) {
            return null;
        }

        AttributeInstance result = new AttributeInstance(attribute, onDirty);
        result.replaceFrom(template);
        return result;
    }

    public static AttributeSupplier.Builder builder() {
        return new AttributeSupplier.Builder();
    }

    public boolean hasAttribute(final Attribute attribute) {
        return this.instances.containsKey(attribute);
    }

    public boolean hasModifier(final Attribute attribute, final NamespacedKey modifier) {
        AttributeInstance attributeInstance = this.instances.get(attribute);
        return attributeInstance != null && attributeInstance.getModifier(modifier) != null;
    }

    public static class Builder {
        private final ImmutableMap.Builder<Attribute, AttributeInstance> builder = ImmutableMap.builder();
        private boolean instanceFrozen;

        private AttributeInstance create(final Attribute attribute) {
            AttributeInstance result = new AttributeInstance(attribute, attributeInstance -> {
                if (this.instanceFrozen) {
                    throw new UnsupportedOperationException("Tried to change value for default attribute instance: " + attribute.getKey());
                }
            });
            this.builder.put(attribute, result);
            return result;
        }

        public AttributeSupplier.Builder add(final Attribute attribute) {
            this.create(attribute);
            return this;
        }

        public AttributeSupplier.Builder add(final Attribute attribute, final double baseValue) {
            AttributeInstance result = this.create(attribute);
            result.setBaseValue(baseValue);
            return this;
        }

        public AttributeSupplier build() {
            this.instanceFrozen = true;
            return new AttributeSupplier(this.builder.buildKeepingLast());
        }
    }
}
