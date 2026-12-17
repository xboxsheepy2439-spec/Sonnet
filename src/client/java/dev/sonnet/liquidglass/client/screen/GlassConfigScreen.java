package dev.sonnet.liquidglass.client.screen;

import dev.sonnet.liquidglass.client.anim.Anim;
import dev.sonnet.liquidglass.client.anim.FrameTimer;
import dev.sonnet.liquidglass.client.anim.Spring;
import dev.sonnet.liquidglass.client.config.GlassConfig;
import dev.sonnet.liquidglass.client.render.Colors;
import dev.sonnet.liquidglass.client.render.GlassRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Liquid Glass settings menu (Right Shift). Immediate-mode UI: the mouse is polled through GLFW in
 * render(), which keeps this file independent of the Screen input-method signatures that changed in 1.21.9+.
 */
public final class GlassConfigScreen extends Screen {
    private static final int PW = 240;
    private static final int PH = 276;
    private static final int PAD = 14;
    private static final String[] SWATCHES = {"#7DD3FC", "#A78BFA", "#F472B6", "#FB923C", "#34D399", "#FFFFFF"};

    private final FrameTimer timer = new FrameTimer();
    private final Spring open = new Spring(0f, 170f, 19f);
    private final Map<String, Spring> springs = new HashMap<>();

    private boolean prevDown, down, pressed, released;
    private String activeSlider;
    private int mx, my;
    private float dt, alpha;

    public GlassConfigScreen() {
        super(Text.literal("Liquid Glass"));
        open.target = 1f;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    /** Keep the world crisp behind the glass: no vanilla dim/blur. */
    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
    }

    @Override
    public void removed() {
        GlassConfig.save();
    }

    private float spring(String id, float target, float k, float c, float init) {
        Spring s = springs.computeIfAbsent(id, i -> new Spring(init, k, c));
        s.target = target;
        s.update(dt);
        return s.value;
    }

