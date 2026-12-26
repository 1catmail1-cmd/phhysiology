package com.physiology.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.physiology.network.IntercomMoistureSyncPayload;
import com.physiology.network.NeedsSyncPayload;
import com.physiology.network.PeeStatePayload;
import com.physiology.network.PoopActionPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public class PhysiologyClient implements ClientModInitializer {
    public static KeyMapping PEE_KEY;
    public static KeyMapping POOP_KEY;

    private static float clientBladder = 0.0f;
    private static float clientBowel = 0.0f;
    private static boolean clientPeeing = false;
    private static boolean lastHoldState = false;

    @Override
    public void onInitializeClient() {
        PEE_KEY = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.physiology.pee",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_V,
                "key.categories.physiology"
        ));
        POOP_KEY = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.physiology.poop",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_B,
                "key.categories.physiology"
        ));

        ClientPlayNetworking.registerGlobalReceiver(IntercomMoistureSyncPayload.TYPE, (payload, context) -> {
            context.client().execute(() -> IntercomSplashOverlay.setMoisture(payload.pos(), payload.moisture()));
        });

        ClientPlayNetworking.registerGlobalReceiver(NeedsSyncPayload.TYPE, (payload, context) -> {
            context.client().execute(() -> {
                clientBladder = payload.bladder();
                clientBowel = payload.bowel();
                clientPeeing = payload.peeing();
            });
        });

        // Hold V to pee; tap B to poop outside
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;
            boolean holding = PEE_KEY.isDown();
            if (holding != lastHoldState) {
                lastHoldState = holding;
                ClientPlayNetworking.send(new PeeStatePayload(holding));
            }
            while (POOP_KEY.consumeClick()) {
                ClientPlayNetworking.send(PoopActionPayload.INSTANCE);
            }
        });

        // Draw 2 bars right above the hunger bar (right side of hotbar)
        HudRenderCallback.EVENT.register((graphics, deltaTracker) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.options.hideGui || mc.player.isCreative() || mc.player.isSpectator()) return;

            int sw = graphics.guiWidth();
            int sh = graphics.guiHeight();
            int barW = 81;
            int barH = 4;
            int x = sw / 2 + 10; // aligned with hunger bar
            int yBladder = sh - 49;
            int yBowel = sh - 55;

            drawBar(graphics, x, yBladder, barW, barH, clientBladder / 100.0f, 0xFFE5C120); // yellow
            drawBar(graphics, x, yBowel, barW, barH, clientBowel / 100.0f, 0xFF7B4A21);     // brown
        });
    }

    private static void drawBar(net.minecraft.client.gui.GuiGraphics g, int x, int y, int w, int h, float pct, int color) {
        pct = Math.max(0.0f, Math.min(1.0f, pct));
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xAA000000);
        int fillW = Math.round(w * pct);
        if (fillW > 0) {
            g.fill(x, y, x + fillW, y + h, color);
        }
    }
}
