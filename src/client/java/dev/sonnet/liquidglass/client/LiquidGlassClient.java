package dev.sonnet.liquidglass.client;

import dev.sonnet.liquidglass.LiquidGlass;
import dev.sonnet.liquidglass.client.config.GlassConfig;
import dev.sonnet.liquidglass.client.hud.HudManager;
import dev.sonnet.liquidglass.client.screen.GlassConfigScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/** Client-only entrypoint. */
public final class LiquidGlassClient implements ClientModInitializer {
    private static boolean prevKey;

    @Override
    public void onInitializeClient() {
        GlassConfig.load();

        HudManager hud = new HudManager();
        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                Identifier.of(LiquidGlass.MOD_ID, "glass_hud"),
                (ctx, tickCounter) -> hud.render(ctx, MinecraftClient.getInstance()));

        ClientTickEvents.END_CLIENT_TICK.register(LiquidGlassClient::tick);
        LiquidGlass.LOGGER.info("Liquid Glass loaded");
    }

    /** Right Shift toggles the settings menu (polled via GLFW to avoid KeyBinding API churn). */
    private static void tick(MinecraftClient mc) {
        if (mc.getWindow() == null) return;
        boolean down = GLFW.glfwGetKey(mc.getWindow().getHandle(), GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
        if (down && !prevKey) {
            if (mc.currentScreen == null && mc.player != null) {
                mc.setScreen(new GlassConfigScreen());
            } else if (mc.currentScreen instanceof GlassConfigScreen) {
                mc.setScreen(null);
            }
        }
        prevKey = down;
    }
}
