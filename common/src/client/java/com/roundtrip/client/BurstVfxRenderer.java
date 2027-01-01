package com.roundtrip.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.roundtrip.Roundtrip;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Matrix4f;

/**
 * Renders distinct, volumetric 3D world-space burst visuals anchored at the detonation point:
 *
 * <ul>
 *   <li><b>Aether Disc (Solar Burst):</b> 3-tick inward anticipation, single camera-facing climax
 *       core flash at tick 3, horizontal annulus + vertical lip calligraphic rings with variable
 *       brushstroke width and 6x tiled scrolling UVs (reaching 7.5 blocks within 2 ticks of hit),
 *       framed by staggered camera-facing feathered nebula puffs.
 *   <li><b>Tideglass Disc (Tidal Vortex):</b> 3-tick water-intake anticipation, synchronized climax
 *       flash at tick 3, and 5 continuous helical cyclone ribbons spiraling along a true ocean
 *       funnel (dark sapphire inner helix behind bright sea-foam outer edges, base spinning faster
 *       than top).
 * </ul>
 */
public final class BurstVfxRenderer {
  private static final Identifier NEBULA_TEXTURE = Roundtrip.id("textures/misc/vfx_nebula.png");
  private static final Identifier RING_ARC_TEXTURE = Roundtrip.id("textures/misc/vfx_ring_arc.png");
  private static final RenderType NEBULA_RENDER_TYPE =
      RenderTypes.entityTranslucentEmissive(NEBULA_TEXTURE);
  private static final RenderType RING_RENDER_TYPE =
      RenderTypes.entityTranslucentEmissive(RING_ARC_TEXTURE);

  public static final float MAX_VFX_DURATION_TICKS = 27.0F;
  private static final float CLIMAX_TICK = 3.0F;
  private static final float CLIMAX_FLASH_TICKS = 3.5F;
  private static final float AETHER_HOLD_END = 10.5F;
  private static final float TIDE_HOLD_END = 8.5F;
  private static final float SHRINK_DURATION = 5.0F;
  private static final int RING_SEGMENTS = 48;
  private static final int HELIX_SEGMENTS = 32;
  private static final float RING_UV_TILES = 6.0F;

  // Aether Disc color-cooling ramp
  private static final int SOLAR_INCANDESCENT = 0xFFFDF2;
  private static final int SOLAR_GOLD = 0xFFBE4F;
  private static final int SOLAR_CORAL = 0xFF7D4A;
  private static final int COSMIC_INDIGO = 0x5B7FFF;
  private static final int COSMIC_VIOLET = 0x8F63E6;

  // Tideglass Disc color-cooling ramp
  private static final int TIDE_FLASH = 0xF2FFFE;
  private static final int TIDE_AQUA = 0x4CE6DC;
  private static final int TIDE_SAPPHIRE = 0x164E85;

  // Staggered camera-facing nebula puff offsets (x, y, z, size, colorIndex)
  private static final float[][] AETHER_PUFFS = {
    {0.0F, 1.4F, 0.0F, 5.2F, 0.0F},
    {3.4F, 2.0F, -2.2F, 5.8F, 0.0F},
    {-3.6F, 2.4F, 2.0F, 6.0F, 1.0F},
    {2.0F, 3.4F, 3.8F, 6.4F, 1.0F},
    {-2.8F, 3.8F, -3.4F, 6.6F, 2.0F},
    {5.2F, 2.6F, 1.6F, 5.6F, 2.0F},
    {-5.0F, 2.8F, -1.2F, 5.8F, 2.0F},
    {0.8F, 5.2F, -1.8F, 7.0F, 3.0F},
    {-1.4F, 5.6F, 2.4F, 7.2F, 3.0F},
  };

  private BurstVfxRenderer() {}

