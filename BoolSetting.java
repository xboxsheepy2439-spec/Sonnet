package dev.sonnet.liquidglass.client.config.setting;

import dev.sonnet.liquidglass.client.config.GlassConfig;

import java.util.function.Consumer;
import java.util.function.Supplier;

public final class BoolSetting extends Setting {
    private final boolean def;
    private final Supplier<Boolean> getter;
    private final Consumer<Boolean> setter;

    public BoolSetting(String key, String label, boolean def) {
        super(key, label);
        this.def = def;
        this.getter = null;
        this.setter = null;
    }

    private BoolSetting(String label, Supplier<Boolean> getter, Consumer<Boolean> setter) {
        super("custom." + label, label);
        this.def = false;
        this.getter = getter;
        this.setter = setter;
    }

    public static BoolSetting custom(String label, Supplier<Boolean> getter, Consumer<Boolean> setter) {
        return new BoolSetting(label, getter, setter);
    }

    public boolean get() {
        if (getter != null) return getter.get();
        return GlassConfig.get().bools.getOrDefault(key, def);
    }

    public void set(boolean v) {
        if (setter != null) setter.accept(v);
        else GlassConfig.get().bools.put(key, v);
    }
}
