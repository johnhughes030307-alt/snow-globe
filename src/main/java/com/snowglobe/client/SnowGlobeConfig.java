package com.snowglobe.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Settings in .minecraft/config/snowglobe.json (saved automatically when you press a toggle key). */
public final class SnowGlobeConfig {
    // Info HUD
    public boolean showHud = true;
    public boolean hudCoords = true;
    public boolean hudFacing = true;
    public boolean hudBiome = true;
    public boolean hudFpsPing = true;
    public boolean hudClock = true;
    public boolean hudDurability = true;

    // Winter effects
    public boolean winterEffects = true;
    public boolean worldSnow = true;
    /** Snowflakes spawned per tick around you (1-20). */
    public int snowDensity = 6;
    public boolean frostyBreath = true;
    public boolean jingleBells = true;
    public boolean sparkleTrail = true;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static SnowGlobeConfig instance = new SnowGlobeConfig();

    public static SnowGlobeConfig get() {
        return instance;
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("snowglobe.json");
    }

    public static void load() {
        Path path = path();
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                SnowGlobeConfig loaded = GSON.fromJson(reader, SnowGlobeConfig.class);
                if (loaded != null) instance = loaded;
            } catch (Exception e) {
                SnowGlobeClient.LOGGER.warn("Could not read snowglobe.json, using defaults", e);
            }
        }
        instance.snowDensity = Math.max(1, Math.min(20, instance.snowDensity));
        save();
    }

    public static void save() {
        Path path = path();
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path)) {
                GSON.toJson(instance, writer);
            }
        } catch (IOException e) {
            SnowGlobeClient.LOGGER.warn("Could not write snowglobe.json", e);
        }
    }
}
