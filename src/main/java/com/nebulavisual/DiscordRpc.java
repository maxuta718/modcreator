package com.nebulavisual;

import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

public final class DiscordRpc {
    private static final String APP_ID = "1586120993112330415";
    private static final Object LOCK = new Object();
    private static volatile boolean running = false;
    private static RandomAccessFile pipe;

    private DiscordRpc() {}

    public static void start(String details, String state, String largeImageKey) {
        if (running) return;
        running = true;

        Thread thread = new Thread(() -> {
            try {
                RandomAccessFile opened = openPipe();
                if (opened == null) {
                    System.err.println("[NebulaVisuals] Discord IPC pipe not found");
                    running = false;
                    return;
                }

                synchronized (LOCK) {
                    pipe = opened;
                    sendFrame(0, "{\"v\":1,\"client_id\":\"" + APP_ID + "\"}");
                }

                update(details, state, largeImageKey);

                while (running) {
                    Thread.sleep(15_000L);
                    update(details, state, largeImageKey);
                }
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                System.err.println("[NebulaVisuals] Discord RPC error: " + e.getMessage());
            } finally {
                stop();
            }
        }, "NebulaVisuals-DiscordRPC");

        thread.setDaemon(true);
        thread.start();
    }

    public static void update(String details, String state, String largeImageKey) {
        if (!running) return;

        long nonce = System.currentTimeMillis();
        String activity = "{"
                + "\"details\":" + json(details) + ","
                + "\"state\":" + json(state) + ","
                + "\"assets\":{\"large_image\":" + json(largeImageKey) + ",\"large_text\":\"NebulaVisuals\"}"
                + "}";
        String payload = "{\"cmd\":\"SET_ACTIVITY\",\"args\":{\"pid\":" + ProcessHandle.current().pid()
                + ",\"activity\":" + activity + "},\"nonce\":\"" + nonce + "\"}";

        synchronized (LOCK) {
            if (!running || pipe == null) return;
            try {
                sendFrame(1, payload);
            } catch (Exception e) {
                System.err.println("[NebulaVisuals] Discord RPC update failed: " + e.getMessage());
            }
        }
    }

    public static void stop() {
        running = false;
        synchronized (LOCK) {
            if (pipe != null) {
                try {
                    sendFrame(2, "{}");
                } catch (Exception ignored) {
                }
                try {
                    pipe.close();
                } catch (Exception ignored) {
                }
                pipe = null;
            }
        }
    }

    private static RandomAccessFile openPipe() {
        for (int i = 0; i < 10; i++) {
            String path = "\\\\.\\pipe\\discord-ipc-" + i;
            try {
                return new RandomAccessFile(path, "rw");
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private static void sendFrame(int op, String jsonPayload) throws Exception {
        byte[] data = jsonPayload.getBytes(StandardCharsets.UTF_8);
        ByteBuffer header = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN);
        header.putInt(op);
        header.putInt(data.length);
        pipe.write(header.array());
        pipe.write(data);
    }

    private static String json(String value) {
        if (value == null) return "null";
        String escaped = value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
        return "\"" + escaped + "\"";
    }
}