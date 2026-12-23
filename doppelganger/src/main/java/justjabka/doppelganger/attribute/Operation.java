package justjabka.doppelganger.attribute;

import org.bukkit.attribute.AttributeModifier;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

public enum Operation {
    ADD_VALUE("add_value", 0, AttributeModifier.Operation.ADD_NUMBER),
    ADD_MULTIPLIED_BASE("add_multiplied_base", 1, AttributeModifier.Operation.ADD_SCALAR),
    ADD_MULTIPLIED_TOTAL("add_multiplied_total", 2, AttributeModifier.Operation.MULTIPLY_SCALAR_1);

    private static final Map<String, Operation> NAME_TO_CUSTOM = Arrays.stream(Operation.values())
            .collect(Collectors.toUnmodifiableMap(Operation::getName, operation -> operation));

    private static final Map<AttributeModifier.Operation, Operation> NATIVE_TO_CUSTOM = Arrays.stream(Operation.values())
            .collect(Collectors.toUnmodifiableMap(Operation::toNative, operation -> operation));

    private final String name;
    private final int id;
    private final AttributeModifier.Operation paperNamingIsFuckedUp;

    Operation(final String name, final int id, AttributeModifier.Operation paperNamingIsFuckedUp) {
        this.name = name;
        this.id = id;
        this.paperNamingIsFuckedUp = paperNamingIsFuckedUp;
    }

    @Override
    public String toString() {
        return this.name;
    }

    public String getName() {
        return this.name;
    }

    public int id() {
        return this.id;
    }

    public AttributeModifier.Operation toNative() {
        return this.paperNamingIsFuckedUp;
    }

    public static Operation fromNative(AttributeModifier.Operation operation) {
        return NATIVE_TO_CUSTOM.get(operation);
    }

    public static @Nullable Operation fromName(@Nullable String name) {
        if (name == null) return null;
        return NAME_TO_CUSTOM.get(name);
    }

    public static String name(AttributeModifier.Operation operation) {
        return fromNative(operation).name;
    }

    public static int id(AttributeModifier.Operation operation) {
       return fromNative(operation).id;
    }
}
