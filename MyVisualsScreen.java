package com.myvisuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Menu z zakladkami: Efekty, HUD, Gra, Wartosci (suwaki). */
public class MyVisualsScreen extends Screen {
    private static final int PW = 280;
    private static final int HEADER = 46;
    private static final int ROW = 20;
    private static final int SROW = 28;
    private static final int PH = HEADER + 9 * ROW + 20 + 14;

    private static final String[] TABS = {"Efekty", "HUD", "Dzwieki", "Gra", "Wartosci"};

    private record Toggle(String label, Supplier<Boolean> get, Consumer<Boolean> set) {}

    private record Slider(String label, float min, float max, float step,
                          Supplier<Float> get, Consumer<Float> set, String suffix, float mult) {}

    private static final int K_TOGGLE = 0, K_THEME = 1, K_SLIDER = 2, K_BUTTON = 3, K_TEXT = 4, K_CYCLE = 5;

    private static class Row {
        int kind;
        String label;
        Toggle toggle;
        Slider slider;
        Supplier<String> value;
        Runnable click;
        int y, h;
    }

    private static Config c() { return Config.get(); }

    private final Screen parent;
    private int px, py;
    private int tab = 0;
    private final List<Row> rows = new ArrayList<>();
    private Row dragging = null;

    public MyVisualsScreen(Screen parent) {
        super(Text.literal("MyVisuals"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        px = (this.width - PW) / 2;
        py = Math.max(2, (this.height - PH) / 2);
        buildRows();
    }

    private void buildRows() {
        rows.clear();
        int y = py + HEADER;
        switch (tab) {
            case 0:
                y = addToggle(y, "Hitmarker", () -> c().hitMarker, v -> c().hitMarker = v);
                y = addToggle(y, "Wignieta", () -> c().vignette, v -> c().vignette = v);
                y = addToggle(y, "Blysk po obrazeniach", () -> c().hurtFlash, v -> c().hurtFlash = v);
                y = addToggle(y, "Animacja zabojstwa", () -> c().killEffect, v -> c().killEffect = v);
                y = addToggle(y, "Piorun po zabojstwie", () -> c().lightning, v -> c().lightning = v);
                y = addToggle(y, "Dramatyczna smierc (obrot)", () -> c().ragdoll, v -> c().ragdoll = v);
                y = addToggle(y, "Napis CRIT przy krytyku", () -> c().critText, v -> c().critText = v);
                y = addToggle(y, "Ekran smierci (animowany baner)", () -> c().deathScreen, v -> c().deathScreen = v);
                addRow(y, K_THEME, "Motyw kolorow (klik)", ROW);
                break;
            case 1:
                y = addToggle(y, "Panel FPS / ping / CPS / pozycja", () -> c().infoHud, v -> c().infoHud = v);
                y = addToggle(y, "Klawisze WASD", () -> c().keystrokes, v -> c().keystrokes = v);
                y = addToggle(y, "Licznik combo", () -> c().combo, v -> c().combo = v);
                y = addToggle(y, "Cel (zdrowie przeciwnika)", () -> c().targetHud, v -> c().targetHud = v);
                y = addToggle(y, "Pancerz", () -> c().armorHud, v -> c().armorHud = v);
                y = addToggle(y, "Totemy / jablka / perly", () -> c().itemsHud, v -> c().itemsHud = v);
                y = addToggle(y, "Animacje HUD", () -> c().animations, v -> c().animations = v);
                addRow(y, K_BUTTON, "Edytor pozycji HUD  >", ROW);
                break;
            case 2:
                y = addToggle(y, "Dzwiek trafienia", () -> c().hitSound, v -> c().hitSound = v);
                y = addToggle(y, "Dzwiek krytyka", () -> c().critSound, v -> c().critSound = v);
                y = addToggle(y, "Dzwiek totemu", () -> c().totemSound, v -> c().totemSound = v);
                y = addToggle(y, "Dzwiek smierci", () -> c().deathSound, v -> c().deathSound = v);
                y = addCycle(y, "Styl dzwiekow (klik = test)",
                        () -> Sounds.STYLES[Math.floorMod(c().soundStyle, Sounds.STYLES.length)],
                        () -> { c().soundStyle = (c().soundStyle + 1) % Sounds.STYLES.length; Sounds.hit(); });
                y = addCycle(y, "Napis na ekranie smierci",
                        () -> DeathBanner.TITLES[Math.floorMod(c().deathStyle, DeathBanner.TITLES.length)],
                        () -> c().deathStyle = (c().deathStyle + 1) % DeathBanner.TITLES.length);
                addSlider(y, new Slider("Glosnosc dzwiekow", 0f, 1f, 0.05f,
                        () -> c().soundVolume, v -> c().soundVolume = v, "%", 100f));
                break;
            case 3:
                y = addToggle(y, "Fullbright (widzenie w ciemnosci)", () -> c().fullbright, v -> c().fullbright = v);
                y = addToggle(y, "Auto-sprint", () -> c().autoSprint, v -> c().autoSprint = v);
                y = addRow(y, K_TEXT, "Zoom: przytrzymaj klawisz C", ROW);
                addRow(y, K_TEXT, "(klawisze: Opcje > Sterowanie)", ROW);
                break;
            default:
                y = addSlider(y, new Slider("Sila efektow", 0.1f, 1f, 0.05f,
                        () -> c().intensity, v -> c().intensity = v, "%", 100f));
                y = addSlider(y, new Slider("Rozmiar wigniety", 0.10f, 0.35f, 0.01f,
                        () -> c().vignetteSize, v -> c().vignetteSize = v, "%", 100f));
                y = addSlider(y, new Slider("Czas animacji zabojstwa", 1f, 3f, 0.1f,
                        () -> c().killSeconds, v -> c().killSeconds = v, " s", 1f));
                y = addSlider(y, new Slider("Czas wygasania combo", 1f, 6f, 0.5f,
                        () -> c().comboSeconds, v -> c().comboSeconds = v, " s", 1f));
                addSlider(y, new Slider("Zoom (FOV)", 10f, 60f, 1f,
                        () -> c().zoomFov, v -> c().zoomFov = v, "°", 1f));
                break;
        }
    }

    private int addToggle(int y, String label, Supplier<Boolean> g, Consumer<Boolean> s) {
        Row r = new Row();
        r.kind = K_TOGGLE;
        r.label = label;
        r.toggle = new Toggle(label, g, s);
        r.y = y;
        r.h = ROW;
        rows.add(r);
        return y + ROW;
    }

    private int addCycle(int y, String label, Supplier<String> value, Runnable click) {
        Row r = new Row();
        r.kind = K_CYCLE;
        r.label = label;
        r.value = value;
        r.click = click;
        r.y = y;
        r.h = ROW;
        rows.add(r);
        return y + ROW;
    }

    private int addSlider(int y, Slider s) {
        Row r = new Row();
        r.kind = K_SLIDER;
        r.label = s.label();
        r.slider = s;
        r.y = y;
        r.h = SROW;
        rows.add(r);
        return y + SROW;
    }

    private int addRow(int y, int kind, String label, int h) {
        Row r = new Row();
        r.kind = kind;
        r.label = label;
        r.y = y;
        r.h = h;
        rows.add(r);
        return y + h;
    }

    // ---------------------------------------------------------------- rysowanie

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        ctx.fill(px, py, px + PW, py + PH, 0xF0150B26);
        ctx.drawBorder(px, py, PW, PH, Effects.argb(Effects.PURPLE_DEEP, 1f));
        ctx.fill(px, py, px + PW, py + 2, Effects.argb(Effects.PURPLE, 1f));
        ctx.drawTextWithShadow(this.textRenderer, "MyVisuals", px + 12, py + 8,
                Effects.argb(Effects.PURPLE_LIGHT, 1f));

        // zakladki
        int tw = (PW - 24) / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            int tx = px + 12 + i * tw;
            int ty = py + 22;
            boolean sel = i == tab;
            boolean hov = mouseX >= tx && mouseX < tx + tw - 2 && mouseY >= ty && mouseY < ty + 16;
            ctx.fill(tx, ty, tx + tw - 2, ty + 16,
                    sel ? Effects.argb(Effects.PURPLE, 1f) : (hov ? 0xFF3A2A52 : 0xFF241638));
            int lx = tx + (tw - 2 - this.textRenderer.getWidth(TABS[i])) / 2;
            ctx.drawTextWithShadow(this.textRenderer, TABS[i], lx, ty + 4, 0xFFFFFFFF);
        }

        for (Row r : rows) {
            boolean hover = mouseX >= px && mouseX < px + PW && mouseY >= r.y && mouseY < r.y + r.h;
            if (hover && r.kind != K_TEXT && r.kind != K_SLIDER) {
                ctx.fill(px + 2, r.y, px + PW - 2, r.y + r.h, Effects.argb(Effects.PURPLE, 0.19f));
            }
            switch (r.kind) {
                case K_TOGGLE: drawToggle(ctx, r); break;
                case K_THEME: drawTheme(ctx, r); break;
                case K_CYCLE: drawCycle(ctx, r); break;
                case K_SLIDER: drawSlider(ctx, r); break;
                case K_BUTTON:
                    ctx.drawTextWithShadow(this.textRenderer, r.label, px + 12, r.y + 6,
                            Effects.argb(Effects.PURPLE_LIGHT, 1f));
                    break;
                default:
                    ctx.drawTextWithShadow(this.textRenderer, r.label, px + 12, r.y + 6, 0xFF9C8DB8);
                    break;
            }
        }
    }

