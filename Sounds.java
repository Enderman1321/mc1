package com.myvisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;

/**
 * Dzwieki moda. Styl 0 uzywa wlasnych zdarzen z assets/myvisuals/sounds.json
 * (mozna je podmienic w paczce zasobow na wlasne pliki .ogg), pozostale style to dzwieki z gry.
 */
public final class Sounds {
    public static final String[] STYLES = {"MyVisuals", "Orb", "Dzwon", "Chime", "Strzala"};

    private static final SoundEvent C_HIT = custom("hit");
    private static final SoundEvent C_CRIT = custom("crit");
    private static final SoundEvent C_KILL = custom("kill");
    private static final SoundEvent C_TOTEM = custom("totem");
    private static final SoundEvent C_DEATH = custom("death");

    private Sounds() {}

    private static SoundEvent custom(String path) {
        return SoundEvent.of(Identifier.of("myvisuals", path));
    }

    /** null = styl domyslny (wlasne zdarzenia z sounds.json). */
    private static SoundEvent hitBase() {
        switch (Math.floorMod(Config.get().soundStyle, STYLES.length)) {
            case 1: return SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
            case 2: return SoundEvents.BLOCK_BELL_USE;
            case 3: return SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME;
            case 4: return SoundEvents.ENTITY_ARROW_HIT_PLAYER;
            default: return null;
        }
    }

    private static void play(SoundEvent e, float pitch, float vol) {
        float v = vol * Config.get().soundVolume;
        if (v <= 0.001f) return;
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(e, pitch, v));
    }

    public static void hit() {
        SoundEvent b = hitBase();
        if (b == null) play(C_HIT, 1f, 1f);
        else play(b, 0.9f, 0.8f);
    }

    public static void crit() {
        SoundEvent b = hitBase();
        if (b == null) {
            play(C_CRIT, 1f, 1f);
        } else {
            play(b, 1.5f, 0.8f);
            play(SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1f, 0.6f);
        }
    }

    public static void kill() {
        if (hitBase() == null) play(C_KILL, 1f, 1f);
        else play(SoundEvents.ENTITY_PLAYER_LEVELUP, 0.9f, 0.6f);
    }

    public static void totem() {
        if (hitBase() == null) play(C_TOTEM, 1f, 1f);
        else play(SoundEvents.ITEM_TOTEM_USE, 1f, 0.5f);
    }

    public static void death() {
        if (hitBase() == null) play(C_DEATH, 1f, 1f);
        else play(SoundEvents.ENTITY_WITHER_DEATH, 1.2f, 0.35f);
    }
}
