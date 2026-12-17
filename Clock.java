package dev.sonnet.liquidglass.client.util;

/** Wall-clock helper plus a sub-tick partial estimate for smooth entity interpolation. */
public final class Clock {
    private static long lastTick = System.nanoTime();

    private Clock() {}

    public static double now() {
        return System.nanoTime() / 1_000_000_000.0;
    }

    public static void markTick() {
        lastTick = System.nanoTime();
    }

    public static float partial() {
        return Math.min(1f, (System.nanoTime() - lastTick) / 50_000_000f);
    }
}