    private void drawToggle(DrawContext ctx, Row r) {
        ctx.drawTextWithShadow(this.textRenderer, r.label, px + 12, r.y + 6, 0xFFEDE4FB);
        boolean on = r.toggle.get().get();
        int tx = px + PW - 12 - 28;
        int ty = r.y + 4;
        ctx.fill(tx, ty, tx + 28, ty + 12, on ? Effects.argb(Effects.PURPLE, 1f) : 0xFF3A2A52);
        int kx = on ? tx + 28 - 11 : tx + 1;
        ctx.fill(kx, ty + 1, kx + 10, ty + 11, 0xFFFFFFFF);
    }

    private void drawCycle(DrawContext ctx, Row r) {
        ctx.drawTextWithShadow(this.textRenderer, r.label, px + 12, r.y + 6, 0xFFEDE4FB);
        String v = r.value.get();
        ctx.drawTextWithShadow(this.textRenderer, v + "  >",
                px + PW - 12 - this.textRenderer.getWidth(v + "  >"), r.y + 6, Effects.argb(Effects.PURPLE_LIGHT, 1f));
    }

    private void drawTheme(DrawContext ctx, Row r) {
        ctx.drawTextWithShadow(this.textRenderer, r.label, px + 12, r.y + 6, 0xFFEDE4FB);
        String name = Effects.THEME_NAMES[Math.floorMod(c().theme, Effects.THEME_NAMES.length)];
        ctx.fill(px + PW - 20, r.y + 6, px + PW - 12, r.y + 14, Effects.argb(Effects.PURPLE, 1f));
        ctx.drawTextWithShadow(this.textRenderer, name,
                px + PW - 24 - this.textRenderer.getWidth(name), r.y + 6, Effects.argb(Effects.PURPLE_LIGHT, 1f));
    }

