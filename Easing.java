package dev.sonnet.liquidglass.client.util;

public final class Easing {
    private Easing() {}

    public static float c01(float t) {
        return t < 0f ? 0f : Math.min(t, 1f);
    }

    public static float outCubic(float t) {
        t = c01(t);
        float u = 1f - t;
        return 1f - u * u * u;
    }

    public static float inCubic(float t) {
        t = c01(t);
        return t * t * t;
    }

    public static float outBack(float t) {
        t = c01(t);
        float c1 = 1.70158f, c3 = c1 + 1f;
        float u = t - 1f;
        return 1f + c3 * u * u * u + c1 * u * u;
    }

    /** Springy overshoot that settles at 1. bounce ~0.5 (tight) .. 2.0 (wobbly). */
    public static float outElastic(float t, float bounce) {
        t = c01(t);
        if (t == 0f || t == 1f) return t;
        return (float) (Math.pow(2.0, -10.0 * t / Math.max(0.3f, bounce)) * Math.sin((t * 10.0 - 0.75) * 2.0943951) + 1.0);
    }
}
