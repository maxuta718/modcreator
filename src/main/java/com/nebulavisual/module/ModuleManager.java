package com.nebulavisual.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ModuleManager {
    private static final List<Module> MODULES = new ArrayList<>();
    private static final Map<String, Module> BY_ID = new LinkedHashMap<>();
    private static boolean initialized = false;

    private ModuleManager() {
    }

    public static void init() {
        if (initialized) return;
        initialized = true;

        // HUD -> Info
        register(new Module("watermark", "Watermark", ModuleCategory.HUD, "Info", true));
        register(new Module("coords", "Coordinates & Dir", ModuleCategory.HUD, "Info", true));
        register(new Module("server_info", "Server Info", ModuleCategory.HUD, "Info", false));

        // HUD -> Counters
        register(new Module("fps_ping", "FPS & Ping", ModuleCategory.HUD, "Counters", true));
        register(new Module("cps", "CPS Counter", ModuleCategory.HUD, "Counters", true));
        register(new Module("keystrokes", "Keystrokes", ModuleCategory.HUD, "Counters", true));

        // HUD -> Combat
        register(new Module("armor_hud", "Armor HUD", ModuleCategory.HUD, "Combat", true));
        register(new Module("potion_hud", "Potion HUD", ModuleCategory.HUD, "Combat", true));
        register(new Module("target_hud", "Target HUD", ModuleCategory.HUD, "Combat", true));
        register(new Module("consumables_hud", "Totem / Arrow Count", ModuleCategory.HUD, "Combat", false));

        // Visuals -> World
        register(new Module("fullbright", "Fullbright", ModuleCategory.VISUALS, "World", false));
        register(new Module("no_fog", "No Fog", ModuleCategory.VISUALS, "World", false));
        register(new Module("weather_time", "Weather / Time", ModuleCategory.VISUALS, "World", false));

        // Visuals -> Entities
        register(new Module("friend_tag", "Friend Tag", ModuleCategory.VISUALS, "Entities", true));
        register(new Module("nametags_plus", "Nametags+", ModuleCategory.VISUALS, "Entities", false));
        register(new Module("hitbox_preview", "Hitbox Preview", ModuleCategory.VISUALS, "Entities", false));

        // PvP -> Combat
        register(new Module("no_friend_hit", "No Friend Hit", ModuleCategory.PVP, "Combat", true));
        register(new Module("armor_alert", "Armor Alert", ModuleCategory.PVP, "Combat", true));
        register(new Module("cooldown_hud", "Cooldown Indicator", ModuleCategory.PVP, "Combat", false));
        register(new Module("combo_counter", "Combo Counter", ModuleCategory.PVP, "Combat", false));
        register(new Module("threat_arrows", "Threat Arrows", ModuleCategory.PVP, "Combat", false));

        // Friends -> List
        register(new Module("friend_join_alert", "Friend Join Alert", ModuleCategory.FRIENDS, "List", true));
        register(new Module("friend_leave_alert", "Friend Leave Alert", ModuleCategory.FRIENDS, "List", false));
        register(new Module("ally_target_mark", "Ally Mark in Target", ModuleCategory.FRIENDS, "List", true));

        // Interface -> Theme & Layout
        register(new Module("rounded_ui", "Rounded UI", ModuleCategory.INTERFACE, "Theme", true));
        register(new Module("compact_cards", "Compact Cards", ModuleCategory.INTERFACE, "Theme", false));
        register(new Module("text_shadow", "Text Shadow", ModuleCategory.INTERFACE, "Theme", true));
        register(new Module("snap_to_grid", "Snap to Grid", ModuleCategory.INTERFACE, "Layout", true));
    }

    public static void register(Module module) {
        MODULES.add(module);
        BY_ID.put(module.getId(), module);
    }

    public static List<Module> getAll() {
        return Collections.unmodifiableList(MODULES);
    }

    public static Module getById(String id) {
        return BY_ID.get(id);
    }

    public static boolean isEnabled(String id) {
        Module module = BY_ID.get(id);
        return module != null && module.isEnabled();
    }

    public static List<Module> getByCategory(ModuleCategory category, String subCategory) {
        List<Module> result = new ArrayList<>();
        boolean allSubs = subCategory == null || "All".equalsIgnoreCase(subCategory);
        for (Module module : MODULES) {
            if (module.getCategory() != category) continue;
            if (allSubs || subCategory.equalsIgnoreCase(module.getSubCategory())) {
                result.add(module);
            }
        }
        return result;
    }
}