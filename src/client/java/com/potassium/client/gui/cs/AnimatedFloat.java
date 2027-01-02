package com.potassium.client.gui.cs;

public final class AnimatedFloat {
    private float value, target;
    public AnimatedFloat(float start) { value = target = start; }
    public void setTarget(float t) { target = t; }
    public float update(float dt, float speed) {
        value += (target - value) * (1 - (float) Math.exp(-speed * dt));
        return value;
    }
}
