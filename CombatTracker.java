package dev.sonnet.liquidglass.client.util;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;

/** Detects your hits and kills (client-side) and fans them out to effect modules. */
public final class CombatTracker {
    public record HitEvent(Vec3d pos, float height, boolean isPlayer) {}

    public record KillEvent(Vec3d pos, float height, boolean isPlayer) {}

    private static final class Tracked {
        Entity e;
        double x, y, z;
        float h;
        int ticks;
    }

    private static final List<Tracked> TRACKED = new ArrayList<>();
    public static final List<Consumer<HitEvent>> HIT_LISTENERS = new ArrayList<>();
    public static final List<Consumer<KillEvent>> KILL_LISTENERS = new ArrayList<>();

    private CombatTracker() {}

    public static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (world.isClient() && player == mc.player) onAttack(entity);
            return ActionResult.PASS;
        });
    }

    private static void onAttack(Entity e) {
        if (!(e instanceof LivingEntity)) return;
        Vec3d p = e.getLerpedPos(Clock.partial());
        for (Consumer<HitEvent> l : HIT_LISTENERS) l.accept(new HitEvent(p, e.getHeight(), e instanceof PlayerEntity));
        for (Tracked t : TRACKED) if (t.e == e) { t.ticks = 0; return; }
        Tracked t = new Tracked();
        t.e = e;
        t.x = p.x; t.y = p.y; t.z = p.z;
        t.h = e.getHeight();
        TRACKED.add(t);
    }

    public static void tick() {
        Iterator<Tracked> it = TRACKED.iterator();
        while (it.hasNext()) {
            Tracked t = it.next();
            t.ticks++;
            boolean dead = t.e instanceof LivingEntity l && (l.isDead() || l.getHealth() <= 0f);
            if (dead) {
                KillEvent k = new KillEvent(new Vec3d(t.x, t.y, t.z), t.h, t.e instanceof PlayerEntity);
                for (Consumer<KillEvent> l : KILL_LISTENERS) l.accept(k);
                it.remove();
            } else if (t.ticks > 100 || t.e.isRemoved()) {
                it.remove();
            } else {
                t.x = t.e.getX();
                t.y = t.e.getY();
                t.z = t.e.getZ();
            }
        }
    }
}
