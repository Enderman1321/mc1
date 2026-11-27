package com.myvisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/**
 * Stan i logika efektow oraz rysowanie efektow pelnoekranowych.
 * Elementy HUD (panele) rysuje klasa Hud. Kolory to ARGB.
 */
public final class Effects {
    public static int PURPLE, PURPLE_LIGHT, PURPLE_DEEP, MAGENTA;

    public static final String[] THEME_NAMES = {"Fiolet", "Niebieski", "Roznowy", "Zielony"};
    private static final int[][] THEMES = {
            {0xA855F7, 0xD8B4FE, 0x5B21B6, 0xD946EF},
            {0x3B82F6, 0xBFDBFE, 0x1E3A8A, 0x22D3EE},
            {0xEC4899, 0xFBCFE8, 0x9D174D, 0xF43F5E},
            {0x22C55E, 0xBBF7D0, 0x14532D, 0xA3E635},
    };

    static {
        applyTheme(0);
    }

    private static final long HIT_MS = 300;

    private static long lastHit = 0;
    private static long critStart = -1;
    private static boolean lastWasCrit = false;
    private static boolean wasDead = false;
    private static int combo = 0;

    private static final long[] clicks = new long[64];
    private static int clickHead = 0;
    private static boolean prevAttackDown = false;

    private static LivingEntity targetEntity = null;
    private static boolean killPending = false;

    private static long killStart = -1;
    private static String killName = "";

    private static String infoText = "";
    private static int infoWidth = 0;
    private static int tickCounter = 0;

    private static final int[] counts = new int[3]; // totemy, zlote jablka, perly
    private static ItemStack[] stacks;

    private static boolean fullbrightApplied = false;

    private Effects() {}

    public static void applyTheme(int index) {
        int i = Math.floorMod(index, THEMES.length);
        PURPLE = THEMES[i][0];
        PURPLE_LIGHT = THEMES[i][1];
        PURPLE_DEEP = THEMES[i][2];
        MAGENTA = THEMES[i][3];
    }

    // ---- dostep dla klasy Hud
    public static String infoText() { return infoText; }
    public static int infoWidth() { return infoWidth; }
    public static int combo() { return combo; }
    public static int count(int i) { return counts[i]; }
    public static ItemStack stack(int i) {
        if (stacks == null) {
            stacks = new ItemStack[]{
                    new ItemStack(Items.TOTEM_OF_UNDYING),
                    new ItemStack(Items.GOLDEN_APPLE),
                    new ItemStack(Items.ENDER_PEARL)};
        }
        return stacks[i];
    }
    public static LivingEntity target() { return targetEntity; }
    public static boolean hasTarget() {
        return targetEntity != null && !targetEntity.isRemoved()
                && System.currentTimeMillis() - lastHit < 5000;
    }

    // ---- zdarzenia

    public static void onAttack(LivingEntity target) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Config cfg = Config.get();
        lastHit = System.currentTimeMillis();
        combo++;
        targetEntity = target;
        killPending = true;

        var p = mc.player;
        boolean crit = p != null && p.fallDistance > 0.0 && !p.isOnGround() && !p.isClimbing()
                && !p.isTouchingWater() && !p.hasVehicle()
                && !p.hasStatusEffect(StatusEffects.BLINDNESS);
        lastWasCrit = crit;
        if (crit && cfg.critText) critStart = lastHit;

