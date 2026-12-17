package dev.sonnet.liquidglass.client.util;

import dev.sonnet.liquidglass.LiquidGlass;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Tiny software mixer on its own thread. All sound is synthesized in code, so the mod needs no audio
 * files. It shuts itself down after a few idle seconds so it never holds the audio device needlessly.
 */
public final class AudioEngine {
    private static final int RATE = 44100;
    private static final int BLOCK = 512;
    private static volatile boolean running;
    private static volatile boolean failed;
    private static volatile float windVol;
    private static volatile float windGust = 0.6f;
    private static final ConcurrentLinkedQueue<Voice> QUEUE = new ConcurrentLinkedQueue<>();
    private static final Map<String, short[][]> CACHE = new HashMap<>();

    private static final class Voice {
        final short[] d;
        final float g;
        int pos;

        Voice(short[] d, float g) {
            this.d = d;
            this.g = g;
        }
    }

    private AudioEngine() {}

    public static void setWind(float vol, float gust) {
        windVol = vol;
        windGust = gust;
        if (vol > 0.002f) ensureStarted();
    }

    public static void click(String profile, float volume) {
        if (volume <= 0.001f) return;
        short[][] vars;
        synchronized (CACHE) {
            vars = CACHE.computeIfAbsent(profile, AudioEngine::synthProfile);
        }
        QUEUE.add(new Voice(vars[(int) (Math.random() * vars.length)], volume));
        ensureStarted();
    }

    private static synchronized void ensureStarted() {
        if (running || failed) return;
        try {
            AudioFormat fmt = new AudioFormat(RATE, 16, 1, true, false);
            SourceDataLine line = AudioSystem.getSourceDataLine(fmt);
            line.open(fmt, BLOCK * 2 * 4);
            line.start();
            running = true;
            Thread t = new Thread(() -> loop(line), "LiquidGlass-Audio");
            t.setDaemon(true);
            t.start();
        } catch (Throwable e) {
            failed = true;
            LiquidGlass.LOGGER.warn("Audio output unavailable, Wind/Keyboard sounds disabled: {}", e.toString());
        }
    }

    private static void loop(SourceDataLine line) {
        float[] mix = new float[BLOCK];
        byte[] out = new byte[BLOCK * 2];
        List<Voice> active = new ArrayList<>();
        Random rnd = new Random();
        float lp1 = 0, lp2 = 0, low = 0, band = 0, gain = 0;
        double t = 0;
        long idleSince = System.nanoTime();
        try {
            while (running) {
                Arrays.fill(mix, 0f);
                Voice nv;
                while ((nv = QUEUE.poll()) != null) active.add(nv);
                float target = windVol, gust = windGust;
                boolean windOn = target > 0.002f || gain > 0.002f;
                for (int i = 0; i < BLOCK; i++) {
                    t += 1.0 / RATE;
                    if (windOn) {
                        gain += (target - gain) * 0.0004f;
                        double g = 0.5 + 0.5 * (Math.sin(t * 0.37) * 0.45 + Math.sin(t * 0.113 + 1.3) * 0.35 + Math.sin(t * 0.71 + 0.4) * 0.2);
                        g = Math.pow(Math.max(0, Math.min(1, g)), 1.0 + (1.0 - gust) * 1.5);
                        float n = rnd.nextFloat() * 2f - 1f;
                        float a = (float) (0.010 + 0.05 * g * (0.4 + gust));
                        lp1 += a * (n - lp1);
                        lp2 += a * (lp1 - lp2);
                        float f = (float) (2.0 * Math.sin(Math.PI * (650 + 500 * g) / RATE));
                        low += f * band;
                        float high = n - low - 0.08f * band;
                        band += f * high;
                        float wind = lp2 * 7f * (float) (0.4 + 0.6 * g) + band * 0.05f * (float) (g * g);
                        mix[i] += wind * gain;
                    }
                }
                for (int vi = active.size() - 1; vi >= 0; vi--) {
                    Voice v = active.get(vi);
                    for (int i = 0; i < BLOCK && v.pos < v.d.length; i++) mix[i] += v.d[v.pos++] / 32768f * v.g;
                    if (v.pos >= v.d.length) active.remove(vi);
                }
                for (int i = 0; i < BLOCK; i++) {
                    float s = Math.max(-1f, Math.min(1f, mix[i]));
                    short sh = (short) (s * 32767f);
                    out[i * 2] = (byte) (sh & 0xFF);
                    out[i * 2 + 1] = (byte) ((sh >> 8) & 0xFF);
                }
                line.write(out, 0, out.length);
                if (windOn || !active.isEmpty() || !QUEUE.isEmpty()) idleSince = System.nanoTime();
                else if (System.nanoTime() - idleSince > 8_000_000_000L) break;
            }
        } catch (Throwable e) {
            LiquidGlass.LOGGER.warn("Audio thread stopped: {}", e.toString());
        } finally {
            running = false;
            try {
                line.stop();
                line.close();
            } catch (Throwable ignored) {
            }
        }
    }

    // ---- Key click synthesis ----

    private static short[][] synthProfile(String p) {
        double dur, nAmp, nDecay, nLp, scale = 1.0;
        double[][] tones;
        switch (p) {
            case "Clacky" -> {
                dur = .09; nAmp = .6; nDecay = 650; nLp = .6;
                tones = new double[][]{{1800, 130, .5}, {700, 90, .5}, {300, 70, .25}};
            }
            case "Smooth" -> {
                dur = .08; nAmp = .35; nDecay = 260; nLp = .15;
                tones = new double[][]{{420, 55, .6}, {900, 110, .3}};
            }
            case "Quiet" -> {
                dur = .05; nAmp = .25; nDecay = 400; nLp = .3; scale = .6;
                tones = new double[][]{{1100, 200, .35}, {500, 120, .25}};
            }
            case "Thock" -> {
                dur = .12; nAmp = .3; nDecay = 420; nLp = .12;
                tones = new double[][]{{160, 40, .85}, {380, 70, .5}, {90, 30, .4}};
            }
            default -> { // Clicky
                dur = .07; nAmp = .8; nDecay = 1400; nLp = .9;
                tones = new double[][]{{3800, 190, .45}, {2400, 130, .4}, {1200, 230, .2}};
            }
        }
        short[][] out = new short[3][];
        Random r = new Random(p.hashCode());
        for (int v = 0; v < 3; v++) {
            double pitch = 1.0 + (r.nextDouble() - 0.5) * 0.12;
            int n = (int) (dur * RATE);
            double[] buf = new double[n];
            double lp = 0, peak = 1e-9;
            for (int i = 0; i < n; i++) {
                double t = i / (double) RATE;
                lp += nLp * ((r.nextDouble() * 2 - 1) - lp);
                double s = lp * nAmp * Math.exp(-t * nDecay);
                for (double[] tn : tones) s += Math.sin(2 * Math.PI * tn[0] * pitch * t) * Math.exp(-t * tn[1]) * tn[2];
                buf[i] = s;
                peak = Math.max(peak, Math.abs(s));
            }
            short[] pcm = new short[n];
            for (int i = 0; i < n; i++) pcm[i] = (short) (buf[i] / peak * 0.85 * scale * 32767);
            out[v] = pcm;
        }
        return out;
    }
}
