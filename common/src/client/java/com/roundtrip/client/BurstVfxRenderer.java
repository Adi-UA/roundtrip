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
 * Renders distinct, organic 3D world-space burst visuals using feathered nebula mist and glowing
 * calligraphic ring textures (zero hard polygon edges, 100% Iris/Sodium compatible):
 *
 * <ul>
 *   <li><b>Aether Disc (Solar Burst):</b> Horizontal spiraling golden energy rings bathed in a
 *       sprawling, multi-tone celestial nebula canopy (warm sunlit gold/amber contrasted against
 *       cool twilight-blue/violet mist).
 *   <li><b>Tideglass Disc (Tidal Vortex):</b> A distinct vertical spinning ocean-maelstrom funnel
 *       tightening inward with swirling sea-foam and deep-teal cyclone mist.
 * </ul>
 */
public final class BurstVfxRenderer {
  private static final Identifier NEBULA_TEXTURE = Roundtrip.id("textures/misc/vfx_nebula.png");
  private static final Identifier RING_ARC_TEXTURE = Roundtrip.id("textures/misc/vfx_ring_arc.png");
  private static final RenderType NEBULA_RENDER_TYPE =
      RenderTypes.entityTranslucentEmissive(NEBULA_TEXTURE);
  private static final RenderType RING_RENDER_TYPE =
      RenderTypes.entityTranslucentEmissive(RING_ARC_TEXTURE);

  public static final float MAX_VFX_DURATION_TICKS = 44.0F;
  private static final float ANTICIPATION_TICKS = 2.5F;
  private static final float AETHER_HOLD_END = 10.5F;
  private static final float TIDE_HOLD_END = 8.5F;
  private static final float SHRINK_DURATION = 5.0F;
  private static final int RING_SEGMENTS = 48;

  // Aether Disc palette: rich warm sunlit gold/coral contrasted with cool twilight indigo/violet
  private static final int SOLAR_WHITE_GOLD = 0xFFF7D6;
  private static final int SOLAR_GOLD = 0xFFBE4F;
  private static final int SOLAR_CORAL = 0xFF7D4A;
  private static final int COSMIC_INDIGO = 0x5B7FFF;
  private static final int COSMIC_VIOLET = 0x9C6BFF;

