package com.roundtrip.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.roundtrip.Roundtrip;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Matrix4f;

/**
 * Renders distinct, organic 3D world-space burst visuals following three-beat VFX pacing
 * (Anticipation -> Incandescent Climax -> Color-Cooling Dissipation) and strict value hierarchy
 * (high-contrast primary rings leading softer secondary nebula mist):
 *
 * <ul>
 *   <li><b>Aether Disc (Solar Burst):</b> Crisp inward compression wind-up, incandescent core flash
 *       at climax, horizontal spiraling golden rings cooling from white-gold to amber to twilight
 *       violet, framed by a restrained multi-tone feathered nebula canopy.
 *   <li><b>Tideglass Disc (Tidal Vortex):</b> Distinct vertical spinning ocean-maelstrom funnel
 *       tightening inward, cooling from sea-foam white to aquamarine to deep abyssal sapphire.
 * </ul>
 */
public final class BurstVfxRenderer {
  private static final Identifier NEBULA_TEXTURE = Roundtrip.id("textures/misc/vfx_nebula.png");
  private static final Identifier RING_ARC_TEXTURE = Roundtrip.id("textures/misc/vfx_ring_arc.png");
  private static final RenderType NEBULA_RENDER_TYPE =
      RenderTypes.entityTranslucentEmissive(NEBULA_TEXTURE);
  private static final RenderType RING_RENDER_TYPE =
      RenderTypes.entityTranslucentEmissive(RING_ARC_TEXTURE);

  public static final float MAX_VFX_DURATION_TICKS = 26.0F;
  private static final float ANTICIPATION_TICKS = 2.5F;
  private static final float CLIMAX_FLASH_TICKS = 3.5F;
  private static final float AETHER_HOLD_END = 10.5F;
  private static final float TIDE_HOLD_END = 8.5F;
  private static final float SHRINK_DURATION = 5.0F;
  private static final int RING_SEGMENTS = 48;

  // Aether Disc color-cooling ramp: incandescent peak -> sunlit gold -> warm coral -> cool twilight
  private static final int SOLAR_INCANDESCENT = 0xFFFDF2;
  private static final int SOLAR_GOLD = 0xFFBE4F;
  private static final int SOLAR_CORAL = 0xFF7D4A;
  private static final int COSMIC_INDIGO = 0x5B7FFF;
  private static final int COSMIC_VIOLET = 0x8F63E6;

  // Tideglass Disc color-cooling ramp: sea-foam flash -> luminous aqua -> deep abyssal sapphire
  private static final int TIDE_FLASH = 0xF2FFFE;
  private static final int TIDE_AQUA = 0x4CE6DC;
  private static final int TIDE_SAPPHIRE = 0x1E6DA8;

  private BurstVfxRenderer() {}

  /**
   * Animates the disc scale: brief anticipation squash, dramatic swell during the mid-air hold, and
   * smooth shrink back to normal size before returning to the player's hand.
   */
  public static float computeDynamicBladeScale(
      final BoomerangVisualProfile profile, final boolean expanded, final float burstAge) {
    if (!expanded) {
      return profile.renderScale();
    }
    final boolean isAether = profile.hasAfterimage();
    final float peakMult = isAether ? 3.10F : 2.35F;
    final float holdEnd = isAether ? AETHER_HOLD_END : TIDE_HOLD_END;

    if (burstAge < ANTICIPATION_TICKS) {
      final float windup = burstAge / ANTICIPATION_TICKS;
      return profile.renderScale() * (1.0F - 0.22F * (float) Math.sin(windup * Math.PI));
    }
    if (burstAge <= holdEnd) {
      final float expandT = Math.clamp((burstAge - ANTICIPATION_TICKS) / 4.0F, 0.0F, 1.0F);
      final float inv = 1.0F - expandT;
      final float eased = 1.0F - inv * inv * inv * inv;
      return profile.renderScale() * (1.0F + (peakMult - 1.0F) * eased);
    }
    final float shrinkT = Math.clamp((burstAge - holdEnd) / SHRINK_DURATION, 0.0F, 1.0F);
    final float eased = shrinkT * shrinkT;
    return profile.renderScale() * (peakMult - (peakMult - 1.0F) * eased);
  }

