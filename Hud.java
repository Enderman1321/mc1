package com.myvisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;

/**
 * Przesuwalne elementy HUD z animacjami: plynne wejscie/wyjscie, wygladzany pasek zdrowia
 * ze sladem obrazen, animacja klawiszy i "pop" licznika combo.
 * Polozenie to srodek elementu jako ulamek ekranu.
 */
public final class Hud {
    public enum Elem {
        INFO("Panel FPS/ping/pozycja"), KEYS("Klawisze WASD"), TARGET("Cel"),
        ARMOR("Pancerz"), ITEMS("Przedmioty"), COMBO("Combo");

        public final String label;
        Elem(String label) { this.label = label; }
    }

    private static final String SAMPLE_INFO = "144 FPS  |  23 ms  |  8 CPS  |  120 64 -35";
    private static final int BG = 0x150B26;

    // ---- stan animacji
    private static final float[] appear = new float[Elem.values().length];
    private static final float[] keyAnim = new float[4];
    private static long lastFrame = 0;
    private static float dt = 0.016f;
    /** Globalny mnoznik przezroczystosci aktualnie rysowanego elementu. */
    private static float alpha = 1f;

    private static LivingEntity animTarget = null;
    private static float shownHp = 0f, trailHp = 0f;
    private static int lastCombo = 0;
    private static long comboPop = 0;

    private Hud() {}

    public static Config.Pos pos(Elem e) {
        Config c = Config.get();
        switch (e) {
            case INFO: return c.infoPos;
            case KEYS: return c.keysPos;
            case TARGET: return c.targetPos;
            case ARMOR: return c.armorPos;
            case ITEMS: return c.itemsPos;
            default: return c.comboPos;
        }
    }

    public static boolean enabled(Elem e) {
        Config c = Config.get();
        switch (e) {
            case INFO: return c.infoHud;
            case KEYS: return c.keystrokes;
            case TARGET: return c.targetHud;
            case ARMOR: return c.armorHud;
            case ITEMS: return c.itemsHud;
            default: return c.combo;
        }
    }

    private static boolean visible(Elem e) {
        if (!enabled(e)) return false;
        if (e == Elem.TARGET) return Effects.hasTarget();
        if (e == Elem.COMBO) return Effects.combo() >= 2;
        return true;
    }

    public static int[] size(Elem e, MinecraftClient mc) {
        switch (e) {
            case INFO: {
                int tw = Effects.infoText().isEmpty()
                        ? mc.textRenderer.getWidth(SAMPLE_INFO) : Effects.infoWidth();
                return new int[]{tw + 20, 18};
            }
            case KEYS: return new int[]{56, 37};
            case TARGET: return new int[]{120, 32};
            case ARMOR: return new int[]{4 * 19 + 2, 22};
            case ITEMS: return new int[]{3 * 32, 20};
            default: return new int[]{mc.textRenderer.getWidth("x00 COMBO") + 8, 14};
        }
    }

    /** {x, y, w, h} lewy gorny rog, przyciety do ekranu. */
    public static int[] rect(Elem e, MinecraftClient mc, int sw, int sh) {
        int[] s = size(e, mc);
        Config.Pos p = pos(e);
        int x = Math.round(p.x * sw - s[0] / 2f);
        int y = Math.round(p.y * sh - s[1] / 2f);
        x = Math.max(0, Math.min(sw - s[0], x));
        y = Math.max(0, Math.min(sh - s[1], y));
        return new int[]{x, y, s[0], s[1]};
    }

    // ---------------------------------------------------------------- render

    public static void render(DrawContext ctx, MinecraftClient mc) {
        long now = System.currentTimeMillis();
        dt = lastFrame == 0 ? 0.016f : Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;

        boolean anim = Config.get().animations;
        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        Elem[] all = Elem.values();

        for (int i = 0; i < all.length; i++) {
            Elem e = all[i];
            float goal = visible(e) ? 1f : 0f;
            appear[i] = anim ? approach(appear[i], goal, 12f) : goal;
            if (appear[i] < 0.08f) continue;

            int[] r = rect(e, mc, sw, sh);
            float a = appear[i];
            float cx = r[0] + r[2] / 2f;
            float cy = r[1] + r[3] / 2f;
            float scale = anim ? 0.88f + 0.12f * a : 1f;

            MatrixStack m = ctx.getMatrices();
            m.push();
            m.translate(cx, cy + (anim ? (1f - a) * 6f : 0f), 0f);
            m.scale(scale, scale, 1f);
            m.translate(-cx, -cy, 0f);
            alpha = a;
            draw(e, ctx, mc, r[0], r[1], r[2], r[3], false);
            alpha = 1f;
            m.pop();
        }
    }

