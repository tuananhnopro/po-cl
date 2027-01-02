package com.potassium.client.gui.cs;

public final class SliderModel {
    private final float min, max;
    private float value, shown;
    public SliderModel(float min, float max, float value) {
        this.min = min; this.max = max; set(value); shown = ratio();
    }
    public float value() { return value; }
    public void set(float v) { value = Math.max(min, Math.min(max, v)); }
    public void setFromMouse(float mx, float x, float w) {
        set(min + Math.max(0, Math.min(1, (mx - x) / w)) * (max - min));
    }
    private float ratio() { return max == min ? 0 : (value - min) / (max - min); }
    public float update(float dt) {
        shown += (ratio() - shown) * (1 - (float) Math.exp(-20 * dt));
        return shown;
    }
}
