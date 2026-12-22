package justjabka.doppelganger.attribute;

import org.bukkit.attribute.AttributeModifier;

public enum Operation {
    ADD_VALUE("add_value", 0, AttributeModifier.Operation.ADD_NUMBER),
    ADD_MULTIPLIED_BASE("add_multiplied_base", 1, AttributeModifier.Operation.ADD_SCALAR),
    ADD_MULTIPLIED_TOTAL("add_multiplied_total", 2, AttributeModifier.Operation.MULTIPLY_SCALAR_1);

    private final String name;
    private final int id;
    private final AttributeModifier.Operation paperNamingIsFuckedUp;

    Operation(final String name, final int id, AttributeModifier.Operation paperNamingIsFuckedUp) {
        this.name = name;
        this.id = id;
        this.paperNamingIsFuckedUp = paperNamingIsFuckedUp;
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
        for (Operation op : Operation.values()) {
            if (op.paperNamingIsFuckedUp != operation) continue;
            return op;
        }

        return ADD_VALUE;
    }

    public static int nativeId(AttributeModifier.Operation operation) {
       return fromNative(operation).id;
    }
}
