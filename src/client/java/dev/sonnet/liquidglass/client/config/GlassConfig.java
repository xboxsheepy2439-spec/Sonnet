package dev.sonnet.liquidglass.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.sonnet.liquidglass.LiquidGlass;
import dev.sonnet.liquidglass.client.render.Colors;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** JSON config stored at .minecraft/config/liquidglass.json */
public final class GlassConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static GlassConfig instance = new GlassConfig();

    // Glass look
    public float glassOpacity = 0.38f;   // 0.05 - 0.90
    public float blurStrength = 0.60f;   // 0.00 - 1.00 (frost haze density)
    public float cornerRadius = 9f;      // 2 - 16 px
    public String accentColor = "#7DD3FC";

    // HUD pill toggles
    public boolean showPerformance = true;
    public boolean showCoordinates = true;
    public boolean showStatus = true;
    public boolean showKeystrokes = true;

    private transient String accentKey = "";
    private transient int accentCache = 0xFF7DD3FC;

    public static GlassConfig get() {
        return instance;
    }

    public int accentArgb() {
        if (!accentColor.equals(accentKey)) {
            accentKey = accentColor;
            accentCache = Colors.parseHex(accentColor, 0xFF7DD3FC);
        }
        return accentCache;
    }

    private void clamp() {
        glassOpacity = Math.max(0.05f, Math.min(0.90f, glassOpacity));
        blurStrength = Math.max(0f, Math.min(1f, blurStrength));
        cornerRadius = Math.max(2f, Math.min(16f, cornerRadius));
        if (accentColor == null) accentColor = "#7DD3FC";
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("liquidglass.json");
    }

    public static void load() {
        Path p = path();
        try {
            if (Files.exists(p)) {
                try (Reader r = Files.newBufferedReader(p)) {
                    GlassConfig c = GSON.fromJson(r, GlassConfig.class);
                    if (c != null) instance = c;
                }
            }
        } catch (Exception e) {
            LiquidGlass.LOGGER.warn("Could not read config, using defaults", e);
        }
        instance.clamp();
        save();
    }

    public static void save() {
        Path p = path();
        try {
            Files.createDirectories(p.getParent());
            try (Writer w = Files.newBufferedWriter(p)) {
                GSON.toJson(instance, w);
            }
        } catch (IOException e) {
            LiquidGlass.LOGGER.warn("Could not save config", e);
        }
    }
}