  /**
   * Animates the disc scale: holds anticipation squash all the way to {@code CLIMAX_TICK}, snaps
   * outward on detonation, and tapers back down to 1.0x before returning to the player's hand.
   */
  public static float computeDynamicBladeScale(
      final BoomerangVisualProfile profile, final boolean expanded, final float burstAge) {
    if (!expanded) {
      return profile.renderScale();
    }
    final boolean isAether = profile.hasAfterimage();
    final float peakMult = isAether ? 3.10F : 2.35F;
    final float holdEnd = isAether ? AETHER_HOLD_END : TIDE_HOLD_END;

    if (burstAge < CLIMAX_TICK) {
      // Deep anticipation coil right up to the climax frame for tactile pre-impact tension.
      final float windup = burstAge / CLIMAX_TICK;
      return profile.renderScale() * (1.0F - 0.34F * (float) Math.sin(windup * Math.PI * 0.5));
    }
    if (burstAge <= holdEnd) {
      // Elastic snap overshoot (1.16x peak within 1.5 ticks) settling back to peakMult for weight.
      final float afterClimax = burstAge - CLIMAX_TICK;
      final float snapT = Math.clamp(afterClimax / 1.6F, 0.0F, 1.0F);
      final float inv = 1.0F - snapT;
      final float eased = 1.0F - inv * inv * inv * inv;
      final float overshoot =
          afterClimax < 3.6F ? 0.16F * peakMult * (float) Math.sin(snapT * Math.PI) : 0.0F;
      return profile.renderScale() * (0.66F + (peakMult - 0.66F) * eased + overshoot);
    }
    final float shrinkT = Math.clamp((burstAge - holdEnd) / SHRINK_DURATION, 0.0F, 1.0F);
    final float eased = shrinkT * shrinkT;
    return profile.renderScale() * (peakMult - (peakMult - 1.0F) * eased);
  }

  public static void submitBurst(
      final PoseStack poseStack,
      final SubmitNodeCollector collector,
      final CameraRenderState camera,
      final boolean isAetherSolar,
      final float burstAge,
      final double bladeYOffset) {
    if (burstAge <= 0.0F || burstAge >= MAX_VFX_DURATION_TICKS) {
      return;
    }
    if (isAetherSolar) {
      submitAetherSolarBurst(poseStack, collector, camera, burstAge, bladeYOffset);
    } else {
      submitTideglassMaelstrom(poseStack, collector, camera, burstAge, bladeYOffset);
    }
  }

