package com.nebulavisual;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.nebulavisual.module.Module;
import com.nebulavisual.module.ModuleManager;
import com.nebulavisual.util.FriendTracker;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("nebula-visual.json");

    private static final long DEBOUNCE_MS = 1500L;
    private static boolean dirty = false;
    private static long lastDirtyMs = 0L;

    public static class ModuleState {
        public boolean enabled;
        public int keyBind = -1;
        public float scale = 1.0f;
        public int opacity = 85;
    }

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

        public HudPosition watermarkPos = new HudPosition();
        public HudPosition keystrokesPos = new HudPosition();
        public HudPosition cpsPos = new HudPosition();
        public HudPosition armorPos = new HudPosition();
        public HudPosition potionPos = new HudPosition();
        public HudPosition targetPos = new HudPosition();

        public Set<String> friends = new LinkedHashSet<>();
        public Map<String, ModuleState> modules = new LinkedHashMap<>();
    }

    public static class HudPosition {
        public int x = -1;
        public int y = -1;
    }

    private static Data data = new Data();

    public static Data get() {
        return data;
    }

    public static void load() {
        ModuleManager.init();

        if (!Files.exists(CONFIG_PATH)) {
            ensureDefaults();
            syncModulesToData();
            FriendTracker.setFriends(data.friends);
            save();
            return;
        }

        try {
            String json = Files.readString(CONFIG_PATH, StandardCharsets.UTF_8);
            Data loaded = GSON.fromJson(json, Data.class);
            if (loaded != null) {
                data = loaded;
            }
        } catch (IOException ignored) {
        }

        ensureDefaults();
        applyDataToModules();
        FriendTracker.setFriends(data.friends);
        dirty = false;
    }

    public static void save() {
        syncModulesToData();
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(data), StandardCharsets.UTF_8);
            dirty = false;
        } catch (IOException ignored) {
        }
    }

    public static void markDirty() {
        dirty = true;
        lastDirtyMs = System.currentTimeMillis();
    }

    public static void tickSave() {
        if (!dirty) return;
        if (System.currentTimeMillis() - lastDirtyMs >= DEBOUNCE_MS) {
            save();
        }
    }

    private static void ensureDefaults() {
        if (data.friends == null) data.friends = new LinkedHashSet<>();
        if (data.modules == null) data.modules = new LinkedHashMap<>();

        if (data.watermarkPos == null) data.watermarkPos = new HudPosition();
        if (data.keystrokesPos == null) data.keystrokesPos = new HudPosition();
        if (data.cpsPos == null) data.cpsPos = new HudPosition();
        if (data.armorPos == null) data.armorPos = new HudPosition();
        if (data.potionPos == null) data.potionPos = new HudPosition();
        if (data.targetPos == null) data.targetPos = new HudPosition();
    }

    private static void applyDataToModules() {
        boolean hasSavedModules = !data.modules.isEmpty();

        for (Module module : ModuleManager.getAll()) {
            ModuleState state = data.modules.get(module.getId());
            if (state != null) {
                module.setEnabled(state.enabled);
                module.setKeyBind(state.keyBind);
                module.setScale(state.scale);
                module.setOpacity(state.opacity);
            } else if (!hasSavedModules) {
                // Мягкая миграция со старых булевых полей при первом запуске после обновления
                switch (module.getId()) {
                    case "watermark" -> module.setEnabled(data.watermark);
                    case "fps_ping" -> module.setEnabled(data.fpsPing);
                    case "coords" -> module.setEnabled(data.xyz);
                    case "keystrokes" -> module.setEnabled(data.keystrokes);
                    case "cps" -> module.setEnabled(data.cps);
                    case "armor_hud" -> module.setEnabled(data.armorHud);
                    case "potion_hud" -> module.setEnabled(data.potionHud);
                    case "target_hud" -> module.setEnabled(data.targetHud);
                    case "friend_tag" -> module.setEnabled(data.friendTag);
                    default -> { }
                }
            }
        }
    }

    private static void syncModulesToData() {
        ensureDefaults();
        for (Module module : ModuleManager.getAll()) {
            ModuleState state = data.modules.computeIfAbsent(module.getId(), k -> new ModuleState());
            state.enabled = module.isEnabled();
            state.keyBind = module.getKeyBind();
            state.scale = module.getScale();
            state.opacity = module.getOpacity();
        }

        // Держим старые поля в актуальном состоянии для совместимости
        Module watermark = ModuleManager.getById("watermark");
        Module fpsPing = ModuleManager.getById("fps_ping");
        Module coords = ModuleManager.getById("coords");
        Module keystrokes = ModuleManager.getById("keystrokes");
        Module cps = ModuleManager.getById("cps");
        Module armorHud = ModuleManager.getById("armor_hud");
        Module potionHud = ModuleManager.getById("potion_hud");
        Module targetHud = ModuleManager.getById("target_hud");
        Module friendTag = ModuleManager.getById("friend_tag");

        if (watermark != null) data.watermark = watermark.isEnabled();
        if (fpsPing != null) data.fpsPing = fpsPing.isEnabled();
        if (coords != null) data.xyz = coords.isEnabled();
        if (keystrokes != null) data.keystrokes = keystrokes.isEnabled();
        if (cps != null) data.cps = cps.isEnabled();
        if (armorHud != null) data.armorHud = armorHud.isEnabled();
        if (potionHud != null) data.potionHud = potionHud.isEnabled();
        if (targetHud != null) data.targetHud = targetHud.isEnabled();
        if (friendTag != null) data.friendTag = friendTag.isEnabled();
    }

    public static boolean addFriend(String rawName) {
        if (rawName == null) return false;
        String clean = rawName.trim().toLowerCase(Locale.ROOT);
        if (clean.isEmpty() || clean.length() > 16) return false;
        boolean added = data.friends.add(clean);
        if (added) {
            FriendTracker.setFriends(data.friends);
            markDirty();
        }
        return added;
    }

    public static boolean removeFriend(String rawName) {
        if (rawName == null) return false;
        String clean = rawName.trim().toLowerCase(Locale.ROOT);
        boolean removed = data.friends.remove(clean);
        if (removed) {
            FriendTracker.setFriends(data.friends);
            markDirty();
        }
        return removed;
    }

    public static boolean isFriend(String playerName) {
        if (playerName == null) return false;
        return data.friends.contains(playerName.trim().toLowerCase(Locale.ROOT));
    }
}