    public static void draw(Elem e, DrawContext ctx, MinecraftClient mc, int x, int y, int w, int h,
                            boolean preview) {
        if (preview) alpha = 1f;
        switch (e) {
            case INFO: drawInfo(ctx, mc, x, y, w, h); break;
            case KEYS: drawKeys(ctx, mc, x, y, preview); break;
            case TARGET: drawTarget(ctx, mc, x, y, w, h, preview); break;
            case ARMOR: drawArmor(ctx, mc, x, y); break;
            case ITEMS: drawItems(ctx, mc, x, y); break;
            default: drawCombo(ctx, mc, x, y, preview); break;
        }
    }

    // ---------------------------------------------------------------- elementy

    private static void drawInfo(DrawContext ctx, MinecraftClient mc, int x, int y, int w, int h) {
        roundedFill(ctx, x - 1, y - 1, w + 2, h + 2, 8, c(Effects.PURPLE, 0.55f));
        roundedFill(ctx, x, y, w, h, 7, c(BG, 0.85f));
        // akcent: swiecaca kropka na lewej krawedzi
        ctx.fill(x + 5, y + h / 2 - 1, x + 7, y + h / 2 + 1, c(Effects.PURPLE_LIGHT, 1f));
        String t = Effects.infoText().isEmpty() ? SAMPLE_INFO : Effects.infoText();
        ctx.drawTextWithShadow(mc.textRenderer, t, x + 10, y + (h - 8) / 2, c(Effects.PURPLE_LIGHT, 1f));
    }

    private static void drawKeys(DrawContext ctx, MinecraftClient mc, int x, int y, boolean preview) {
        int s = 18, g = 1;
        drawKey(ctx, mc, 0, mc.options.forwardKey, "W", x + s + g, y, s, preview);
        drawKey(ctx, mc, 1, mc.options.leftKey, "A", x, y + s + g, s, preview);
        drawKey(ctx, mc, 2, mc.options.backKey, "S", x + s + g, y + s + g, s, preview);
        drawKey(ctx, mc, 3, mc.options.rightKey, "D", x + (s + g) * 2, y + s + g, s, preview);
    }

    private static void drawKey(DrawContext ctx, MinecraftClient mc, int idx, KeyBinding key, String label,
                                int x, int y, int s, boolean preview) {
        float goal = key.isPressed() ? 1f : 0f;
        if (!preview) {
            keyAnim[idx] = Config.get().animations ? approach(keyAnim[idx], goal, 22f) : goal;
        }
        float k = preview ? 0f : keyAnim[idx];
        int fill = mix(BG, Effects.PURPLE, k);
        int border = mix(Effects.PURPLE_DEEP, Effects.PURPLE_LIGHT, k);
        int inset = Math.round(k * 1.5f);
        roundedFill(ctx, x + inset, y + inset, s - inset * 2, s - inset * 2, 4, c(fill, 0.55f + 0.35f * k));
        ctx.drawBorder(x + inset, y + inset, s - inset * 2, s - inset * 2, c(border, 1f));
        int tx = x + (s - mc.textRenderer.getWidth(label)) / 2;
        ctx.drawTextWithShadow(mc.textRenderer, label, tx, y + (s - 8) / 2, c(0xFFFFFF, 1f));
    }

