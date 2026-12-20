package justjabka.doppelganger.attribute;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableSet;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.AttributeModifier;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public class AttributeInstance {
    private final Attribute attribute;
    private final Map<AttributeModifier.Operation, Map<NamespacedKey, AttributeModifier>> modifiersByOperation = new EnumMap<>(AttributeModifier.Operation.class);
    private final Map<NamespacedKey, AttributeModifier> modifierById = new Object2ObjectArrayMap<>();
    private final Map<NamespacedKey, AttributeModifier> permanentModifiers = new Object2ObjectArrayMap<>();
    private double baseValue;
    private boolean dirty = true;
    private double cachedValue;
    private final Consumer<AttributeInstance> onDirty;

    public AttributeInstance(final Attribute attribute, final Consumer<AttributeInstance> onDirty) {
        this.attribute = attribute;
        this.onDirty = onDirty;
        this.baseValue = attribute.getDefaultValue();
    }

    public Attribute getAttribute() {
        return this.attribute;
    }

    public double getBaseValue() {
        return this.baseValue;
    }

    public void setBaseValue(final double baseValue) {
        if (baseValue == this.baseValue) return;
        this.baseValue = baseValue;
        this.setDirty();
    }

    @VisibleForTesting
    Map<NamespacedKey, AttributeModifier> getModifiers(final AttributeModifier.Operation operation) {
        return this.modifiersByOperation.computeIfAbsent(operation, key -> new Object2ObjectOpenHashMap<>());
    }

    public Set<AttributeModifier> getModifiers() {
        return ImmutableSet.copyOf(this.modifierById.values());
    }

    public Set<AttributeModifier> getPermanentModifiers() {
        return ImmutableSet.copyOf(this.permanentModifiers.values());
    }

    public @Nullable AttributeModifier getModifier(final NamespacedKey id) {
        return this.modifierById.get(id);
    }

    public boolean hasModifier(final NamespacedKey modifier) {
        return this.modifierById.get(modifier) != null;
    }

    private void addModifier(final AttributeModifier modifier) {
        AttributeModifier previous = this.modifierById.putIfAbsent(modifier.getKey(), modifier);
        if (previous != null) {
            throw new IllegalArgumentException("Modifier is already applied on this attribute!");
        }

        this.getModifiers(modifier.getOperation()).put(modifier.getKey(), modifier);
        this.setDirty();
    }

    public void addOrUpdateTransientModifier(final AttributeModifier modifier) {
        AttributeModifier oldModifier = this.modifierById.put(modifier.getKey(), modifier);
        if (modifier != oldModifier) {
            this.getModifiers(modifier.getOperation()).put(modifier.getKey(), modifier);
            this.setDirty();
        }
    }

    public void addTransientModifier(final AttributeModifier modifier) {
        this.addModifier(modifier);
    }

    public void addOrReplacePermanentModifier(final AttributeModifier modifier) {
        this.removeModifier(modifier.getKey());
        this.addModifier(modifier);
        this.permanentModifiers.put(modifier.getKey(), modifier);
    }

    public void addPermanentModifier(final AttributeModifier modifier) {
        this.addModifier(modifier);
        this.permanentModifiers.put(modifier.getKey(), modifier);
    }

    public void addPermanentModifiers(final Collection<AttributeModifier> modifiers) {
        for (AttributeModifier modifier : modifiers) {
            this.addPermanentModifier(modifier);
        }
    }

    protected void setDirty() {
        this.dirty = true;
        this.onDirty.accept(this);
    }

    public void removeModifier(final AttributeModifier modifier) {
        this.removeModifier(modifier.getKey());
    }

    public boolean removeModifier(final NamespacedKey key) {
        AttributeModifier modifier = this.modifierById.remove(key);
        if (modifier == null) {
            return false;
        }

        this.getModifiers(modifier.getOperation()).remove(key);
        this.permanentModifiers.remove(key);
        this.setDirty();
        return true;
    }

    public void removeModifiers() {
        for (AttributeModifier modifier : this.getModifiers()) {
            this.removeModifier(modifier);
        }
    }

    public double getValue() {
        if (this.dirty) {
            this.cachedValue = this.calculateValue();
            this.dirty = false;
        }

        return this.cachedValue;
    }

    private double calculateValue() {
        double base = this.getBaseValue();

        for (AttributeModifier modifier : this.getModifiersOrEmpty(AttributeModifier.Operation.ADD_NUMBER)) {
            base += modifier.getAmount();
        }

        double result = base;

        for (AttributeModifier modifier : this.getModifiersOrEmpty(AttributeModifier.Operation.ADD_SCALAR)) {
            result += base * modifier.getAmount();
        }

        for (AttributeModifier modifier : this.getModifiersOrEmpty(AttributeModifier.Operation.MULTIPLY_SCALAR_1)) {
            result *= 1.0 + modifier.getAmount();
        }

        return this.attribute.sanitizeValue(result);
    }

    private Collection<AttributeModifier> getModifiersOrEmpty(final AttributeModifier.Operation operation) {
        return ((Map)this.modifiersByOperation.getOrDefault(operation, Map.of())).values();
    }

    // TODO: Codec
}
