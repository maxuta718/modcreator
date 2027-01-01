package com.nebulavisual.util;

import com.nebulavisual.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;

import java.util.Collection;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public final class FriendTracker {
    private static final Set<String> ONLINE_FRIENDS_LOWER = new HashSet<>();
    private static final Set<String> FRIENDS_LOWER = new HashSet<>();
    private static int tickCounter = 0;

    private FriendTracker() {
    }

    public static void setFriends(Collection<String> friends) {
        FRIENDS_LOWER.clear();
        if (friends == null) return;
        for (String name : friends) {
            if (name != null && !name.isBlank()) {
                FRIENDS_LOWER.add(name.trim().toLowerCase(Locale.ROOT));
            }
        }
    }

    public static boolean isFriend(String name) {
        if (name == null || name.isBlank()) return false;
        return FRIENDS_LOWER.contains(name.toLowerCase(Locale.ROOT));
    }

    public static void tick(MinecraftClient client) {
        if (client == null || client.player == null || client.getNetworkHandler() == null) {
            ONLINE_FRIENDS_LOWER.clear();
            tickCounter = 0;
            return;
        }

        if (++tickCounter < 20) {
            return;
        }
        tickCounter = 0;

        boolean notifyJoin = ModuleManager.isEnabled("friend_join_alert");
        boolean notifyLeave = ModuleManager.isEnabled("friend_leave_alert");
        if (!notifyJoin && !notifyLeave) {
            return;
        }

        Set<String> currentLower = new HashSet<>();
        for (PlayerListEntry entry : client.getNetworkHandler().getPlayerList()) {
            String rawName = extractProfileName(entry);
            if (rawName == null || rawName.isBlank()) continue;

            String lower = rawName.toLowerCase(Locale.ROOT);
            if (!FRIENDS_LOWER.contains(lower)) continue;

            currentLower.add(lower);
            if (notifyJoin && !ONLINE_FRIENDS_LOWER.contains(lower)) {
                client.player.sendMessage(
                        Text.literal("§d[Nebula] §fДруг §a" + rawName + " §fзашёл на сервер"),
                        false
                );
            }
        }

        if (notifyLeave) {
            for (String prevLower : ONLINE_FRIENDS_LOWER) {
                if (!currentLower.contains(prevLower)) {
                    client.player.sendMessage(
                            Text.literal("§d[Nebula] §fДруг §c" + prevLower + " §fвышел"),
                            false
                    );
                }
            }
        }

        ONLINE_FRIENDS_LOWER.clear();
        ONLINE_FRIENDS_LOWER.addAll(currentLower);
    }

    private static String extractProfileName(PlayerListEntry entry) {
        if (entry == null) return null;
        Object profile = entry.getProfile();
        if (profile != null) {
            for (String methodName : new String[]{"name", "getName"}) {
                try {
                    var method = profile.getClass().getMethod(methodName);
                    Object value = method.invoke(profile);
                    if (value instanceof String str && !str.isBlank()) {
                        return str;
                    }
                } catch (ReflectiveOperationException ignored) {
                }
            }
        }
        return entry.getDisplayName() != null ? entry.getDisplayName().getString() : null;
    }
}
