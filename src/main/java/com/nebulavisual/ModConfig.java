package com.nebulavisual;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("nebula-visual.json");

    public static class Data {
        public boolean watermark = true;
        public boolean fpsPing = true;
        public boolean xyz = true;
        public boolean keystrokes = true;
        public boolean cps = true;
        public boolean armorHud = true;
        public boolean potionHud = true;
        public boolean targetHud = true;
        public boolean friendTag = true;
        public Set<String> friends = new LinkedHashSet<>();
    }

    private static Data data = new Data();

    public static Data get() {
        return data;
    }

    public static void load() {
        if (!Files.exists(CONFIG_PATH)) {
            save();
            return;
        }
        try {
            String json = Files.readString(CONFIG_PATH, StandardCharsets.UTF_8);
            Data loaded = GSON.fromJson(json, Data.class);
            if (loaded != null) {
                data = loaded;
                if (data.friends == null) {
                    data.friends = new LinkedHashSet<>();
                }
            }
        } catch (IOException ignored) {
        }
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(data), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    public static boolean addFriend(String rawName) {
        if (rawName == null) return false;
        String clean = rawName.trim().toLowerCase(Locale.ROOT);
        if (clean.isEmpty() || clean.length() > 16) return false;
        boolean added = data.friends.add(clean);
        if (added) save();
        return added;
    }

    public static boolean removeFriend(String rawName) {
        if (rawName == null) return false;
        String clean = rawName.trim().toLowerCase(Locale.ROOT);
        boolean removed = data.friends.remove(clean);
        if (removed) save();
        return removed;
    }

    public static boolean isFriend(String playerName) {
        if (playerName == null) return false;
        return data.friends.contains(playerName.trim().toLowerCase(Locale.ROOT));
    }
}