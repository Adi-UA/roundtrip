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
 * Renders 3D world-space celestial burst visuals directly around and across the sky above an
 * expanded disc:
 *
 * <ul>
 *   <li>3-stage dynamic shockwave rings near the weapon (inward anticipation compression, quartic
 *       pop with harmonic ripples, and staggered gyroscopic echo ring).
 *   <li>Fanning volumetric god-ray light shafts radiating outward from the disc into the sky.
 *   <li>Sprawling, open-ended S-curve aurora borealis curtains flowing wide across the sky with
 *       dual-frequency wave displacement, shimmering vertical rays, and soft four-edge fade — 100%
 *       compatible with Sodium and Iris shaders with zero mixins.
 * </ul>
 */
public final class BurstVfxRenderer {
  private static final Identifier RING_TEXTURE = Roundtrip.id("textures/misc/arm_ring.png");
  private static final RenderType EMISSIVE_RIBBON =
      RenderTypes.entityTranslucentEmissive(RING_TEXTURE);

  public static final float MAX_VFX_DURATION_TICKS = 42.0F;
  private static final float ANTICIPATION_TICKS = 2.5F;
  private static final float PRIMARY_RING_DURATION = 18.0F;
  private static final float ECHO_RING_DELAY = 3.0F;
  private static final float ECHO_RING_DURATION = 20.0F;

  private static final int RING_SEGMENTS = 44;
  private static final int RIBBON_SEGMENTS = 28;
  private static final int RIBBON_HEIGHT_ROWS = 5;

  // Aether Disc: radiant sunlit gold palette (pure sunlit white-gold -> rich Erdtree amber -> soft
  // dawn violet)
  private static final int AETHER_BASE_RGB = 0xFFFBE0;
  private static final int AETHER_MID_RGB = 0xFFCA4B;
  private static final int AETHER_TOP_RGB = 0xE688B8;

  // Tideglass Disc: abyssal ocean aurora palette (sea-foam pearl -> luminous aqua -> deep indigo)
  private static final int TIDE_BASE_RGB = 0xE0FFFA;
  private static final int TIDE_MID_RGB = 0x4CE6DC;
  private static final int TIDE_TOP_RGB = 0x3A68E6;

  private BurstVfxRenderer() {}

  /**
   * Computes the animated blade scale with a crisp 2.5-tick compression wind-up before swelling.
   */
  public static float computeDynamicBladeScale(
      final BoomerangVisualProfile profile, final boolean expanded, final float burstAge) {
    if (!expanded) {
      return profile.renderScale();
    }
    final float peakMult = profile.hasAfterimage() ? 3.80F : 2.90F;
    if (burstAge < ANTICIPATION_TICKS) {
      final float windup = burstAge / ANTICIPATION_TICKS;
      return profile.renderScale() * (1.0F - 0.22F * (float) Math.sin(windup * Math.PI));
    }
    final float expandT = Math.clamp((burstAge - ANTICIPATION_TICKS) / 5.5F, 0.0F, 1.0F);
    final float inv = 1.0F - expandT;
    final float eased = 1.0F - inv * inv * inv * inv;
    return profile.renderScale() * (1.0F + (peakMult - 1.0F) * eased);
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

    submitDynamicRings(poseStack, collector, isAetherSolar, burstAge, bladeYOffset);
    if (burstAge >= ANTICIPATION_TICKS) {
      final float skyAge = burstAge - ANTICIPATION_TICKS;
      submitSunbeamShafts(poseStack, collector, isAetherSolar, skyAge, bladeYOffset);
      submitFlowingAuroraRibbons(poseStack, collector, isAetherSolar, skyAge, bladeYOffset);
    }
  }

