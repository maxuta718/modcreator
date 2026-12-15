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