package com.potassium.client.gui.cs;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Thay cho renderer NanoVG bị thiếu: vẽ bằng GuiGraphics, đơn vị là pixel màn hình. */
public final class UiDrawList {
    private final List<Consumer<GuiGraphics>> ops = new ArrayList<>();

    private UiDrawList add(Consumer<GuiGraphics> op) { ops.add(op); return this; }
    public void submit(GuiGraphics g) { for (Consumer<GuiGraphics> op : ops) op.accept(g); }

    private static void fill(GuiGraphics g, float x, float y, float x2, float y2, int c) {
        int a = Math.round(x), b = Math.round(y), d = Math.round(x2), e = Math.round(y2);
        if (d > a && e > b && (c >>> 24) != 0) g.fill(a, b, d, e, c);
    }

    private static float inset(float row, float h, float r) {
        float d = row < r ? r - row - .5f : row >= h - r ? row - (h - r) + .5f : 0;
        return d <= 0 ? 0 : r - (float) Math.sqrt(Math.max(0, r * r - d * d));
    }

    public UiDrawList rect(float x, float y, float w, float h, int c) {
        return add(g -> fill(g, x, y, x + Math.max(1, w), y + Math.max(1, h), c));
    }

    public UiDrawList roundedRect(float x, float y, float w, float h, float radius, int c) {
        float r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        return add(g -> {
            if (r < 1) { fill(g, x, y, x + w, y + h, c); return; }
            int edge = (int) Math.ceil(r);
            fill(g, x, y + edge, x + w, y + h - edge, c);
            for (int i = 0; i < edge; i++) {
                float in = inset(i, h, r);
                fill(g, x + in, y + i, x + w - in, y + i + 1, c);
                fill(g, x + in, y + h - i - 1, x + w - in, y + h - i, c);
            }
        });
    }

    public UiDrawList outlineRoundedRect(float x, float y, float w, float h, float radius, float stroke, int c) {
        float t = Math.max(1, stroke), r = Math.min(radius, Math.min(w, h) / 2);
        rect(x + r, y, w - 2 * r, t, c).rect(x + r, y + h - t, w - 2 * r, t, c);
        rect(x, y + r, t, h - 2 * r, c).rect(x + w - t, y + r, t, h - 2 * r, c);
        if (r < 1) return this;
        return add(g -> {
            for (int i = 0; i < (int) Math.ceil(r); i++) {
                float in = inset(i, h, r), next = i + 1 < r ? inset(i + 1, h, r) : 0;
                float len = Math.max(t, in - next);
                for (float yy : new float[]{y + i, y + h - i - 1}) {
                    fill(g, x + in, yy, x + in + len, yy + 1, c);
                    fill(g, x + w - in - len, yy, x + w - in, yy + 1, c);
                }
            }
        });
    }

    public UiDrawList gradientRoundedRect(float x, float y, float w, float h, float radius,
                                          int from, int to, boolean horizontal) {
        return add(g -> {
            if (!horizontal) {
                g.fillGradient(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h), from, to);
                return;
            }
            for (int i = 0; i < w; i++) {
                float t = w <= 1 ? 0 : i / (w - 1);
                int c = 0;
                for (int s = 0; s < 32; s += 8) {
                    int a = (from >>> s) & 255, b = (to >>> s) & 255;
                    c |= Math.round(a + (b - a) * t) << s;
                }
                fill(g, x + i, y, x + i + 1, y + h, c);
            }
        });
    }

    public UiDrawList circle(float x, float y, float r, int c) {
        return roundedRect(x - r, y - r, r * 2, r * 2, r, c);
    }

    public UiDrawList triangle(float ax, float ay, float bx, float by, float cx, float cy, int c) {
        // Chỉ dùng cho tam giác cân đỉnh trên (hiệu ứng nền).
        return add(g -> {
            float h = by - ay;
            for (int i = 0; i < h; i++) {
                float half = (cx - bx) / 2 * (i + 1) / h;
                fill(g, ax - half, ay + i, ax + half, ay + i + 1, c);
            }
        });
    }

    public UiDrawList line(float x1, float y1, float x2, float y2, float stroke, int c) {
        float t = Math.max(1, stroke);
        if (Math.abs(y1 - y2) < .5f) return rect(Math.min(x1, x2), y1, Math.abs(x2 - x1), t, c);
        if (Math.abs(x1 - x2) < .5f) return rect(x1, Math.min(y1, y2), t, Math.abs(y2 - y1), c);
        int n = (int) Math.ceil(Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1)));
        return add(g -> {
            for (int i = 0; i <= n; i++) {
                float px = x1 + (x2 - x1) * i / n, py = y1 + (y2 - y1) * i / n;
                fill(g, px, py, px + t, py + t, c);
            }
        });
    }

    private static Font font() { return Minecraft.getInstance().font; }

    public static float textWidth(String s, float size, boolean bold) {
        return font().width(s) * size / 8.5f;
    }

    static String trim(String s, float size, float max) {
        if (textWidth(s, size, false) <= max) return s;
        return font().plainSubstrByWidth(s, (int) (max * 8.5f / size) - font().width("...")) + "...";
    }

    /** y là tâm dọc của chữ. */
    public UiDrawList text(float x, float y, float size, int c, String s) {
        if ((c >>> 24) < 4) return this;
        return add(g -> {
            float k = size / 8.5f;
            g.pose().pushMatrix();
            g.pose().translate(x, y - 4 * k);
            g.pose().scale(k, k);
            g.drawString(font(), s, 0, 0, c, false);
            g.pose().popMatrix();
        });
    }

    public UiDrawList strongText(float x, float y, float size, int c, String s) {
        return text(x, y, size, c, s);
    }

    public UiDrawList rightText(float x, float y, float size, int c, String s, boolean bold) {
        return text(x - textWidth(s, size, bold), y, size, c, s);
    }

    public UiDrawList centeredText(float x, float y, float size, int c, String s, boolean bold) {
        return text(x - textWidth(s, size, bold) / 2, y, size, c, s);
    }

    /** Bộ font icon gốc không có, nên dùng ký tự thay thế. */
    public UiDrawList icon(float x, float y, float size, int c, int code) {
        String s = switch (code) {
            case 0xE001 -> "K"; case 0xE838 -> "★"; case 0xE871 -> "▦"; case 0xE8B6 -> "⌕";
            case 0xE5CF -> "▼"; case 0xE5CE -> "▲"; case 0xE5CA -> "✔"; case 0xE8B8 -> "⚙";
            case 0xE8F4 -> "⚔"; case 0xE51C -> "☀"; default -> "◆";
        };
        return centeredText(x, y, size, c, s, false);
    }

    public UiDrawList pushScissor(float x, float y, float w, float h) {
        return add(g -> g.enableScissor(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h)));
    }

    public UiDrawList popScissor() { return add(GuiGraphics::disableScissor); }
}
