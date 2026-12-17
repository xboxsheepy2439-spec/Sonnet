package dev.sonnet.liquidglass.client.config.setting;

/** Base type for anything shown in a module's settings pane. */
public abstract class Setting {
    public final String key;
    public final String label;

    protected Setting(String key, String label) {
        this.key = key;
        this.label = label;
    }
}