  private static void submitDynamicRings(
      final PoseStack poseStack,
      final SubmitNodeCollector collector,
      final boolean isAetherSolar,
      final float burstAge,
      final double bladeYOffset) {
    final int coreRgb = isAetherSolar ? AETHER_BASE_RGB : TIDE_BASE_RGB;
    final int midRgb = isAetherSolar ? AETHER_MID_RGB : TIDE_MID_RGB;

    if (burstAge < ANTICIPATION_TICKS) {
      final float t = burstAge / ANTICIPATION_TICKS;
      final float radius = 2.6F * (1.0F - t * t) + 0.35F;
      final int alpha = Math.clamp((int) (t * 235.0F), 0, 255);
      submitOrganicRing(
          poseStack,
          collector,
          bladeYOffset,
          radius,
          0.20F,
          0.0F,
          burstAge * 26.0F,
          5,
          0.07F,
          coreRgb,
          alpha);
      return;
    }

    final float primaryAge = burstAge - ANTICIPATION_TICKS;
    if (primaryAge < PRIMARY_RING_DURATION) {
      final float p = primaryAge / PRIMARY_RING_DURATION;
      final float inv = 1.0F - p;
      final float fastPop = 1.0F - inv * inv * inv;
      final int alpha = Math.clamp((int) (inv * inv * 245.0F), 0, 255);
      final float radius = isAetherSolar ? (0.8F + fastPop * 9.0F) : (8.2F - fastPop * 7.0F);
      final float bandHeight = 0.38F * (0.45F + 0.55F * inv);
      submitOrganicRing(
          poseStack,
          collector,
          bladeYOffset,
          radius,
          bandHeight,
          isAetherSolar ? 7.0F : -10.0F,
          primaryAge * (isAetherSolar ? 10.0F : -16.0F),
          isAetherSolar ? 6 : 5,
          0.12F,
          coreRgb,
          alpha);
    }

    final float echoAge = primaryAge - ECHO_RING_DELAY;
    if (echoAge > 0.0F && echoAge < ECHO_RING_DURATION) {
      final float p = echoAge / ECHO_RING_DURATION;
      final float inv = 1.0F - p;
      final float eased = 1.0F - inv * inv;
      final int alpha = Math.clamp((int) (inv * inv * 200.0F), 0, 255);
      final float radius = isAetherSolar ? (1.0F + eased * 7.2F) : (6.0F - eased * 4.8F);
      submitOrganicRing(
          poseStack,
          collector,
          bladeYOffset,
          radius,
          0.28F,
          isAetherSolar ? 36.0F : -30.0F,
          -echoAge * 13.0F,
          isAetherSolar ? 4 : 7,
          0.10F,
          midRgb,
          alpha);
    }
  }

  /**
   * Renders sweeping volumetric light-shaft cones fanning outward and upward across the sky from
   * the burst core, creating an iconic sunlit canopy / cathedral god-ray silhouette.
   */
  private static void submitSunbeamShafts(
      final PoseStack poseStack,
      final SubmitNodeCollector collector,
      final boolean isAetherSolar,
      final float skyAge,
      final double bladeYOffset) {
    final float totalLife = MAX_VFX_DURATION_TICKS - ANTICIPATION_TICKS;
    final float envelope = skyEnvelope(skyAge, totalLife);
    if (envelope < 0.015F) {
      return;
    }

    final int rayCount = isAetherSolar ? 8 : 6;
    final float maxLength = isAetherSolar ? 26.0F : 19.0F;
    final float length = maxLength * (0.45F + 0.55F * Math.min(1.0F, skyAge / 8.0F));
    final int baseRgb = isAetherSolar ? AETHER_BASE_RGB : TIDE_BASE_RGB;
    final int midRgb = isAetherSolar ? AETHER_MID_RGB : TIDE_MID_RGB;
    final int baseAlpha = Math.clamp((int) (envelope * (isAetherSolar ? 165.0F : 135.0F)), 0, 255);

    for (int i = 0; i < rayCount; i++) {
      final float yaw = (360.0F * i) / rayCount + skyAge * (isAetherSolar ? 1.4F : -2.2F);
      final float tilt = (i % 2 == 0) ? 26.0F : 48.0F;
      final float widthNear = isAetherSolar ? 0.45F : 0.36F;
      final float widthFar = isAetherSolar ? 3.40F : 2.60F;

      poseStack.pushPose();
      poseStack.translate(0.0, bladeYOffset + 0.4, 0.0);
      poseStack.rotateDegrees(Axis.YP, yaw);
      poseStack.rotateDegrees(Axis.XP, tilt);
      collector.submitCustomGeometry(
          poseStack,
          EMISSIVE_RIBBON,
          (pose, buffer) ->
              emitSunbeamBlade(
                  pose, buffer, length, widthNear, widthFar, baseRgb, midRgb, baseAlpha));
      poseStack.popPose();
    }
  }

