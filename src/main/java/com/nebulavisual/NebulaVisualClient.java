package com.nebulavisual;

import com.nebulavisual.module.ModuleManager;
import com.nebulavisual.util.BindManager;
import com.nebulavisual.util.FriendTracker;
import com.nebulavisual.util.RenderUtil;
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
import java.util.Locale;

public class NebulaVisualClient implements ClientModInitializer {

    private static final int PANEL_BG = 0x99101218;
    private static final int KEY_IDLE_BG = 0x8814161E;
    private static final int KEY_ACTIVE_BG = 0xCCE6ECF5;
    private static final int TEXT_LIGHT = 0xFFF3F6FA;
    private static final int TEXT_MUTED = 0xFFB8C2D1;
    private static final int TEXT_DARK = 0xFF0B0D12;
    private static final int WATERMARK_BG = 0xE607080B;
    private static final int WATERMARK_BORDER = 0xFF1E222B;
    private static final int NEBULA_ACCENT = 0xFFB879FF;
    private static final int NEBULA_BADGE = 0xFF8B5CF6;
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
        DiscordRpc.start("Playing with NebulaVisuals", "Minecraft 1.21.11", "logo");
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            ModConfig.save();
            DiscordRpc.stop();
        }, "NebulaVisuals-RPC-Shutdown"));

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
            ModConfig.tickSave();
            if (client.player == null) return;

            while (openGuiKey.wasPressed()) {
                client.setScreen(new ClickGuiScreen());
            }

            BindManager.tick(client, ModuleManager.getAll());
            FriendTracker.tick(client);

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

        boolean showWatermark = ModuleManager.isEnabled("watermark");
        boolean showFpsPing = ModuleManager.isEnabled("fps_ping");
        boolean showCoords = ModuleManager.isEnabled("coords");
        boolean showKeystrokes = ModuleManager.isEnabled("keystrokes");
        boolean showCps = ModuleManager.isEnabled("cps");
        boolean showArmor = ModuleManager.isEnabled("armor_hud");
        boolean showPotions = ModuleManager.isEnabled("potion_hud");
        boolean showTarget = ModuleManager.isEnabled("target_hud");
        boolean showFriendTag = ModuleManager.isEnabled("friend_tag");
        boolean roundedUi = ModuleManager.isEnabled("rounded_ui");

        if (showWatermark) {
            int fpsPingTextW = showFpsPing
                    ? textRenderer.getWidth(" | " + client.getCurrentFps() + " FPS | " + getPing(client) + " ms")
                    : 0;
            int coordsTextW = showCoords
                    ? textRenderer.getWidth(" | " + formatCoordinate(client.player.getX()) + " " +
                      formatCoordinate(client.player.getY()) + " " + formatCoordinate(client.player.getZ()))
                    : 0;
            int wmW = 20 + 8 + textRenderer.getWidth("NebulaVisuals") + fpsPingTextW + coordsTextW + 14;
            int wmX = clampPosition(cfg.watermarkPos.x, 8, wmW, screenW);
            int wmY = clampPosition(cfg.watermarkPos.y, 8, 22, screenH);
            renderWatermarkAt(context, textRenderer, client, wmX, wmY, showFpsPing, showCoords, roundedUi);
        }

        if (showKeystrokes) {
            int keyW = 64;
            int keyH = 74;
            int x = clampPosition(cfg.keystrokesPos.x, 8, keyW, screenW);
            int y = clampPosition(cfg.keystrokesPos.y, screenH - keyH - 8, keyH, screenH);
            renderKeystrokes(context, textRenderer, client.options, x, y, roundedUi);
        }

        if (showCps) {
            String cpsLine = "CPS: " + leftClicks.size() + " LMB | " + rightClicks.size() + " RMB";
            int cpsW = textRenderer.getWidth(cpsLine) + 12;
            int cpsH = 15;
            int cpsX = clampPosition(cfg.cpsPos.x, 8, cpsW, screenW);
            int cpsY = clampPosition(cfg.cpsPos.y, 8, cpsH, screenH);
            if (roundedUi) {
                RenderUtil.drawRoundedRect(context, cpsX, cpsY, cpsW, cpsH, 4, PANEL_BG);
            } else {
                context.fill(cpsX, cpsY, cpsX + cpsW, cpsY + cpsH, PANEL_BG);
            }
            drawBorder(context, cpsX, cpsY, cpsW, cpsH, WATERMARK_BORDER);
            context.drawText(textRenderer, cpsLine, cpsX + 6, cpsY + 3, TEXT_LIGHT, false);
        }

        if (showArmor) {
            drawArmorHud(context, textRenderer, client.player, screenW, screenH, cfg.armorPos);
        }

        if (showPotions) {
            drawPotionHud(context, textRenderer, client.player, screenW, screenH, cfg.potionPos, roundedUi);
        }

        if (showTarget && lastTarget != null) {
            drawTargetHud(context, textRenderer, lastTarget, showFriendTag, screenW, screenH, cfg.targetPos, roundedUi);
        }
    }

    private int renderWatermarkAt(
            DrawContext context,
            TextRenderer tr,
            MinecraftClient client,
            int x,
            int y,
            boolean showFpsPing,
            boolean showCoords,
            boolean roundedUi
    ) {
        String fpsPing = showFpsPing ? " | " + client.getCurrentFps() + " FPS | " + getPing(client) + " ms" : "";
        String coords = showCoords
                ? " | " + formatCoordinate(client.player.getX()) + " " +
                  formatCoordinate(client.player.getY()) + " " + formatCoordinate(client.player.getZ())
                : "";
        String title = "NebulaVisuals";
        int badgeW = 20;
        int titleW = tr.getWidth(title);
        int detailsW = tr.getWidth(fpsPing + coords);
        int w = badgeW + 8 + titleW + (fpsPing.isEmpty() && coords.isEmpty() ? 0 : detailsW) + 14;
        int h = 22;

        if (roundedUi) {
            RenderUtil.drawRoundedRect(context, x, y, w, h, 5, WATERMARK_BG);
            drawRoundedBorder(context, x, y, w, h, 5, NEBULA_ACCENT);
        } else {
            context.fill(x, y, x + w, y + h, WATERMARK_BG);
            drawBorder(context, x, y, w, h, NEBULA_ACCENT);
        }

        int badgeX = x + 4;
        int badgeY = y + 3;
        if (roundedUi) {
            RenderUtil.drawRoundedRect(context, badgeX, badgeY, 16, 16, 4, NEBULA_BADGE);
        } else {
            context.fill(badgeX, badgeY, badgeX + 16, badgeY + 16, NEBULA_BADGE);
        }
        String n = "N";
        context.drawText(tr, n, badgeX + (16 - tr.getWidth(n)) / 2, badgeY + 4, 0xFFFFFFFF, false);

        int textX = badgeX + 16 + 7;
        context.drawText(tr, title, textX, y + 7, TEXT_LIGHT, false);
        textX += titleW;
        if (!fpsPing.isEmpty()) {
            context.drawText(tr, fpsPing, textX, y + 7, TEXT_MUTED, false);
            textX += tr.getWidth(fpsPing);
        }
        if (!coords.isEmpty()) {
            context.drawText(tr, coords, textX, y + 7, TEXT_MUTED, false);
        }
        return w;
    }

    private String formatCoordinate(double value) {
        return String.format(Locale.ROOT, "%.1f", value).replace('.', ',');
    }

    private int renderKeystrokes(DrawContext context, TextRenderer textRenderer, GameOptions options, int x, int y, boolean roundedUi) {
        int keySize = 20;
        int gap = 2;

        drawKey(context, textRenderer, "W", options.forwardKey.isPressed(), x + keySize + gap, y, keySize, keySize, roundedUi);

        int row2Y = y + keySize + gap;
        drawKey(context, textRenderer, "A", options.leftKey.isPressed(), x, row2Y, keySize, keySize, roundedUi);
        drawKey(context, textRenderer, "S", options.backKey.isPressed(), x + keySize + gap, row2Y, keySize, keySize, roundedUi);
        drawKey(context, textRenderer, "D", options.rightKey.isPressed(), x + (keySize + gap) * 2, row2Y, keySize, keySize, roundedUi);

        int mouseY = row2Y + keySize + gap;
        int mouseW = (keySize * 3 + gap * 2 - gap) / 2;
        drawKey(context, textRenderer, "LMB", prevAttackDown, x, mouseY, mouseW, 16, roundedUi);
        drawKey(context, textRenderer, "RMB", prevUseDown, x + mouseW + gap, mouseY, mouseW, 16, roundedUi);

        int spaceY = mouseY + 16 + gap;
        int spaceW = keySize * 3 + gap * 2;
        drawKey(context, textRenderer, "SPACE", options.jumpKey.isPressed(), x, spaceY, spaceW, 16, roundedUi);

        return spaceY + 16;
    }

    private void drawKey(DrawContext context, TextRenderer textRenderer, String label, boolean pressed,
                         int x, int y, int w, int h, boolean roundedUi) {
        int bg = pressed ? KEY_ACTIVE_BG : KEY_IDLE_BG;
        int fg = pressed ? TEXT_DARK : TEXT_LIGHT;
        if (roundedUi) {
            RenderUtil.drawRoundedRect(context, x, y, w, h, 3, bg);
        } else {
            context.fill(x, y, x + w, y + h, bg);
        }
        drawBorder(context, x, y, w, h, WATERMARK_BORDER);

        int textX = x + (w - textRenderer.getWidth(label)) / 2;
        int textY = y + (h - textRenderer.fontHeight) / 2 + 1;
        context.drawText(textRenderer, label, textX, textY, fg, false);
    }

    private void drawArmorHud(DrawContext context, TextRenderer tr, ClientPlayerEntity player, int screenW, int screenH, ModConfig.HudPosition pos) {
        List<ItemStack> pieces = List.of(
                player.getMainHandStack(),
                player.getEquippedStack(EquipmentSlot.HEAD),
                player.getEquippedStack(EquipmentSlot.CHEST),
                player.getEquippedStack(EquipmentSlot.LEGS),
                player.getEquippedStack(EquipmentSlot.FEET)
        );

        int x = clampPosition(pos.x, screenW - 96, 96, screenW);
        int y = clampPosition(pos.y, screenH - 94, 94, screenH);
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

    private void drawPotionHud(DrawContext context, TextRenderer tr, ClientPlayerEntity player, int screenW, int screenH, ModConfig.HudPosition pos, boolean roundedUi) {
        Collection<StatusEffectInstance> effects = player.getStatusEffects();
        if (effects.isEmpty()) return;

        int y = clampPosition(pos.y, 8, effects.size() * 16, screenH);
        for (StatusEffectInstance effect : effects) {
            String name = effect.getEffectType().value().getName().getString();
            int seconds = Math.max(0, effect.getDuration() / 20);
            String line = name + " (" + seconds + "s)";
            int w = tr.getWidth(line) + 10;
            int x = clampPosition(pos.x, screenW - w - 8, w, screenW);
            if (roundedUi) {
                RenderUtil.drawRoundedRect(context, x, y, w, 14, 4, PANEL_BG);
            } else {
                context.fill(x, y, x + w, y + 14, PANEL_BG);
            }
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
            int screenH,
            ModConfig.HudPosition pos,
            boolean roundedUi
    ) {
        String rawName = target.getName().getString();
        boolean isFriend = target instanceof PlayerEntity && (ModConfig.isFriend(rawName) || FriendTracker.isFriend(rawName));
        String header = rawName + ((showFriendTag && isFriend) ? " [FRIEND]" : "");

        int boxW = Math.max(120, tr.getWidth(header) + 16);
        int boxH = 34;
        int x = clampPosition(pos.x, screenW / 2 + 12, boxW, screenW);
        int y = clampPosition(pos.y, screenH / 2 - 17, boxH, screenH);

        int accent = isFriend ? FRIEND_ACCENT : ENEMY_ACCENT;

        if (roundedUi) {
            RenderUtil.drawRoundedRect(context, x, y, boxW, boxH, 5, 0xE607080B);
        } else {
            context.fill(x, y, x + boxW, y + boxH, 0xE607080B);
        }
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

    private void drawRoundedBorder(DrawContext context, int x, int y, int w, int h, int radius, int color) {
        radius = Math.min(radius, Math.min(w, h) / 2);
        context.fill(x + radius, y, x + w - radius, y + 1, color);
        context.fill(x + radius, y + h - 1, x + w - radius, y + h, color);
        context.fill(x, y + radius, x + 1, y + h - radius, color);
        context.fill(x + w - 1, y + radius, x + w, y + h - radius, color);
    }

    private int clampPosition(int configured, int defaultValue, int size, int screenSize) {
        int value = configured >= 0 ? configured : defaultValue;
        return Math.max(0, Math.min(value, Math.max(0, screenSize - size)));
    }

    private int getPing(MinecraftClient client) {
        if (client.player == null || client.getNetworkHandler() == null) {
            return 0;
        }
        var entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
        return entry != null ? entry.getLatency() : 0;
    }
}
