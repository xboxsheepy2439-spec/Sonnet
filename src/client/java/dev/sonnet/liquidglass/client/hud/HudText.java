package dev.sonnet.liquidglass.client.hud;

import dev.sonnet.liquidglass.client.config.GlassConfig;
import dev.sonnet.liquidglass.client.render.Colors;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

/** Tiny helper for multi-colour single-line text (dim label + bright value + accent). */
public final class HudText {
    public static final int DIM = 0;
    public static final int BRIGHT = 1;
    public static final int ACCENT = 2;

    public record Seg(String text, int kind) {}

    private HudText() {}

    public static int width(TextRenderer tr, List<Seg> segs) {
        int w = 0;
        for (Seg s : segs) w += tr.getWidth(s.text());
        return w;
    }

    public static int color(int kind, float alpha, GlassConfig cfg) {
        return switch (kind) {
            case DIM -> Colors.rgba(0xFFFFFF, 0.55f * alpha);
            case ACCENT -> Colors.scaleAlpha(cfg.accentArgb(), alpha);
            default -> Colors.rgba(0xFFFFFF, 0.97f * alpha);
        };
    }

    public static void draw(DrawContext c, TextRenderer tr, List<Seg> segs, int x, int y, float alpha, GlassConfig cfg) {
        if (alpha < 0.05f) return;
        int cx = x;
        for (Seg s : segs) {
            c.drawText(tr, s.text(), cx, y, color(s.kind(), alpha, cfg), false);
            cx += tr.getWidth(s.text());
        }
    }
}