  private static void emitSunbeamBlade(
      final PoseStack.Pose pose,
      final VertexConsumer buffer,
      final float length,
      final float widthNear,
      final float widthFar,
      final int baseRgb,
      final int midRgb,
      final int baseAlpha) {
    final Matrix4f matrix = pose.pose();
    // Crossed twin vertical planes so every sunbeam reads volumetrically from any viewing angle.
    emitShaftQuad(
        buffer, matrix, pose, widthNear, widthFar, length, true, baseRgb, midRgb, baseAlpha);
    emitShaftQuad(
        buffer, matrix, pose, widthNear, widthFar, length, false, baseRgb, midRgb, baseAlpha);
  }

  private static void emitShaftQuad(
      final VertexConsumer buffer,
      final Matrix4f matrix,
      final PoseStack.Pose pose,
      final float wNear,
      final float wFar,
      final float length,
      final boolean alongX,
      final int baseRgb,
      final int midRgb,
      final int baseAlpha) {
    final float midY = length * 0.42F;
    final float wMid = wNear + (wFar - wNear) * 0.42F;
    final int midAlpha = (int) (baseAlpha * 0.55F);

    if (alongX) {
      emitVertex(buffer, matrix, pose, -wNear, 0.0F, 0.0F, baseRgb, baseAlpha, 0.0F, 0.5F);
      emitVertex(buffer, matrix, pose, -wMid, midY, 0.0F, midRgb, midAlpha, 0.5F, 0.5F);
      emitVertex(buffer, matrix, pose, wMid, midY, 0.0F, midRgb, midAlpha, 0.5F, 0.5F);
      emitVertex(buffer, matrix, pose, wNear, 0.0F, 0.0F, baseRgb, baseAlpha, 0.0F, 0.5F);

      emitVertex(buffer, matrix, pose, -wMid, midY, 0.0F, midRgb, midAlpha, 0.5F, 0.5F);
      emitVertex(buffer, matrix, pose, -wFar, length, 0.0F, midRgb, 0, 1.0F, 0.5F);
      emitVertex(buffer, matrix, pose, wFar, length, 0.0F, midRgb, 0, 1.0F, 0.5F);
      emitVertex(buffer, matrix, pose, wMid, midY, 0.0F, midRgb, midAlpha, 0.5F, 0.5F);
    } else {
      emitVertex(buffer, matrix, pose, 0.0F, 0.0F, -wNear, baseRgb, baseAlpha, 0.0F, 0.5F);
      emitVertex(buffer, matrix, pose, 0.0F, midY, -wMid, midRgb, midAlpha, 0.5F, 0.5F);
      emitVertex(buffer, matrix, pose, 0.0F, midY, wMid, midRgb, midAlpha, 0.5F, 0.5F);
      emitVertex(buffer, matrix, pose, 0.0F, 0.0F, wNear, baseRgb, baseAlpha, 0.0F, 0.5F);

      emitVertex(buffer, matrix, pose, 0.0F, midY, -wMid, midRgb, midAlpha, 0.5F, 0.5F);
      emitVertex(buffer, matrix, pose, 0.0F, length, -wFar, midRgb, 0, 1.0F, 0.5F);
      emitVertex(buffer, matrix, pose, 0.0F, length, wFar, midRgb, 0, 1.0F, 0.5F);
      emitVertex(buffer, matrix, pose, 0.0F, midY, wMid, midRgb, midAlpha, 0.5F, 0.5F);
    }
  }

