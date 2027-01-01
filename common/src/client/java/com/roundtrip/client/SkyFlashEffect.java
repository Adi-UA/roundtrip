package com.roundtrip.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Brief upper-sky radiance veil triggered on the client for active weapon abilities (golden pulse
 * for Aether Disc Solar Burst, aqua veil for Tideglass Disc Tidal Vortex, emerald shimmer for Jade
 * Chakram Blink). Renders cleanly on both vanilla and Iris/Sodium shaders with zero mixins.
 */
public final class SkyFlashEffect {
  private static final int GOLD_RGB = 0xFFD97A;
  private static final int AQUA_RGB = 0x7CE6E0;
  private static final int JADE_RGB = 0x8BD99F;

  private static int ticksRemaining = 0;
  private static int totalDuration = 14;
  private static float maxTopAlpha = 0.34F;
  private static int activeRgb = GOLD_RGB;

  private SkyFlashEffect() {}

  public static void triggerGold() {
    start(GOLD_RGB, 14, 0.34F);
  }

  public static void triggerAqua() {
    start(AQUA_RGB, 12, 0.28F);
  }

  public static void triggerJade() {
    start(JADE_RGB, 10, 0.24F);
  }

  private static void start(final int rgb, final int durationTicks, final float alpha) {
    activeRgb = rgb;
    totalDuration = durationTicks;
    maxTopAlpha = alpha;
    ticksRemaining = durationTicks;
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
    final float t = remaining / totalDuration;
    // Smooth quadratic ease-out so the radiance veil washes in crisply and fades gently.
    final float alpha = t * t * maxTopAlpha;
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
