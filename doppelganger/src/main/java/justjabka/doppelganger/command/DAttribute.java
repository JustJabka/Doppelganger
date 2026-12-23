package justjabka.doppelganger.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.Dynamic3CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.MessageComponentSerializer;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.EntitySelectorArgumentResolver;
import justjabka.doppelganger.Doppelganger;
import justjabka.doppelganger.attribute.*;
import justjabka.doppelganger.command.argument.AttributeArgument;
import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.jspecify.annotations.NonNull;

import java.util.concurrent.CompletableFuture;

public class DAttribute {
    private static final DynamicCommandExceptionType ERROR_NOT_LIVING_ENTITY = new DynamicCommandExceptionType(
            target -> MessageComponentSerializer.message().serialize(
                    Component.translatable("commands.attribute.failed.entity")
                            .arguments(Component.text(target.toString()))
            )
    );
    private static final Dynamic2CommandExceptionType ERROR_NO_SUCH_ATTRIBUTE = new Dynamic2CommandExceptionType(
            (target, attribute) -> MessageComponentSerializer.message().serialize(
                    Component.translatable("commands.attribute.failed.no_attribute")
                            .arguments(Component.text(target.toString()), Component.text(attribute.toString()))
            )
    );
    private static final Dynamic3CommandExceptionType ERROR_NO_SUCH_MODIFIER = new Dynamic3CommandExceptionType(
            (target, attribute, modifier) -> MessageComponentSerializer.message().serialize(
                    Component.translatable("commands.attribute.failed.no_modifier")
                            .arguments(
                                    Component.text(attribute.toString()),
                                    Component.text(target.toString()),
                                    Component.text(modifier.toString())
                            )
            )
    );
    private static final Dynamic3CommandExceptionType ERROR_MODIFIER_ALREADY_PRESENT = new Dynamic3CommandExceptionType(
            (target, attribute, modifier) -> MessageComponentSerializer.message().serialize(
                    Component.translatable("commands.attribute.failed.modifier_already_present")
                            .arguments(
                                    Component.text(modifier.toString()),
                                    Component.text(target.toString()),
                                    (Component) attribute
                            )
            )
    );
    
    private static ArgumentCommandNode<CommandSourceStack, Double> buildModifierOperations() {
        RequiredArgumentBuilder<CommandSourceStack, Double> valueNode = Commands.argument("value", DoubleArgumentType.doubleArg());

        for (Operation operation : Operation.values()) {
            valueNode.then(Commands.literal(operation.getName())
                    .executes(ctx -> addAttributeModifier(
                            ctx.getSource(),
                            getEntity(ctx),
                            getAttribute(ctx),
                            getId(ctx),
                            DoubleArgumentType.getDouble(ctx, "value"),
                            operation
                    ))
            );
        }

        return valueNode.build();
    }

