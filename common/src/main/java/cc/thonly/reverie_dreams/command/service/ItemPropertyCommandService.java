package cc.thonly.reverie_dreams.command.service;

import cc.thonly.reverie_dreams.command.CommandService;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.impl.RegistryProvider;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class ItemPropertyCommandService implements CommandService {
    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("property")
                .then(property("food", BuiltInRegistryProviders.FOOD_PROPERTY, RDDataComponentTypes.FOOD_PROPERTIES::value))
                .then(property("beverage", BuiltInRegistryProviders.BEVERAGE_PROPERTY, RDDataComponentTypes.BEVERAGE_PROPERTIES::value));
    }

    private static <T> LiteralArgumentBuilder<CommandSourceStack> property(
            String name, RegistryProvider<T> registry, Supplier<DataComponentType<List<T>>> component) {
        return Commands.literal(name).then(BuiltInRegistryProviders.getSuggestProvider(context -> {
            var source = context.getSource();
            var stack = source.getPlayerOrException().getMainHandItem();
            if (stack.isEmpty()) {
                source.sendFailure(Component.translatableWithFallback("command.touhou.item.empty", "Hold an item in your main hand."));
                return 0;
            }
            var id = IdentifierArgument.getId(context, "id");
            T property = registry.findValue(id).orElse(null);
            if (property == null) {
                source.sendFailure(Component.translatableWithFallback("command.touhou.item.unknown_property", "Unknown property: %s", id));
                return 0;
            }
            var properties = new ArrayList<>(stack.getOrDefault(component.get(), List.of()));
            if (!properties.contains(property)) properties.add(property);
            stack.set(component.get(), properties);
            source.sendSuccess(() -> Component.translatableWithFallback("command.touhou.item.property_added", "Added property: %s", id), false);
            return 1;
        }, ResourceKey.createRegistryKey(registry.key().identifier())));
    }
}