    private void drawSlider(DrawContext ctx, Row r) {
        Slider s = r.slider;
        float v = s.get().get();
        ctx.drawTextWithShadow(this.textRenderer, r.label, px + 12, r.y + 3, 0xFFEDE4FB);
        String txt = formatValue(v * s.mult()) + s.suffix();
        ctx.drawTextWithShadow(this.textRenderer, txt, px + PW - 12 - this.textRenderer.getWidth(txt),
                r.y + 3, Effects.argb(Effects.PURPLE_LIGHT, 1f));
        int sx = px + 12, sw = PW - 24, sy = r.y + 17;
        ctx.fill(sx, sy, sx + sw, sy + 4, 0xFF3A2A52);
        int filled = Math.round(sw * (v - s.min()) / (s.max() - s.min()));
        ctx.fill(sx, sy, sx + filled, sy + 4, Effects.argb(Effects.PURPLE, 1f));
        ctx.fill(sx + filled - 2, sy - 3, sx + filled + 3, sy + 7, 0xFFFFFFFF);
    }

    private static String formatValue(float v) {
        if (Math.abs(v - Math.round(v)) < 0.05f) return String.valueOf(Math.round(v));
        return String.format("%.1f", v);
    }

    // ---------------------------------------------------------------- mysz

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int tw = (PW - 24) / TABS.length;
            for (int i = 0; i < TABS.length; i++) {
                int tx = px + 12 + i * tw;
                int ty = py + 22;
                if (mouseX >= tx && mouseX < tx + tw - 2 && mouseY >= ty && mouseY < ty + 16) {
                    tab = i;
                    buildRows();
                    return true;
                }
            }
            for (Row r : rows) {
                if (mouseX < px || mouseX >= px + PW || mouseY < r.y || mouseY >= r.y + r.h) continue;
                switch (r.kind) {
                    case K_TOGGLE:
                        r.toggle.set().accept(!r.toggle.get().get());
                        return true;
                    case K_THEME:
                        c().theme = (c().theme + 1) % Effects.THEME_NAMES.length;
                        Effects.applyTheme(c().theme);
                        return true;
                    case K_CYCLE:
                        r.click.run();
                        return true;
                    case K_BUTTON:
                        Config.save();
                        if (this.client != null) this.client.setScreen(new HudEditorScreen(this));
                        return true;
                    case K_SLIDER:
                        dragging = r;
                        updateSlider(r, mouseX);
                        return true;
                    default:
                        break;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (dragging != null) {
            updateSlider(dragging, mouseX);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = null;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void updateSlider(Row r, double mouseX) {
        Slider s = r.slider;
        double f = (mouseX - (px + 12)) / (PW - 24);
        f = Math.max(0.0, Math.min(1.0, f));
        float v = s.min() + (float) f * (s.max() - s.min());
        v = Math.round(v / s.step()) * s.step();
        v = Math.max(s.min(), Math.min(s.max(), v));
        s.set().accept(v);
    }

    @Override
    public void close() {
        Config.save();
        if (this.client != null) this.client.setScreen(parent);
    }
}
