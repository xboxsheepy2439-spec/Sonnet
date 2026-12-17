package dev.sonnet.liquidglass.client.hud.pills;

import dev.sonnet.liquidglass.client.config.GlassConfig;
import dev.sonnet.liquidglass.client.hud.GlassPill;
import dev.sonnet.liquidglass.client.render.Colors;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Worn armor (with durability bars) and active potion effects. Hides itself when empty. */
public final class StatusPill extends GlassPill {
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final String[] ROMAN = {"", " II", " III", " IV", " V"};
    private static final int MAX_EFFECTS = 5;

    private final List<ItemStack> armor = new ArrayList<>();
    private final List<String> effects = new ArrayList<>();

    @Override
    public boolean isEnabled(GlassConfig cfg, MinecraftClient mc) {
        return cfg.showStatus && (!armor.isEmpty() || !effects.isEmpty());
    }

    @Override
    public void onFrame(float dt, MinecraftClient mc) {
        armor.clear();
        effects.clear();
        if (mc.player == null) return;
        for (EquipmentSlot slot : ARMOR) {
            ItemStack s = mc.player.getEquippedStack(slot);
            if (!s.isEmpty()) armor.add(s);
        }
        for (StatusEffectInstance e : mc.player.getStatusEffects()) {
            if (effects.size() >= MAX_EFFECTS) break;
            String name = e.getEffectType().value().getName().getString();
            int amp = e.getAmplifier();
            String lvl = amp < ROMAN.length ? ROMAN[amp] : " " + (amp + 1);
            String time;
            if (e.isInfinite()) {
                time = "\u221E";
            } else {
                int secs = e.getDuration() / 20;
                time = (secs / 60) + ":" + String.format("%02d", secs % 60);
            }
            effects.add(name + lvl + "  " + time);
        }
    }

    private int armorWidth() {
        return armor.isEmpty() ? 0 : armor.size() * 16 + (armor.size() - 1) * 3;
    }

    @Override
    public int contentWidth(TextRenderer tr, MinecraftClient mc) {
        int w = armorWidth();
        for (String s : effects) w = Math.max(w, tr.getWidth(s));
        return Math.max(w, 10);
    }

    @Override
    public int contentHeight(TextRenderer tr, MinecraftClient mc) {
        int h = armor.isEmpty() ? 0 : 18;
        if (!armor.isEmpty() && !effects.isEmpty()) h += 4;
        h += effects.size() * 10;
        return Math.max(h, 9);
    }

    @Override
    public void drawContent(DrawContext c, TextRenderer tr, MinecraftClient mc, int x, int y, int w, int h, float alpha, GlassConfig cfg) {
        int cy = y;
        if (!armor.isEmpty()) {
            int cx = x;
            for (ItemStack s : armor) {
                c.drawItem(s, cx, cy);
                if (s.isDamageable() && s.getMaxDamage() > 0) {
                    float pct = 1f - (float) s.getDamage() / s.getMaxDamage();
                    int col = Colors.lerp(0xFFE5484D, 0xFF46D17A, pct);
                    c.fill(cx + 1, cy + 16, cx + 15, cy + 17, Colors.rgba(0xFFFFFF, 0.15f * alpha));
                    c.fill(cx + 1, cy + 16, cx + 1 + Math.max(1, Math.round(14 * pct)), cy + 17, Colors.scaleAlpha(col, alpha));
                }
                cx += 19;
            }
            cy += 18 + 4;
        }
        if (alpha > 0.05f) {
            for (String e : effects) {
                c.drawText(tr, e, x, cy, Colors.rgba(0xFFFFFF, 0.92f * alpha), false);
                cy += 10;
            }
        }
    }
}
