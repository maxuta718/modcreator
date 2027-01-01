package com.nebulavisual.util;

import net.minecraft.client.gui.DrawContext;

public final class RenderUtil {
    private static final int MAX_CACHE_RADIUS = 16;
    private static final int[][] OFFSET_CACHE = new int[MAX_CACHE_RADIUS + 1][];

    static {
        for (int r = 1; r <= MAX_CACHE_RADIUS; r++) {
            int[] offsets = new int[r];
            for (int i = 0; i < r; i++) {
                int dy = r - i;
                int dx = (int) Math.round(Math.sqrt((double) r * r - (double) dy * dy));
                offsets[i] = Math.max(0, r - dx);
            }
            OFFSET_CACHE[r] = offsets;
        }
    }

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
        if (width <= 0 || height <= 0 || (color >>> 24) == 0) {
            return;
        }
        if (radius <= 0) {
            context.fill(x, y, x + width, y + height, color);
            return;
        }

        int r = Math.min(radius, Math.min(width / 2, height / 2));
        if (r <= 0) {
            context.fill(x, y, x + width, y + height, color);
            return;
        }

        // Середина без угловых полос (убирает двойной альфа-шов)
        int midTop = y + r;
        int midBottom = y + height - r;
        if (midBottom > midTop) {
            context.fill(x, midTop, x + width, midBottom, color);
        }

        int[] offsets = (r <= MAX_CACHE_RADIUS) ? OFFSET_CACHE[r] : computeOffsets(r);

        // Верхние и нижние скруглённые строки
        for (int i = 0; i < r; i++) {
            int offset = offsets[i];
            int left = x + offset;
            int right = x + width - offset;
            if (right <= left) continue;

            int topY = y + i;
            int bottomY = y + height - i - 1;

            context.fill(left, topY, right, topY + 1, color);
            if (bottomY > topY) {
                context.fill(left, bottomY, right, bottomY + 1, color);
            }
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

    private static int[] computeOffsets(int r) {
        int[] offsets = new int[r];
        for (int i = 0; i < r; i++) {
            int dy = r - i;
            int dx = (int) Math.round(Math.sqrt((double) r * r - (double) dy * dy));
            offsets[i] = Math.max(0, r - dx);
        }
        return offsets;
    }
}
