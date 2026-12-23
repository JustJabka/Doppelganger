package justjabka.doppelganger.command.argument;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import justjabka.doppelganger.Doppelganger;
import justjabka.doppelganger.DoppelgangerRegistries;
import justjabka.doppelganger.attribute.Attribute;
import justjabka.doppelganger.common.Registry;
import org.bukkit.NamespacedKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public class AttributeArgument extends CustomRegistryArgument<Attribute> {

    @Override
    public Registry<Attribute> getRegistry() {
        return DoppelgangerRegistries.ATTRIBUTES;
    }

    @Override
    public Attribute convert(NamespacedKey nativeType) throws CommandSyntaxException {
        NamespacedKey key = NamespacedKey.fromString(nativeType.asString(), Doppelganger.getInstance());

        if (key == null) {
            throw new IllegalArgumentException("Unknown attribute");
        }

        return getRegistry().getOrThrow(key);
    }
}
