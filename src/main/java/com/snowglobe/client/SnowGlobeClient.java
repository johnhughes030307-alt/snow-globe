package com.snowglobe.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Snow Globe — client-only winter effects and info HUD.
 * Nothing here talks to the server, so it works on any server.
 */
public final class SnowGlobeClient implements ClientModInitializer {
    public static final String MOD_ID = "snowglobe";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(id("snowglobe"));

    private static KeyMapping toggleHud;
    private static KeyMapping toggleWinter;

    /** Short on-screen message after pressing a toggle key. */
    static String toastText = "";
    static long toastUntil = 0L;

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitializeClient() {
        SnowGlobeConfig.load();

        toggleHud = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.snowglobe.toggle_hud", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, CATEGORY));
        toggleWinter = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.snowglobe.toggle_winter", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(SnowGlobeClient::onTick);
        HudElementRegistry.addLast(id("info_hud"), InfoHud::extract);
    }

    private static void onTick(Minecraft mc) {
        SnowGlobeConfig cfg = SnowGlobeConfig.get();

        while (toggleHud.consumeClick()) {
            cfg.showHud = !cfg.showHud;
            SnowGlobeConfig.save();
            toast("Info HUD " + (cfg.showHud ? "ON" : "OFF"));
        }
        while (toggleWinter.consumeClick()) {
            cfg.winterEffects = !cfg.winterEffects;
            SnowGlobeConfig.save();
            toast("Winter effects " + (cfg.winterEffects ? "ON" : "OFF"));
        }

        WinterEffects.tick(mc);
    }

    static void toast(String text) {
        toastText = text;
        toastUntil = System.currentTimeMillis() + 1800L;
    }
}
