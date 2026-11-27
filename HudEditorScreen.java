package com.myvisuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Edytor pozycji: przeciagnij element myszka. R = reset, Esc = zapisz i wyjdz. */
public class HudEditorScreen extends Screen {
    private final Screen parent;
    private Hud.Elem dragging = null;
    private float offX, offY;

    public HudEditorScreen(Screen parent) {
        super(Text.literal("Edytor HUD"));
        this.parent = parent;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        for (Hud.Elem e : Hud.Elem.values()) {
            int[] r = Hud.rect(e, this.client, this.width, this.height);
            Hud.draw(e, ctx, this.client, r[0], r[1], r[2], r[3], true);
            boolean active = e == dragging;
            int col = Effects.argb(active ? Effects.PURPLE_LIGHT : Effects.PURPLE, Hud.enabled(e) ? 1f : 0.35f);
            ctx.drawBorder(r[0] - 2, r[1] - 2, r[2] + 4, r[3] + 4, col);
            ctx.drawTextWithShadow(this.textRenderer, e.label, r[0] - 2, r[1] - 12, col);
        }
        String hint = "Przeciagnij elementy myszka   |   R: reset pozycji   |   Esc: zapisz i wroc";
        ctx.drawTextWithShadow(this.textRenderer, hint,
                (this.width - this.textRenderer.getWidth(hint)) / 2, this.height - 16,
                Effects.argb(Effects.PURPLE_LIGHT, 1f));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            Hud.Elem[] all = Hud.Elem.values();
            for (int i = all.length - 1; i >= 0; i--) {
                int[] r = Hud.rect(all[i], this.client, this.width, this.height);
                if (mouseX >= r[0] - 2 && mouseX < r[0] + r[2] + 2 && mouseY >= r[1] - 2 && mouseY < r[1] + r[3] + 2) {
                    dragging = all[i];
                    Config.Pos p = Hud.pos(all[i]);
                    offX = (float) (mouseX - p.x * this.width);
                    offY = (float) (mouseY - p.y * this.height);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (dragging != null) {
            Config.Pos p = Hud.pos(dragging);
            p.x = clamp01((float) ((mouseX - offX) / this.width));
            p.y = clamp01((float) ((mouseY - offY) / this.height));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = null;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_R) {
            Config.get().resetPositions();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    @Override
    public void close() {
        Config.save();
        if (this.client != null) this.client.setScreen(parent);
    }
}