  /**
   * Renders three open-ended, sprawling S-curve aurora curtains flowing wide across the sky (up to
   * 28 blocks across) instead of a closed cylinder, so the effect unfurls organically overhead.
   */
  private static void submitFlowingAuroraRibbons(
      final PoseStack poseStack,
      final SubmitNodeCollector collector,
      final boolean isAetherSolar,
      final float skyAge,
      final double bladeYOffset) {
    final float totalLife = MAX_VFX_DURATION_TICKS - ANTICIPATION_TICKS;
    final float envelope = skyEnvelope(skyAge, totalLife);
    if (envelope < 0.015F) {
      return;
    }

    final float unfurl = Math.min(1.0F, skyAge / 10.0F);
    final float easedUnfurl = 1.0F - (1.0F - unfurl) * (1.0F - unfurl);
    final int baseRgb = isAetherSolar ? AETHER_BASE_RGB : TIDE_BASE_RGB;
    final int midRgb = isAetherSolar ? AETHER_MID_RGB : TIDE_MID_RGB;
    final int topRgb = isAetherSolar ? AETHER_TOP_RGB : TIDE_TOP_RGB;

    // Three sweeping aurora bands arranged in open fanning arcs at different heights & angles.
    final float[] yaws = {0.0F, 118.0F, 242.0F};
    final float[] baseHeights = {4.5F, 7.5F, 10.5F};
    final float[] spans =
        isAetherSolar ? new float[] {28.0F, 22.0F, 18.0F} : new float[] {22.0F, 18.0F, 15.0F};
    final float[] heights =
        isAetherSolar ? new float[] {14.0F, 12.0F, 10.0F} : new float[] {11.5F, 10.0F, 8.5F};
    final float[] opacities = {0.82F, 0.68F, 0.56F};

    for (int i = 0; i < yaws.length; i++) {
      final float span = spans[i] * (0.45F + 0.55F * easedUnfurl);
      final float baseY = (float) bladeYOffset + baseHeights[i] + skyAge * 0.07F;
      final float phase = skyAge * (0.20F + i * 0.05F) * ((i % 2 == 0) ? 1.0F : -1.0F) + i * 2.1F;

      poseStack.pushPose();
      poseStack.rotateDegrees(Axis.YP, yaws[i] + skyAge * (isAetherSolar ? 0.6F : -1.2F));
      final float curtainHeight = heights[i];
      final float opacity = envelope * opacities[i];
      collector.submitCustomGeometry(
          poseStack,
          EMISSIVE_RIBBON,
          (pose, buffer) ->
              emitOpenAuroraRibbon(
                  pose,
                  buffer,
                  span,
                  baseY,
                  curtainHeight,
                  phase,
                  baseRgb,
                  midRgb,
                  topRgb,
                  opacity));
      poseStack.popPose();
    }
  }

  private static void emitOpenAuroraRibbon(
      final PoseStack.Pose pose,
      final VertexConsumer buffer,
      final float span,
      final float baseY,
      final float curtainHeight,
      final float phase,
      final int baseRgb,
      final int midRgb,
      final int topRgb,
      final float opacityScale) {
    final Matrix4f matrix = pose.pose();
    final float halfSpan = span * 0.5F;

    for (int row = 0; row < RIBBON_HEIGHT_ROWS; row++) {
      final float v0 = (float) row / RIBBON_HEIGHT_ROWS;
      final float v1 = (float) (row + 1) / RIBBON_HEIGHT_ROWS;
      final int rgb0 = sampleAuroraGradient(v0, baseRgb, midRgb, topRgb);
      final int rgb1 = sampleAuroraGradient(v1, baseRgb, midRgb, topRgb);
      final float vMask0 = verticalEdgeMask(v0);
      final float vMask1 = verticalEdgeMask(v1);

      for (int i = 0; i < RIBBON_SEGMENTS; i++) {
        final float u0 = (float) i / RIBBON_SEGMENTS;
        final float u1 = (float) (i + 1) / RIBBON_SEGMENTS;
        // Taper both horizontal ends smoothly to 0 so the open ribbons melt seamlessly into sky.
        final float hMask0 = (float) Math.sin(u0 * Math.PI);
        final float hMask1 = (float) Math.sin(u1 * Math.PI);

        final float x0 = -halfSpan + u0 * span;
        final float x1 = -halfSpan + u1 * span;

        // Sweeping S-curve spine + billowing upper-edge displacement.
        final float zCurve0 =
            (float)
                (Math.sin(u0 * Math.PI * 2.0 + phase) * 3.8
                    + Math.cos(u0 * Math.PI * 3.0 - phase * 1.2) * 1.5);
        final float zCurve1 =
            (float)
                (Math.sin(u1 * Math.PI * 2.0 + phase) * 3.8
                    + Math.cos(u1 * Math.PI * 3.0 - phase * 1.2) * 1.5);

        // Arch upward slightly in the middle like a celestial canopy.
        final float arch0 = hMask0 * 2.6F;
        final float arch1 = hMask1 * 2.6F;

        final float y00 = baseY + arch0 + v0 * curtainHeight;
        final float y01 = baseY + arch0 + v1 * curtainHeight;
        final float y10 = baseY + arch1 + v0 * curtainHeight;
        final float y11 = baseY + arch1 + v1 * curtainHeight;

        final float z00 = zCurve0 * (0.45F + 0.55F * v0);
        final float z01 = zCurve0 * (0.45F + 0.55F * v1);
        final float z10 = zCurve1 * (0.45F + 0.55F * v0);
        final float z11 = zCurve1 * (0.45F + 0.55F * v1);

        // Shimmering vertical aurora rays dancing along the ribbon.
        final float ray0 = 0.48F + 0.52F * (float) Math.sin(u0 * Math.PI * 10.0 + phase * 2.4);
        final float ray1 = 0.48F + 0.52F * (float) Math.sin(u1 * Math.PI * 10.0 + phase * 2.4);

        final int a00 = Math.clamp((int) (hMask0 * vMask0 * ray0 * opacityScale * 255.0F), 0, 255);
        final int a01 = Math.clamp((int) (hMask0 * vMask1 * ray0 * opacityScale * 255.0F), 0, 255);
        final int a10 = Math.clamp((int) (hMask1 * vMask0 * ray1 * opacityScale * 255.0F), 0, 255);
        final int a11 = Math.clamp((int) (hMask1 * vMask1 * ray1 * opacityScale * 255.0F), 0, 255);

        emitVertex(buffer, matrix, pose, x0, y00, z00, rgb0, a00, u0, 0.5F);
        emitVertex(buffer, matrix, pose, x0, y01, z01, rgb1, a01, u0, 0.5F);
        emitVertex(buffer, matrix, pose, x1, y11, z11, rgb1, a11, u1, 0.5F);
        emitVertex(buffer, matrix, pose, x1, y10, z10, rgb0, a10, u1, 0.5F);
      }
    }
  }

