package com.nebulavisual.util;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public final class BindManager {
    private static final Map<Integer, Boolean> PREVIOUS_STATES = new HashMap<>();

    private BindManager() {
    }

    public interface BindableModule {
        int getKeyBind();
        void toggle();
    }

    public static void tick(MinecraftClient client, Collection<? extends BindableModule> modules) {
        if (client == null || client.currentScreen != null) {
            PREVIOUS_STATES.clear();
            return;
        }

        long handle = client.getWindow().getHandle();
        for (BindableModule module : modules) {
            int key = module.getKeyBind();
            if (key == GLFW.GLFW_KEY_UNKNOWN || key < 0) continue;

            boolean pressed = isKeyOrMousePressed(handle, key);
            boolean wasPressed = PREVIOUS_STATES.getOrDefault(key, false);

            if (pressed && !wasPressed) {
                module.toggle();
            }
            PREVIOUS_STATES.put(key, pressed);
        }
    }

    private static boolean isKeyOrMousePressed(long windowHandle, int code) {
        if (code >= 0 && code <= GLFW.GLFW_MOUSE_BUTTON_LAST && code < 16) {
            return GLFW.glfwGetMouseButton(windowHandle, code) == GLFW.GLFW_PRESS;
        }
        return GLFW.glfwGetKey(windowHandle, code) == GLFW.GLFW_PRESS;
    }

    public static String formatKey(int keyCode) {
        if (keyCode == GLFW.GLFW_KEY_UNKNOWN || keyCode < 0) {
            return "NONE";
        }
        if (keyCode < 16) {
            return switch (keyCode) {
                case GLFW.GLFW_MOUSE_BUTTON_LEFT -> "M1";
                case GLFW.GLFW_MOUSE_BUTTON_RIGHT -> "M2";
                case GLFW.GLFW_MOUSE_BUTTON_MIDDLE -> "M3";
                default -> "M" + (keyCode + 1);
            };
        }

        String name = GLFW.glfwGetKeyName(keyCode, 0);
        if (name != null && !name.isBlank()) {
            return name.toUpperCase();
        }

        return switch (keyCode) {
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "LSHIFT";
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RSHIFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "LCTRL";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "RCTRL";
            case GLFW.GLFW_KEY_LEFT_ALT -> "LALT";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "RALT";
            case GLFW.GLFW_KEY_TAB -> "TAB";
            case GLFW.GLFW_KEY_CAPS_LOCK -> "CAPS";
            default -> "KEY_" + keyCode;
        };
    }
}