  public static void submitBurst(
      final PoseStack poseStack,
      final SubmitNodeCollector collector,
      final boolean isAetherSolar,
      final float burstAge,
      final double bladeYOffset) {
    if (burstAge <= 0.0F || burstAge >= MAX_VFX_DURATION_TICKS) {
      return;
    }
    if (isAetherSolar) {
      submitAetherSolarBurst(poseStack, collector, burstAge, bladeYOffset);
    } else {
      submitTideglassMaelstrom(poseStack, collector, burstAge, bladeYOffset);
    }
  }

  private static void submitAetherSolarBurst(
      final PoseStack poseStack,
      final SubmitNodeCollector collector,
      final float burstAge,
      final double bladeYOffset) {
    // Beat 1 — Anticipation: tight inward compression ring signaling imminent detonation.
    if (burstAge < ANTICIPATION_TICKS) {
      final float t = burstAge / ANTICIPATION_TICKS;
      final float radius = 2.6F * (1.0F - t * t) + 0.30F;
      final int alpha = Math.clamp((int) (t * 235.0F), 0, 255);
      submitCalligraphicRing(
          poseStack,
          collector,
          0.0,
          bladeYOffset,
          0.0,
          radius,
          0.18F,
          0.0F,
          burstAge * 30.0F,
          4,
          0.05F,
          SOLAR_INCANDESCENT,
          alpha);
      return;
    }

    final float age = burstAge - ANTICIPATION_TICKS;
    final float totalLife = MAX_VFX_DURATION_TICKS - ANTICIPATION_TICKS;
    final float lifeProgress = Math.clamp(age / totalLife, 0.0F, 1.0F);
    final float envelope = fastInSlowOut(age, 2.0F, totalLife);
    if (envelope < 0.015F) {
      return;
    }

    // Beat 2 — Climax Core Flash: brief incandescent burst at detonation frame (0..3.5 ticks).
    if (age < CLIMAX_FLASH_TICKS) {
      final float flashT = age / CLIMAX_FLASH_TICKS;
      final float flashInv = 1.0F - flashT;
      final float flashSize = 3.2F + flashT * 5.2F;
      final int flashAlpha = Math.clamp((int) (flashInv * flashInv * 220.0F), 0, 255);
      submitNebulaSheet(
          poseStack,
          collector,
          0.0,
          bladeYOffset + 0.4,
          0.0,
          flashSize,
          90.0F,
          age * 14.0F,
          SOLAR_INCANDESCENT,
          flashAlpha);
      submitNebulaSheet(
          poseStack,
          collector,
          0.0,
          bladeYOffset + 0.4,
          0.0,
          flashSize * 0.85F,
          0.0F,
          age * 18.0F,
          SOLAR_INCANDESCENT,
          flashAlpha);
    }

    // Fast quartic pop outward, then graceful deceleration ("fast in, slow out").
    final float expandT = Math.min(1.0F, age / 12.0F);
    final float invExpand = 1.0F - expandT;
    final float fastPop = 1.0F - invExpand * invExpand * invExpand * invExpand;

    // Color-cooling curve: peak white-gold -> sunlit gold -> warm coral -> cool twilight violet.
    final int primaryColor =
        lifeProgress < 0.25F
            ? lerpRgb(SOLAR_INCANDESCENT, SOLAR_GOLD, lifeProgress / 0.25F)
            : lerpRgb(SOLAR_GOLD, SOLAR_CORAL, (lifeProgress - 0.25F) / 0.75F);
    final int secondaryColor =
        lifeProgress < 0.45F
            ? lerpRgb(SOLAR_GOLD, SOLAR_CORAL, lifeProgress / 0.45F)
            : lerpRgb(SOLAR_CORAL, COSMIC_VIOLET, (lifeProgress - 0.45F) / 0.55F);

    // Primary Leader Shapes (highest brightness & crispest silhouette): 3 spiraling rings.
    final int primaryAlpha = Math.clamp((int) (envelope * 245.0F), 0, 255);
    submitCalligraphicRing(
        poseStack,
        collector,
        0.0,
        bladeYOffset + 0.15,
        0.0,
        1.2F + fastPop * 7.2F,
        0.24F * (0.55F + 0.45F * (1.0F - lifeProgress)),
        4.0F,
        age * 12.0F,
        3,
        0.07F,
        primaryColor,
        primaryAlpha);
    submitCalligraphicRing(
        poseStack,
        collector,
        0.45 * fastPop,
        bladeYOffset + 0.55,
        -0.35 * fastPop,
        1.0F + fastPop * 5.4F,
        0.19F,
        -10.0F,
        -age * 16.0F + 40.0F,
        4,
        0.08F,
        secondaryColor,
        (int) (primaryAlpha * 0.82F));
    submitCalligraphicRing(
        poseStack,
        collector,
        -0.40 * fastPop,
        bladeYOffset + 1.05,
        0.40 * fastPop,
        0.85F + fastPop * 3.9F,
        0.15F,
        15.0F,
        age * 20.0F + 110.0F,
        5,
        0.06F,
        COSMIC_VIOLET,
        (int) (primaryAlpha * 0.65F));

    // Secondary Atmospheric Mist (deliberately lower value/opacity so rings stay the crisp leader).
    final float nebulaSpread = 0.52F + 0.48F * fastPop;
    final int innerMistRgb = lerpRgb(SOLAR_GOLD, SOLAR_CORAL, lifeProgress);
    final int outerMistRgb = lerpRgb(COSMIC_INDIGO, COSMIC_VIOLET, lifeProgress);
    submitNebulaSheet(
        poseStack,
        collector,
        0.0,
        bladeYOffset + 1.4 + age * 0.05,
        0.0,
        14.0F * nebulaSpread,
        74.0F,
        age * 1.9F,
        innerMistRgb,
        Math.clamp((int) (envelope * 115.0F), 0, 255));
    submitNebulaSheet(
        poseStack,
        collector,
        2.4 * nebulaSpread,
        bladeYOffset + 3.0 + age * 0.07,
        -1.8 * nebulaSpread,
        19.5F * nebulaSpread,
        82.0F,
        -age * 1.4F + 55.0F,
        outerMistRgb,
        Math.clamp((int) (envelope * 95.0F), 0, 255));
    submitNebulaSheet(
        poseStack,
        collector,
        -2.6 * nebulaSpread,
        bladeYOffset + 4.6 + age * 0.09,
        2.2 * nebulaSpread,
        23.0F * nebulaSpread,
        78.0F,
        age * 1.1F + 140.0F,
        COSMIC_VIOLET,
        Math.clamp((int) (envelope * 85.0F), 0, 255));
  }