  private static void submitAetherSolarBurst(
      final PoseStack poseStack,
      final SubmitNodeCollector collector,
      final CameraRenderState camera,
      final float burstAge,
      final double bladeYOffset) {
    // Beat 1 (0..3 ticks): Tight inward compression annulus building to climax.
    if (burstAge < CLIMAX_TICK) {
      final float t = burstAge / CLIMAX_TICK;
      final float radius = 2.6F * (1.0F - t * t) + 0.35F;
      final int alpha = Math.clamp((int) (t * 235.0F), 0, 255);
      submitCalligraphicAnnulus(
          poseStack,
          collector,
          0.0,
          bladeYOffset + 0.1,
          0.0,
          radius,
          0.32F,
          0.14F,
          0.0F,
          burstAge * 26.0F,
          burstAge * 0.35F,
          3,
          SOLAR_INCANDESCENT,
          alpha);
      return;
    }

    final float age = burstAge - CLIMAX_TICK;
    final float totalLife = MAX_VFX_DURATION_TICKS - CLIMAX_TICK;
    final float lifeProgress = Math.clamp(age / totalLife, 0.0F, 1.0F);
    // Razor-sharp 0.5-tick snap into full alpha at climax, then graceful dissipation.
    final float envelope = fastInSlowOut(age, 0.5F, totalLife);
    if (envelope < 0.015F) {
      return;
    }

    // Beat 2: Single camera-facing incandescent core flash at detonation frame (no plus-sign).
    if (age < CLIMAX_FLASH_TICKS) {
      final float flashInv = 1.0F - age / CLIMAX_FLASH_TICKS;
      final float flashSize = 3.8F + (1.0F - flashInv) * 5.0F;
      final int flashAlpha = Math.clamp((int) (flashInv * flashInv * 235.0F), 0, 255);
      submitBillboardPuff(
          poseStack,
          collector,
          camera,
          0.0,
          bladeYOffset + 0.35,
          0.0,
          flashSize,
          SOLAR_INCANDESCENT,
          flashAlpha);
    }

    // Fast shockwave expansion: reaches 7.5-block hitbox within ~2.5 ticks and stops cleanly at
    // 7.5.
    final float hitExpand = Math.min(1.0F, age / 2.6F);
    final float invHit = 1.0F - hitExpand;
    final float fastPop = 1.0F - invHit * invHit * invHit;
    final float leadRadius = 0.9F + fastPop * 6.55F; // caps cleanly at ~7.45 blocks

    // Color-cooling curve: incandescent peak -> sunlit gold -> warm coral -> cool twilight violet.
    final int primaryColor =
        lifeProgress < 0.22F
            ? lerpRgb(SOLAR_INCANDESCENT, SOLAR_GOLD, lifeProgress / 0.22F)
            : lerpRgb(SOLAR_GOLD, SOLAR_CORAL, (lifeProgress - 0.22F) / 0.78F);
    final int secondaryColor =
        lifeProgress < 0.42F
            ? lerpRgb(SOLAR_GOLD, SOLAR_CORAL, lifeProgress / 0.42F)
            : lerpRgb(SOLAR_CORAL, COSMIC_VIOLET, (lifeProgress - 0.42F) / 0.58F);

    // Primary Leader Shapes: 3 horizontal annulus + vertical-lip calligraphic rings (reads from all
    // angles, variable brushstroke width, 6x tiled scrolling UVs).
    final int ringAlpha = Math.clamp((int) (envelope * 245.0F), 0, 255);
    submitCalligraphicAnnulus(
        poseStack,
        collector,
        0.0,
        bladeYOffset + 0.15,
        0.0,
        leadRadius,
        0.75F * (0.45F + 0.55F * (1.0F - lifeProgress)),
        0.22F,
        4.0F,
        age * 9.0F,
        age * 0.28F,
        3,
        primaryColor,
        ringAlpha);
    submitCalligraphicAnnulus(
        poseStack,
        collector,
        0.40 * fastPop,
        bladeYOffset + 0.60,
        -0.30 * fastPop,
        0.8F + fastPop * 4.8F,
        0.58F,
        0.18F,
        -11.0F,
        -age * 13.0F + 45.0F,
        -age * 0.34F,
        4,
        secondaryColor,
        (int) (ringAlpha * 0.82F));
    submitCalligraphicAnnulus(
        poseStack,
        collector,
        -0.35 * fastPop,
        bladeYOffset + 1.15,
        0.35 * fastPop,
        0.7F + fastPop * 3.4F,
        0.45F,
        0.14F,
        16.0F,
        age * 16.0F + 110.0F,
        age * 0.40F,
        5,
        COSMIC_VIOLET,
        (int) (ringAlpha * 0.64F));

    // Secondary Atmospheric Canopy: 9 camera-facing feathered nebula puffs at staggered depths
    // (never collapse to thin lines from the side, lower alpha so golden rings stay the leader).
    final float spread = 0.50F + 0.50F * fastPop;
    final int goldMist = lerpRgb(SOLAR_GOLD, SOLAR_CORAL, lifeProgress);
    final int coralMist = lerpRgb(SOLAR_CORAL, COSMIC_VIOLET, lifeProgress);
    final int indigoMist = lerpRgb(COSMIC_INDIGO, COSMIC_VIOLET, lifeProgress);

    for (final float[] puff : AETHER_PUFFS) {
      final int tier = (int) puff[4];
      final int rgb =
          tier == 0 ? goldMist : (tier == 1 ? coralMist : (tier == 2 ? indigoMist : COSMIC_VIOLET));
      final int alpha = Math.clamp((int) (envelope * (tier == 0 ? 115.0F : 92.0F)), 0, 255);
      submitBillboardPuff(
          poseStack,
          collector,
          camera,
          puff[0] * spread,
          bladeYOffset + puff[1] * (0.75 + 0.25 * spread) + age * 0.05,
          puff[2] * spread,
          puff[3] * (0.65F + 0.35F * spread),
          rgb,
          alpha);
    }
  }

