package com.myvisuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Ustawienia moda, zapisywane w config/myvisuals.json (mozna tez edytowac recznie). */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("myvisuals.json");

    /** Polozenie srodka elementu HUD jako ulamek ekranu (0..1). */
    public static class Pos {
        public float x, y;
        public Pos() {}
        public Pos(float x, float y) { this.x = x; this.y = y; }
    }

    // efekty
    public boolean hitMarker = true;
    public boolean vignette = true;
    public boolean hurtFlash = true;
    public boolean hitSound = true;
    public boolean killEffect = true;
    public boolean lightning = true;
    public boolean ragdoll = true;
    public boolean critText = true;
    public boolean critSound = true;
    public boolean totemSound = true;
    public boolean deathSound = true;
    public boolean deathScreen = true;
    public boolean animations = true;
    // HUD
    public boolean infoHud = true;
    public boolean keystrokes = true;
    public boolean combo = true;
    public boolean targetHud = true;
    public boolean armorHud = true;
    public boolean itemsHud = true;
    // gra
    public boolean fullbright = false;
    public boolean autoSprint = false;

    /** Motyw: 0 fiolet, 1 niebieski, 2 roznowy, 3 zielony */
    public int theme = 0;
    /** Styl dzwiekow (Sounds.STYLES) i napisu na ekranie smierci (DeathBanner.TITLES). */
    public int soundStyle = 0;
    public int deathStyle = 0;

    // wartosci
    public float intensity = 0.6f;      // 0.1 - 1.0
    public float vignetteSize = 0.17f;  // ulamek ekranu
    public float killSeconds = 1.7f;
    public float comboSeconds = 3f;
    public float zoomFov = 30f;
    public float soundVolume = 0.8f;

    // polozenia
    public Pos infoPos = new Pos(0.5f, 0.045f);
    public Pos keysPos = new Pos(0.06f, 0.88f);
    public Pos targetPos = new Pos(0.5f, 0.64f);
    public Pos armorPos = new Pos(0.93f, 0.50f);
    public Pos itemsPos = new Pos(0.92f, 0.60f);
    public Pos comboPos = new Pos(0.5f, 0.55f);

    private static Config instance = new Config();

    public static Config get() {
        return instance;
    }

    public void resetPositions() {
        infoPos = new Pos(0.5f, 0.045f);
        keysPos = new Pos(0.06f, 0.88f);
        targetPos = new Pos(0.5f, 0.64f);
        armorPos = new Pos(0.93f, 0.50f);
        itemsPos = new Pos(0.92f, 0.60f);
        comboPos = new Pos(0.5f, 0.55f);
    }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                Config c = GSON.fromJson(Files.readString(FILE), Config.class);
                if (c != null) instance = c;
            }
        } catch (Exception e) {
            MyVisualsClient.LOGGER.warn("Nie udalo sie wczytac configu, uzywam domyslnego", e);
        }
        Config c = instance;
        c.intensity = clamp(c.intensity, 0.1f, 1f);
        c.vignetteSize = clamp(c.vignetteSize, 0.10f, 0.35f);
        c.killSeconds = clamp(c.killSeconds, 1f, 3f);
        c.comboSeconds = clamp(c.comboSeconds, 1f, 6f);
        c.zoomFov = clamp(c.zoomFov, 10f, 60f);
        c.soundVolume = clamp(c.soundVolume, 0f, 1f);
        if (c.infoPos == null || c.keysPos == null || c.targetPos == null
                || c.armorPos == null || c.itemsPos == null || c.comboPos == null) {
            c.resetPositions();
        }
        Effects.applyTheme(c.theme);
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    public static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(instance));
        } catch (IOException e) {
            MyVisualsClient.LOGGER.warn("Nie udalo sie zapisac configu", e);
        }
    }
}
