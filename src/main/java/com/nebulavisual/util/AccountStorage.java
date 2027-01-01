package com.nebulavisual.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class AccountStorage {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type LIST_TYPE = new TypeToken<List<AccountEntry>>() {}.getType();
    private static final Path FILE_PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("nebulavisual_accounts.json");

    private AccountStorage() {
    }

    public static class AccountEntry {
        public String username;
        public String note;
        public long lastUsed;

        public AccountEntry() {
        }

        public AccountEntry(String username, String note, long lastUsed) {
            this.username = username;
            this.note = note;
            this.lastUsed = lastUsed;
        }
    }

    public static List<AccountEntry> load() {
        if (!Files.exists(FILE_PATH)) {
            return new ArrayList<>();
        }
        try (Reader reader = Files.newBufferedReader(FILE_PATH, StandardCharsets.UTF_8)) {
            List<AccountEntry> loaded = GSON.fromJson(reader, LIST_TYPE);
            return loaded != null ? loaded : new ArrayList<>();
        } catch (IOException e) {
            System.err.println("[NebulaVisuals] Failed to load accounts: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    public static void save(List<AccountEntry> accounts) {
        try {
            Files.createDirectories(FILE_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE_PATH, StandardCharsets.UTF_8)) {
                GSON.toJson(accounts, LIST_TYPE, writer);
            }
        } catch (IOException e) {
            System.err.println("[NebulaVisuals] Failed to save accounts: " + e.getMessage());
        }
    }

    public static void upsert(String username, String note) {
        List<AccountEntry> accounts = load();
        long now = System.currentTimeMillis();
        boolean updated = false;

        for (AccountEntry entry : accounts) {
            if (entry.username != null && entry.username.equalsIgnoreCase(username)) {
                entry.note = note;
                entry.lastUsed = now;
                updated = true;
                break;
            }
        }

        if (!updated) {
            accounts.add(new AccountEntry(username, note, now));
        }

        save(accounts);
    }
}