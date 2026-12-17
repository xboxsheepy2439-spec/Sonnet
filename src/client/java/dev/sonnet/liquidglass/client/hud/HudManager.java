package dev.sonnet.liquidglass.client.hud;

import dev.sonnet.liquidglass.client.anim.Anim;
import dev.sonnet.liquidglass.client.anim.FrameTimer;
import dev.sonnet.liquidglass.client.config.GlassConfig;
import dev.sonnet.liquidglass.client.hud.pills.CoordsPill;
import dev.sonnet.liquidglass.client.hud.pills.KeystrokesPill;
import dev.sonnet.liquidglass.client.hud.pills.PerformancePill;
import dev.sonnet.liquidglass.client.hud.pills.StatusPill;
import dev.sonnet.liquidglass.client.render.GlassRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

/** Stacks pills in the top-left; pills spring into place when others show/hide or resize. */
public final class HudManager {
    private static final int MARGIN = 8;
    private static final int GAP = 5;

    private final FrameTimer timer = new FrameTimer();
    private final List<GlassPill> pills = List.of(
            new PerformancePill(),
            new CoordsPill(),
            new StatusPill(),
            new KeystrokesPill());

    public void render(DrawContext ctx, MinecraftClient mc) {
        if (mc.player == null || mc.options.hudHidden) return;
        GlassConfig cfg = GlassConfig.get();
        TextRenderer tr = mc.textRenderer;
        float dt = timer.next();
        int tint = cfg.accentArgb();
        float cursor = MARGIN;

        for (GlassPill p : pills) {
            boolean en = p.isEnabled(cfg, mc);
            p.onFrame(dt, mc);

            int tw = p.contentWidth(tr, mc) + GlassPill.PAD_X * 2;
            int th = p.contentHeight(tr, mc) + GlassPill.PAD_Y * 2;
            p.vis.target = en ? 1f : 0f;
            p.w.target = tw;
            p.h.target = th;
            p.y.target = cursor;

            if (!p.primed || (!en && p.vis.value < 0.01f)) {
                // Hidden pills sit snapped at their layout slot so they fade in place.
                p.w.snap(tw);
                p.h.snap(th);
                p.y.snap(cursor);
                p.primed = true;
            }

            p.vis.update(dt);
            p.w.update(dt);
            p.h.update(dt);
            p.y.update(dt);

            if (!en && p.vis.value < 0.01f) continue;

            float v = Anim.clamp01(p.vis.value);
            int pw = Math.max(8, Math.round(p.w.value));
            int ph = Math.max(8, Math.round(p.h.value));
            int px = Math.round(MARGIN - (1f - p.vis.value) * 14f);
            int py = Math.round(p.y.value);

            GlassRenderer.panel(ctx, px, py, pw, ph, cfg, v, tint);
            p.drawContent(ctx, tr, mc, px + GlassPill.PAD_X, py + GlassPill.PAD_Y,
                    pw - GlassPill.PAD_X * 2, ph - GlassPill.PAD_Y * 2, v, cfg);

            cursor += (ph + GAP) * v;
        }
    }
}
