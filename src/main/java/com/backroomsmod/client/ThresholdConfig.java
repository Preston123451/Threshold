package com.backroomsmod.client;

import com.backroomsmod.BackroomsMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Client options, saved in config/threshold.properties:
 *   bodycam=true          REC overlay, timestamp, frame
 *   static=true           camera static / noise (also toggled in-game with K)
 *   staticStrength=0.6    how strong the static is (0.3 low, 0.6 normal, 1.0 strong)
 *   cameraShake=1.0       handheld shake strength (0 = off, 2 = very shaky)
 *   jumpscares=true       full-screen jumpscare images
 *   filter=true           camera filter: scanlines, tracking glitches, insanity vignette
 *   customFog=true        per-level coloured fog (off = vanilla fog)
 */
public final class ThresholdConfig {
    public static boolean bodycam = true;
    public static boolean cameraStatic = true;
    public static float staticStrength = 0.6f;
    public static float cameraShake = 1.0f;
    public static boolean jumpscares = true;
    public static boolean filter = true;
    public static boolean customFog = true;

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("threshold.properties");
    }

    public static void load() {
        Properties p = new Properties();
        if (Files.exists(file())) {
            try (Reader r = Files.newBufferedReader(file())) {
                p.load(r);
            } catch (Exception e) {
                BackroomsMod.LOGGER.warn("Couldn't read threshold.properties, using defaults", e);
            }
        }
        bodycam = Boolean.parseBoolean(p.getProperty("bodycam", "true"));
        cameraStatic = Boolean.parseBoolean(p.getProperty("static", "true"));
        jumpscares = Boolean.parseBoolean(p.getProperty("jumpscares", "true"));
        filter = Boolean.parseBoolean(p.getProperty("filter", "true"));
        customFog = Boolean.parseBoolean(p.getProperty("customFog", "true"));
        try {
            staticStrength = Math.max(0f, Math.min(1f, Float.parseFloat(p.getProperty("staticStrength", "0.6"))));
        } catch (NumberFormatException e) {
            staticStrength = 0.6f;
        }
        try {
            cameraShake = Math.max(0f, Math.min(3f, Float.parseFloat(p.getProperty("cameraShake", "1.0"))));
        } catch (NumberFormatException e) {
            cameraShake = 1.0f;
        }
        save();
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("bodycam", Boolean.toString(bodycam));
        p.setProperty("static", Boolean.toString(cameraStatic));
        p.setProperty("staticStrength", Float.toString(staticStrength));
        p.setProperty("cameraShake", Float.toString(cameraShake));
        p.setProperty("jumpscares", Boolean.toString(jumpscares));
        p.setProperty("filter", Boolean.toString(filter));
        p.setProperty("customFog", Boolean.toString(customFog));
        try (Writer w = Files.newBufferedWriter(file())) {
            p.store(w, "THRESHOLD client options");
        } catch (Exception e) {
            BackroomsMod.LOGGER.warn("Couldn't save threshold.properties", e);
        }
    }

    private ThresholdConfig() {}
}
