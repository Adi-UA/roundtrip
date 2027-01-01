package com.roundtrip.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Brief upper-sky radiance veil triggered on the client for active weapon abilities (golden pulse
 * for Aether Disc Solar Burst, jade shimmer for Jade Chakram Blink). Renders cleanly on both
 * vanilla and Iris/Sodium shaders with zero mixins.
 */
public final class SkyFlashEffect {
  private static final int DURATION_TICKS = 14;
  private static final float MAX_TOP_ALPHA = 0.34F;
  private static final int GOLD_RGB = 0xFFD97A;
  private static final int JADE_RGB = 0x8BD99F;

  private static int ticksRemaining = 0;
  private static int activeRgb = GOLD_RGB;

  private SkyFlashEffect() {}

  public static void trigger() {
    activeRgb = GOLD_RGB;
    ticksRemaining = DURATION_TICKS;
  }

  public static void triggerJade() {
    activeRgb = JADE_RGB;
    ticksRemaining = 10;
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
    // Smooth quadratic ease-out so the radiance veil washes in crisply and fades gently.
    final float alpha = t * t * MAX_TOP_ALPHA;
    final int topAlphaByte = Math.clamp((int) (alpha * 255.0F), 0, 255);
    if (topAlphaByte == 0) {
      return;
    }
    final int topArgb = (topAlphaByte << 24) | activeRgb;
    final int bottomArgb = activeRgb; // alpha = 0
    final int width = graphics.guiWidth();
    final int skyHeight = (int) (graphics.guiHeight() * 0.65F);
    graphics.fillGradient(0, 0, width, skyHeight, topArgb, bottomArgb);
  }
}
