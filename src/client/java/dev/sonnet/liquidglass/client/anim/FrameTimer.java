package dev.sonnet.liquidglass.client.anim;

/** Gives a clamped per-frame delta time in seconds. */
public final class FrameTimer {
    private long last = -1L;

    public float next() {
        long now = System.nanoTime();
        float dt = last < 0 ? 1f / 60f : (now - last) / 1_000_000_000f;
        last = now;
        return Math.min(dt, 0.05f);
    }
}