  /**
   * Tideglass Disc: 3-tick inward anticipation, synchronized climax sea-foam flash at tick 3, and 5
   * continuous helical ribbons forming one true ocean-maelstrom funnel (dark sapphire inner core
   * behind bright sea-foam outer edges, base spinning faster than top, scrolling downward UVs).
   */
  private static void submitTideglassMaelstrom(
      final PoseStack poseStack,
      final SubmitNodeCollector collector,
      final CameraRenderState camera,
      final float burstAge,
      final double bladeYOffset) {
    // Beat 1 (0..3 ticks): Water-intake anticipation ring pulling toward the eye.
    if (burstAge < CLIMAX_TICK) {
      final float t = burstAge / CLIMAX_TICK;
      final float radius = 3.2F * (1.0F - t * t) + 0.5F;
      final int alpha = Math.clamp((int) (t * 215.0F), 0, 255);
      submitCalligraphicAnnulus(
          poseStack,
          collector,
          0.0,
          bladeYOffset + 0.15,
          0.0,
          radius,
          0.42F,
          0.16F,
          0.0F,
          -burstAge * 24.0F,
          burstAge * 0.30F,
          4,
          TIDE_AQUA,
          alpha);
      return;
    }

    final float age = burstAge - CLIMAX_TICK;
    final float totalLife = 23.0F;
    final float lifeProgress = Math.clamp(age / totalLife, 0.0F, 1.0F);
    final float envelope = fastInSlowOut(age, 0.5F, totalLife);
    if (envelope < 0.015F) {
      return;
    }

    // Beat 2: Camera-facing sea-foam flash at tick 3 (synchronized with AoE pull & riptide sound).
    if (age < CLIMAX_FLASH_TICKS) {
      final float inv = 1.0F - age / CLIMAX_FLASH_TICKS;
      submitBillboardPuff(
          poseStack,
          collector,
          camera,
          0.0,
          bladeYOffset + 0.6,
          0.0,
          4.8F,
          TIDE_FLASH,
          Math.clamp((int) (inv * inv * 210.0F), 0, 255));
    }

    final float funnelAlpha = Math.clamp(envelope * 235.0F, 0.0F, 255.0F);
    final int outerColor =
        lifeProgress < 0.25F
            ? lerpRgb(TIDE_FLASH, TIDE_AQUA, lifeProgress / 0.25F)
            : lerpRgb(TIDE_AQUA, TIDE_SAPPHIRE, (lifeProgress - 0.25F) / 0.75F);

    // Inner dark sapphire helical core ribbons (2 strands) for rich volumetric contrast.
    for (int i = 0; i < 2; i++) {
      submitHelicalFunnelRibbon(
          poseStack,
          collector,
          bladeYOffset,
          i * (float) Math.PI,
          0.72F,
          5.4F,
          0.48F,
          age,
          TIDE_SAPPHIRE,
          (int) (funnelAlpha * 0.75F));
    }

    // Outer bright sea-foam / aquamarine helical ribbons (4 strands) spiraling down the funnel.
    for (int i = 0; i < 4; i++) {
      final float startAngle = (float) (i * Math.PI * 0.5) + 0.4F;
      submitHelicalFunnelRibbon(
          poseStack,
          collector,
          bladeYOffset,
          startAngle,
          1.0F,
          6.8F,
          0.34F,
          age,
          outerColor,
          (int) funnelAlpha);
    }
  }