  private static void submitTideglassMaelstrom(
      final PoseStack poseStack,
      final SubmitNodeCollector collector,
      final float burstAge,
      final double bladeYOffset) {
    final float totalLife = 24.0F;
    final float lifeProgress = Math.clamp(burstAge / totalLife, 0.0F, 1.0F);
    final float envelope = fastInSlowOut(burstAge, 2.0F, totalLife);
    if (envelope < 0.015F) {
      return;
    }

    // Brief climax sea-foam flash at the eye of the whirlpool.
    if (burstAge < CLIMAX_FLASH_TICKS) {
      final float inv = 1.0F - burstAge / CLIMAX_FLASH_TICKS;
      submitNebulaSheet(
          poseStack,
          collector,
          0.0,
          bladeYOffset + 0.5,
          0.0,
          4.2F,
          90.0F,
          -burstAge * 16.0F,
          TIDE_FLASH,
          Math.clamp((int) (inv * inv * 195.0F), 0, 255));
    }

    final float pullT = Math.min(1.0F, burstAge / 11.0F);
    final float invPull = 1.0F - pullT;
    final float inward = 1.0F - invPull * invPull * invPull;
    final int ringAlpha = Math.clamp((int) (envelope * 235.0F), 0, 255);

    // Color-cooling curve: sea-foam flash -> luminous aqua -> deep abyssal sapphire.
    final int coreRingColor =
        lifeProgress < 0.30F
            ? lerpRgb(TIDE_FLASH, TIDE_AQUA, lifeProgress / 0.30F)
            : lerpRgb(TIDE_AQUA, TIDE_SAPPHIRE, (lifeProgress - 0.30F) / 0.70F);

    final float[] heights = {-0.2F, 1.3F, 3.1F, 5.2F};
    final float[] startRadii = {3.2F, 4.8F, 6.2F, 7.2F};
    final float[] endRadii = {1.0F, 1.6F, 2.4F, 3.4F};

    for (int i = 0; i < heights.length; i++) {
      final float radius = startRadii[i] + (endRadii[i] - startRadii[i]) * inward;
      final float spin = -burstAge * (24.0F - i * 3.0F) + i * 65.0F;
      final int tierColor =
          i == 0
              ? coreRingColor
              : lerpRgb(TIDE_AQUA, TIDE_SAPPHIRE, Math.min(1.0F, lifeProgress + i * 0.2F));
      submitCalligraphicRing(
          poseStack,
          collector,
          0.0,
          bladeYOffset + heights[i],
          0.0,
          radius,
          0.22F + i * 0.03F,
          (i % 2 == 0) ? 5.0F : -6.0F,
          spin,
          5,
          0.09F,
          tierColor,
          (int) (ringAlpha * (1.0F - i * 0.14F)));
    }

    // Secondary ocean cyclone mist (lower opacity so the spinning funnel rings lead cleanly).
    final float mistSize = 8.6F - inward * 2.4F;
    final int mistAlpha = Math.clamp((int) (envelope * 105.0F), 0, 255);
    final int mistColor = lerpRgb(TIDE_AQUA, TIDE_SAPPHIRE, lifeProgress);
    for (int i = 0; i < 3; i++) {
      submitNebulaSheet(
          poseStack,
          collector,
          0.0,
          bladeYOffset + 2.6,
          0.0,
          mistSize,
          10.0F,
          -burstAge * 5.5F + i * 60.0F,
          mistColor,
          mistAlpha);
    }
  }