        if (crit && cfg.critSound) Sounds.crit();
        else if (cfg.hitSound) Sounds.hit();
    }

    /** Wywolywane z mixina, gdy serwer wysle zuzycie totemu przez jakas jednostke. */
    public static void onTotem(Entity e) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Config.get().totemSound || mc.player == null) return;
        if (e == mc.player || e.squaredDistanceTo(mc.player) < 48.0 * 48.0) Sounds.totem();
    }

    private static void onKill(MinecraftClient mc, LivingEntity target) {
        Config cfg = Config.get();
        if (cfg.killEffect) {
            killStart = System.currentTimeMillis();
            killName = target.getName().getString();
            Sounds.kill();
        }
        if (cfg.lightning && mc.world != null) {
            LightningEntity bolt = new LightningEntity(EntityType.LIGHTNING_BOLT, mc.world);
            bolt.setPosition(target.getX(), target.getY(), target.getZ());
            bolt.setCosmetic(true);
            mc.world.addEntity(bolt);
        }
    }

    // ---- tick

    public static void tick(MinecraftClient mc) {
        if (mc.player == null) return;
        Config cfg = Config.get();
        long now = System.currentTimeMillis();

        boolean dead = mc.player.getHealth() <= 0f;
        if (dead && !wasDead && cfg.deathSound) Sounds.death();
        wasDead = dead;

        boolean down = mc.options.attackKey.isPressed();
        if (down && !prevAttackDown) {
            clicks[clickHead] = now;
            clickHead = (clickHead + 1) & 63;
        }
        prevAttackDown = down;

        if (combo > 0 && (now - lastHit > (long) (cfg.comboSeconds * 1000f) || mc.player.hurtTime > 0)) {
            combo = 0;
        }

        if (killPending && targetEntity != null) {
            if (now - lastHit > 4000) {
                killPending = false;
            } else if (targetEntity.isDead() || targetEntity.getHealth() <= 0f) {
                onKill(mc, targetEntity);
                killPending = false;
            }
        }

        if (++tickCounter % 5 == 0 || infoText.isEmpty()) {
            infoText = buildInfo(mc, now);
            infoWidth = mc.textRenderer.getWidth(infoText);
        }
        if (tickCounter % 10 == 0) {
            countItems(mc);
        }

        // fullbright przez klientowy efekt widzenia w ciemnosci
        if (cfg.fullbright) {
            StatusEffectInstance cur = mc.player.getStatusEffect(StatusEffects.NIGHT_VISION);
            if (cur == null || cur.getDuration() < 400) {
                mc.player.addStatusEffect(new StatusEffectInstance(
                        StatusEffects.NIGHT_VISION, 1000, 0, false, false, false));
            }
            fullbrightApplied = true;
        } else if (fullbrightApplied) {
            mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
            fullbrightApplied = false;
        }

        // auto-sprint
        if (cfg.autoSprint && mc.options.forwardKey.isPressed() && !mc.player.isSneaking()
                && !mc.player.horizontalCollision && !mc.player.isUsingItem()
                && mc.player.getHungerManager().getFoodLevel() > 6) {
            mc.player.setSprinting(true);
        }
    }

    private static void countItems(MinecraftClient mc) {
        counts[0] = counts[1] = counts[2] = 0;
        var inv = mc.player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (s.isEmpty()) continue;
            if (s.isOf(Items.TOTEM_OF_UNDYING)) counts[0] += s.getCount();
            else if (s.isOf(Items.GOLDEN_APPLE)) counts[1] += s.getCount();
            else if (s.isOf(Items.ENDER_PEARL)) counts[2] += s.getCount();
        }
    }

    private static String buildInfo(MinecraftClient mc, long now) {
        String ping = "-- ms";
        if (mc.getNetworkHandler() != null) {
            var entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (entry != null && entry.getLatency() > 0) ping = entry.getLatency() + " ms";
        }
        int cps = 0;
        for (long c : clicks) if (c != 0 && now - c <= 1000) cps++;
        return mc.getCurrentFps() + " FPS  |  " + ping + "  |  " + cps + " CPS  |  "
                + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ();
    }

    // ---- render

    public static void render(DrawContext ctx, MinecraftClient mc) {
        Config cfg = Config.get();
        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();
        long now = System.currentTimeMillis();

        if (cfg.vignette) {
            drawVignette(ctx, w, h, PURPLE_DEEP, 0.55f * cfg.intensity, cfg.vignetteSize);
        }
        if (cfg.hurtFlash && mc.player.hurtTime > 0) {
            float t = mc.player.hurtTime / (float) Math.max(1, mc.player.maxHurtTime);
            drawVignette(ctx, w, h, MAGENTA, Math.min(1f, 0.9f * t * cfg.intensity + 0.1f * t), cfg.vignetteSize);
        }

        Hud.render(ctx, mc);

        if (cfg.hitMarker) {
            long age = now - lastHit;
            if (age >= 0 && age < HIT_MS) {
                drawHitMarker(ctx, w / 2, h / 2, 1f - age / (float) HIT_MS, lastWasCrit);
            }
        }
        if (cfg.critText && critStart > 0) {
            long age = now - critStart;
            if (age < 650) drawCritText(ctx, mc, w, h, age);
            else critStart = -1;
        }
        if (cfg.killEffect && killStart > 0) {
            long total = (long) (cfg.killSeconds * 1000f);
            long age = now - killStart;
            if (age < total) drawKill(ctx, mc, w, h, age, total);
            else killStart = -1;
        }
    }

    private static void drawKill(DrawContext ctx, MinecraftClient mc, int w, int h, long age, long total) {
        if (age < 250) {
            float a = (1f - age / 250f) * 0.35f * Config.get().intensity / 0.6f;
            ctx.fill(0, 0, w, h, argb(PURPLE, Math.min(0.5f, a)));
        }
        float s = age < 220 ? 2.2f - 1.2f * (age / 220f) : 1.0f;
        float alpha = age > total - 500 ? (total - age) / 500f : 1f;
        if (alpha < 0.06f) return;

        TextRenderer tr = mc.textRenderer;
        MatrixStack m = ctx.getMatrices();
        m.push();
        m.translate(w / 2f, h * 0.30f, 0f);
        m.scale(s * 2f, s * 2f, 1f);
        String title = "ELIMINATED";
        ctx.drawTextWithShadow(tr, title, -tr.getWidth(title) / 2, -4, argb(PURPLE_LIGHT, alpha));
        m.pop();

        m.push();
        m.translate(w / 2f, h * 0.30f + 22f, 0f);
        ctx.drawTextWithShadow(tr, killName, -tr.getWidth(killName) / 2, 0, argb(0xFFFFFF, alpha));
        m.pop();
    }

    private static void drawVignette(DrawContext ctx, int w, int h, int rgb, float alpha, float size) {
        int edge = argb(rgb, alpha);
        int clear = argb(rgb, 0f);
        int bw = Math.max(24, Math.round(w * size));
        int bh = Math.max(24, Math.round(h * size));
        ctx.fillGradient(0, 0, w, bh, edge, clear);
        ctx.fillGradient(0, h - bh, w, h, clear, edge);
        int steps = 6;
        for (int i = 0; i < steps; i++) {
            float k = 1f - i / (float) steps;
            int c = argb(rgb, alpha * k * k);
            int x0 = i * bw / steps;
            int x1 = (i + 1) * bw / steps;
            ctx.fill(x0, bh, x1, h - bh, c);
            ctx.fill(w - x1, bh, w - x0, h - bh, c);
        }
    }

    /** Napis CRIT: wyskakuje przy celowniku, unosi sie i znika. */
    private static void drawCritText(DrawContext ctx, MinecraftClient mc, int w, int h, long age) {
        float t = age / 650f;
        float alpha = t < 0.6f ? 1f : 1f - (t - 0.6f) / 0.4f;
        if (alpha < 0.08f) return;
        float pop = age < 120 ? 1.6f - 0.6f * (age / 120f) : 1f;
        TextRenderer tr = mc.textRenderer;
        MatrixStack m = ctx.getMatrices();
        m.push();
        m.translate(w / 2f + 22f, h / 2f - 14f - t * 14f, 0f);
        m.scale(pop * 1.2f, pop * 1.2f, 1f);
        ctx.drawTextWithShadow(tr, "CRIT", 0, 0, argb(MAGENTA, alpha));
        m.pop();
    }

    private static void drawHitMarker(DrawContext ctx, int cx, int cy, float t, boolean crit) {
        int color = argb(crit ? MAGENTA : PURPLE_LIGHT, Math.max(0.15f, t));
        int glow = argb(crit ? PURPLE_LIGHT : PURPLE, Math.max(0.1f, t * 0.6f));
        int gap = 3 + Math.round((1f - t) * 4f);
        int len = 5;
        for (int i = 0; i < len; i++) {
            int o = gap + i;
            ctx.fill(cx - o - 2, cy - o - 2, cx - o + 1, cy - o + 1, glow);
            ctx.fill(cx + o - 1, cy - o - 2, cx + o + 2, cy - o + 1, glow);
            ctx.fill(cx - o - 2, cy + o - 1, cx - o + 1, cy + o + 2, glow);
            ctx.fill(cx + o - 1, cy + o - 1, cx + o + 2, cy + o + 2, glow);
            ctx.fill(cx - o - 1, cy - o - 1, cx - o, cy - o, color);
            ctx.fill(cx + o, cy - o - 1, cx + o + 1, cy - o, color);
            ctx.fill(cx - o - 1, cy + o, cx - o, cy + o + 1, color);
            ctx.fill(cx + o, cy + o, cx + o + 1, cy + o + 1, color);
        }
    }

    public static int argb(int rgb, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255f)));
        return (a << 24) | (rgb & 0xFFFFFF);
    }
}
