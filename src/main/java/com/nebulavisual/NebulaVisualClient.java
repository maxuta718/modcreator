package com.nebulavisual;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.render.RenderTickCounter;

public class NebulaVisualClient implements ClientModInitializer {

    private static final int PANEL_BG = 0x99101218;
    private static final int KEY_IDLE_BG = 0x8814161E;
    private static final int KEY_ACTIVE_BG = 0xCCE6ECF5;
    private static final int TEXT_LIGHT = 0xFFF3F6FA;
    private static final int TEXT_MUTED = 0xFFB8C2D1;
    private static final int TEXT_DARK = 0xFF0B0D12;
    private static final int WATERMARK_BG = 0xE607080B;
    private static final int WATERMARK_BORDER = 0xFF1E222B;

    @Override
    public void onInitializeClient() {
        HudRenderCallback.EVENT.register(this::renderHud);
    }

    private void renderHud(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null || client.options.hudHidden) {
            return;
        }

        TextRenderer textRenderer = client.textRenderer;
        int screenHeight = client.getWindow().getScaledHeight();

        // 1. Чёрный водяной знак "Nebula Visual" в левом верхнем углу
        String watermark = "Nebula Visual";
        int wmX = 8;
        int wmY = 8;
        int wmW = textRenderer.getWidth(watermark) + 12;
        int wmH = 16;
        context.fill(wmX, wmY, wmX + wmW, wmY + wmH, WATERMARK_BG);
        drawBorder(context, wmX, wmY, wmW, wmH, WATERMARK_BORDER);
        context.drawText(textRenderer, watermark, wmX + 6, wmY + 4, TEXT_LIGHT, false);

        // 2. FPS и Ping под водяным знаком
        int fps = client.getCurrentFps();
        int ping = getPing(client);
        String statsLine = "FPS: " + fps + "  |  Ping: " + ping + "ms";
        int statsX = 8;
        int statsY = 28;
        int statsW = textRenderer.getWidth(statsLine) + 12;
        int statsH = 15;
        context.fill(statsX, statsY, statsX + statsW, statsY + statsH, PANEL_BG);
        context.drawText(textRenderer, statsLine, statsX + 6, statsY + 3, TEXT_MUTED, false);

        // 3. Координаты XYZ в левом нижнем углу
        int x = (int) Math.floor(client.player.getX());
        int y = (int) Math.floor(client.player.getY());
        int z = (int) Math.floor(client.player.getZ());
        String xyzLine = "XYZ: " + x + "  " + y + "  " + z;
        int xyzX = 8;
        int xyzY = screenHeight - 23;
        int xyzW = textRenderer.getWidth(xyzLine) + 12;
        int xyzH = 15;
        context.fill(xyzX, xyzY, xyzX + xyzW, xyzY + xyzH, PANEL_BG);
        context.drawText(textRenderer, xyzLine, xyzX + 6, xyzY + 3, TEXT_LIGHT, false);

        // 4. Keystrokes (W, A, S, D, SPACE)
        renderKeystrokes(context, textRenderer, client.options, 8, 50);
    }

    private void renderKeystrokes(DrawContext context, TextRenderer textRenderer, GameOptions options, int x, int y) {
        int keySize = 20;
        int gap = 2;

        // W по центру верхнего ряда
        drawKey(context, textRenderer, "W", options.forwardKey.isPressed(), x + keySize + gap, y, keySize, keySize);

        // A, S, D во втором ряду
        int row2Y = y + keySize + gap;
        drawKey(context, textRenderer, "A", options.leftKey.isPressed(), x, row2Y, keySize, keySize);
        drawKey(context, textRenderer, "S", options.backKey.isPressed(), x + keySize + gap, row2Y, keySize, keySize);
        drawKey(context, textRenderer, "D", options.rightKey.isPressed(), x + (keySize + gap) * 2, row2Y, keySize, keySize);

        // SPACE во всю ширину ряда под WASD
        int spaceY = row2Y + keySize + gap;
        int spaceW = keySize * 3 + gap * 2;
        int spaceH = 14;
        drawKey(context, textRenderer, "SPACE", options.jumpKey.isPressed(), x, spaceY, spaceW, spaceH);
    }

    private void drawKey(DrawContext context, TextRenderer textRenderer, String label, boolean pressed,
                         int x, int y, int w, int h) {
        int bg = pressed ? KEY_ACTIVE_BG : KEY_IDLE_BG;
        int fg = pressed ? TEXT_DARK : TEXT_LIGHT;
        context.fill(x, y, x + w, y + h, bg);
        drawBorder(context, x, y, w, h, WATERMARK_BORDER);

        int textX = x + (w - textRenderer.getWidth(label)) / 2;
        int textY = y + (h - textRenderer.fontHeight) / 2 + 1;
        context.drawText(textRenderer, label, textX, textY, fg, false);
    }

    private void drawBorder(DrawContext context, int x, int y, int w, int h, int color) {
        context.fill(x, y, x + w, y + 1, color);
        context.fill(x, y + h - 1, x + w, y + h, color);
        context.fill(x, y, x + 1, y + h, color);
        context.fill(x + w - 1, y, x + w, y + h, color);
    }

    private int getPing(MinecraftClient client) {
        if (client.isInSingleplayer()) {
            return 0;
        }
        ClientPlayNetworkHandler handler = client.getNetworkHandler();
        if (handler == null || client.player == null) {
            return 0;
        }
        PlayerListEntry entry = handler.getPlayerListEntry(client.player.getUuid());
        return entry != null ? Math.max(0, entry.getLatency()) : 0;
    }
}