  private static void submitNebulaSheet(
      final PoseStack poseStack,
      final SubmitNodeCollector collector,
      final double ox,
      final double oy,
      final double oz,
      final float size,
      final float tiltX,
      final float yawY,
      final int rgb,
      final int alpha) {
    if (alpha <= 2) {
      return;
    }
    final float half = size * 0.5F;
    poseStack.pushPose();
    poseStack.translate(ox, oy, oz);
    poseStack.rotateDegrees(Axis.YP, yawY);
    poseStack.rotateDegrees(Axis.XP, tiltX);
    collector.submitCustomGeometry(
        poseStack,
        NEBULA_RENDER_TYPE,
        (pose, buffer) -> {
          final Matrix4f matrix = pose.pose();
          emitVertex(buffer, matrix, pose, -half, -half, 0.0F, rgb, alpha, 0.0F, 0.0F);
          emitVertex(buffer, matrix, pose, -half, half, 0.0F, rgb, alpha, 0.0F, 1.0F);
          emitVertex(buffer, matrix, pose, half, half, 0.0F, rgb, alpha, 1.0F, 1.0F);
          emitVertex(buffer, matrix, pose, half, -half, 0.0F, rgb, alpha, 1.0F, 0.0F);
        });
    poseStack.popPose();
  }

