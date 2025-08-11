package me.padej_.hideenchantsbyname;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.command.argument.ItemStackArgumentType;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Logger;

public class HideEnchantsByName implements ClientModInitializer {
    private static final Logger LOGGER = Logger.getLogger("Hide Enchants By Name");
    public static final Set<HiddenRule> hiddenRules = new HashSet<>();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = Path.of("config", "hidden_items.json");

    @Override
    public void onInitializeClient() {
        loadConfig();

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommandManager.literal("hide-glint")
                    .then(ClientCommandManager.literal("hide")
                            .then(ClientCommandManager.argument("itemName", StringArgumentType.string())
                                    .executes(ctx -> executeCommand(
                                            true,
                                            StringArgumentType.getString(ctx, "itemName"),
                                            null))
                                    .then(ClientCommandManager.argument("item", ItemStackArgumentType.itemStack(registryAccess))
                                            .executes(ctx -> executeCommand(
                                                    true,
                                                    StringArgumentType.getString(ctx, "itemName"),
                                                    ItemStackArgumentType.getItemStackArgument(ctx, "item").getItem())))))
                    .then(ClientCommandManager.literal("show")
                            .then(ClientCommandManager.argument("itemName", StringArgumentType.string())
                                    .executes(ctx -> executeCommand(
                                            false,
                                            StringArgumentType.getString(ctx, "itemName"),
                                            null))
                                    .then(ClientCommandManager.argument("item", ItemStackArgumentType.itemStack(registryAccess))
                                            .executes(ctx -> executeCommand(
                                                    false,
                                                    StringArgumentType.getString(ctx, "itemName"),
                                                    ItemStackArgumentType.getItemStackArgument(ctx, "item").getItem())))))
                    .then(ClientCommandManager.literal("list")
                            .executes(ctx -> listRules()))
            );
        });
    }

    private int executeCommand(boolean hide, String name, Item item) {
        HiddenRule rule = new HiddenRule(name, item != null ? Registries.ITEM.getId(item) : null);

        if (hide) {
            hiddenRules.add(rule);
            MinecraftClient.getInstance().player.sendMessage(Text.literal("Скрыт глянец для " + rule), false);
        } else {
            hiddenRules.remove(rule);
            MinecraftClient.getInstance().player.sendMessage(Text.literal("Возвращён глянец для " + rule), false);
        }

        saveConfig();
        return 1;
    }

    private int listRules() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (hiddenRules.isEmpty()) {
            client.player.sendMessage(Text.literal("Нет скрытых правил."), false);
        } else {
            client.player.sendMessage(Text.literal("Список скрытых правил:"), false);
            for (HiddenRule rule : hiddenRules) {
                client.player.sendMessage(Text.literal("- " + rule), false);
            }
        }
        return 1;
    }

    private void loadConfig() {
        File file = CONFIG_PATH.toFile();
        if (!file.exists()) return;
        try (FileReader reader = new FileReader(file)) {
            Type setType = new TypeToken<Set<HiddenRule>>() {
            }.getType();
            Set<HiddenRule> loaded = GSON.fromJson(reader, setType);
            if (loaded != null) hiddenRules.addAll(loaded);
        } catch (Exception e) {
            LOGGER.warning(e.getLocalizedMessage());
        }
    }

    private void saveConfig() {
        try {
            File file = CONFIG_PATH.toFile();
            file.getParentFile().mkdirs();
            try (FileWriter writer = new FileWriter(file)) {
                GSON.toJson(hiddenRules, writer);
            }
        } catch (Exception e) {
            LOGGER.warning(e.getLocalizedMessage());
        }
    }

    public static class HiddenRule {
        public String name;
        public Identifier itemId; // null = все предметы с таким именем

        public HiddenRule(String name, Identifier itemId) {
            this.name = name;
            this.itemId = itemId;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof HiddenRule other)) return false;
            return Objects.equals(name, other.name) && Objects.equals(itemId, other.itemId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(name, itemId);
        }

        @Override
        public String toString() {
            return (itemId != null ? itemId.toString() : "*") + " -> " + name;
        }
    }
}