    private static void drawTarget(DrawContext ctx, MinecraftClient mc, int x, int y, int w, int h,
                                   boolean preview) {
        LivingEntity t = preview ? null : Effects.target();
        String name = "Gracz";
        float hp = 14f, max = 20f;
        if (t != null) {
            name = t.getName().getString();
            hp = Math.max(0f, t.getHealth());
            max = Math.max(1f, t.getMaxHealth());
            if (t != animTarget) {            // nowy cel: bez animacji od zera
                animTarget = t;
                shownHp = hp;
                trailHp = hp;
            }
            boolean anim = Config.get().animations;
            shownHp = anim ? approach(shownHp, hp, 14f) : hp;
            // slad obrazen: opada wolniej niz wlasciwy pasek
            trailHp = anim ? approach(trailHp, hp, 3.5f) : hp;
            if (trailHp < shownHp) trailHp = shownHp;
        } else {
            shownHp = hp;
            trailHp = hp;
        }

        roundedFill(ctx, x - 1, y - 1, w + 2, h + 2, 7, c(Effects.PURPLE, 0.45f));
        roundedFill(ctx, x, y, w, h, 6, c(BG, 0.88f));
        TextRenderer tr = mc.textRenderer;
        if (name.length() > 14) name = name.substring(0, 14);
        ctx.drawTextWithShadow(tr, name, x + 8, y + 5, c(0xEDE4FB, 1f));
        String hpText = Math.round(shownHp) + "/" + Math.round(max);
        ctx.drawTextWithShadow(tr, hpText, x + w - 8 - tr.getWidth(hpText), y + 5, c(Effects.PURPLE_LIGHT, 1f));

        int bx = x + 8, by = y + 20, bw = w - 16, bh = 5;
        roundedFill(ctx, bx, by, bw, bh, 2, c(0x3A2A52, 1f));
        int trailW = Math.round(bw * Math.min(1f, trailHp / max));
        int mainW = Math.round(bw * Math.min(1f, shownHp / max));
        if (trailW > 1) roundedFill(ctx, bx, by, trailW, bh, 2, c(Effects.MAGENTA, 0.7f));
        if (mainW > 1) roundedFill(ctx, bx, by, mainW, bh, 2, c(Effects.PURPLE, 1f));
    }

    private static void drawArmor(DrawContext ctx, MinecraftClient mc, int x, int y) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        roundedFill(ctx, x, y, 4 * 19 + 2, 22, 6, c(BG, 0.65f));
        for (int i = 0; i < 4; i++) {
            ItemStack s = mc.player.getEquippedStack(slots[i]);
            if (s.isEmpty()) continue;
            ctx.drawItem(s, x + 2 + i * 19, y + 3);
            ctx.drawStackOverlay(mc.textRenderer, s, x + 2 + i * 19, y + 3);
        }
    }

    private static void drawItems(DrawContext ctx, MinecraftClient mc, int x, int y) {
        roundedFill(ctx, x, y, 3 * 32, 20, 6, c(BG, 0.65f));
        for (int i = 0; i < 3; i++) {
            int ix = x + 2 + i * 32;
            ctx.drawItem(Effects.stack(i), ix, y + 2);
            String n = String.valueOf(Effects.count(i));
            ctx.drawTextWithShadow(mc.textRenderer, n, ix + 18, y + 6,
                    Effects.count(i) > 0 ? c(Effects.PURPLE_LIGHT, 1f) : c(0x888888, 1f));
        }
    }

    private static void drawCombo(DrawContext ctx, MinecraftClient mc, int x, int y, boolean preview) {
        int cmb = Math.max(2, Effects.combo());
        long now = System.currentTimeMillis();
        if (!preview && cmb != lastCombo) {
            if (cmb > lastCombo) comboPop = now;
            lastCombo = cmb;
        }
        float age = preview ? 999f : now - comboPop;
        float pop = Config.get().animations ? 1f + 0.5f * Math.max(0f, 1f - age / 180f) : 1f;
        // kolor robi sie cieplejszy wraz z combo
        int col = mix(Effects.PURPLE_LIGHT, Effects.MAGENTA, Math.min(1f, cmb / 12f));
        String txt = "x" + cmb + " COMBO";
        MatrixStack m = ctx.getMatrices();
        m.push();
        m.translate(x, y + 5f, 0f);
        m.scale(pop, pop, 1f);
        ctx.drawTextWithShadow(mc.textRenderer, txt, 0, -4, c(col, 1f));
        m.pop();
    }

    // ---------------------------------------------------------------- narzedzia

    /** Kolor z uwzglednieniem przezroczystosci aktualnie rysowanego elementu. */
    private static int c(int rgb, float a) {
        return Effects.argb(rgb, a * alpha);
    }

    /** Plynne zblizanie wartosci do celu (niezalezne od FPS). */
    private static float approach(float cur, float goal, float speed) {
        float k = 1f - (float) Math.exp(-speed * dt);
        float v = cur + (goal - cur) * k;
        return Math.abs(goal - v) < 0.002f ? goal : v;
    }

    private static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    /** Prostokat z zaokraglonymi rogami. */
    public static void roundedFill(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        for (int row = 0; row < h; row++) {
            int inset = 0;
            if (row < r) {
                double dy = r - row - 0.5;
                inset = (int) Math.ceil(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
            } else if (row >= h - r) {
                double dy = row - (h - r) + 0.5;
                inset = (int) Math.ceil(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
            }
            ctx.fill(x + inset, y + row, x + w - inset, y + row + 1, color);
        }
    }
}