    public static LiteralCommandNode<CommandSourceStack> build () {
        return Commands.literal("dattribute")
                .requires(ctx -> ctx.getSender().hasPermission("%s.command.dattribute".formatted(Doppelganger.NAMESPACE)))
                .then(Commands.argument("target", ArgumentTypes.entity())
                        .then(Commands.argument("attribute", new AttributeArgument())
                                .then(Commands.literal("get")
                                        .executes(ctx -> getAttributeValue(
                                                ctx.getSource(),
                                                getEntity(ctx),
                                                getAttribute(ctx),
                                                1
                                        ))
                                        .then(Commands.argument("scale", DoubleArgumentType.doubleArg())
                                                .executes(ctx -> getAttributeValue(
                                                        ctx.getSource(),
                                                        getEntity(ctx),
                                                        getAttribute(ctx),
                                                        getScale(ctx)
                                                ))
                                        )
                                )
                                .then(Commands.literal("base")
                                        .then(Commands.literal("get")
                                                .executes(ctx -> getAttributeBase(
                                                        ctx.getSource(),
                                                        getEntity(ctx),
                                                        getAttribute(ctx),
                                                        1
                                                ))
                                                .then(Commands.argument("scale", DoubleArgumentType.doubleArg())
                                                        .executes(ctx -> getAttributeBase(
                                                                ctx.getSource(),
                                                                getEntity(ctx),
                                                                getAttribute(ctx),
                                                                DoubleArgumentType.getDouble(ctx, "scale")
                                                        ))
                                                )
                                        )
                                        .then(Commands.literal("reset")
                                                .executes(ctx -> resetAttributeBase(
                                                        ctx.getSource(),
                                                        getEntity(ctx),
                                                        getAttribute(ctx)
                                                ))
                                        )
                                        .then(Commands.literal("set")
                                                .then(Commands.argument("value", DoubleArgumentType.doubleArg())
                                                        .executes(ctx -> setAttributeBase(
                                                                ctx.getSource(),
                                                                getEntity(ctx),
                                                                getAttribute(ctx),
                                                                DoubleArgumentType.getDouble(ctx, "value")
                                                        ))
                                                )
                                        )
                                )
                                .then(Commands.literal("modifier")
                                        .then(Commands.literal("value")
                                                .then(Commands.literal("add")
                                                        .then(Commands.argument("id", ArgumentTypes.namespacedKey())
                                                                .then(buildModifierOperations())
                                                        )
                                                )
                                                .then(Commands.literal("remove")
                                                        .then(Commands.argument("id", ArgumentTypes.namespacedKey())
                                                                .suggests(DAttribute::suggestEntityAttributeModifiers)
                                                                .executes(ctx -> removeAttributeModifier(
                                                                        ctx.getSource(),
                                                                        getEntity(ctx),
                                                                        getAttribute(ctx),
                                                                        getId(ctx)
                                                                ))
                                                        )
                                                )
                                                .then(Commands.literal("get")
                                                        .then(Commands.argument("id", ArgumentTypes.namespacedKey())
                                                                .suggests(DAttribute::suggestEntityAttributeModifiers)
                                                                .executes(ctx -> getAttributeModifier(
                                                                        ctx.getSource(),
                                                                        getEntity(ctx),
                                                                        getAttribute(ctx),
                                                                        getId(ctx),
                                                                        1
                                                                ))
                                                                .then(Commands.argument("scale", DoubleArgumentType.doubleArg())
                                                                        .executes(ctx -> getAttributeModifier(
                                                                                ctx.getSource(),
                                                                                getEntity(ctx),
                                                                                getAttribute(ctx),
                                                                                getId(ctx),
                                                                                getScale(ctx)
                                                                        ))
                                                                )
                                                        )
                                                )
                                        )
                                )
                        )
                )
                .build();
    }

    private static CompletableFuture<Suggestions> suggestEntityAttributeModifiers(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) throws CommandSyntaxException {
        LivingEntity entity = getEntityWithAttribute(getEntity(ctx), getAttribute(ctx));
        AttributeInstance instance = getAttributeInstance(entity, getAttribute(ctx));

        for (AttributeModifier modifier : instance.getModifiers()) {
            builder.suggest(modifier.getKey().toString());
        }

        return builder.buildFuture();
    }

    private static int getAttributeValue(CommandSourceStack source, LivingEntity target, Attribute attribute, double scale) throws CommandSyntaxException {
        LivingEntity entity = getEntityWithAttribute(target, attribute);
        double result = AttributeManager.getAttributeValue(entity, attribute);

        sendSuccessMessage(source, "commands.attribute.value.get.success", attribute, target, result);

        return (int) (result * scale);
    }

    private static int getAttributeBase(CommandSourceStack source, LivingEntity target, Attribute attribute, double scale) throws CommandSyntaxException {
        LivingEntity entity = getEntityWithAttribute(target, attribute);
        double result = AttributeManager.getAttributeBaseValue(entity, attribute);

        sendSuccessMessage(source, "commands.attribute.base_value.get.success", attribute, target, result);

        return (int) (result * scale);
    }

    private static int setAttributeBase(CommandSourceStack source, LivingEntity target, Attribute attribute, double value) throws CommandSyntaxException {
        getAttributeInstance(target, attribute).setBaseValue(value);
        sendSuccessMessage(source, "commands.attribute.base_value.set.success", attribute, target, value);

        return Command.SINGLE_SUCCESS;
    }

    private static int resetAttributeBase(final CommandSourceStack source, final LivingEntity target, final Attribute attribute) throws CommandSyntaxException {
        if (!AttributeManager.getAttributes(target).resetBaseValue(attribute)) {
            throw ERROR_NO_SUCH_ATTRIBUTE.create(target.getName(), getAttributeDescription(attribute));
        }

        double value = AttributeManager.getAttributeBaseValue(target, attribute);
        sendSuccessMessage(source, "commands.attribute.base_value.reset.success", attribute, target, value);
        return Command.SINGLE_SUCCESS;
    }