  private static void submitOrganicRing(
      final PoseStack poseStack,
      final SubmitNodeCollector collector,
      final double bladeYOffset,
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
    poseStack.translate(0.0, bladeYOffset, 0.0);
    poseStack.rotateDegrees(Axis.XP, tiltDegrees);
    poseStack.rotateDegrees(Axis.YP, spinDegrees);
    collector.submitCustomGeometry(
        poseStack,
        EMISSIVE_RIBBON,
        (pose, buffer) -> {
          final Matrix4f matrix = pose.pose();
          for (int i = 0; i < RING_SEGMENTS; i++) {
            final double a0 = (Math.PI * 2.0 * i) / RING_SEGMENTS;
            final double a1 = (Math.PI * 2.0 * (i + 1)) / RING_SEGMENTS;
            final float r0 =
                baseRadius * (1.0F + rippleFactor * (float) Math.sin(a0 * harmonicLobes));
            final float r1 =
                baseRadius * (1.0F + rippleFactor * (float) Math.sin(a1 * harmonicLobes));
            final float yWave0 = halfHeight * 0.45F * (float) Math.cos(a0 * harmonicLobes);
            final float yWave1 = halfHeight * 0.45F * (float) Math.cos(a1 * harmonicLobes);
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

  private static float skyEnvelope(final float skyAge, final float totalLife) {
    if (skyAge <= 0.0F || skyAge >= totalLife) {
      return 0.0F;
    }
    if (skyAge < 4.5F) {
      final float inT = skyAge / 4.5F;
      return inT * inT;
    }
    final float outT = (skyAge - 4.5F) / Math.max(1.0F, totalLife - 4.5F);
    return (1.0F - outT) * (1.0F - outT);
  }

  private static float verticalEdgeMask(final float v) {
    if (v <= 0.0F || v >= 1.0F) {
      return 0.0F;
    }
    if (v < 0.22F) {
      return v / 0.22F;
    }
    final float topT = (v - 0.22F) / 0.78F;
    return (1.0F - topT) * (1.0F - topT);
  }

  private static int sampleAuroraGradient(
      final float v, final int baseRgb, final int midRgb, final int topRgb) {
    if (v < 0.45F) {
      return lerpRgb(baseRgb, midRgb, v / 0.45F);
    }
    return lerpRgb(midRgb, topRgb, (v - 0.45F) / 0.55F);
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