  /**
   * Renders one continuous helical cyclone ribbon from base (tight, fast spin) to top (wide,
   * graceful sweep), with tapered ends and downward-scrolling UVs.
   */
  private static void submitHelicalFunnelRibbon(
      final PoseStack poseStack,
      final SubmitNodeCollector collector,
      final double bladeYOffset,
      final float startAngle,
      final float radiusScale,
      final float funnelHeight,
      final float maxRibbonWidth,
      final float age,
      final int rgb,
      final int peakAlpha) {
    if (peakAlpha <= 2) {
      return;
    }
    poseStack.pushPose();
    poseStack.translate(0.0, bladeYOffset - 0.25, 0.0);
    collector.submitCustomGeometry(
        poseStack,
        RING_RENDER_TYPE,
        (pose, buffer) -> {
          final Matrix4f matrix = pose.pose();
          final float uvScroll = age * 0.35F;
          for (int i = 0; i < HELIX_SEGMENTS; i++) {
            final float t0 = (float) i / HELIX_SEGMENTS;
            final float t1 = (float) (i + 1) / HELIX_SEGMENTS;

            // Funnel profile: 1.0 block radius at base -> 7.0 blocks at top with curved flare.
            final float r0 = (1.0F + 6.0F * t0 * t0) * radiusScale;
            final float r1 = (1.0F + 6.0F * t1 * t1) * radiusScale;
            final float y0 = t0 * funnelHeight;
            final float y1 = t1 * funnelHeight;

            // Base spins faster than the top for authentic cyclone shear.
            final double a0 = startAngle + t0 * Math.PI * 3.2 - age * (0.48 - 0.22 * t0);
            final double a1 = startAngle + t1 * Math.PI * 3.2 - age * (0.48 - 0.22 * t1);

            final float taper0 = (float) Math.sin(t0 * Math.PI);
            final float taper1 = (float) Math.sin(t1 * Math.PI);
            final float halfW0 = maxRibbonWidth * (0.25F + 0.75F * taper0);
            final float halfW1 = maxRibbonWidth * (0.25F + 0.75F * taper1);

            final int alpha0 = Math.clamp((int) (peakAlpha * taper0), 0, 255);
            final int alpha1 = Math.clamp((int) (peakAlpha * taper1), 0, 255);

            final float x0 = (float) (Math.cos(a0) * r0);
            final float z0 = (float) (Math.sin(a0) * r0);
            final float x1 = (float) (Math.cos(a1) * r1);
            final float z1 = (float) (Math.sin(a1) * r1);

            final float u0 = t0 * 4.0F + uvScroll;
            final float u1 = t1 * 4.0F + uvScroll;

            emitVertex(buffer, matrix, x0, y0 - halfW0, z0, rgb, alpha0, u0, 0.0F);
            emitVertex(buffer, matrix, x0, y0 + halfW0, z0, rgb, alpha0, u0, 1.0F);
            emitVertex(buffer, matrix, x1, y1 + halfW1, z1, rgb, alpha1, u1, 1.0F);
            emitVertex(buffer, matrix, x1, y1 - halfW1, z1, rgb, alpha1, u1, 0.0F);
          }
        });
    poseStack.popPose();
  }

  /**
   * Renders a camera-facing feathered nebula puff using {@code camera.orientation} so it stays
   * volumetric from every viewing angle and never collapses to a thin edge.
   */
  private static void submitBillboardPuff(
      final PoseStack poseStack,
      final SubmitNodeCollector collector,
      final CameraRenderState camera,
      final double ox,
      final double oy,
      final double oz,
      final float size,
      final int rgb,
      final int alpha) {
    if (alpha <= 2) {
      return;
    }
    final float half = size * 0.5F;
    poseStack.pushPose();
    poseStack.translate(ox, oy, oz);
    poseStack.mulPose(camera.orientation);
    collector.submitCustomGeometry(
        poseStack,
        NEBULA_RENDER_TYPE,
        (pose, buffer) -> {
          final Matrix4f matrix = pose.pose();
          emitVertex(buffer, matrix, -half, -half, 0.0F, rgb, alpha, 0.0F, 0.0F);
          emitVertex(buffer, matrix, -half, half, 0.0F, rgb, alpha, 0.0F, 1.0F);
          emitVertex(buffer, matrix, half, half, 0.0F, rgb, alpha, 1.0F, 1.0F);
          emitVertex(buffer, matrix, half, -half, 0.0F, rgb, alpha, 1.0F, 0.0F);
        });
    poseStack.popPose();
  }

