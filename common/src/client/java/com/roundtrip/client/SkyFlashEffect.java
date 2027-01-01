package com.roundtrip.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Brief golden upper-sky radiance veil triggered on the client when the Aether Disc Solar Burst
 * fires. Renders cleanly on both vanilla and Iris/Sodium shaders with zero mixins.
 */
public final class SkyFlashEffect {
  private static final int DURATION_TICKS = 14;
  private static final float MAX_TOP_ALPHA = 0.34F;
  private static final int GOLD_RGB = 0xFFD97A;

  private static int ticksRemaining = 0;

  private SkyFlashEffect() {}

  public static void trigger() {
    ticksRemaining = DURATION_TICKS;
  }

  public static void tick() {
    if (ticksRemaining > 0) {
      ticksRemaining--;
    }
  }

  public static void render(final GuiGraphicsExtractor graphics, final float partialTick) {
    if (ticksRemaining <= 0) {
      return;
    }
    final float remaining = Math.max(0.0F, ticksRemaining - partialTick);
    final float t = remaining / DURATION_TICKS;
    // Smooth quadratic ease-out so the golden sky washes in crisply and fades gently.
    final float alpha = t * t * MAX_TOP_ALPHA;
    final int topAlphaByte = Math.clamp((int) (alpha * 255.0F), 0, 255);
    if (topAlphaByte == 0) {
      return;
    }
    final int topArgb = (topAlphaByte << 24) | GOLD_RGB;
    final int bottomArgb = GOLD_RGB; // alpha = 0
    final int width = graphics.guiWidth();
    final int skyHeight = (int) (graphics.guiHeight() * 0.65F);
    graphics.fillGradient(0, 0, width, skyHeight, topArgb, bottomArgb);
  }
}
