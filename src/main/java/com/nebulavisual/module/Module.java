package com.nebulavisual.module;

import com.nebulavisual.util.BindManager;
import org.lwjgl.glfw.GLFW;

public class Module implements BindManager.BindableModule {
    private final String id;
    private final String name;
    private final ModuleCategory category;
    private final String subCategory;

    private boolean enabled;
    private int keyBind = GLFW.GLFW_KEY_UNKNOWN;
    private float scale = 1.0f;
    private int opacity = 85;

    public Module(String id, String name, ModuleCategory category, String subCategory, boolean enabled) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.subCategory = subCategory;
        this.enabled = enabled;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public ModuleCategory getCategory() {
        return category;
    }

    public String getSubCategory() {
        return subCategory;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        if (this.enabled == enabled) return;
        this.enabled = enabled;
        if (enabled) {
            onEnable();
        } else {
            onDisable();
        }
    }

    @Override
    public void toggle() {
        setEnabled(!this.enabled);
    }

    @Override
    public int getKeyBind() {
        return keyBind;
    }

    public void setKeyBind(int keyBind) {
        this.keyBind = keyBind;
    }

    public float getScale() {
        return scale;
    }

    public void setScale(float scale) {
        this.scale = Math.max(0.5f, Math.min(2.0f, scale));
    }

    public int getOpacity() {
        return opacity;
    }

    public void setOpacity(int opacity) {
        this.opacity = Math.max(10, Math.min(100, opacity));
    }

    protected void onEnable() {
    }

    protected void onDisable() {
    }
}