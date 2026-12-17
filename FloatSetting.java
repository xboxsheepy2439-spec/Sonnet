package dev.sonnet.liquidglass.client.config.setting;

import dev.sonnet.liquidglass.client.config.GlassConfig;

import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class FloatSetting extends Setting {
    public final float min, max, step;
    private final float def;
    private final String unit;
    private final Supplier<Float> getter;
    private final Consumer<Float> setter;

    public FloatSetting(String key, String label, float min, float max, float def, float step, String unit) {
        super(key, label);
        this.min = min;
        this.max = max;
        this.def = def;
        this.step = step;
        this.unit = unit;
        this.getter = null;
        this.setter = null;
    }

    private FloatSetting(String label, float min, float max, float step, String unit,
                         Supplier<Float> getter, Consumer<Float> setter) {
        super("custom." + label, label);
        this.min = min;
        this.max = max;
        this.def = min;
        this.step = step;
        this.unit = unit;
        this.getter = getter;
        this.setter = setter;
    }

    public static FloatSetting custom(String label, float min, float max, float step, String unit,
                                      Supplier<Float> getter, Consumer<Float> setter) {
        return new FloatSetting(label, min, max, step, unit, getter, setter);
    }

    public float get() {
        if (getter != null) return getter.get();
        return GlassConfig.get().floats.getOrDefault(key, def);
    }

    public void set(float v) {
        v = Math.max(min, Math.min(max, v));
        if (step > 0f) v = Math.max(min, Math.min(max, Math.round((v - min) / step) * step + min));
        if (setter != null) setter.accept(v);
        else GlassConfig.get().floats.put(key, v);
    }

    public float norm() {
        return (get() - min) / (max - min);
    }

    public void setNorm(float n) {
        set(min + Math.max(0f, Math.min(1f, n)) * (max - min));
    }

    public String display() {
        String v = step >= 1f ? String.valueOf(Math.round(get()))
                : String.format(Locale.ROOT, step < 0.1f ? "%.2f" : "%.1f", get());
        return v + unit;
    }
}
