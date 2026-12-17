package dev.sonnet.liquidglass.client.render;

import dev.sonnet.liquidglass.client.config.GlassConfig;
import net.minecraft.client.gui.DrawContext;

/**
 * Liquid Glass drawing primitives built only on DrawContext.fill, so they do
 * not depend on custom render pipelines (which changed a lot after 1.21.5).
 *
 *  - roundedFill : anti-aliased rounded rectangle with a vertical gradient
 *  - roundedRim  : 1px specular outline, bright top-left -> soft bottom-right
 *  - shadow      : stacked translucent layers for a soft floating shadow
 *  - panel       : the full glass recipe (shadow + tint + frost + sheen + glow + rim)
 */
public final class GlassRenderer {
    private GlassRenderer() {}

    private static float radius(float r, int w, int h) {
        return Math.max(0f, Math.min(r, Math.min(w, h) / 2f));
    }

    /** Horizontal inset of the rounded silhouette at row dy (0 on straight sections). */
    private static float inset(int dy, int h, float r) {
        int dyc = Math.min(dy, h - 1 - dy);
        if (dyc >= r) return 0f;
        float d = r - dyc - 0.5f;
        return r - (float) Math.sqrt(Math.max(0f, r * r - d * d));
    }

    public static void roundedFill(DrawContext c, int x, int y, int w, int h, float r, int top, int bottom) {
        if (w <= 0 || h <= 0) return;
        r = radius(r, w, h);
        for (int dy = 0; dy < h; dy++) {
            float t = h <= 1 ? 0f : (float) dy / (h - 1);
            int col = (top == bottom) ? top : Colors.lerp(top, bottom, t);
            if ((col >>> 24) == 0) continue;
            float in = inset(dy, h, r);
            if (in <= 0f) {
                c.fill(x, y + dy, x + w, y + dy + 1, col);
                continue;
            }
            int ix = (int) Math.floor(in);
            float frac = in - ix;
            int x0 = ix + 1;
            int x1 = w - ix - 1;
            if (x1 > x0) c.fill(x + x0, y + dy, x + x1, y + dy + 1, col);
            if (w - 2 * ix >= 2) {
                int aa = Colors.scaleAlpha(col, 1f - frac);
                c.fill(x + ix, y + dy, x + ix + 1, y + dy + 1, aa);
                c.fill(x + w - ix - 1, y + dy, x + w - ix, y + dy + 1, aa);
            }
        }
    }

    private static void rimRun(DrawContext c, int x, int y, int w, int h, int x0, int x1, int dy, int hi, int lo) {
        for (int px = x0; px < x1; px += 3) {
            int e = Math.min(x1, px + 3);
            float g = (((px + e) * 0.5f) / w + (dy + 0.5f) / h) * 0.5f;
            g = Math.min(1f, g * 1.5f);
            c.fill(x + px, y + dy, x + e, y + dy + 1, Colors.lerp(hi, lo, g));
        }
    }

    public static void roundedRim(DrawContext c, int x, int y, int w, int h, float r, int hi, int lo) {
        if (w <= 2 || h <= 2) return;
        r = radius(r, w, h);
        for (int dy = 0; dy < h; dy++) {
            int dyc = Math.min(dy, h - 1 - dy);
            int ia = (int) Math.floor(inset(dyc, h, r));
            if (dyc == 0) {
                rimRun(c, x, y, w, h, ia, w - ia, dy, hi, lo);
                continue;
            }
            int prev = (int) Math.floor(inset(dyc - 1, h, r));
            int run = Math.min(Math.max(ia + 1, prev), w / 2 + 1);
            rimRun(c, x, y, w, h, ia, run, dy, hi, lo);
            rimRun(c, x, y, w, h, w - run, w - ia, dy, hi, lo);
        }
    }

    public static void shadow(DrawContext c, int x, int y, int w, int h, float r, float alpha) {
        for (int i = 4; i >= 1; i--) {
            int e = i * 2;
            int col = Colors.rgba(0x000000, 0.055f * alpha);
            roundedFill(c, x - e, y - e + 3, w + 2 * e, h + 2 * e, r + e, col, col);
        }
    }

    /** Full Liquid Glass panel. alpha is a 0..1 master fade used for show/hide animations. */
    public static void panel(DrawContext c, int x, int y, int w, int h, GlassConfig cfg, float alpha, int tint) {
        panel(c, x, y, w, h, cfg.cornerRadius, cfg, alpha, tint);
    }

    public static void panel(DrawContext c, int x, int y, int w, int h, float r, GlassConfig cfg, float alpha, int tint) {
        if (alpha <= 0.01f || w < 4 || h < 4) return;
        float op = cfg.glassOpacity;
        float blur = cfg.blurStrength;
        int accent = tint & 0xFFFFFF;

        shadow(c, x, y, w, h, r, alpha);

        // 1. Tinted translucent body (slightly lighter at top, denser at bottom)
        int base = Colors.lerp(0xFF12161D, 0xFF000000 | accent, 0.10f);
        int top = Colors.scaleAlpha(Colors.lerp(base, 0xFFFFFFFF, 0.10f), Math.min(1f, op * alpha));
        int bottom = Colors.scaleAlpha(base, Math.min(1f, op * 1.15f * alpha));
        roundedFill(c, x, y, w, h, r, top, bottom);

        // 2. Frost haze (blur strength = haze density; stands in for a real backdrop blur)
        int hazeTop = Colors.rgba(0xFFFFFF, (0.04f + 0.12f * blur) * alpha);
        int hazeBot = Colors.rgba(0xFFFFFF, (0.01f + 0.04f * blur) * alpha);
        roundedFill(c, x + 1, y + 1, w - 2, h - 2, r - 1, hazeTop, hazeBot);

        // 3. Specular sheen across the upper third
        roundedFill(c, x + 2, y + 1, w - 4, Math.max(2, h / 3), r - 1,
                Colors.rgba(0xFFFFFF, 0.14f * alpha), Colors.rgba(0xFFFFFF, 0f));

        // 4. Soft accent caustic glow at the bottom
        roundedFill(c, x + 2, y + h / 2, w - 4, h / 2 - 1, r - 1,
                Colors.rgba(accent, 0f), Colors.rgba(accent, 0.10f * alpha));

        // 5. Rim light: bright top-left, soft bottom-right
        int hi = Colors.rgba(0xFFFFFF, 0.90f * alpha);
        int lo = Colors.rgba(Colors.lerp(0xFFFFFFFF, 0xFF000000 | accent, 0.4f) & 0xFFFFFF, 0.20f * alpha);
        roundedRim(c, x, y, w, h, r, hi, lo);
    }
}