  // Tideglass Disc palette: sea-foam pearl, luminous aquamarine, and deep abyssal teal
  private static final int TIDE_PEARL = 0xE3FFFC;
  private static final int TIDE_AQUA = 0x4CE6DC;
  private static final int TIDE_DEEP = 0x1A8CA8;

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
      return profile.renderScale() * (1.0F - 0.20F * (float) Math.sin(windup * Math.PI));
    }
    if (burstAge <= holdEnd) {
      final float expandT = Math.clamp((burstAge - ANTICIPATION_TICKS) / 4.5F, 0.0F, 1.0F);
      final float inv = 1.0F - expandT;
      final float eased = 1.0F - inv * inv * inv;
      return profile.renderScale() * (1.0F + (peakMult - 1.0F) * eased);
    }
    // Smoothly taper back down to 1.0x as the disc whips home so it never fills the screen.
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

  /**
   * Aether Disc: horizontal spiraling calligraphic golden rings surrounded by a sprawling,
   * multi-tone feathered nebula canopy (warm sunlit gold/coral + cool twilight-blue/violet mist).
   */
  private static void submitAetherSolarBurst(
      final PoseStack poseStack,
      final SubmitNodeCollector collector,
      final float burstAge,
      final double bladeYOffset) {
    // Stage 1: Crisp inward compression ring during anticipation.
    if (burstAge < ANTICIPATION_TICKS) {
      final float t = burstAge / ANTICIPATION_TICKS;
      final float radius = 2.4F * (1.0F - t * t) + 0.35F;
      final int alpha = Math.clamp((int) (t * 230.0F), 0, 255);
      submitCalligraphicRing(
          poseStack,
          collector,
          0.0,
          bladeYOffset,
          0.0,
          radius,
          0.18F,
          0.0F,
          burstAge * 28.0F,
          4,
          0.05F,
          SOLAR_WHITE_GOLD,
          alpha);
      return;
    }

    final float age = burstAge - ANTICIPATION_TICKS;
    final float totalLife = MAX_VFX_DURATION_TICKS - ANTICIPATION_TICKS;
    final float envelope = smoothEnvelope(age, 4.0F, totalLife);
    if (envelope < 0.015F) {
      return;
    }

    final float expandT = Math.min(1.0F, age / 14.0F);
    final float fastPop = 1.0F - (1.0F - expandT) * (1.0F - expandT) * (1.0F - expandT);

    // 1. Three graceful horizontal spiraling golden rings (thin, crisp, slightly offset orbits).
    final int ringAlpha = Math.clamp((int) (envelope * 235.0F), 0, 255);
    submitCalligraphicRing(
        poseStack,
        collector,
        0.0,
        bladeYOffset + 0.15,
        0.0,
        1.4F + fastPop * 6.8F,
        0.24F,
        4.0F,
        age * 11.0F,
        3,
        0.07F,
        SOLAR_WHITE_GOLD,
        ringAlpha);
    submitCalligraphicRing(
        poseStack,
        collector,
        0.45 * fastPop,
        bladeYOffset + 0.55,
        -0.35 * fastPop,
        1.1F + fastPop * 5.2F,
        0.20F,
        -9.0F,
        -age * 15.0F + 40.0F,
        4,
        0.08F,
        SOLAR_GOLD,
        (int) (ringAlpha * 0.85F));
    submitCalligraphicRing(
        poseStack,
        collector,
        -0.40 * fastPop,
        bladeYOffset + 1.05,
        0.40 * fastPop,
        0.9F + fastPop * 3.8F,
        0.16F,
        14.0F,
        age * 18.0F + 110.0F,
        5,
        0.06F,
        SOLAR_CORAL,
        (int) (ringAlpha * 0.72F));

    // 2. Sprawling, feathered multi-tone cosmic nebula canopy (warm gold core + cool indigo/violet
    // outer mist) — uses 128x128 fBm cloud texture with 0-alpha edges so there are zero hard lines.
    final float nebulaSpread = 0.55F + 0.45F * fastPop;
    submitNebulaSheet(
        poseStack,
        collector,
        0.0,
        bladeYOffset + 1.2 + age * 0.04,
        0.0,
        14.0F * nebulaSpread,
        72.0F,
        age * 1.8F,
        SOLAR_GOLD,
        Math.clamp((int) (envelope * 155.0F), 0, 255));
    submitNebulaSheet(
        poseStack,
        collector,
        2.2 * nebulaSpread,
        bladeYOffset + 2.6 + age * 0.06,
        -1.6 * nebulaSpread,
        19.0F * nebulaSpread,
        82.0F,
        -age * 1.4F + 55.0F,
        SOLAR_CORAL,
        Math.clamp((int) (envelope * 125.0F), 0, 255));
    submitNebulaSheet(
        poseStack,
        collector,
        -2.8 * nebulaSpread,
        bladeYOffset + 4.2 + age * 0.08,
        2.4 * nebulaSpread,
        24.0F * nebulaSpread,
        78.0F,
        age * 1.1F + 130.0F,
        COSMIC_INDIGO,
        Math.clamp((int) (envelope * 120.0F), 0, 255));
    submitNebulaSheet(
        poseStack,
        collector,
        1.5 * nebulaSpread,
        bladeYOffset + 5.8 + age * 0.10,
        2.0 * nebulaSpread,
        22.0F * nebulaSpread,
        88.0F,
        -age * 0.9F + 210.0F,
        COSMIC_VIOLET,
        Math.clamp((int) (envelope * 105.0F), 0, 255));

    // Gentle rising vertical nebula veil above the golden rings (feathered, never a hard cone).
    submitNebulaSheet(
        poseStack,
        collector,
        0.0,
        bladeYOffset + 6.5 + age * 0.08,
        0.0,
        15.0F * nebulaSpread,
        12.0F,
        age * 1.6F,
        SOLAR_WHITE_GOLD,
        Math.clamp((int) (envelope * 95.0F), 0, 255));
    submitNebulaSheet(
        poseStack,
        collector,
        0.0,
        bladeYOffset + 6.5 + age * 0.08,
        0.0,
        15.0F * nebulaSpread,
        12.0F,
        age * 1.6F + 90.0F,
        SOLAR_GOLD,
        Math.clamp((int) (envelope * 85.0F), 0, 255));
  }

  /**
   * Tideglass Disc: a completely distinct vertical spinning ocean-maelstrom funnel tightening
   * inward at the impact zone with swirling aqua cyclone bands and rising sea-foam mist.
   */
  private static void submitTideglassMaelstrom(
      final PoseStack poseStack,
      final SubmitNodeCollector collector,
      final float burstAge,
      final double bladeYOffset) {
    final float totalLife = 30.0F;
    final float envelope = smoothEnvelope(burstAge, 3.0F, totalLife);
    if (envelope < 0.015F) {
      return;
    }

    final float pullT = Math.min(1.0F, burstAge / 14.0F);
    final float inward = 1.0F - (1.0F - pullT) * (1.0F - pullT);
    final int ringAlpha = Math.clamp((int) (envelope * 225.0F), 0, 255);

    // Four stacked funnel rings forming a vertical ocean cyclone (wide at top, tight at bottom).
    final float[] heights = {-0.2F, 1.3F, 3.1F, 5.2F};
    final float[] startRadii = {3.2F, 4.8F, 6.2F, 7.2F};
    final float[] endRadii = {1.0F, 1.6F, 2.4F, 3.4F};
    final int[] colors = {TIDE_PEARL, TIDE_AQUA, TIDE_AQUA, TIDE_DEEP};

    for (int i = 0; i < heights.length; i++) {
      final float radius = startRadii[i] + (endRadii[i] - startRadii[i]) * inward;
      final float spin = -burstAge * (22.0F - i * 3.0F) + i * 65.0F;
      submitCalligraphicRing(
          poseStack,
          collector,
          0.0,
          bladeYOffset + heights[i],
          0.0,
          radius,
          0.22F + i * 0.04F,
          (i % 2 == 0) ? 5.0F : -6.0F,
          spin,
          5,
          0.09F,
          colors[i],
          (int) (ringAlpha * (1.0F - i * 0.14F)));
    }

    // Three vertical feathered ocean-mist cyclone sheets wrapping the whirlpool core.
    final float mistSize = 9.0F - inward * 2.5F;
    final int mistAlpha = Math.clamp((int) (envelope * 135.0F), 0, 255);
    for (int i = 0; i < 3; i++) {
      submitNebulaSheet(
          poseStack,
          collector,
          0.0,
          bladeYOffset + 2.6,
          0.0,
          mistSize,
          10.0F,
          -burstAge * 5.0F + i * 60.0F,
          i == 0 ? TIDE_PEARL : TIDE_DEEP,
          mistAlpha);
    }
  }

  /** Renders a soft-feathered wispy nebula plane using full 0..1 UVs on {@code vfx_nebula.png}. */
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

  /**
   * Renders a crisp glowing calligraphic ring using full 0..1 V UVs on {@code vfx_ring_arc.png}.
   */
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

  private static float smoothEnvelope(
      final float age, final float riseTicks, final float totalLife) {
    if (age <= 0.0F || age >= totalLife) {
      return 0.0F;
    }
    if (age < riseTicks) {
      final float inT = age / riseTicks;
      return inT * inT;
    }
    final float outT = (age - riseTicks) / Math.max(1.0F, totalLife - riseTicks);
    return (1.0F - outT) * (1.0F - outT);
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