    private boolean hit(int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private int a(int color) {
        return Colors.scaleAlpha(color, alpha);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        dt = timer.next();
        open.update(dt);
        mx = mouseX;
        my = mouseY;
        long handle = client.getWindow().getHandle();
        down = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        pressed = down && !prevDown;
        released = !down && prevDown;
        prevDown = down;

        GlassConfig cfg = GlassConfig.get();
        alpha = Anim.clamp01(open.value);
        int px = (width - PW) / 2;
        int py = (height - PH) / 2 + Math.round((1f - open.value) * 16f);
        int x = px + PAD;
        int w = PW - PAD * 2;

        GlassRenderer.panel(ctx, px, py, PW, PH, cfg, alpha, cfg.accentArgb());

        // Header
        ctx.drawText(textRenderer, "Liquid Glass", x, py + 12, a(0xFFFFFFFF), false);
        ctx.drawText(textRenderer, "Right Shift to close", x, py + 24, Colors.rgba(0xFFFFFF, 0.45f * alpha), false);
        ctx.fill(x, py + 38, x + w, py + 39, Colors.rgba(0xFFFFFF, 0.12f * alpha));

        // HUD toggles
        label(ctx, "HUD", x, py + 46);
        int ty = py + 58;
        toggle(ctx, "Performance", x, ty, w, cfg.showPerformance, v -> cfg.showPerformance = v, cfg);
        toggle(ctx, "Coordinates", x, ty + 20, w, cfg.showCoordinates, v -> cfg.showCoordinates = v, cfg);
        toggle(ctx, "Armor & effects", x, ty + 40, w, cfg.showStatus, v -> cfg.showStatus = v, cfg);
        toggle(ctx, "Keystrokes", x, ty + 60, w, cfg.showKeystrokes, v -> cfg.showKeystrokes = v, cfg);

        // Glass sliders
        label(ctx, "GLASS", x, py + 146);
        int sy = py + 158;
        slider(ctx, "Opacity", x, sy, w, (cfg.glassOpacity - 0.05f) / 0.85f,
                Math.round(cfg.glassOpacity * 100) + "%", n -> cfg.glassOpacity = 0.05f + n * 0.85f, cfg);
        slider(ctx, "Frost / blur", x, sy + 24, w, cfg.blurStrength,
                Math.round(cfg.blurStrength * 100) + "%", n -> cfg.blurStrength = n, cfg);
        slider(ctx, "Corner radius", x, sy + 48, w, (cfg.cornerRadius - 2f) / 14f,
                Math.round(cfg.cornerRadius) + "px", n -> cfg.cornerRadius = 2f + n * 14f, cfg);

        // Accent swatches
        label(ctx, "ACCENT", x, py + 236);
        int wy = py + 248;
        for (int i = 0; i < SWATCHES.length; i++) {
            int sx = x + i * 22;
            boolean selected = SWATCHES[i].equalsIgnoreCase(cfg.accentColor);
            boolean hot = hit(sx - 2, wy - 2, 18, 18);
            float hov = spring("sh:" + i, hot ? 1f : 0f, 260f, 26f, 0f);
            float sel = spring("ss:" + i, selected ? 1f : 0f, 240f, 22f, selected ? 1f : 0f);
            int col = 0xFF000000 | Colors.parseHex(SWATCHES[i], 0xFFFFFFFF);
            int size = 14 + Math.round(hov * 2f);
            int off = (14 - size) / 2;
            GlassRenderer.roundedFill(ctx, sx + off, wy + off, size, size, size / 2f, a(col), a(Colors.lerp(col, 0xFF000000, 0.25f)));
            if (sel > 0.02f) {
                GlassRenderer.roundedRim(ctx, sx - 3, wy - 3, 20, 20, 10f,
                        Colors.rgba(0xFFFFFF, 0.9f * sel * alpha), Colors.rgba(0xFFFFFF, 0.5f * sel * alpha));
            }
            if (pressed && hot) cfg.accentColor = SWATCHES[i];
        }

        if (released) {
            if (activeSlider != null) GlassConfig.save();
            activeSlider = null;
        }
    }

    private void label(DrawContext ctx, String text, int x, int y) {
        ctx.drawText(textRenderer, text, x, y, Colors.rgba(0xFFFFFF, 0.40f * alpha), false);
    }

    private void toggle(DrawContext ctx, String label, int x, int y, int w, boolean value,
                        Consumer<Boolean> set, GlassConfig cfg) {
        boolean hot = hit(x - 6, y - 3, w + 12, 20);
        float hov = spring("h:" + label, hot ? 1f : 0f, 260f, 26f, 0f);
        float knob = spring("k:" + label, value ? 1f : 0f, 320f, 24f, value ? 1f : 0f);

        if (hov > 0.01f) {
            int hl = Colors.rgba(0xFFFFFF, 0.07f * hov * alpha);
            GlassRenderer.roundedFill(ctx, x - 6, y - 3, w + 12, 20, 6f, hl, hl);
        }
        ctx.drawText(textRenderer, label, x, y + 3, a(0xFFFFFFFF), false);

        int sx = x + w - 28;
        int off = Colors.rgba(0xFFFFFF, 0.16f);
        int on = Colors.scaleAlpha(cfg.accentArgb(), 0.80f);
        int track = a(Colors.lerp(off, on, Anim.clamp01(knob)));
        GlassRenderer.roundedFill(ctx, sx, y, 28, 14, 7f, track, track);
        GlassRenderer.roundedRim(ctx, sx, y, 28, 14, 7f, Colors.rgba(0xFFFFFF, 0.55f * alpha), Colors.rgba(0xFFFFFF, 0.12f * alpha));
        int kx = sx + 2 + Math.round(knob * 14f);
        GlassRenderer.roundedFill(ctx, kx, y + 2, 10, 10, 5f, a(0xFFFFFFFF), a(0xFFE6EDF5));

        if (pressed && hot) set.accept(!value);
    }

    private void slider(DrawContext ctx, String label, int x, int y, int w, float norm, String valueText,
                        Consumer<Float> setNorm, GlassConfig cfg) {
        norm = Anim.clamp01(norm);
        boolean hot = hit(x - 4, y + 6, w + 8, 18);
        if (pressed && hot) activeSlider = label;
        if (label.equals(activeSlider) && down) {
            setNorm.accept(Anim.clamp01((mx - x) / (float) w));
        }
        float shown = spring("s:" + label, norm, 400f, 30f, norm);
        float hov = spring("sh:" + label, (hot || label.equals(activeSlider)) ? 1f : 0f, 260f, 26f, 0f);

        ctx.drawText(textRenderer, label, x, y, a(0xFFFFFFFF), false);
        ctx.drawText(textRenderer, valueText, x + w - textRenderer.getWidth(valueText), y,
                Colors.rgba(0xFFFFFF, 0.60f * alpha), false);

        int ty = y + 13;
        int track = Colors.rgba(0xFFFFFF, 0.16f * alpha);
        GlassRenderer.roundedFill(ctx, x, ty, w, 4, 2f, track, track);
        int fw = Math.max(4, Math.round(Anim.clamp01(shown) * w));
        int fill = Colors.scaleAlpha(cfg.accentArgb(), 0.85f * alpha);
        GlassRenderer.roundedFill(ctx, x, ty, fw, 4, 2f, fill, fill);
        int ks = 8 + Math.round(hov * 2f);
        int kx = x + fw - ks / 2;
        int ky = ty + 2 - ks / 2;
        GlassRenderer.roundedFill(ctx, kx, ky, ks, ks, ks / 2f, a(0xFFFFFFFF), a(0xFFDCE6F0));
    }
}
