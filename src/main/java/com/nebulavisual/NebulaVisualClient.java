package com.nebulavisual;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.List;

public class NebulaVisualClient implements ClientModInitializer {

    private static final int PANEL_BG = 0x99101218;
    private static final int KEY_IDLE_BG = 0x8814161E;
    private static final int KEY_ACTIVE_BG = 0xCCE6ECF5;
    private static final int TEXT_LIGHT = 0xFFF3F6FA;
    private static final int TEXT_MUTED = 0xFFB8C2D1;
    private static final int TEXT_DARK = 0xFF0B0D12;
    private static final int WATERMARK_BG = 0xE607080B;
    private static final int WATERMARK_BORDER = 0xFF1E222B;
    private static final int FRIEND_ACCENT = 0xFFA3BE8C;
    private static final int ENEMY_ACCENT = 0xFFBF616A;

    private static KeyBinding openGuiKey;

    private static final Deque<Long> leftClicks = new ArrayDeque<>();
    private static final Deque<Long> rightClicks = new ArrayDeque<>();
    private static boolean prevAttackDown = false;
    private static boolean prevUseDown = false;

    private static LivingEntity lastTarget = null;
    private static long lastTargetTime = 0L;

    @Override
    public void onInitializeClient() {
        ModConfig.load();

        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.nebulavisual.clickgui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.create(Identifier.of("nebulavisual", "main"))
        ));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient() && entity instanceof LivingEntity living) {
                lastTarget = living;
                lastTargetTime = System.currentTimeMillis();
            }
            return ActionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;

            while (openGuiKey.wasPressed()) {
                client.setScreen(new ClickGuiScreen());
            }

            long now = System.currentTimeMillis();
            boolean attackDown = client.options.attackKey.isPressed();
            boolean useDown = client.options.useKey.isPressed();

            if (attackDown && !prevAttackDown) {
                leftClicks.addLast(now);
            }
            if (useDown && !prevUseDown) {
                rightClicks.addLast(now);
            }
            prevAttackDown = attackDown;
            prevUseDown = useDown;

            pruneOldClicks(leftClicks, now);
            pruneOldClicks(rightClicks, now);

            if (client.crosshairTarget instanceof EntityHitResult ehr) {
                Entity target = ehr.getEntity();
                if (target instanceof LivingEntity living) {
                    lastTarget = living;
                    lastTargetTime = now;
                }
            }

            if (lastTarget != null && (!lastTarget.isAlive() || now - lastTargetTime > 4000L)) {
                lastTarget = null;
            }
        });

        HudRenderCallback.EVENT.register(this::renderHud);
    }

    private void pruneOldClicks(Deque<Long> clicks, long now) {
        while (!clicks.isEmpty() && now - clicks.peekFirst() > 1000L) {
            clicks.removeFirst();
        }
    }

    private void renderHud(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null || client.options.hudHidden) {
            return;
        }

        ModConfig.Data cfg = ModConfig.get();
        TextRenderer textRenderer = client.textRenderer;
        int screenW = client.getWindow().getScaledWidth();
        int screenH = client.getWindow().getScaledHeight();

        int nextTopY = 8;

        // 1. Чёрный водяной знак "Nebula Visual" в левом верхнем углу
        if (cfg.watermark) {
            String watermark = "Nebula Visual";
            int wmX = 8;
            int wmY = nextTopY;
            int wmW = textRenderer.getWidth(watermark) + 12;
            int wmH = 16;
            context.fill(wmX, wmY, wmX + wmW, wmY + wmH, WATERMARK_BG);
            drawBorder(context, wmX, wmY, wmW, wmH, WATERMARK_BORDER);
            context.drawText(textRenderer, watermark, wmX + 6, wmY + 4, TEXT_LIGHT, false);
            nextTopY = wmY + wmH + 4;
        }

        // 2. FPS и Ping под водяным знаком
        if (cfg.fpsPing) {
            int fps = client.getCurrentFps();
            int ping = getPing(client);
            String statsLine = "FPS: " + fps + "  |  Ping: " + ping + "ms";
            int statsX = 8;
            int statsY = nextTopY;
            int statsW = textRenderer.getWidth(statsLine) + 12;
            int statsH = 15;
            context.fill(statsX, statsY, statsX + statsW, statsY + statsH, PANEL_BG);
            drawBorder(context, statsX, statsY, statsW, statsH, WATERMARK_BORDER);
            context.drawText(textRenderer, statsLine, statsX + 6, statsY + 3, TEXT_MUTED, false);
            nextTopY = statsY + statsH + 7;
        } else {
            nextTopY += 3;
        }

        // 3. Координаты XYZ в левом нижнем углу
        if (cfg.xyz) {
            int x = (int) Math.floor(client.player.getX());
            int y = (int) Math.floor(client.player.getY());
            int z = (int) Math.floor(client.player.getZ());
            String xyzLine = "XYZ: " + x + "  " + y + "  " + z;
            int xyzX = 8;
            int xyzY = screenH - 23;
            int xyzW = textRenderer.getWidth(xyzLine) + 12;
            int xyzH = 15;
            context.fill(xyzX, xyzY, xyzX + xyzW, xyzY + xyzH, PANEL_BG);
            drawBorder(context, xyzX, xyzY, xyzW, xyzH, WATERMARK_BORDER);
            context.drawText(textRenderer, xyzLine, xyzX + 6, xyzY + 3, TEXT_LIGHT, false);
        }

        // 4. Keystrokes (W, A, S, D, SPACE) и CPS
        int afterKeysY = nextTopY;
        if (cfg.keystrokes) {
            afterKeysY = renderKeystrokes(context, textRenderer, client.options, 8, nextTopY) + 4;
        }
        if (cfg.cps) {
            String cpsLine = "CPS: " + leftClicks.size() + " LMB | " + rightClicks.size() + " RMB";
            int cpsX = 8;
            int cpsY = afterKeysY;
            int cpsW = textRenderer.getWidth(cpsLine) + 12;
            int cpsH = 15;
            context.fill(cpsX, cpsY, cpsX + cpsW, cpsY + cpsH, PANEL_BG);
            drawBorder(context, cpsX, cpsY, cpsW, cpsH, WATERMARK_BORDER);
            context.drawText(textRenderer, cpsLine, cpsX + 6, cpsY + 3, TEXT_LIGHT, false);
        }

        // 5. Armor HUD
        if (cfg.armorHud) {
            drawArmorHud(context, textRenderer, client.player, screenW, screenH);
        }

        // 6. Potion HUD
        if (cfg.potionHud) {
            drawPotionHud(context, textRenderer, client.player, screenW);
        }

        // 7. Target HUD + статус друга
        if (cfg.targetHud && lastTarget != null) {
            drawTargetHud(context, textRenderer, lastTarget, cfg.friendTag, screenW, screenH);
        }
    }

    private int renderKeystrokes(DrawContext context, TextRenderer textRenderer, GameOptions options, int x, int y) {
        int keySize = 20;
        int gap = 2;

        drawKey(context, textRenderer, "W", options.forwardKey.isPressed(), x + keySize + gap, y, keySize, keySize);

        int row2Y = y + keySize + gap;
        drawKey(context, textRenderer, "A", options.leftKey.isPressed(), x, row2Y, keySize, keySize);
        drawKey(context, textRenderer, "S", options.backKey.isPressed(), x + keySize + gap, row2Y, keySize, keySize);
        drawKey(context, textRenderer, "D", options.rightKey.isPressed(), x + (keySize + gap) * 2, row2Y, keySize, keySize);

        int spaceY = row2Y + keySize + gap;
        int spaceW = keySize * 3 + gap * 2;
        int spaceH = 14;
        drawKey(context, textRenderer, "SPACE", options.jumpKey.isPressed(), x, spaceY, spaceW, spaceH);

        return spaceY + spaceH;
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

    private void drawArmorHud(DrawContext context, TextRenderer tr, ClientPlayerEntity player, int screenW, int screenH) {
        List<ItemStack> pieces = List.of(
                player.getMainHandStack(),
                player.getEquippedStack(EquipmentSlot.HEAD),
                player.getEquippedStack(EquipmentSlot.CHEST),
                player.getEquippedStack(EquipmentSlot.LEGS),
                player.getEquippedStack(EquipmentSlot.FEET)
        );

        int x = screenW - 96;
        int y = screenH - 94;
        for (ItemStack stack : pieces) {
            if (stack.isEmpty()) {
                y += 16;
                continue;
            }
            context.drawItem(stack, x, y);
            if (stack.isDamageable()) {
                int left = stack.getMaxDamage() - stack.getDamage();
                context.drawText(tr, String.valueOf(left), x + 20, y + 4, TEXT_LIGHT, false);
            }
            y += 16;
        }
    }

    private void drawPotionHud(DrawContext context, TextRenderer tr, ClientPlayerEntity player, int screenW) {
        Collection<StatusEffectInstance> effects = player.getStatusEffects();
        if (effects.isEmpty()) return;

        int y = 8;
        for (StatusEffectInstance effect : effects) {
            String name = effect.getEffectType().value().getName().getString();
            int seconds = Math.max(0, effect.getDuration() / 20);
            String line = name + " (" + seconds + "s)";
            int w = tr.getWidth(line) + 10;
            int x = screenW - w - 8;
            context.fill(x, y, x + w, y + 14, PANEL_BG);
            drawBorder(context, x, y, w, 14, WATERMARK_BORDER);
            context.drawText(tr, line, x + 5, y + 3, TEXT_MUTED, false);
            y += 16;
        }
    }

    private void drawTargetHud(
            DrawContext context,
            TextRenderer tr,
            LivingEntity target,
            boolean showFriendTag,
            int screenW,
            int screenH
    ) {
        String rawName = target.getName().getString();
        boolean isFriend = target instanceof PlayerEntity && ModConfig.isFriend(rawName);
        String header = rawName + ((showFriendTag && isFriend) ? " [FRIEND]" : "");

        int boxW = Math.max(120, tr.getWidth(header) + 16);
        int boxH = 34;
        int x = screenW / 2 + 12;
        int y = screenH / 2 - 17;

        int accent = isFriend ? FRIEND_ACCENT : ENEMY_ACCENT;

        context.fill(x, y, x + boxW, y + boxH, 0xE607080B);
        drawBorder(context, x, y, boxW, boxH, WATERMARK_BORDER);
        context.fill(x, y, x + boxW, y + 2, accent);

        context.drawText(tr, header, x + 6, y + 5, isFriend ? FRIEND_ACCENT : TEXT_LIGHT, false);

        float hpRatio = target.getMaxHealth() > 0f
                ? Math.max(0f, Math.min(1f, target.getHealth() / target.getMaxHealth()))
                : 0f;
        int barW = boxW - 12;
        context.fill(x + 6, y + 17, x + 6 + barW, y + 22, 0xFF1E222B);

        int hpW = Math.round(barW * hpRatio);
        if (hpW > 0) {
            context.fill(x + 6, y + 17, x + 6 + hpW, y + 22, accent);
        }

        String hpText = String.format("%.1f HP", target.getHealth());
        context.drawText(tr, hpText, x + 6, y + 24, TEXT_MUTED, false);
    }

    private void drawBorder(DrawContext context, int x, int y, int w, int h, int color) {
        context.fill(x, y, x + w, y + 1, color);
        context.fill(x, y + h - 1, x + w, y + h, color);
        context.fill(x, y, x + 1, y + h, color);
        context.fill(x + w - 1, y, x + w, y + h, color);
    }

    private int getPing(MinecraftClient client) {
        if (client.player == null || client.getNetworkHandler() == null) {
            return 0;
        }
        var entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
        return entry != null ? entry.getLatency() : 0;
    }
}