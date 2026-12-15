package com.nebulavisual;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class ClickGuiScreen extends Screen {
    private static final int COL_WIDTH = 150;
    private static final int COL_GAP = 14;
    private static final int HEADER_HEIGHT = 22;
    private static final int ROW_HEIGHT = 18;

    private static final int BG_DIM = 0x70000000;
    private static final int PANEL_BG = 0xE014161A;
    private static final int HEADER_BG = 0xFF1E2229;
    private static final int BORDER_COLOR = 0xFF2E3440;
    private static final int ROW_HOVER = 0x40FFFFFF;
    private static final int TEXT_ENABLED = 0xFFFFFFFF;
    private static final int TEXT_DISABLED = 0xFF8A92A0;
    private static final int ACCENT = 0xFF5E81AC;
    private static final int FRIEND_TAG = 0xFFA3BE8C;

    private TextFieldWidget friendInput;
    private int friendsColX;
    private int friendsColY;
    private String draggingWidget;
    private double dragOffsetX;
    private double dragOffsetY;

    public ClickGuiScreen() {
        super(Text.literal("Nebula Visual ClickGUI"));
    }

    @Override
    protected void init() {
        int totalWidth = COL_WIDTH * 3 + COL_GAP * 2;
        int startX = Math.max(10, (this.width - totalWidth) / 2);
        int startY = 36;

        friendsColX = startX + (COL_WIDTH + COL_GAP) * 2;
        friendsColY = startY;

        int inputY = friendsColY + HEADER_HEIGHT + 6;
        friendInput = new TextFieldWidget(
                this.textRenderer,
                friendsColX + 6,
                inputY,
                COL_WIDTH - 56,
                16,
                Text.literal("Friend nick")
        );
        friendInput.setMaxLength(16);
        friendInput.setPlaceholder(Text.literal("Nick..."));
        this.addSelectableChild(friendInput);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("+"), btn -> {
            if (ModConfig.addFriend(friendInput.getText())) {
                friendInput.setText("");
            }
        }).dimensions(friendsColX + COL_WIDTH - 46, inputY, 18, 16).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("-"), btn -> {
            if (ModConfig.removeFriend(friendInput.getText())) {
                friendInput.setText("");
            }
        }).dimensions(friendsColX + COL_WIDTH - 25, inputY, 18, 16).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, BG_DIM);

        int totalWidth = COL_WIDTH * 3 + COL_GAP * 2;
        int startX = Math.max(10, (this.width - totalWidth) / 2);
        int startY = 36;

        ModConfig.Data cfg = ModConfig.get();

        List<ToggleEntry> hudEntries = List.of(
                new ToggleEntry("Watermark", () -> cfg.watermark, v -> cfg.watermark = v),
                new ToggleEntry("FPS & Ping", () -> cfg.fpsPing, v -> cfg.fpsPing = v),
                new ToggleEntry("XYZ Coords", () -> cfg.xyz, v -> cfg.xyz = v),
                new ToggleEntry("Keystrokes", () -> cfg.keystrokes, v -> cfg.keystrokes = v),
                new ToggleEntry("CPS Counter", () -> cfg.cps, v -> cfg.cps = v)
        );

        List<ToggleEntry> visualEntries = List.of(
                new ToggleEntry("Armor HUD", () -> cfg.armorHud, v -> cfg.armorHud = v),
                new ToggleEntry("Potion HUD", () -> cfg.potionHud, v -> cfg.potionHud = v),
                new ToggleEntry("Target HUD", () -> cfg.targetHud, v -> cfg.targetHud = v),
                new ToggleEntry("Friend Tag", () -> cfg.friendTag, v -> cfg.friendTag = v)
        );

        renderToggleColumn(context, startX, startY, "HUD", hudEntries, mouseX, mouseY);
        renderToggleColumn(context, startX + COL_WIDTH + COL_GAP, startY, "Visuals", visualEntries, mouseX, mouseY);
        renderFriendsColumn(context, friendsColX, friendsColY, mouseX, mouseY);
        renderHudDragOverlay(context, cfg, mouseX, mouseY);

        if (friendInput != null) {
            friendInput.render(context, mouseX, mouseY, delta);
        }

        super.render(context, mouseX, mouseY, delta);
    }

    private void renderToggleColumn(
            DrawContext context,
            int x,
            int y,
            String title,
            List<ToggleEntry> entries,
            int mouseX,
            int mouseY
    ) {
        int panelHeight = HEADER_HEIGHT + entries.size() * ROW_HEIGHT + 6;
        drawPanel(context, x, y, COL_WIDTH, panelHeight, title);

        int rowY = y + HEADER_HEIGHT + 3;
        for (ToggleEntry entry : entries) {
            boolean enabled = entry.getter.getAsBoolean();
            boolean hovered = mouseX >= x + 4 && mouseX <= x + COL_WIDTH - 4
                    && mouseY >= rowY && mouseY <= rowY + ROW_HEIGHT - 2;

            if (hovered) {
                context.fill(x + 4, rowY, x + COL_WIDTH - 4, rowY + ROW_HEIGHT - 2, ROW_HOVER);
            }

            int textColor = enabled ? TEXT_ENABLED : TEXT_DISABLED;
            String prefix = enabled ? "✓ " : "• ";
            context.drawTextWithShadow(this.textRenderer, prefix + entry.label, x + 8, rowY + 5, textColor);
            context.drawTextWithShadow(
                    this.textRenderer,
                    enabled ? "ON" : "OFF",
                    x + COL_WIDTH - 28,
                    rowY + 5,
                    enabled ? ACCENT : TEXT_DISABLED
            );

            rowY += ROW_HEIGHT;
        }
    }

    private void renderHudDragOverlay(DrawContext context, ModConfig.Data cfg, int mouseX, int mouseY) {
        net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
        if (client == null) return;

        if (cfg.watermark) {
            int fpsW = cfg.fpsPing
                    ? this.textRenderer.getWidth(" | " + client.getCurrentFps() + " FPS | " + getPing(client) + " ms")
                    : 0;
            int xyzW = cfg.xyz
                    ? this.textRenderer.getWidth(" | " + formatCoordinate(client.player == null ? 0 : client.player.getX()) +
                      " " + formatCoordinate(client.player == null ? 0 : client.player.getY()) +
                      " " + formatCoordinate(client.player == null ? 0 : client.player.getZ()))
                    : 0;
            int w = 20 + 8 + this.textRenderer.getWidth("NebulaVisuals") + fpsW + xyzW + 14;
            int x = clamp(cfg.watermarkPos.x, 8, w, this.width);
            int y = clamp(cfg.watermarkPos.y, 8, 22, this.height);
            drawDragRect(context, x, y, w, 22, "Watermark", mouseX, mouseY);
        }
        if (cfg.keystrokes) {
            int x = clamp(cfg.keystrokesPos.x, 8, 64, this.width);
            int y = clamp(cfg.keystrokesPos.y, this.height - 82, 74, this.height);
            drawDragRect(context, x, y, 64, 74, "Keystrokes", mouseX, mouseY);
        }
        if (cfg.cps) {
            int w = this.textRenderer.getWidth("CPS: 0 LMB | 0 RMB") + 12;
            int x = clamp(cfg.cpsPos.x, 8, w, 15, this.width);
            int y = clamp(cfg.cpsPos.y, 8, 15, 15, this.height);
            drawDragRect(context, x, y, w, 15, "CPS", mouseX, mouseY);
        }
        if (cfg.armorHud) {
            int x = clamp(cfg.armorPos.x, this.width - 96, 96, this.width);
            int y = clamp(cfg.armorPos.y, this.height - 94, 94, this.height);
            drawDragRect(context, x, y, 96, 94, "Armor", mouseX, mouseY);
        }
        if (cfg.potionHud) {
            int x = clamp(cfg.potionPos.x, this.width - 150, 150, this.width);
            int y = clamp(cfg.potionPos.y, 8, 80, this.height);
            drawDragRect(context, x, y, 150, 80, "Potions", mouseX, mouseY);
        }
        if (cfg.targetHud) {
            int x = clamp(cfg.targetPos.x, this.width / 2 + 12, 136, this.width);
            int y = clamp(cfg.targetPos.y, this.height / 2 - 17, 34, this.height);
            drawDragRect(context, x, y, 136, 34, "Target", mouseX, mouseY);
        }
    }

    private void drawDragRect(DrawContext context, int x, int y, int w, int h, String label, int mouseX, int mouseY) {
        boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        int color = hovered || label.equals(draggingWidget) ? 0xFFB879FF : 0xA0A98BF4;
        drawBorder(context, x, y, w, h, color);
        context.drawTextWithShadow(this.textRenderer, label, x + 3, y + 3, 0xFFFFFFFF);
    }

    private int getPing(net.minecraft.client.MinecraftClient client) {
        if (client.player == null || client.getNetworkHandler() == null) return 0;
        var entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
        return entry != null ? entry.getLatency() : 0;
    }

    private String formatCoordinate(double value) {
        return String.format(java.util.Locale.ROOT, "%.1f", value).replace('.', ',');
    }

    private int clamp(int configured, int defaultValue, int size, int screenSize) {
        int value = configured >= 0 ? configured : defaultValue;
        return Math.max(0, Math.min(value, Math.max(0, screenSize - size)));
    }

    private int clamp(int configured, int defaultValue, int w, int h, int screenSize) {
        return clamp(configured, defaultValue, w, screenSize);
    }

    private void renderFriendsColumn(DrawContext context, int x, int y, int mouseX, int mouseY) {
        List<String> friends = new ArrayList<>(ModConfig.get().friends);
        int listStartY = y + HEADER_HEIGHT + 28;
        int visibleRows = Math.max(3, friends.size());
        int panelHeight = (listStartY - y) + visibleRows * 15 + 8;

        drawPanel(context, x, y, COL_WIDTH, panelHeight, "Friends (" + friends.size() + ")");

        if (friends.isEmpty()) {
            context.drawTextWithShadow(this.textRenderer, "Список пуст", x + 8, listStartY + 2, TEXT_DISABLED);
            return;
        }

        int fy = listStartY;
        for (String friend : friends) {
            boolean hovered = mouseX >= x + 6 && mouseX <= x + COL_WIDTH - 6
                    && mouseY >= fy && mouseY <= fy + 14;
            if (hovered) {
                context.fill(x + 6, fy, x + COL_WIDTH - 6, fy + 14, ROW_HOVER);
            }
            context.drawTextWithShadow(this.textRenderer, friend, x + 8, fy + 3, FRIEND_TAG);
            context.drawTextWithShadow(
                    this.textRenderer,
                    hovered ? "DEL" : "OK",
                    x + COL_WIDTH - 26,
                    fy + 3,
                    hovered ? 0xFFE06C75 : TEXT_DISABLED
            );
            fy += 15;
        }
    }

    private void drawPanel(DrawContext context, int x, int y, int width, int height, String title) {
        context.fill(x, y, x + width, y + height, PANEL_BG);
        context.fill(x, y, x + width, y + HEADER_HEIGHT, HEADER_BG);
        drawBorder(context, x, y, width, height, BORDER_COLOR);
        context.drawTextWithShadow(this.textRenderer, title, x + 8, y + 7, TEXT_ENABLED);
    }

    private void drawBorder(DrawContext context, int x, int y, int width, int height, int color) {
        context.fill(x, y, x + width, y + 1, color);
        context.fill(x, y + height - 1, x + width, y + height, color);
        context.fill(x, y, x + 1, y + height, color);
        context.fill(x + width - 1, y, x + width, y + height, color);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubleClick) {
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();
        if (button == 0 && startWidgetDrag(mouseX, mouseY)) {
            return true;
        }
        if (friendInput != null && friendInput.mouseClicked(click, doubleClick)) {
            this.setFocused(friendInput);
            return true;
        }

        int totalWidth = COL_WIDTH * 3 + COL_GAP * 2;
        int startX = Math.max(10, (this.width - totalWidth) / 2);
        int startY = 36;

        ModConfig.Data cfg = ModConfig.get();
        List<ToggleEntry> hudEntries = List.of(
                new ToggleEntry("Watermark", () -> cfg.watermark, v -> cfg.watermark = v),
                new ToggleEntry("FPS & Ping", () -> cfg.fpsPing, v -> cfg.fpsPing = v),
                new ToggleEntry("XYZ Coords", () -> cfg.xyz, v -> cfg.xyz = v),
                new ToggleEntry("Keystrokes", () -> cfg.keystrokes, v -> cfg.keystrokes = v),
                new ToggleEntry("CPS Counter", () -> cfg.cps, v -> cfg.cps = v)
        );
        List<ToggleEntry> visualEntries = List.of(
                new ToggleEntry("Armor HUD", () -> cfg.armorHud, v -> cfg.armorHud = v),
                new ToggleEntry("Potion HUD", () -> cfg.potionHud, v -> cfg.potionHud = v),
                new ToggleEntry("Target HUD", () -> cfg.targetHud, v -> cfg.targetHud = v),
                new ToggleEntry("Friend Tag", () -> cfg.friendTag, v -> cfg.friendTag = v)
        );

        if (handleColumnClick(startX, startY, hudEntries, mouseX, mouseY, button)) {
            return true;
        }
        if (handleColumnClick(startX + COL_WIDTH + COL_GAP, startY, visualEntries, mouseX, mouseY, button)) {
            return true;
        }

        List<String> friends = new ArrayList<>(cfg.friends);
        int fy = friendsColY + HEADER_HEIGHT + 28;
        for (String friend : friends) {
            if (mouseX >= friendsColX + 6 && mouseX <= friendsColX + COL_WIDTH - 6
                    && mouseY >= fy && mouseY <= fy + 14) {
                ModConfig.removeFriend(friend);
                return true;
            }
            fy += 15;
        }

        return super.mouseClicked(click, doubleClick);
    }

    private boolean startWidgetDrag(double mouseX, double mouseY) {
        ModConfig.Data cfg = ModConfig.get();
        net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
        if (client == null) return false;

        if (cfg.watermark) {
            int fpsW = cfg.fpsPing
                    ? this.textRenderer.getWidth(" | " + client.getCurrentFps() + " FPS | " + getPing(client) + " ms")
                    : 0;
            int xyzW = cfg.xyz
                    ? this.textRenderer.getWidth(" | " + formatCoordinate(client.player == null ? 0 : client.player.getX()) +
                      " " + formatCoordinate(client.player == null ? 0 : client.player.getY()) +
                      " " + formatCoordinate(client.player == null ? 0 : client.player.getZ()))
                    : 0;
            int w = 20 + 8 + this.textRenderer.getWidth("NebulaVisuals") + fpsW + xyzW + 14;
            int x = clamp(cfg.watermarkPos.x, 8, w, this.width);
            int y = clamp(cfg.watermarkPos.y, 8, 22, this.height);
            if (hit(mouseX, mouseY, x, y, w, 22)) return beginDrag("Watermark", cfg.watermarkPos, mouseX, mouseY, x, y);
        }
        if (cfg.keystrokes) {
            int x = clamp(cfg.keystrokesPos.x, 8, 64, this.width);
            int y = clamp(cfg.keystrokesPos.y, this.height - 82, 74, this.height);
            if (hit(mouseX, mouseY, x, y, 64, 74)) return beginDrag("Keystrokes", cfg.keystrokesPos, mouseX, mouseY, x, y);
        }
        if (cfg.cps) {
            int w = this.textRenderer.getWidth("CPS: 0 LMB | 0 RMB") + 12;
            int x = clamp(cfg.cpsPos.x, 8, w, this.width);
            int y = clamp(cfg.cpsPos.y, 8, 15, this.height);
            if (hit(mouseX, mouseY, x, y, w, 15)) return beginDrag("CPS", cfg.cpsPos, mouseX, mouseY, x, y);
        }
        if (cfg.armorHud) {
            int x = clamp(cfg.armorPos.x, this.width - 96, 96, this.width);
            int y = clamp(cfg.armorPos.y, this.height - 94, 94, this.height);
            if (hit(mouseX, mouseY, x, y, 96, 94)) return beginDrag("Armor", cfg.armorPos, mouseX, mouseY, x, y);
        }
        if (cfg.potionHud) {
            int x = clamp(cfg.potionPos.x, this.width - 150, 150, this.width);
            int y = clamp(cfg.potionPos.y, 8, 80, this.height);
            if (hit(mouseX, mouseY, x, y, 150, 80)) return beginDrag("Potions", cfg.potionPos, mouseX, mouseY, x, y);
        }
        if (cfg.targetHud) {
            int x = clamp(cfg.targetPos.x, this.width / 2 + 12, 136, this.width);
            int y = clamp(cfg.targetPos.y, this.height / 2 - 17, 34, this.height);
            if (hit(mouseX, mouseY, x, y, 136, 34)) return beginDrag("Target", cfg.targetPos, mouseX, mouseY, x, y);
        }
        return false;
    }

    private boolean hit(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }

    private boolean beginDrag(String name, ModConfig.HudPosition pos, double mouseX, double mouseY, int x, int y) {
        draggingWidget = name;
        dragOffsetX = mouseX - x;
        dragOffsetY = mouseY - y;
        if (pos.x < 0) pos.x = x;
        if (pos.y < 0) pos.y = y;
        return true;
    }

    private boolean handleColumnClick(
            int x,
            int y,
            List<ToggleEntry> entries,
            double mouseX,
            double mouseY,
            int button
    ) {
        if (button != 0) return false;
        int rowY = y + HEADER_HEIGHT + 3;
        for (ToggleEntry entry : entries) {
            if (mouseX >= x + 4 && mouseX <= x + COL_WIDTH - 4
                    && mouseY >= rowY && mouseY <= rowY + ROW_HEIGHT - 2) {
                boolean nextState = !entry.getter.getAsBoolean();
                entry.setter.accept(nextState);
                ModConfig.save();
                return true;
            }
            rowY += ROW_HEIGHT;
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int keyCode = input.key();
        if (friendInput != null && friendInput.isFocused()) {
            if (keyCode == 257 || keyCode == 335) { // Enter / Numpad Enter
                if (ModConfig.addFriend(friendInput.getText())) {
                    friendInput.setText("");
                }
                return true;
            }
            if (friendInput.keyPressed(input)) {
                return true;
            }
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (draggingWidget == null) {
            return super.mouseDragged(click, offsetX, offsetY);
        }
        ModConfig.Data cfg = ModConfig.get();
        ModConfig.HudPosition pos = switch (draggingWidget) {
            case "Keystrokes" -> cfg.keystrokesPos;
            case "CPS" -> cfg.cpsPos;
            case "Armor" -> cfg.armorPos;
            case "Potions" -> cfg.potionPos;
            case "Target" -> cfg.targetPos;
            default -> cfg.watermarkPos;
        };

        int w = widgetWidth(draggingWidget, cfg);
        int h = widgetHeight(draggingWidget);
        int x = (int) (click.x() - dragOffsetX);
        int y = (int) (click.y() - dragOffsetY);
        pos.x = Math.max(0, Math.min(x, Math.max(0, this.width - w)));
        pos.y = Math.max(0, Math.min(y, Math.max(0, this.height - h)));
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (draggingWidget != null) {
            draggingWidget = null;
            ModConfig.save();
            return true;
        }
        return super.mouseReleased(click);
    }

    private int widgetWidth(String name, ModConfig.Data cfg) {
        return switch (name) {
            case "Keystrokes" -> 64;
            case "CPS" -> this.textRenderer.getWidth("CPS: 0 LMB | 0 RMB") + 12;
            case "Armor" -> 96;
            case "Potions" -> 150;
            case "Target" -> 136;
            default -> 20 + 8 + this.textRenderer.getWidth("NebulaVisuals") +
                    (cfg.fpsPing ? this.textRenderer.getWidth(" | " + getFpsPlaceholder() + " FPS | " + getPingPlaceholder() + " ms") : 0) +
                    (cfg.xyz ? this.textRenderer.getWidth(" | -8,5 -60,0 -1,5") : 0) + 14;
        };
    }

    private int widgetHeight(String name) {
        return switch (name) {
            case "Keystrokes" -> 74;
            case "CPS" -> 15;
            case "Armor" -> 94;
            case "Potions" -> 80;
            case "Target" -> 34;
            default -> 22;
        };
    }

    private String getFpsPlaceholder() {
        net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
        return client == null ? "0" : String.valueOf(client.getCurrentFps());
    }

    private String getPingPlaceholder() {
        net.minecraft.client.MinecraftClient client = net.minecraft.client.MinecraftClient.getInstance();
        return client == null ? "0" : String.valueOf(getPing(client));
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (friendInput != null && friendInput.isFocused() && friendInput.charTyped(input)) {
            return true;
        }
        return super.charTyped(input);
    }

    @Override
    public void removed() {
        ModConfig.save();
        super.removed();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private record ToggleEntry(String label, BooleanSupplier getter, Consumer<Boolean> setter) {
    }
}