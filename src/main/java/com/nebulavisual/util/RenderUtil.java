package com.nebulavisual.util;

import net.minecraft.client.gui.DrawContext;

public final class RenderUtil {

    private RenderUtil() {
    }

    public static void drawRoundedRect(
            DrawContext context,
            int x,
            int y,
            int width,
            int height,
            int radius,
            int color
    ) {
        if (width <= 0 || height <= 0) {
            return;
        }
        if (radius <= 0) {
            context.fill(x, y, x + width, y + height, color);
            return;
        }

        int r = Math.min(radius, Math.min(width / 2, height / 2));

        // Центральная крестовина без перекрытия углов
        context.fill(x + r, y, x + width - r, y + height, color);
        context.fill(x, y + r, x + r, y + height - r, color);
        context.fill(x + width - r, y + r, x + width, y + height - r, color);

        // Построчная заливка 4 скруглённых углов
        for (int i = 0; i < r; i++) {
            int dy = r - i;
            int dx = (int) Math.round(Math.sqrt((double) r * r - (double) dy * dy));
            int offset = r - dx;

            // Верхний левый и верхний правый
            context.fill(x + offset, y + i, x + r, y + i + 1, color);
            context.fill(x + width - r, y + i, x + width - offset, y + i + 1, color);

            // Нижний левый и нижний правый
            context.fill(x + offset, y + height - i - 1, x + r, y + height - i, color);
            context.fill(x + width - r, y + height - i - 1, x + width - offset, y + height - i, color);
        }
    }

    public static void drawRoundedButton(
            DrawContext context,
            int x,
            int y,
            int width,
            int height,
            int radius,
            boolean hovered,
            boolean danger
    ) {
        int bgColor = hovered ? 0xCC1E222D : 0xAA101218;
        int borderColor = danger
                ? (hovered ? 0xFFFF6B6B : 0xFF5A2A2E)
                : (hovered ? 0xFFB879FF : 0xFF2A2F3D);

        drawRoundedRect(context, x - 1, y - 1, width + 2, height + 2, radius + 1, borderColor);
        drawRoundedRect(context, x, y, width, height, radius, bgColor);
    }
}