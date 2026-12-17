package dev.sonnet.liquidglass.client.hud.pills;

import dev.sonnet.liquidglass.client.config.GlassConfig;
import dev.sonnet.liquidglass.client.hud.GlassPill;
import dev.sonnet.liquidglass.client.hud.HudText;
import dev.sonnet.liquidglass.client.hud.HudText.Seg;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

public final class CoordsPill extends GlassPill {
    @Override
    public boolean isEnabled(GlassConfig cfg, MinecraftClient mc) {
        return cfg.showCoordinates;
    }

    private List<Seg> segs(MinecraftClient mc) {
        if (mc.player == null) return List.of(new Seg("--", HudText.DIM));
        int x = (int) Math.floor(mc.player.getX());
        int yy = (int) Math.floor(mc.player.getY());
        int z = (int) Math.floor(mc.player.getZ());
        String face = String.valueOf(mc.player.getHorizontalFacing().name().charAt(0));
        return List.of(
                new Seg("X ", HudText.DIM), new Seg(String.valueOf(x), HudText.BRIGHT),
                new Seg("  Y ", HudText.DIM), new Seg(String.valueOf(yy), HudText.BRIGHT),
                new Seg("  Z ", HudText.DIM), new Seg(String.valueOf(z), HudText.BRIGHT),
                new Seg("  ", HudText.DIM), new Seg(face, HudText.ACCENT));
    }

    @Override
    public int contentWidth(TextRenderer tr, MinecraftClient mc) {
        return HudText.width(tr, segs(mc));
    }

    @Override
    public int contentHeight(TextRenderer tr, MinecraftClient mc) {
        return 9;
    }

    @Override
    public void drawContent(DrawContext c, TextRenderer tr, MinecraftClient mc, int x, int y, int w, int h, float alpha, GlassConfig cfg) {
        HudText.draw(c, tr, segs(mc), x, y, alpha, cfg);
    }
}