    private static int addAttributeModifier(
            final CommandSourceStack source,
            final LivingEntity target,
            final Attribute attribute,
            final NamespacedKey id,
            final double value,
            final Operation operation
    ) throws CommandSyntaxException {
        AttributeInstance attributeInstance = getAttributeInstance(target, attribute);
        AttributeModifier modifier = new AttributeModifier(id, value, operation.toNative());
        if (attributeInstance.hasModifier(id)) {
            throw ERROR_MODIFIER_ALREADY_PRESENT.create(target.getName(), getAttributeDescription(attribute), id);
        }

        attributeInstance.addPermanentModifier(modifier);
        sendSuccessMessage(source, "commands.attribute.modifier.add.success",
                Component.text(id.toString()),
                getAttributeDescription(attribute),
                Component.text(target.getName())
        );

        return Command.SINGLE_SUCCESS;
    }

    private static int removeAttributeModifier(
            final CommandSourceStack source,
            final LivingEntity target,
            final Attribute attribute,
            final NamespacedKey id
    ) throws CommandSyntaxException {
        AttributeInstance attributeInstance = getAttributeInstance(target, attribute);
        if (attributeInstance.removeModifier(id)) {
            sendSuccessMessage(source, "commands.attribute.modifier.remove.success",
                    Component.text(id.toString()),
                    getAttributeDescription(attribute),
                    Component.text(target.getName())
            );

            return Command.SINGLE_SUCCESS;
        } else {
            throw ERROR_NO_SUCH_MODIFIER.create(target.getName(), getAttributeDescription(attribute), id);
        }
    }

    private static int getAttributeModifier(
            final CommandSourceStack source,
            final LivingEntity target,
            final Attribute attribute,
            final NamespacedKey id,
            final double scale
    ) throws CommandSyntaxException {
        LivingEntity livingEntity = getEntityWithAttribute(target, attribute);
        AttributeMap attributes = AttributeManager.getAttributes(livingEntity);

        if (!attributes.hasModifier(attribute, id)) {
            throw ERROR_NO_SUCH_MODIFIER.create(target.getName(), getAttributeDescription(attribute), id);
        }

        double result = attributes.getModifierValue(attribute, id);
        sendSuccessMessage(source, "commands.attribute.modifier.value.get.success",
                Component.text(id.toString()),
                getAttributeDescription(attribute),
                Component.text(target.getName()),
                Component.text(result)
        );

        return (int) (result * scale);
    }

    private static void sendSuccessMessage(CommandSourceStack source, String key, Component... components) {
        source.sendSuccess(() -> Component.translatable(key).arguments(components), false);
    }

   private static void sendSuccessMessage(CommandSourceStack source, String key, Attribute attribute, LivingEntity target, double value) {
        sendSuccessMessage(source, key, getAttributeDescription(attribute), Component.text(target.getName()), Component.text(value));
    }

    private static @NonNull LivingEntity getEntity(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        final EntitySelectorArgumentResolver resolver = ctx.getArgument("target", EntitySelectorArgumentResolver.class);
        Entity entity = resolver.resolve(ctx.getSource()).getFirst();

        if (!(entity instanceof LivingEntity livingEntity)) {
            throw ERROR_NOT_LIVING_ENTITY.create(entity.getName());
        }

        return livingEntity;
    }

    private static LivingEntity getEntityWithAttribute(final LivingEntity entity, final Attribute attribute) throws CommandSyntaxException {
        if (!AttributeManager.getAttributes(entity).hasAttribute(attribute)) {
            throw ERROR_NO_SUCH_ATTRIBUTE.create(entity.getName(), getAttributeDescription(attribute));
        } else {
            return entity;
        }
    }

    private static Attribute getAttribute(CommandContext<CommandSourceStack> ctx) {
        return ctx.getArgument("attribute", Attribute.class);
    }

    private static AttributeInstance getAttributeInstance(final LivingEntity target, final Attribute attribute) throws CommandSyntaxException {
        AttributeInstance instance = AttributeManager.getAttributes(target).getInstance(attribute);

        if (instance == null) {
            throw ERROR_NO_SUCH_ATTRIBUTE.create(target.getName(), getAttributeDescription(attribute));
        } else {
            return instance;
        }
    }

    private static Component getAttributeDescription(final Attribute attribute) {
        return Component.translatable(attribute.translationKey());
    }

    private static double getScale(CommandContext<CommandSourceStack> ctx) {
        return DoubleArgumentType.getDouble(ctx, "scale");
    }

    private static NamespacedKey getId(CommandContext<CommandSourceStack> ctx) {
        return ctx.getArgument("id", NamespacedKey.class);
    }
}