  private static void submitCalligraphicRing(
      final PoseStack poseStack,
      final SubmitNodeCollector collector,
      final double ox,
      final double oy,
      final double oz,
      final float baseRadius,
      final float halfHeight,
      final float tiltDegrees,
      final float spinDegrees,
      final int harmonicLobes,
      final float rippleFactor,
      final int rgb,
      final int alpha) {
    if (alpha <= 2) {
      return;
    }
    poseStack.pushPose();
    poseStack.translate(ox, oy, oz);
    poseStack.rotateDegrees(Axis.XP, tiltDegrees);
    poseStack.rotateDegrees(Axis.YP, spinDegrees);
    collector.submitCustomGeometry(
        poseStack,
        RING_RENDER_TYPE,
        (pose, buffer) -> {
          final Matrix4f matrix = pose.pose();
          for (int i = 0; i < RING_SEGMENTS; i++) {
            final double a0 = (Math.PI * 2.0 * i) / RING_SEGMENTS;
            final double a1 = (Math.PI * 2.0 * (i + 1)) / RING_SEGMENTS;
            final float r0 =
                baseRadius * (1.0F + rippleFactor * (float) Math.sin(a0 * harmonicLobes));
            final float r1 =
                baseRadius * (1.0F + rippleFactor * (float) Math.sin(a1 * harmonicLobes));
            final float yWave0 = halfHeight * 0.40F * (float) Math.cos(a0 * harmonicLobes);
            final float yWave1 = halfHeight * 0.40F * (float) Math.cos(a1 * harmonicLobes);
            final float x0 = (float) (Math.cos(a0) * r0);
            final float z0 = (float) (Math.sin(a0) * r0);
            final float x1 = (float) (Math.cos(a1) * r1);
            final float z1 = (float) (Math.sin(a1) * r1);
            final float u0 = (float) i / RING_SEGMENTS;
            final float u1 = (float) (i + 1) / RING_SEGMENTS;

            emitVertex(buffer, matrix, pose, x0, yWave0 - halfHeight, z0, rgb, alpha, u0, 0.0F);
            emitVertex(buffer, matrix, pose, x0, yWave0 + halfHeight, z0, rgb, alpha, u0, 1.0F);
            emitVertex(buffer, matrix, pose, x1, yWave1 + halfHeight, z1, rgb, alpha, u1, 1.0F);
            emitVertex(buffer, matrix, pose, x1, yWave1 - halfHeight, z1, rgb, alpha, u1, 0.0F);
          }
        });
    poseStack.popPose();
  }

  private static float fastInSlowOut(
      final float age, final float riseTicks, final float totalLife) {
    if (age <= 0.0F || age >= totalLife) {
      return 0.0F;
    }
    if (age < riseTicks) {
      return age / riseTicks;
    }
    final float outT = (age - riseTicks) / Math.max(1.0F, totalLife - riseTicks);
    return (1.0F - outT) * (1.0F - outT);
  }

  private static int lerpRgb(final int c0, final int c1, final float t) {
    final float cl = Math.clamp(t, 0.0F, 1.0F);
    final int r = (int) (((c0 >> 16) & 0xFF) + (((c1 >> 16) & 0xFF) - ((c0 >> 16) & 0xFF)) * cl);
    final int g = (int) (((c0 >> 8) & 0xFF) + (((c1 >> 8) & 0xFF) - ((c0 >> 8) & 0xFF)) * cl);
    final int b = (int) ((c0 & 0xFF) + ((c1 & 0xFF) - (c0 & 0xFF)) * cl);
    return (r << 16) | (g << 8) | b;
  }

  private static void emitVertex(
      final VertexConsumer buffer,
      final Matrix4f matrix,
      final PoseStack.Pose pose,
      final float x,
      final float y,
      final float z,
      final int rgb,
      final int alpha,
      final float u,
      final float v) {
    buffer
        .addVertex(matrix, x, y, z)
        .setColor((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, alpha)
        .setUv(u, v)
        .setOverlay(OverlayTexture.NO_OVERLAY)
        .setLight(LightCoordsUtil.FULL_BRIGHT)
        .setNormal(pose, 0.0F, 1.0F, 0.0F);
  }
}
