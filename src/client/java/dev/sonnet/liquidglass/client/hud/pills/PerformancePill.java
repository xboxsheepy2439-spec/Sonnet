package dev.sonnet.liquidglass.client.hud.pills;

import dev.sonnet.liquidglass.client.anim.Spring;
import dev.sonnet.liquidglass.client.config.GlassConfig;
import dev.sonnet.liquidglass.client.hud.GlassPill;
import dev.sonnet.liquidglass.client.hud.HudText;
import dev.sonnet.liquidglass.client.hud.HudText.Seg;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;

import java.util.List;

public final class PerformancePill extends GlassPill {
    private final Spring fps = new Spring(60f, 120f, 24f); // overdamped: numbers glide, never bounce
    private String ping = "--";

    @Override
    public boolean isEnabled(GlassConfig cfg, MinecraftClient mc) {
        return cfg.showPerformance;
    }

    @Override
    public void onFrame(float dt, MinecraftClient mc) {
        fps.target = mc.getCurrentFps();
        fps.update(dt);
        if (mc.isInSingleplayer()) {
            ping = "local";
        } else {
            ClientPlayNetworkHandler nh = mc.getNetworkHandler();
            PlayerListEntry e = (nh != null && mc.player != null) ? nh.getPlayerListEntry(mc.player.getUuid()) : null;
            ping = e == null ? "--" : e.getLatency() + "ms";
        }
    }

    private List<Seg> segs() {
        return List.of(
                new Seg("FPS ", HudText.DIM), new Seg(String.valueOf(Math.max(0, Math.round(fps.value))), HudText.BRIGHT),
                new Seg("  \u2022  ", HudText.ACCENT),
                new Seg("PING ", HudText.DIM), new Seg(ping, HudText.BRIGHT));
    }

    @Override
    public int contentWidth(TextRenderer tr, MinecraftClient mc) {
        return HudText.width(tr, segs());
    }

    @Override
    public int contentHeight(TextRenderer tr, MinecraftClient mc) {
        return 9;
    }

    @Override
    public void drawContent(DrawContext c, TextRenderer tr, MinecraftClient mc, int x, int y, int w, int h, float alpha, GlassConfig cfg) {
        HudText.draw(c, tr, segs(), x, y, alpha, cfg);
    }
}
