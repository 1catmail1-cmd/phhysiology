package com.physiology.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks synced intercom panel moisture on the client and renders
 * wet amber/yellow splashes, running drips, and short-circuit flicker
 * directly on top of the IntercomScreen GUI.
 */
public class IntercomSplashOverlay {
    private static final Map<BlockPos, Float> CLIENT_MOISTURE = new ConcurrentHashMap<>();
    private static BlockPos lastInteractedPanel = null;

    public static void setMoisture(BlockPos pos, float moisture) {
        if (moisture <= 0.0f) {
            CLIENT_MOISTURE.remove(pos);
        } else {
            CLIENT_MOISTURE.put(pos.immutable(), moisture);
        }
        lastInteractedPanel = pos.immutable();
    }

    public static float getMoisture(BlockPos pos) {
        return CLIENT_MOISTURE.getOrDefault(pos, 0.0f);
    }

    public static float getActiveMoisture() {
        if (lastInteractedPanel == null) return 0.0f;
        return getMoisture(lastInteractedPanel);
    }

    /**
     * Draws procedural splashed droplets, drips, and screen glitch over an intercom GUI area.
     */
    public static void renderSplashes(GuiGraphics g, int x, int y, int w, int h, float moisture, long gameTime) {
        if (moisture <= 1.0f) return;

        float intensity = Math.min(1.0f, moisture / 100.0f);
        // Deterministic positions so splashes don't teleport every frame
        Random rng = new Random(0x501A54L);

        // 1. Subtle wet yellow-amber film over the panel
        int filmAlpha = Math.round(28 + 65 * intensity);
        int filmColor = (filmAlpha << 24) | 0xD8B428;
        g.fill(x, y, x + w, y + h, filmColor);

        // 2. Splash blotches & droplets (scale count with moisture)
        int dropCount = Math.round(6 + 22 * intensity);
        for (int i = 0; i < dropCount; i++) {
            int dx = x + 6 + rng.nextInt(Math.max(1, w - 12));
            int dy = y + 6 + rng.nextInt(Math.max(1, h - 18));
            int r = 2 + rng.nextInt(4);
            int alpha = Math.min(220, Math.round((85 + rng.nextInt(70)) * intensity));
            int col = (alpha << 24) | (rng.nextBoolean() ? 0xE5C120 : 0xC9A018);

            // Round-ish pixel splash blob
            g.fill(dx - r, dy - r + 1, dx + r, dy + r - 1, col);
            g.fill(dx - r + 1, dy - r, dx + r - 1, dy + r, col);

            // Small specular highlight dot on larger drops
            if (r >= 3) {
                int hl = (Math.min(190, alpha) << 24) | 0xFFF3A8;
                g.fill(dx - r + 1, dy - r + 1, dx - r + 2, dy - r + 2, hl);
            }
        }

        // 3. Running vertical drips when wet enough (>= 35%)
        if (moisture >= 35.0f) {
            int dripCount = Math.round(2 + 6 * ((moisture - 35.0f) / 65.0f));
            for (int i = 0; i < dripCount; i++) {
                int dripX = x + 8 + rng.nextInt(Math.max(1, w - 16));
                int baseY = y + 4 + rng.nextInt(Math.max(1, h / 2));
                int maxLen = 10 + rng.nextInt(Math.max(1, h / 2));
                int anim = (int) ((gameTime * (1 + (i % 2)) + i * 7) % maxLen);
                int curY = Math.min(y + h - 4, baseY + anim);
                int dripAlpha = Math.round(115 * intensity);
                int dripCol = (dripAlpha << 24) | 0xD9B21B;

                g.fill(dripX, baseY, dripX + 2, curY, dripCol);
                g.fill(dripX - 1, curY - 2, dripX + 3, curY + 1, (Math.min(200, dripAlpha + 40) << 24) | 0xE5C120);
            }
        }

        // 4. Short-circuit flicker / glitch lines (>= 75%)
        if (moisture >= 75.0f) {
            Random flick = new Random(gameTime / 2L);
            if (flick.nextFloat() < (moisture >= 100.0f ? 0.65f : 0.30f)) {
                int lineY = y + flick.nextInt(Math.max(1, h));
                int lineH = 1 + flick.nextInt(3);
                int lineCol = (moisture >= 100.0f && flick.nextBoolean()) ? 0x99FFFFFF : 0x77111111;
                g.fill(x, lineY, x + w, Math.min(y + h, lineY + lineH), lineCol);
            }
        }
    }
}
