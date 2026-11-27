package com.myvisuals;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.util.math.MatrixStack;

/**
 * Animowany baner na ekranie smierci: pas rozsuwa sie od srodka, a napis zbliza sie
 * z duzym rozstrzeleniem liter. Przykrywa standardowy napis "You died!".
 */
public final class DeathBanner {
    public static final String[] TITLES = {"WASTED", "YOU DIED", "ELIMINATED", "GAME OVER"};

    private static long start = 0;

    private DeathBanner() {}

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof DeathScreen)) return;
            start = System.currentTimeMillis();
            ScreenEvents.afterRender(screen).register((s, ctx, mouseX, mouseY, delta) -> {
                if (Config.get().deathScreen) draw(ctx, MinecraftClient.getInstance(), s.width);
            });
        });
    }

    private static void draw(DrawContext ctx, MinecraftClient mc, int w) {
        long age = System.currentTimeMillis() - start;
        float in = Math.min(1f, age / 500f);
        float e = 1f - (1f - in) * (1f - in) * (1f - in);        // easeOutCubic

        int cy = 45;
        int half = Math.round(26f * e);
        if (half < 2) return;

        ctx.fill(0, cy - half, w, cy + half, Effects.argb(0x07030F, 0.94f));
        ctx.fill(0, cy - half, w, cy - half + 1, Effects.argb(Effects.PURPLE, e));
        ctx.fill(0, cy + half - 1, w, cy + half, Effects.argb(Effects.PURPLE, e));

        if (e < 0.35f) return;                                    // tekst dopiero gdy pas jest otwarty
        float ta = Math.min(1f, (e - 0.35f) / 0.65f);

        String title = TITLES[Math.floorMod(Config.get().deathStyle, TITLES.length)];
        TextRenderer tr = mc.textRenderer;
        float scale = 3.2f - 0.8f * ta;                           // lekkie "najechanie" kamera
        float spacing = (1f - ta) * 10f + 1.5f;

        float total = 0f;
        for (int i = 0; i < title.length(); i++) total += tr.getWidth(String.valueOf(title.charAt(i)));
        total += spacing * (title.length() - 1);

        // krotkie drzenie na poczatku
        float shake = age < 350 ? (float) Math.sin(age * 0.09) * (1f - age / 350f) * 2f : 0f;

        MatrixStack m = ctx.getMatrices();
        m.push();
        m.translate(w / 2f + shake, cy, 0f);
        m.scale(scale, scale, 1f);
        float x = -total / 2f;
        int main = Effects.argb(Effects.PURPLE_LIGHT, ta);
        int glow = Effects.argb(Effects.PURPLE, ta * 0.5f);
        for (int i = 0; i < title.length(); i++) {
            String ch = String.valueOf(title.charAt(i));
            ctx.drawText(tr, ch, Math.round(x) + 1, -3, glow, false);
            ctx.drawTextWithShadow(tr, ch, Math.round(x), -4, main);
            x += tr.getWidth(ch) + spacing;
        }
        m.pop();
    }
}
