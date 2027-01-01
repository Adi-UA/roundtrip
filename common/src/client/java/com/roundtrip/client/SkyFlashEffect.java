package com.roundtrip.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Grand two-layer sky radiance pulse triggered on the client for active weapon abilities (golden
 * solar sky for Aether Disc, deep aqua sky for Tideglass Disc, emerald sky flash for Jade Chakram).
 * Swells in rapidly over 3 ticks and washes gently across the whole sky, staying 100% compatible
 * with vanilla and Iris/Sodium shaders with zero mixins.
 */
public final class SkyFlashEffect {
  private static final int GOLD_CROWN_RGB = 0xFFE58A;
  private static final int GOLD_HORIZON_RGB = 0xF5B841;
  private static final int AQUA_CROWN_RGB = 0x99F5F0;
  private static final int AQUA_HORIZON_RGB = 0x35B8C4;
  private static final int JADE_CROWN_RGB = 0xA8F5BE;
  private static final int JADE_HORIZON_RGB = 0x3BA66B;
  private static final float SWELL_IN_TICKS = 3.0F;

  private static int ageTicks = 0;
  private static int totalDuration = 0;
  private static float maxCrownAlpha = 0.0F;
  private static float maxHorizonAlpha = 0.0F;
  private static int crownRgb = GOLD_CROWN_RGB;
  private static int horizonRgb = GOLD_HORIZON_RGB;

  private SkyFlashEffect() {}

  public static void triggerGold() {
    start(GOLD_CROWN_RGB, GOLD_HORIZON_RGB, 26, 0.56F, 0.24F);
  }

  public static void triggerAqua() {
    start(AQUA_CROWN_RGB, AQUA_HORIZON_RGB, 22, 0.46F, 0.20F);
  }

  public static void triggerJade() {
    start(JADE_CROWN_RGB, JADE_HORIZON_RGB, 16, 0.38F, 0.16F);
  }

  private static void start(
      final int topColor,
      final int midColor,
      final int durationTicks,
      final float crownAlpha,
      final float horizonAlpha) {
    crownRgb = topColor;
    horizonRgb = midColor;
    totalDuration = durationTicks;
    maxCrownAlpha = crownAlpha;
    maxHorizonAlpha = horizonAlpha;
    ageTicks = 1;
  }

  public static void tick() {
    if (ageTicks > 0) {
      ageTicks++;
      if (ageTicks > totalDuration) {
        ageTicks = 0;
      }
    }
  }

  public static void render(final GuiGraphicsExtractor graphics, final float partialTick) {
    if (ageTicks <= 0 || totalDuration <= 0) {
      return;
    }
    final float elapsed = (ageTicks - 1) + partialTick;
    if (elapsed >= totalDuration) {
      return;
    }

    // Crisp 3-tick swell-in to peak radiance, then smooth quadratic fade across the sky.
    final float intensity;
    if (elapsed < SWELL_IN_TICKS) {
      final float inT = elapsed / SWELL_IN_TICKS;
      intensity = inT * inT;
    } else {
      final float outT =
          (elapsed - SWELL_IN_TICKS) / Math.max(1.0F, totalDuration - SWELL_IN_TICKS);
      intensity = (1.0F - outT) * (1.0F - outT);
    }

    final int crownAlpha = Math.clamp((int) (intensity * maxCrownAlpha * 255.0F), 0, 255);
    final int horizonAlpha = Math.clamp((int) (intensity * maxHorizonAlpha * 255.0F), 0, 255);
    if (crownAlpha == 0 && horizonAlpha == 0) {
      return;
    }

    final int width = graphics.guiWidth();
    final int height = graphics.guiHeight();
    final int crownHeight = (int) (height * 0.48F);

    // Layer 1: bright celestial crown wash across the upper sky.
    graphics.fillGradient(0, 0, width, crownHeight, (crownAlpha << 24) | crownRgb, crownRgb);
    // Layer 2: full-atmosphere horizon tint sweeping gently across the entire viewport.
    graphics.fillGradient(0, 0, width, height, (horizonAlpha << 24) | horizonRgb, horizonRgb);
  }
}
