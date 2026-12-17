package dev.sonnet.liquidglass.client.hud.pills;

import dev.sonnet.liquidglass.client.anim.Spring;
import dev.sonnet.liquidglass.client.config.GlassConfig;
import dev.sonnet.liquidglass.client.hud.GlassPill;
import dev.sonnet.liquidglass.client.render.Colors;
import dev.sonnet.liquidglass.client.render.GlassRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** WASD + jump keycaps that light up with an accent glow when pressed. */
public final class KeystrokesPill extends GlassPill {
    private static final int KEY = 15;
    private static final int GAP = 3;
    private static final int WIDTH = KEY * 3 + GAP * 2;

    private final Spring[] press = new Spring[5]; // W A S D SPACE
    private static final String[] LABELS = {"W", "A", "S", "D", ""};

    public KeystrokesPill() {
        for (int i = 0; i < press.length; i++) press[i] = new Spring(0f, 420f, 28f);
    }

    @Override
    public boolean isEnabled(GlassConfig cfg, MinecraftClient mc) {
        return cfg.showKeystrokes;
    }

    @Override
    public void onFrame(float dt, MinecraftClient mc) {
        boolean[] down = {
                mc.options.forwardKey.isPressed(), mc.options.leftKey.isPressed(),
                mc.options.backKey.isPressed(), mc.options.rightKey.isPressed(),
                mc.options.jumpKey.isPressed()};
        for (int i = 0; i < press.length; i++) {
            press[i].target = down[i] ? 1f : 0f;
            press[i].update(dt);
        }
    }

    @Override
    public int contentWidth(TextRenderer tr, MinecraftClient mc) {
        return WIDTH;
    }

    @Override
    public int contentHeight(TextRenderer tr, MinecraftClient mc) {
        return KEY * 2 + GAP * 2 + 9;
    }

    private void key(DrawContext c, TextRenderer tr, int idx, int x, int y, int kw, int kh, float alpha, GlassConfig cfg) {
        float p = Math.max(0f, Math.min(1f, press[idx].value));
        int accent = cfg.accentArgb();
        int idle = Colors.rgba(0xFFFFFF, 0.09f * alpha);
        int lit = Colors.scaleAlpha(accent, 0.60f * alpha);
        int fill = Colors.lerp(idle, lit, p);
        GlassRenderer.roundedFill(c, x, y, kw, kh, 4f, fill, Colors.lerp(Colors.rgba(0xFFFFFF, 0.04f * alpha), lit, p));
        GlassRenderer.roundedRim(c, x, y, kw, kh, 4f,
                Colors.rgba(0xFFFFFF, (0.35f + 0.4f * p) * alpha), Colors.rgba(0xFFFFFF, 0.07f * alpha));
        String label = LABELS[idx];
        if (!label.isEmpty() && alpha > 0.05f) {
            int tx = x + (kw - tr.getWidth(label)) / 2;
            int ty = y + (kh - 8) / 2;
            c.drawText(tr, label, tx, ty, Colors.rgba(0xFFFFFF, (0.65f + 0.35f * p) * alpha), false);
        }
    }

    @Override
    public void drawContent(DrawContext c, TextRenderer tr, MinecraftClient mc, int x, int y, int w, int h, float alpha, GlassConfig cfg) {
        int x0 = x + (w - WIDTH) / 2;
        key(c, tr, 0, x0 + KEY + GAP, y, KEY, KEY, alpha, cfg);                         // W
        key(c, tr, 1, x0, y + KEY + GAP, KEY, KEY, alpha, cfg);                         // A
        key(c, tr, 2, x0 + KEY + GAP, y + KEY + GAP, KEY, KEY, alpha, cfg);             // S
        key(c, tr, 3, x0 + (KEY + GAP) * 2, y + KEY + GAP, KEY, KEY, alpha, cfg);       // D
        key(c, tr, 4, x0, y + (KEY + GAP) * 2, WIDTH, 9, alpha, cfg);                   // SPACE
    }
}
