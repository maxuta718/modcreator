package com.nebulavisual;

import com.nebulavisual.mixin.MinecraftClientAccessor;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.session.Session;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

public class AccountScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget nickField;
    private Text status = Text.empty();

    public AccountScreen(Screen parent) {
        super(Text.literal("Аккаунты"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int w = 200;
        int x = (this.width - w) / 2;
        int y = this.height / 2 - 20;

        this.nickField = new TextFieldWidget(this.textRenderer, x, y, w, 20, Text.literal("Никнейм"));
        this.nickField.setMaxLength(16);
        this.nickField.setText(this.client.getSession().getUsername());
        this.addDrawableChild(this.nickField);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Применить"), btn -> {
            String name = this.nickField.getText().trim();
            if (name.matches("[a-zA-Z0-9_]{3,16}")) {
                UUID offlineUuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
                Session newSession = new Session(
                        name,
                        offlineUuid,
                        "0",
                        Optional.empty(),
                        Optional.empty(),
                        Session.AccountType.LEGACY
                );
                ((MinecraftClientAccessor) this.client).setSession(newSession);
                this.status = Text.literal("Ник изменён на: " + name).formatted(Formatting.GREEN);
            } else {
                this.status = Text.literal("Только A-Z, 0-9, _ (3-16 символов)").formatted(Formatting.RED);
            }
        }).dimensions(x, y + 28, w, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Назад"), btn ->
                this.client.setScreen(this.parent)
        ).dimensions(x, y + 54, w, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0xFF07080B);
        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("Смена никнейма (Offline)").formatted(Formatting.WHITE),
                this.width / 2, this.height / 2 - 42, 0xFFFFFFFF);
        if (!this.status.getString().isEmpty()) {
            context.drawCenteredTextWithShadow(this.textRenderer, this.status,
                    this.width / 2, this.height / 2 + 86, 0xFFFFFFFF);
        }
        super.render(context, mouseX, mouseY, delta);
    }
}