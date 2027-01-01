package com.nebulavisual;

import com.nebulavisual.util.RenderUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class NebulaTitleScreen extends Screen {
    private static final Identifier BG_TEX = Identifier.of("nebulavisual", "textures/gui/menu_bg.png");
    private static final int BUTTON_RADIUS = 6;

    public NebulaTitleScreen() {
        super(Text.literal("NebulaVisuals"));
    }

    @Override
    protected void init() {
        int w = 180;
        int h = 20;
        int x = (this.width - w) / 2;
        int startY = this.height / 2 + 16;
        int gap = 25;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Одиночная игра"),
                btn -> this.client.setScreen(new SelectWorldScreen(this)))
                .dimensions(x, startY, w, h).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Мультиплеер"),
                btn -> this.client.setScreen(new MultiplayerScreen(this)))
                .dimensions(x, startY + gap, w, h).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Аккаунты"),
                btn -> this.client.setScreen(new AccountScreen(this)))
                .dimensions(x, startY + gap * 2, w, h).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Настройки"),
                btn -> this.client.setScreen(new OptionsScreen(this, this.client.options)))
                .dimensions(x, startY + gap * 3, w, h).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Выход"),
                btn -> this.client.scheduleStop())
                .dimensions(x, startY + gap * 4, w, h).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0xFF07080B);
        // Раскомментируй после загрузки картинки в assets/nebulavisual/textures/gui/menu_bg.png:
        // context.drawTexture(net.minecraft.client.render.RenderLayer::getGuiTextured,
        //         BG_TEX, 0, 0, 0f, 0f, this.width, this.height, this.width, this.height);
        context.fill(0, 0, this.width, this.height, 0x66000000);

        MutableText greeting = Text.literal("Good to see you, ")
                .styled(s -> s.withColor(0xFFFFFFFF))
                .append(Text.literal(this.client.getSession().getUsername())
                        .styled(s -> s.withColor(0xFFB879FF)));

        context.drawCenteredTextWithShadow(this.textRenderer, greeting,
                this.width / 2, this.height / 2 - 22, 0xFFFFFFFF);

        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("NebulaVisuals · 1.21.11").styled(s -> s.withColor(0xFF8E96A8)),
                this.width / 2, this.height / 2 - 10, 0xFFFFFFFF);

        // Рисуем кастомные скруглённые кнопки поверх логики виджетов (без ванильного прямоугольника)
        for (var child : this.children()) {
            if (child instanceof ButtonWidget btn && btn.visible) {
                int bx = btn.getX();
                int by = btn.getY();
                int bw = btn.getWidth();
                int bh = btn.getHeight();
                boolean hovered = btn.isHovered();

                boolean isExit = "Выход".equals(btn.getMessage().getString());
                int bg = hovered ? 0xCC1E222D : 0xAA101218;
                int border = isExit
                        ? (hovered ? 0xFFFF6B6B : 0xFF5A2A2E)
                        : (hovered ? 0xFFB879FF : 0xFF2A2F3D);
                int textColor = isExit
                        ? (hovered ? 0xFFFF9B9B : 0xFFE08A8A)
                        : (hovered ? 0xFFFFFFFF : 0xFFD6DCE6);

                // Рамка на 1px шире фона
                RenderUtil.drawRoundedRect(context, bx - 1, by - 1, bw + 2, bh + 2, BUTTON_RADIUS + 1, border);
                RenderUtil.drawRoundedRect(context, bx, by, bw, bh, BUTTON_RADIUS, bg);
                context.drawCenteredTextWithShadow(this.textRenderer, btn.getMessage(),
                        bx + bw / 2, by + (bh - 8) / 2, textColor);
            }
        }
    }
}