  /**
   * Renders a calligraphic ring composed of BOTH a horizontal annulus (variable radial brushstroke
   * width) and a short vertical rim lip, with 6x tiled scrolling UVs so it reads cleanly from above
   * and from the side without texel stretching.
   */
  private static void submitCalligraphicAnnulus(
      final PoseStack poseStack,
      final SubmitNodeCollector collector,
      final double ox,
      final double oy,
      final double oz,
      final float baseRadius,
      final float radialWidth,
      final float lipHalfHeight,
      final float tiltDegrees,
      final float spinDegrees,
      final float uvScroll,
      final int brushLobes,
      final int rgb,
      final int alpha) {
    if (alpha <= 2) {
      return;
    }
    poseStack.pushPose();
    poseStack.translate(ox, oy, oz);
    poseStack.mulPose(Axis.XP.rotationDegrees(tiltDegrees));
    poseStack.mulPose(Axis.YP.rotationDegrees(spinDegrees));
    collector.submitCustomGeometry(
        poseStack,
        RING_RENDER_TYPE,
        (pose, buffer) -> {
          final Matrix4f matrix = pose.pose();
          for (int i = 0; i < RING_SEGMENTS; i++) {
            final double a0 = (Math.PI * 2.0 * i) / RING_SEGMENTS;
            final double a1 = (Math.PI * 2.0 * (i + 1)) / RING_SEGMENTS;

            // Vary stroke width organically around the ring like a calligraphic energy brushstroke.
            final float w0 = radialWidth * (0.55F + 0.45F * (float) Math.sin(a0 * brushLobes));
            final float w1 = radialWidth * (0.55F + 0.45F * (float) Math.sin(a1 * brushLobes));

            final float rIn0 = Math.max(0.15F, baseRadius - w0 * 0.5F);
            final float rOut0 = baseRadius + w0 * 0.5F;
            final float rIn1 = Math.max(0.15F, baseRadius - w1 * 0.5F);
            final float rOut1 = baseRadius + w1 * 0.5F;

            final float cos0 = (float) Math.cos(a0);
            final float sin0 = (float) Math.sin(a0);
            final float cos1 = (float) Math.cos(a1);
            final float sin1 = (float) Math.sin(a1);

            final float u0 = ((float) i / RING_SEGMENTS) * RING_UV_TILES + uvScroll;
            final float u1 = ((float) (i + 1) / RING_SEGMENTS) * RING_UV_TILES + uvScroll;

            // Horizontal annulus (reads dramatically from above and angled views).
            emitVertex(buffer, matrix, cos0 * rIn0, 0.0F, sin0 * rIn0, rgb, alpha, u0, 0.0F);
            emitVertex(buffer, matrix, cos0 * rOut0, 0.0F, sin0 * rOut0, rgb, alpha, u0, 1.0F);
            emitVertex(buffer, matrix, cos1 * rOut1, 0.0F, sin1 * rOut1, rgb, alpha, u1, 1.0F);
            emitVertex(buffer, matrix, cos1 * rIn1, 0.0F, sin1 * rIn1, rgb, alpha, u1, 0.0F);

            // Short vertical lip along the ring spine (reads crisply from eye level).
            final int lipAlpha = (int) (alpha * 0.85F);
            emitVertex(
                buffer,
                matrix,
                cos0 * baseRadius,
                -lipHalfHeight,
                sin0 * baseRadius,
                rgb,
                lipAlpha,
                u0,
                0.0F);
            emitVertex(
                buffer,
                matrix,
                cos0 * baseRadius,
                lipHalfHeight,
                sin0 * baseRadius,
                rgb,
                lipAlpha,
                u0,
                1.0F);
            emitVertex(
                buffer,
                matrix,
                cos1 * baseRadius,
                lipHalfHeight,
                sin1 * baseRadius,
                rgb,
                lipAlpha,
                u1,
                1.0F);
            emitVertex(
                buffer,
                matrix,
                cos1 * baseRadius,
                -lipHalfHeight,
                sin1 * baseRadius,
                rgb,
                lipAlpha,
                u1,
                0.0F);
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
        .setNormal(0.0F, 1.0F, 0.0F);
  }
}
