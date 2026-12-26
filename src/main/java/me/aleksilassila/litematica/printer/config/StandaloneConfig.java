package me.aleksilassila.litematica.printer.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import me.aleksilassila.litematica.printer.Printer;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Without Litematica: the settings live in {@code config/litematica-printer.json}. */
public final class StandaloneConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private StandaloneConfig() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("litematica-printer.json");
    }

    public static void init() {
        load();
        Settings.onChanged = StandaloneConfig::save;
        Settings.toggleMessage = (option, value) -> Messages.toggled(option.name, value);
    }

    private static void load() {
        if (!Files.exists(file())) {
            return;
        }
        try {
            JsonObject json = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
            for (Option<?> option : Settings.all()) {
                JsonElement element = json.get(option.name);
                if (element != null) {
                    read(option, element);
                }
            }
        } catch (IOException | RuntimeException e) {
            Printer.LOGGER.warn("Could not read {}, using the defaults for the rest: {}", file(), e.toString());
        }
    }

    @SuppressWarnings("unchecked")
    private static void read(Option<?> option, JsonElement element) {
        if (option.def instanceof Boolean) {
            ((Option<Boolean>) option).set(element.getAsBoolean());
        } else if (option.def instanceof Integer) {
            ((Option<Integer>) option).set((int) Math.clamp(element.getAsInt(), option.min, option.max));
        } else if (option.def instanceof Double) {
            ((Option<Double>) option).set(Math.clamp(element.getAsDouble(), option.min, option.max));
        } else if (option.def instanceof String) {
            ((Option<String>) option).set(element.getAsString());
        } else if (option.def instanceof List) {
            ((Option<List<String>>) option).set(element.getAsJsonArray().asList().stream().map(JsonElement::getAsString).toList());
        }
    }

    public static void save() {
        JsonObject json = new JsonObject();
        for (Option<?> option : Settings.all()) {
            Object value = option.get();
            if (value instanceof Boolean b) {
                json.add(option.name, new JsonPrimitive(b));
            } else if (value instanceof Number n) {
                json.add(option.name, new JsonPrimitive(n));
            } else if (value instanceof String s) {
                json.add(option.name, new JsonPrimitive(s));
            } else if (value instanceof List<?> list) {
                JsonArray array = new JsonArray();
                list.forEach(entry -> array.add(String.valueOf(entry)));
                json.add(option.name, array);
            }
        }
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(json));
        } catch (IOException e) {
            Printer.LOGGER.warn("Could not write {}: {}", file(), e.toString());
        }
    }
}
