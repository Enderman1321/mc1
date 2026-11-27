package com.myvisuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MyVisualsClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("myvisuals");

    private static KeyBinding openMenu;
    private static KeyBinding zoomKey;
    private static Integer prevFov = null;

    @Override
    public void onInitializeClient() {
        Config.load();
        DeathBanner.register();

        openMenu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.myvisuals.open_menu", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT, "key.categories.myvisuals"));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.myvisuals.zoom", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_C, "key.categories.myvisuals"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenu.wasPressed()) {
                client.setScreen(new MyVisualsScreen(client.currentScreen));
            }
            handleZoom(client);
            Effects.tick(client);
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient && entity instanceof LivingEntity living) {
                Effects.onAttack(living);
            }
            return ActionResult.PASS;
        });

        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.options.hudHidden) return;
            Effects.render(context, mc);
        });

        LOGGER.info("MyVisuals zaladowany");
    }

    /** Zoom: po przytrzymaniu klawisza ustawia FOV z configu, po puszczeniu przywraca. */
    private static void handleZoom(MinecraftClient mc) {
        if (mc.currentScreen == null && zoomKey.isPressed()) {
            if (prevFov == null) prevFov = mc.options.getFov().getValue();
            mc.options.getFov().setValue(Math.round(Config.get().zoomFov));
        } else if (prevFov != null) {
            mc.options.getFov().setValue(prevFov);
            prevFov = null;
        }
    }
}
