package betteradvancements.config;

import betteradvancements.BetterAdvancements;
import betteradvancements.gui.GuiBetterAdvancementTab;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonParseException;

import javax.annotation.Nullable;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Pack-author controlled ordering and visibility for the advancement shortcuts.
 * Existing groups are authoritative: missing entries are never added back.
 */
public final class SidebarAdvancementConfig {
    private static final String FILE_NAME = "sidebar_advancements.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Map<String, List<String>> groups = new LinkedHashMap<>();
    private static boolean loaded;
    private static boolean valid = true;

    private SidebarAdvancementConfig() {}

    public static synchronized void synchronize(Collection<GuiBetterAdvancementTab> tabs) {
        load();
        if (!valid) return;

        Map<String, List<String>> discovered = new TreeMap<>();
        for (GuiBetterAdvancementTab tab : tabs) {
            List<String> ids = new ArrayList<>(tab.getSidebarAdvancementIds());
            Collections.sort(ids);
            discovered.put(tab.getSidebarCategoryId(), ids);
        }

        boolean changed = !configFile().isFile();
        for (Map.Entry<String, List<String>> entry : discovered.entrySet()) {
            if (!groups.containsKey(entry.getKey())) {
                groups.put(entry.getKey(), entry.getValue());
                changed = true;
            }
        }

        if (changed) save();
    }

    @Nullable
    public static synchronized List<String> getOrder(String category) {
        load();
        if (!valid) return null;
        List<String> order = groups.get(category);
        return order == null ? Collections.<String>emptyList() : order;
    }

    private static void load() {
        if (loaded) return;
        loaded = true;
        File file = configFile();
        if (!file.isFile()) return;

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
            new FileInputStream(file), StandardCharsets.UTF_8))) {
            JsonElement root = new JsonParser().parse(reader);
            if (!root.isJsonObject()) throw new JsonParseException("Root must be a JSON object");
            for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject().entrySet()) {
                if (!entry.getValue().isJsonArray()) {
                    throw new JsonParseException("Group '" + entry.getKey() + "' must be an array");
                }
                List<String> ids = new ArrayList<>();
                for (JsonElement element : entry.getValue().getAsJsonArray()) {
                    if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
                        throw new JsonParseException("Group '" + entry.getKey() + "' contains a non-string entry");
                    }
                    ids.add(element.getAsString());
                }
                groups.put(entry.getKey(), ids);
            }
        } catch (IOException | RuntimeException exception) {
            valid = false;
            BetterAdvancements.LOGGER.error("Could not read {}; leaving it untouched", file, exception);
        }
    }

    private static void save() {
        File file = configFile();
        File temp = new File(file.getParentFile(), file.getName() + ".tmp");
        JsonObject root = new JsonObject();
        for (Map.Entry<String, List<String>> entry : groups.entrySet()) {
            JsonArray array = new JsonArray();
            for (String id : entry.getValue()) array.add(id);
            root.add(entry.getKey(), array);
        }

        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(
            new FileOutputStream(temp), StandardCharsets.UTF_8))) {
            GSON.toJson(root, writer);
        } catch (IOException exception) {
            BetterAdvancements.LOGGER.error("Could not write sidebar advancement config {}", file, exception);
            return;
        }

        try {
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            BetterAdvancements.LOGGER.error("Could not install sidebar advancement config {}", file, exception);
        }
    }

    private static File configFile() {
        return new File(ConfigHandler.getConfigDir(), FILE_NAME);
    }
}
