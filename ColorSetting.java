package dev.sonnet.liquidglass.client.config.setting;

import dev.sonnet.liquidglass.client.config.GlassConfig;
import dev.sonnet.liquidglass.client.render.Colors;

import java.util.function.Consumer;
import java.util.function.Supplier;

public final class ColorSetting extends Setting {
    public final String[] palette;
    private final int def;
    private final Supplier<String> getter;
    private final Consumer<String> setter;

    public ColorSetting(String key, String label, String[] palette, int def) {
        super(key, label);
        this.palette = palette;
        this.def = def;
        this.getter = null;
        this.setter = null;
    }

    private ColorSetting(String label, String[] palette, Supplier<String> getter, Consumer<String> setter) {
        super("custom." + label, label);
        this.palette = palette;
        this.def = 0;
        this.getter = getter;
        this.setter = setter;
    }

    public static ColorSetting custom(String label, String[] palette, Supplier<String> getter, Consumer<String> setter) {
        return new ColorSetting(label, palette, getter, setter);
    }

    public String get() {
        if (getter != null) return getter.get();
        return GlassConfig.get().strings.getOrDefault(key, palette[def]);
    }

    public void set(String hex) {
        if (setter != null) setter.accept(hex);
        else GlassConfig.get().strings.put(key, hex);
    }

    public int argb() {
        return Colors.parseHex(get(), 0xFFFFFFFF);
    }
}
