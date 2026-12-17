package dev.sonnet.liquidglass.client.util;

import net.minecraft.client.gui.DrawContext;

/** Small 2D helpers built only on DrawContext.fill. */
public final class Draw2D {
    private Draw2D() {}

    public static void line(DrawContext c, float x0, float y0, float x1, float y1, int color, float th) {
        if ((color >>> 24) == 0) return;
        int W = c.getScaledWindowWidth(), H = c.getScaledWindowHeight();
        int t = Math.max(1, Math.round(th));
        int h = t / 2;
        float dx = x1 - x0, dy = y1 - y0;
        if (Math.abs(dx) >= Math.abs(dy)) {
            if (x0 > x1) {
                float tx = x0; x0 = x1; x1 = tx;
                float ty = y0; y0 = y1; y1 = ty;
                dx = -dx; dy = -dy;
            }
            float slope = dx == 0f ? 0f : dy / dx;
            int xs = Math.max(0, (int) Math.floor(x0)), xe = Math.min(W - 1, (int) Math.floor(x1));
            for (int x = xs; x <= xe; x++) {
                int y = Math.round(y0 + (x + 0.5f - x0) * slope) - h;
                if (y + t < 0 || y >= H) continue;
                c.fill(x, y, x + 1, y + t, color);
            }
        } else {
            if (y0 > y1) {
                float tx = x0; x0 = x1; x1 = tx;
                float ty = y0; y0 = y1; y1 = ty;
                dx = -dx; dy = -dy;
            }
            float slope = dy == 0f ? 0f : dx / dy;
            int ys = Math.max(0, (int) Math.floor(y0)), ye = Math.min(H - 1, (int) Math.floor(y1));
            for (int y = ys; y <= ye; y++) {
                int x = Math.round(x0 + (y + 0.5f - y0) * slope) - h;
                if (x + t < 0 || x >= W) continue;
                c.fill(x, y, x + t, y + 1, color);
            }
        }
    }

    public static void ring(DrawContext c, float cx, float cy, float r, int color, float th, int segs) {
        float px = cx + r, py = cy;
        for (int i = 1; i <= segs; i++) {
            double a = Math.PI * 2.0 * i / segs;
            float x = cx + (float) Math.cos(a) * r, y = cy + (float) Math.sin(a) * r;
            line(c, px, py, x, y, color, th);
            px = x;
            py = y;
        }
    }
}
