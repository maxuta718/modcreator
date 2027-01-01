package com.nebulavisual;

import com.nebulavisual.mixin.MinecraftClientAccessor;
import com.nebulavisual.util.AccountStorage;
import com.nebulavisual.util.RenderUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.session.Session;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class AccountScreen extends Screen {
    private static final int BUTTON_RADIUS = 6;

    private final Screen parent;
    private TextFieldWidget nickField;
    private TextFieldWidget noteField;
    private Text status = Text.empty();
    private List<AccountStorage.AccountEntry> savedAccounts = new ArrayList<>();

    public AccountScreen(Screen parent) {
        super(Text.literal("Аккаунты"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int w = 200;
        int x = (this.width - w) / 2;
        int y = this.height / 2 - 58;

        this.savedAccounts = AccountStorage.load();

        this.nickField = new TextFieldWidget(this.textRenderer, x, y, w, 20, Text.literal("Никнейм"));
        this.nickField.setMaxLength(16);
        if (this.client != null && this.client.getSession() != null) {
            this.nickField.setText(this.client.getSession().getUsername());
        }
        this.addDrawableChild(this.nickField);

        this.noteField = new TextFieldWidget(this.textRenderer, x, y + 26, w, 20, Text.literal("Заметка (опц.)"));
        this.noteField.setMaxLength(32);
        this.addDrawableChild(this.noteField);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Применить и сохранить"), btn -> {
            String name = this.nickField.getText().trim();
            String note = this.noteField.getText().trim();
            applyAndSaveAccount(name, note);
        }).dimensions(x, y + 52, w, 20).build());

        // Быстрые кнопки сохранённых профилей (до 4 штук, чтобы не вылезали за экран)
        int maxShown = Math.min(4, this.savedAccounts.size());
        for (int i = 0; i < maxShown; i++) {
            AccountStorage.AccountEntry entry = this.savedAccounts.get(i);
            String label = entry.username + (entry.note != null && !entry.note.isBlank() ? " [" + entry.note + "]" : "");
            int btnY = y + 78 + i * 23;

            this.addDrawableChild(ButtonWidget.builder(Text.literal(label), btn -> {
                if (entry.username != null) {
                    this.nickField.setText(entry.username);
                    this.noteField.setText(entry.note != null ? entry.note : "");
                    applyAndSaveAccount(entry.username, entry.note != null ? entry.note : "");
                }
            }).dimensions(x, btnY, w - 24, 20).build());

            this.addDrawableChild(ButtonWidget.builder(Text.literal("X"), btn -> {
                deleteAccount(entry.username);
            }).dimensions(x + w - 20, btnY, 20, 20).build());
        }

        int backY = y + 78 + maxShown * 23 + 6;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Назад"), btn -> {
            if (this.client != null) {
                this.client.setScreen(this.parent);
            }
        }).dimensions(x, backY, w, 20).build());
    }

    private void applyAndSaveAccount(String name, String note) {
        if (!name.matches("[a-zA-Z0-9_]{3,16}")) {
            this.status = Text.literal("Только A-Z, 0-9, _ (3-16 символов)").formatted(Formatting.RED);
            return;
        }
        if (this.client == null) {
            return;
        }

        UUID offlineUuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
        Session newSession = new Session(
                name,
                offlineUuid,
                "0",
                Optional.empty(),
                Optional.empty()
        );
        ((MinecraftClientAccessor) this.client).setSession(newSession);
        AccountStorage.upsert(name, note);
        this.status = Text.literal("Ник сохранён и применён: " + name).formatted(Formatting.GREEN);
        this.clearAndInit();
    }

    private void deleteAccount(String username) {
        List<AccountStorage.AccountEntry> updated = new ArrayList<>();
        for (AccountStorage.AccountEntry entry : AccountStorage.load()) {
            if (entry.username == null || !entry.username.equalsIgnoreCase(username)) {
                updated.add(entry);
            }
        }
        AccountStorage.save(updated);
        this.status = Text.literal("Удалён профиль: " + username).formatted(Formatting.YELLOW);
        this.clearAndInit();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0xFF07080B);
        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("Смена никнейма (Offline)").formatted(Formatting.WHITE),
                this.width / 2, this.height / 2 - 80, 0xFFFFFFFF);

        // Поля ввода оставляем через стандартный рендер, а кнопки перерисовываем скруглёнными
        for (var child : this.children()) {
            if (child instanceof TextFieldWidget field) {
                field.render(context, mouseX, mouseY, delta);
            }
        }

        for (var child : this.children()) {
            if (child instanceof ButtonWidget btn && btn.visible) {
                int bx = btn.getX();
                int by = btn.getY();
                int bw = btn.getWidth();
                int bh = btn.getHeight();
                boolean hovered = btn.isHovered();
                boolean isDelete = "X".equals(btn.getMessage().getString());

                int bg = hovered ? 0xCC1E222D : 0xAA101218;
                int border = isDelete
                        ? (hovered ? 0xFFFF6B6B : 0xFF5A2A2E)
                        : (hovered ? 0xFFB879FF : 0xFF2A2F3D);
                int textColor = isDelete
                        ? (hovered ? 0xFFFF9B9B : 0xFFE08A8A)
                        : (hovered ? 0xFFFFFFFF : 0xFFD6DCE6);

                RenderUtil.drawRoundedRect(context, bx - 1, by - 1, bw + 2, bh + 2, BUTTON_RADIUS + 1, border);
                RenderUtil.drawRoundedRect(context, bx, by, bw, bh, BUTTON_RADIUS, bg);
                context.drawCenteredTextWithShadow(this.textRenderer, btn.getMessage(),
                        bx + bw / 2, by + (bh - 8) / 2, textColor);
            }
        }

        if (!this.status.getString().isEmpty()) {
            context.drawCenteredTextWithShadow(this.textRenderer, this.status,
                    this.width / 2, this.height - 24, 0xFFFFFFFF);
        }
    }
}