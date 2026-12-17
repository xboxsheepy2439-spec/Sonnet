package dev.sonnet.liquidglass.client.render3d;

import dev.sonnet.liquidglass.client.render.Colors;
import dev.sonnet.liquidglass.client.util.Clock;
import dev.sonnet.liquidglass.client.util.Draw2D;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/**
 * Per-frame "projected 3D" drawing surface. World points are projected through the real camera
 * (position, yaw, pitch, FOV) and drawn with DrawContext.fill. No custom render pipelines or mixins are
 * involved, which keeps it stable across 1.21.x rendering rewrites. Trade-off: no depth buffer, so shapes
 * draw on top of the world instead of being occluded by terrain.
 */
public final class Frame {
    public static final double NEAR = 0.05;
    private static final int[][] FACES = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};
    private static final int[][] EDGES = {{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};

    private static Field camPosField;
    private static boolean camPosSearched;

    public final DrawContext ctx;
    public final MinecraftClient mc;
    public final float dt, partial;
    public final double time;
    public final int W, H;
    public final Vec3d cam, fwd, right, up;
    public final float yaw, pitch;
    private final double tanHalf, aspect;

    public Frame(DrawContext ctx, MinecraftClient mc, float dt, float partial) {
        this.ctx = ctx;
        this.mc = mc;
        this.dt = dt;
        this.partial = partial;
        this.time = Clock.now();
        this.W = ctx.getScaledWindowWidth();
        this.H = ctx.getScaledWindowHeight();
        Camera c = mc.gameRenderer.getCamera();
        this.cam = cameraPos(c, mc);
        this.yaw = c.getYaw();
        this.pitch = c.getPitch();
        double y = Math.toRadians(yaw), p = Math.toRadians(pitch);
        this.fwd = new Vec3d(-Math.sin(y) * Math.cos(p), -Math.sin(p), Math.cos(y) * Math.cos(p));
        this.right = new Vec3d(-Math.cos(y), 0, -Math.sin(y));
        this.up = right.crossProduct(fwd);
        this.tanHalf = Math.tan(Math.toRadians(mc.options.getFov().getValue()) / 2.0);
        this.aspect = (double) W / Math.max(1, H);
    }

    private static Vec3d cameraPos(Camera c, MinecraftClient mc) {
        try {
            if (!camPosSearched) {
                camPosSearched = true;
                for (Field f : Camera.class.getDeclaredFields()) {
                    if (f.getType() == Vec3d.class && !Modifier.isStatic(f.getModifiers())) {
                        f.setAccessible(true);
                        camPosField = f;
                        break;
                    }
                }
            }
            if (camPosField != null) return (Vec3d) camPosField.get(c);
        } catch (Throwable ignored) {
        }
        return mc.player != null ? mc.player.getEyePos() : Vec3d.ZERO;
    }

    // ---- projection ----

    private double[] cs(Vec3d p) {
        Vec3d d = p.subtract(cam);
        return new double[]{d.dotProduct(right), d.dotProduct(up), d.dotProduct(fwd)};
    }

    private float sx(double[] c) {
        return W / 2f + (float) (c[0] / c[2] / (tanHalf * aspect)) * W / 2f;
    }

    private float sy(double[] c) {
        return H / 2f - (float) (c[1] / c[2] / tanHalf) * H / 2f;
    }

    /** Projects a world point; returns {x, y} in scaled GUI pixels or null if behind the camera. */
    public float[] project(Vec3d p) {
        double[] c = cs(p);
        if (c[2] < NEAR) return null;
        return new float[]{sx(c), sy(c)};
    }

    /** Pixels per world unit at the given point (for sizing 2D things like dots). */
    public float scaleAt(Vec3d p) {
        double z = p.subtract(cam).dotProduct(fwd);
        if (z < NEAR) return 0f;
        return (float) (H / 2.0 / tanHalf / z);
    }

    // ---- primitives ----

    public void poly(Vec3d[] pts, int color) {
        if ((color >>> 24) == 0) return;
        int n = pts.length;
        double[][] c = new double[n][];
        for (int i = 0; i < n; i++) c[i] = cs(pts[i]);
        List<double[]> out = new ArrayList<>(n + 2);
        for (int i = 0; i < n; i++) {
            double[] a = c[i], b = c[(i + 1) % n];
            boolean ain = a[2] >= NEAR, bin = b[2] >= NEAR;
            if (ain) out.add(a);
            if (ain != bin) {
                double t = (NEAR - a[2]) / (b[2] - a[2]);
                out.add(new double[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, NEAR});
            }
        }
        int m = out.size();
        if (m < 3) return;
        float[] xs = new float[m], ys = new float[m];
        for (int i = 0; i < m; i++) {
            xs[i] = sx(out.get(i));
            ys[i] = sy(out.get(i));
        }
        fillConvex(xs, ys, m, color);
    }

    private void fillConvex(float[] xs, float[] ys, int n, int color) {
        float minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            minY = Math.min(minY, ys[i]);
            maxY = Math.max(maxY, ys[i]);
        }
        int y0 = Math.max(0, (int) Math.ceil(minY - 0.5f)), y1 = Math.min(H - 1, (int) Math.floor(maxY - 0.5f));
        for (int y = y0; y <= y1; y++) {
            float yc = y + 0.5f, xl = Float.MAX_VALUE, xr = -Float.MAX_VALUE;
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                float ay = ys[i], by = ys[j];
                if ((ay <= yc && by > yc) || (by <= yc && ay > yc)) {
                    float x = xs[i] + (xs[j] - xs[i]) * ((yc - ay) / (by - ay));
                    xl = Math.min(xl, x);
                    xr = Math.max(xr, x);
                }
            }
            if (xl <= xr) {
                int a = Math.max(0, Math.round(xl)), b = Math.min(W, Math.round(xr));
                if (b > a) ctx.fill(a, y, b, y + 1, color);
            }
        }
    }

    public void line(Vec3d a, Vec3d b, int color, float th) {
        if ((color >>> 24) == 0) return;
        double[] p = cs(a), q = cs(b);
        if (p[2] < NEAR && q[2] < NEAR) return;
        if (p[2] < NEAR) {
            double t = (NEAR - p[2]) / (q[2] - p[2]);
            p = new double[]{p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t, NEAR};
        } else if (q[2] < NEAR) {
            double t = (NEAR - q[2]) / (p[2] - q[2]);
            q = new double[]{q[0] + (p[0] - q[0]) * t, q[1] + (p[1] - q[1]) * t, NEAR};
        }
        Draw2D.line(ctx, sx(p), sy(p), sx(q), sy(q), color, th);
    }

    /** Horizontal circle in world space (becomes an ellipse on screen). */
    public void ring(Vec3d c, double r, int segs, int color, float th) {
        Vec3d prev = new Vec3d(c.x + r, c.y, c.z);
        for (int i = 1; i <= segs; i++) {
            double a = Math.PI * 2 * i / segs;
            Vec3d cur = new Vec3d(c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r);
            line(prev, cur, color, th);
            prev = cur;
        }
    }

    /** Circle facing the camera. */
    public void ringBillboard(Vec3d c, double r, int segs, int color, float th) {
        Vec3d prev = c.add(right.multiply(r));
        for (int i = 1; i <= segs; i++) {
            double a = Math.PI * 2 * i / segs;
            Vec3d cur = c.add(right.multiply(Math.cos(a) * r)).add(up.multiply(Math.sin(a) * r));
            line(prev, cur, color, th);
            prev = cur;
        }
    }

    public void dot(Vec3d p, int color, int size) {
        float[] s = project(p);
        if (s == null) return;
        int x = Math.round(s[0]) - size / 2, y = Math.round(s[1]) - size / 2;
        ctx.fill(x, y, x + size, y + size, color);
    }

    /** Convex solid from 8 corners indexed (xi<<2)|(yi<<1)|zi. */
    public void solid(Vec3d[] c, int fill, int line, float lineThick, boolean cull) {
        Vec3d center = Vec3d.ZERO;
        for (Vec3d v : c) center = center.add(v);
        center = center.multiply(1.0 / 8.0);
        Vec3d light = up.multiply(0.7).subtract(right.multiply(0.7)).normalize();
        if ((fill >>> 24) > 0) {
            for (int[] fc : FACES) {
                Vec3d fcen = c[fc[0]].add(c[fc[1]]).add(c[fc[2]]).add(c[fc[3]]).multiply(0.25);
                Vec3d out = fcen.subtract(center);
                if (cull && out.dotProduct(cam.subtract(fcen)) <= 0) continue;
                float shade = 0.65f + 0.35f * (float) Math.max(0, out.normalize().dotProduct(light));
                poly(new Vec3d[]{c[fc[0]], c[fc[1]], c[fc[2]], c[fc[3]]}, Colors.scaleAlpha(fill, shade));
            }
        }
        if ((line >>> 24) > 0) {
            for (int[] e : EDGES) {
                Vec3d m = c[e[0]].add(c[e[1]]).multiply(0.5);
                Vec3d d = m.subtract(center);
                double b = d.lengthSquared() < 1e-9 ? 0.5 : 0.25 + 0.75 * Math.max(0, d.normalize().dotProduct(light));
                line(c[e[0]], c[e[1]], Colors.scaleAlpha(line, (float) b), lineThick);
            }
        }
    }

    public void box(Vec3d min, Vec3d max, int fill, int line, float lineThick, boolean cull) {
        Vec3d[] c = new Vec3d[8];
        for (int i = 0; i < 8; i++) {
            c[i] = new Vec3d((i & 4) == 0 ? min.x : max.x, (i & 2) == 0 ? min.y : max.y, (i & 1) == 0 ? min.z : max.z);
        }
        solid(c, fill, line, lineThick, cull);
    }

    /** Flat horizontal quad (e.g. a block's top face) at world Y. */
    public void floorQuad(double x0, double z0, double x1, double z1, double y, int color) {
        poly(new Vec3d[]{new Vec3d(x0, y, z0), new Vec3d(x1, y, z0), new Vec3d(x1, y, z1), new Vec3d(x0, y, z1)}, color);
    }

    public void floorOutline(double x0, double z0, double x1, double z1, double y, int color, float th) {
        Vec3d a = new Vec3d(x0, y, z0), b = new Vec3d(x1, y, z0), c = new Vec3d(x1, y, z1), d = new Vec3d(x0, y, z1);
        line(a, b, color, th);
        line(b, c, color, th);
        line(c, d, color, th);
        line(d, a, color, th);
    }
}
