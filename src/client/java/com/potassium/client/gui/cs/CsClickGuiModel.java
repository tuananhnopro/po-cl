package com.potassium.client.gui.cs;

import com.potassium.client.gui.ModuleCategory;
import com.potassium.client.input.KeyNames;
import com.potassium.client.module.ModuleManager;
import com.potassium.client.setting.*;

import java.util.ArrayList;
import java.util.List;

/** Cầu nối giữa menu và module/setting của Potassium. */
public final class CsClickGuiModel {
    public record Category(String name, int icon, String description, List<Module> modules) {}

    public static final class Module {
        private final com.potassium.client.module.Module backing;
        public final String name, description;
        public final List<Setting> settings = new ArrayList<>();
        public final AnimatedFloat animation;
        public boolean enabled;

        Module(com.potassium.client.module.Module backing) {
            this.backing = backing;
            name = backing.getName();
            description = backing.getDescription();
            enabled = backing.isEnabled();
            animation = new AnimatedFloat(enabled ? 1 : 0);
            for (com.potassium.client.setting.Setting<?> s : backing.getSettings()) {
                if (s instanceof BoolSetting v) settings.add(new Toggle(v));
                else if (s instanceof NumberSetting v) settings.add(new Slider(v));
                else if (s instanceof EnumSetting<?> v) settings.add(new Choice(v));
                else if (s instanceof ColorSetting v) settings.add(new ColorValue(v));
                else if (s instanceof KeybindSetting v) settings.add(new Key(v));
                else if (s instanceof ButtonSetting v) settings.add(new Button(v));
            }
        }
        public boolean toggleable() { return backing.isToggleable(); }
        public void toggle() { backing.toggle(); refresh(); }
        public int bind() { return backing.getBind().get(); }
        public void bind(int key) { backing.getBind().set(key); }
        /** Đồng bộ lại mỗi frame: phím tắt hoặc nhóm loại trừ có thể đổi trạng thái. */
        void refresh() {
            enabled = backing.isEnabled();
            animation.setTarget(enabled ? 1 : 0);
            for (Setting s : settings) s.refresh();
        }
    }

    public abstract static class Setting {
        private final com.potassium.client.setting.Setting<?> base;
        Setting(com.potassium.client.setting.Setting<?> base) { this.base = base; }
        public String name() { return base.getName(); }
        public String hint() { return base.getDescription(); }
        public boolean visible() { return base.isVisible(); }
        void refresh() {}
    }

    public static final class Toggle extends Setting {
        private final BoolSetting backing;
        public final AnimatedFloat animation;
        public boolean value;
        Toggle(BoolSetting b) { super(b); backing = b; value = b.get(); animation = new AnimatedFloat(value ? 1 : 0); }
        public void toggle() { backing.toggle(); refresh(); }
        @Override void refresh() { value = backing.get(); animation.setTarget(value ? 1 : 0); }
    }

    public static final class Slider extends Setting {
        private final NumberSetting backing;
        public final SliderModel model;
        Slider(NumberSetting n) {
            super(n); backing = n;
            model = new SliderModel((float) n.getMin(), (float) n.getMax(), n.getFloat());
        }
        public String value() { return backing.format(); }
        public void sync() { backing.set((double) model.value()); refresh(); }
        @Override void refresh() { model.set(backing.getFloat()); }
    }

    public static final class Choice extends Setting {
        private final EnumSetting<?> backing;
        public final List<String> values = new ArrayList<>();
        public int selected;
        Choice(EnumSetting<?> e) {
            super(e); backing = e;
            for (Object o : e.get().getDeclaringClass().getEnumConstants()) values.add(o.toString());
            refresh();
        }
        public String value() { return backing.label(); }
        public void select(int index) {
            for (int i = 0; i < values.size() && backing.get().ordinal() != index; i++) backing.next();
            refresh();
        }
        @Override void refresh() { selected = backing.get().ordinal(); }
    }

    /** Giữ nguyên kiểu để CsSettingsPanel biên dịch được; Potassium chưa có loại setting này. */
    public static final class Group extends Setting {
        public final List<Toggle> values = List.of();
        private Group() { super(null); }
        public String summary() { return ""; }
    }

    public static final class ColorValue extends Setting {
        private final ColorSetting backing;
        private final float[] hsb = new float[3];
        private int seen;
        ColorValue(ColorSetting c) { super(c); backing = c; refresh(); }
        @Override void refresh() {
            if (seen == backing.get()) return;
            seen = backing.get();
            java.awt.Color.RGBtoHSB((seen >> 16) & 255, (seen >> 8) & 255, seen & 255, hsb);
        }
        public int argb() { return backing.get(); }
        public String value() { return String.format("#%06X", backing.get() & 0xFFFFFF); }
        public float hue() { return hsb[0]; }
        public float saturation() { return hsb[1]; }
        public float brightness() { return hsb[2]; }
        public float alpha() { return 1; }
        public void setAlpha(float a) {} // ColorSetting của bạn luôn đục 100%
        public void setHsb(float h, float s, float b) {
            hsb[0] = h; hsb[1] = s; hsb[2] = b;
            backing.set(java.awt.Color.HSBtoRGB(h, s, b));
            seen = backing.get();
        }
    }

    public static final class Key extends Setting {
        private final KeybindSetting backing;
        Key(KeybindSetting k) { super(k); backing = k; }
        public String key() { return KeyNames.name(backing.get()); }
        public void set(int key) { backing.set(key); }
    }

    public static final class Button extends Setting {
        private final ButtonSetting backing;
        Button(ButtonSetting b) { super(b); backing = b; }
        public String label() { return backing.label(); }
        public void press() { backing.press(); }
        public void pressRight() { backing.pressRight(); }
    }

    public static List<Category> create() {
        List<Category> list = new ArrayList<>();
        for (ModuleCategory c : ModuleCategory.values()) {
            List<Module> modules = ModuleManager.getModules(c).stream().map(Module::new).toList();
            if (modules.isEmpty()) continue;
            int icon = switch (c) {
                case COMBAT -> 0xE8F4; case MOVEMENT -> 0xE7FD; case RENDER -> 0xE3A6;
                case SETTINGS -> 0xE8B8; default -> 0xE5D2;
            };
            list.add(new Category(c.getDisplayName(), icon, c.getDisplayName() + " modules", modules));
        }
        return list;
    }

    private CsClickGuiModel() {}
}
