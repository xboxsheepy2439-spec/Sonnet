package dev.sonnet.liquidglass.client.anim;

public final class Anim {
    private Anim() {}

    public static float clamp01(float v) {
        return v < 0f ? 0f : Math.min(v, 1f);
    }

    public static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    /** Frame-rate independent exponential smoothing. */
    public static float smooth(float current, float target, float speed, float dt) {
        return lerp(current, target, 1f - (float) Math.exp(-speed * dt));
    }

    public static float smoothstep(float t) {
        t = clamp01(t);
        return t * t * (3f - 2f * t);
    }
}
