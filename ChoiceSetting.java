package dev.sonnet.liquidglass.client.config.setting;

import dev.sonnet.liquidglass.client.config.GlassConfig;

public final class ChoiceSetting extends Setting {
    public final String[] options;
    private final int def;

    public ChoiceSetting(String key, String label, String[] options, int def) {
        super(key, label);
        this.options = options;
        this.def = def;
    }

    public String get() {
        String v = GlassConfig.get().strings.get(key);
        if (v != null) for (String o : options) if (o.equals(v)) return v;
        return options[def];
    }

    public int index() {
        String v = get();
        for (int i = 0; i < options.length; i++) if (options[i].equals(v)) return i;
        return def;
    }

    public boolean is(String name) {
        return get().equals(name);
    }

    public void cycle() {
        GlassConfig.get().strings.put(key, options[(index() + 1) % options.length]);
    }
}
