package com.potassium.client.gui.cs;

import com.potassium.client.gui.cs.CsClickGuiModel.Module;

final class CsCardRenderer {
    static float baseHeight(Module m, float s) { return 64 * s; }

    static void draw(UiDrawList ui, Module m, float x, float y, float w, float h, float s, int accent,
                     boolean favorite, boolean expanded, boolean hover, String bind, boolean binding, float dt) {
        ui.roundedRect(x, y, w, h, 6 * s, hover ? 0xFF1C1C1C : 0xFF161616)
          .outlineRoundedRect(x, y, w, h, 6 * s, Math.max(1, .6f * s), m.enabled ? accent : 0xFF262626)
          .icon(x + 16 * s, y + 16 * s, 10 * s, favorite ? accent : 0xFF55565A, 0xE838)
          .strongText(x + 29 * s, y + 16 * s, 9 * s, 0xFFF7F4EC, UiDrawList.trim(m.name, 9 * s, w - 78 * s))
          .icon(x + w - 37 * s, y + 16 * s, 9 * s, expanded ? accent : 0xFF898A85, 0xE8B8)
          .text(x + 10 * s, y + 33 * s, 7 * s, 0xFF898A85, UiDrawList.trim(m.description, 7 * s, w - 20 * s));
        if (!m.toggleable()) return;
        float p = m.animation.update(dt, 20);
        ui.roundedRect(x + w - 25 * s, y + 11 * s, 18 * s, 10 * s, 5 * s, p > .5f ? accent : 0xFF2A2A2A)
          .circle(x + w - (20 - 8 * p) * s, y + 16 * s, 3.5f * s, p > .5f ? 0xFF151515 : 0xFFD9D5C9)
          .text(x + 10 * s, y + 50 * s, 7 * s, 0xFF898A85, "Keybind")
          .roundedRect(x + w - 44 * s, y + 42 * s, 34 * s, 17 * s, 4 * s, 0xFF242424)
          .centeredText(x + w - 27 * s, y + 50.5f * s, 6.5f * s, binding ? accent : 0xFFD9D5C9,
                  binding ? "..." : bind, true);
    }
}
