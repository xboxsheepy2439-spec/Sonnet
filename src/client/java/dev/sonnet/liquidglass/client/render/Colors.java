package dev.sonnet.liquidglass.client.render;

public final class Colors {
    private Colors() {}

    public static int clamp(int v) {
        return v < 0 ? 0 : Math.min(v, 255);
    }

    public static int argb(int a, int r, int g, int b) {
        return (clamp(a) << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    /** rgb (0xRRGGBB) + alpha 0..1 -> ARGB. */
    public static int rgba(int rgb, float alpha) {
        return (clamp(Math.round(alpha * 255f)) << 24) | (rgb & 0xFFFFFF);
    }

    public static int scaleAlpha(int color, float mul) {
        int a = clamp(Math.round((color >>> 24) * mul));
        return (a << 24) | (color & 0xFFFFFF);
    }

    public static int lerp(int a, int b, float t) {
        t = t < 0f ? 0f : Math.min(t, 1f);
        int aa = Math.round(((a >>> 24) & 255) + (((b >>> 24) & 255) - ((a >>> 24) & 255)) * t);
        int ar = Math.round(((a >>> 16) & 255) + (((b >>> 16) & 255) - ((a >>> 16) & 255)) * t);
        int ag = Math.round(((a >>> 8) & 255) + (((b >>> 8) & 255) - ((a >>> 8) & 255)) * t);
        int ab = Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
        return argb(aa, ar, ag, ab);
    }

    public static int parseHex(String s, int fallback) {
        try {
            String h = s.trim();
            if (h.startsWith("#")) h = h.substring(1);
            if (h.length() == 6) return 0xFF000000 | Integer.parseInt(h, 16);
            if (h.length() == 8) return (int) Long.parseLong(h, 16);
        } catch (Exception ignored) {
        }
        return fallback;
    }
}
