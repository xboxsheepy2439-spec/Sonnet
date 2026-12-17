package dev.sonnet.liquidglass.client.hud;

import dev.sonnet.liquidglass.client.anim.Spring;
import dev.sonnet.liquidglass.client.config.GlassConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** A floating glass HUD pill. HudManager owns layout + animation; subclasses own content. */
public abstract class GlassPill {
    public static final int PAD_X = 8;
    public static final int PAD_Y = 5;

    // Springs: visibility, vertical position, and size (so content changes morph smoothly).
    final Spring vis = new Spring(0f, 150f, 19f);
    final Spring y = new Spring(0f, 190f, 24f);
    final Spring w = new Spring(0f, 220f, 26f);
    final Spring h = new Spring(0f, 200f, 25f);
    boolean primed;

    public abstract boolean isEnabled(GlassConfig cfg, MinecraftClient mc);

    /** Per-frame state refresh (sampling, springs). */
    public void onFrame(float dt, MinecraftClient mc) {}

    public abstract int contentWidth(TextRenderer tr, MinecraftClient mc);

    public abstract int contentHeight(TextRenderer tr, MinecraftClient mc);

    public abstract void drawContent(DrawContext c, TextRenderer tr, MinecraftClient mc,
                                     int x, int y, int w, int h, float alpha, GlassConfig cfg);
}
