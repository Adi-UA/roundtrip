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
 * Renders 3D world-space mythic burst visuals directly around and above an expanded disc:
 *
 * <ul>
 *   <li>3-stage dynamic shockwave rings (2.5-tick inward anticipation, fast ease-out primary wave
 *       with organic harmonic ripples, and a staggered overlapping echo ring).
 *   <li>Multi-layered procedural aurora borealis curtains rising into the sky above the burst point
 *       with undulating wave displacement, scrolling vertical light rays, and soft vertical color
 *       gradients — visible in front of the thrower and 100% compatible with Sodium and Iris.
 * </ul>
 */
public final class BurstVfxRenderer {
  private static final Identifier RING_TEXTURE = Roundtrip.id("textures/misc/arm_ring.png");
  private static final RenderType EMISSIVE_RIBBON =
      RenderTypes.entityTranslucentEmissive(RING_TEXTURE);

  public static final float MAX_VFX_DURATION_TICKS = 34.0F;
  private static final float ANTICIPATION_TICKS = 2.5F;
  private static final float PRIMARY_RING_DURATION = 16.0F;
  private static final float ECHO_RING_DELAY = 3.0F;
  private static final float ECHO_RING_DURATION = 18.0F;

  private static final int RING_SEGMENTS = 44;
  private static final int AURORA_SEGMENTS = 40;
  private static final int AURORA_HEIGHT_ROWS = 5;

  // Aether Disc solar aurora palette: luminous white-gold base -> rich amber -> soft celestial rose
  private static final int AETHER_BASE_RGB = 0xFFF7D6;
  private static final int AETHER_MID_RGB = 0xFFD059;
  private static final int AETHER_TOP_RGB = 0xD97CE6;

  // Tideglass Disc ocean aurora palette: sea-foam pearl base -> bright aqua -> deep abyssal indigo
  private static final int TIDE_BASE_RGB = 0xD9FFF9;
  private static final int TIDE_MID_RGB = 0x4CE6DC;
  private static final int TIDE_TOP_RGB = 0x3D6BE0;

  private BurstVfxRenderer() {}

  /**
   * Computes the animated blade scale with a crisp 2.5-tick compression wind-up before swelling.
   */
  public static float computeDynamicBladeScale(
      final BoomerangVisualProfile profile, final boolean expanded, final float burstAge) {
    if (!expanded) {
      return profile.renderScale();
    }
    final float peakMult = profile.hasAfterimage() ? 3.70F : 2.85F;
    if (burstAge < ANTICIPATION_TICKS) {
      // Anticipation squash: briefly compresses to 0.80x before snapping outward.
      final float windup = burstAge / ANTICIPATION_TICKS;
      return profile.renderScale() * (1.0F - 0.20F * (float) Math.sin(windup * Math.PI));
    }
    final float expandT = Math.clamp((burstAge - ANTICIPATION_TICKS) / 5.5F, 0.0F, 1.0F);
    final float inv = 1.0F - expandT;
    final float eased = 1.0F - inv * inv * inv * inv; // fast quartic pop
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
      submitAuroraCurtains(
          poseStack, collector, isAetherSolar, burstAge - ANTICIPATION_TICKS, bladeYOffset);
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

    // Stage 1: Inward compression ring during anticipation (sells the buildup of power).
    if (burstAge < ANTICIPATION_TICKS) {
      final float t = burstAge / ANTICIPATION_TICKS;
      final float radius = 2.4F * (1.0F - t * t) + 0.35F;
      final int alpha = Math.clamp((int) (t * 230.0F), 0, 255);
      submitOrganicRing(
          poseStack,
          collector,
          bladeYOffset,
          radius,
          0.18F,
          0.0F,
          burstAge * 24.0F,
          5,
          0.06F,
          coreRgb,
          alpha);
      return;
    }

    // Stage 2: Primary high-velocity organic shockwave ring.
    final float primaryAge = burstAge - ANTICIPATION_TICKS;
    if (primaryAge < PRIMARY_RING_DURATION) {
      final float p = primaryAge / PRIMARY_RING_DURATION;
      final float inv = 1.0F - p;
      final float fastPop = 1.0F - inv * inv * inv;
      final int alpha = Math.clamp((int) (inv * inv * 240.0F), 0, 255);
      final float radius = isAetherSolar ? (0.7F + fastPop * 7.0F) : (7.2F - fastPop * 6.0F);
      final float bandHeight = 0.34F * (0.45F + 0.55F * inv);
      final int lobes = isAetherSolar ? 6 : 5;
      submitOrganicRing(
          poseStack,
          collector,
          bladeYOffset,
          radius,
          bandHeight,
          isAetherSolar ? 6.0F : -10.0F,
          primaryAge * (isAetherSolar ? 10.0F : -16.0F),
          lobes,
          0.11F,
          coreRgb,
          alpha);
    }

    // Stage 3: Overlapping secondary echo ring on a tilted gyroscopic axis.
    final float echoAge = primaryAge - ECHO_RING_DELAY;
    if (echoAge > 0.0F && echoAge < ECHO_RING_DURATION) {
      final float p = echoAge / ECHO_RING_DURATION;
      final float inv = 1.0F - p;
      final float eased = 1.0F - inv * inv;
      final int alpha = Math.clamp((int) (inv * inv * 195.0F), 0, 255);
      final float radius = isAetherSolar ? (0.9F + eased * 5.6F) : (5.4F - eased * 4.4F);
      submitOrganicRing(
          poseStack,
          collector,
          bladeYOffset,
          radius,
          0.26F,
          isAetherSolar ? 34.0F : -28.0F,
          -echoAge * 13.0F,
          isAetherSolar ? 4 : 7,
          0.09F,
          midRgb,
          alpha);
    }
  }

  private static void submitAuroraCurtains(
      final PoseStack poseStack,
      final SubmitNodeCollector collector,
      final boolean isAetherSolar,
      final float auroraAge,
      final double bladeYOffset) {
    final float totalLife = MAX_VFX_DURATION_TICKS - ANTICIPATION_TICKS;
    final float progress = Math.clamp(auroraAge / totalLife, 0.0F, 1.0F);
    // Crisp 4-tick rise into the sky, then slow ethereal dissipation.
    final float envelope =
        auroraAge < 4.0F
            ? (auroraAge / 4.0F)
            : (1.0F - (auroraAge - 4.0F) / Math.max(1.0F, totalLife - 4.0F));
    final float smoothAlpha = Math.clamp(envelope * envelope, 0.0F, 1.0F);
    if (smoothAlpha < 0.015F) {
      return;
    }

    final int baseRgb = isAetherSolar ? AETHER_BASE_RGB : TIDE_BASE_RGB;
    final int midRgb = isAetherSolar ? AETHER_MID_RGB : TIDE_MID_RGB;
    final int topRgb = isAetherSolar ? AETHER_TOP_RGB : TIDE_TOP_RGB;

    // Curtain 1: Wide outer aurora ribbon billowing in the sky above the thrown weapon.
    final float outerBaseY = (float) bladeYOffset + 3.2F + progress * 1.4F;
    final float outerHeight = isAetherSolar ? 14.0F : 11.5F;
    final float outerRadius = isAetherSolar ? (4.8F + progress * 3.8F) : (5.8F - progress * 1.8F);
    submitAuroraLayer(
        poseStack,
        collector,
        outerBaseY,
        outerHeight,
        outerRadius,
        auroraAge * 0.22F,
        isAetherSolar ? 3 : 2,
        isAetherSolar ? 1.45F : 1.75F,
        baseRgb,
        midRgb,
        topRgb,
        smoothAlpha * 0.78F);

    // Curtain 2: Higher parallax inner aurora veil with counter-flowing ripples for real depth.
    final float innerBaseY = (float) bladeYOffset + 5.8F + progress * 2.0F;
    final float innerHeight = isAetherSolar ? 12.5F : 10.0F;
    final float innerRadius = isAetherSolar ? (2.6F + progress * 2.4F) : (3.4F - progress * 1.0F);
    submitAuroraLayer(
        poseStack,
        collector,
        innerBaseY,
        innerHeight,
        innerRadius,
        -auroraAge * 0.28F + 1.8F,
        isAetherSolar ? 4 : 3,
        1.15F,
        baseRgb,
        midRgb,
        topRgb,
        smoothAlpha * 0.62F);
  }

  private static void submitAuroraLayer(
      final PoseStack poseStack,
      final SubmitNodeCollector collector,
      final float baseY,
      final float curtainHeight,
      final float baseRadius,
      final float phase,
      final int primaryWaves,
      final float waveAmp,
      final int baseRgb,
      final int midRgb,
      final int topRgb,
      final float opacityScale) {
    poseStack.pushPose();
    collector.submitCustomGeometry(
        poseStack,
        EMISSIVE_RIBBON,
        (pose, buffer) ->
            emitAuroraMesh(
                pose,
                buffer,
                baseY,
                curtainHeight,
                baseRadius,
                phase,
                primaryWaves,
                waveAmp,
                baseRgb,
                midRgb,
                topRgb,
                opacityScale));
    poseStack.popPose();
  }

  private static void emitAuroraMesh(
      final PoseStack.Pose pose,
      final VertexConsumer buffer,
      final float baseY,
      final float curtainHeight,
      final float baseRadius,
      final float phase,
      final int primaryWaves,
      final float waveAmp,
      final int baseRgb,
      final int midRgb,
      final int topRgb,
      final float opacityScale) {
    final Matrix4f matrix = pose.pose();
    for (int row = 0; row < AURORA_HEIGHT_ROWS; row++) {
      final float v0 = (float) row / AURORA_HEIGHT_ROWS;
      final float v1 = (float) (row + 1) / AURORA_HEIGHT_ROWS;
      final float y0 = baseY + v0 * curtainHeight;
      final float y1 = baseY + v1 * curtainHeight;
      final int rgb0 = sampleAuroraGradient(v0, baseRgb, midRgb, topRgb);
      final int rgb1 = sampleAuroraGradient(v1, baseRgb, midRgb, topRgb);
      // Softly fade both bottom edge (anchored) and high tips so curtains blend cleanly into sky.
      final float mask0 = verticalEdgeMask(v0);
      final float mask1 = verticalEdgeMask(v1);

      for (int i = 0; i < AURORA_SEGMENTS; i++) {
        final double a0 = (Math.PI * 2.0 * i) / AURORA_SEGMENTS;
        final double a1 = (Math.PI * 2.0 * (i + 1)) / AURORA_SEGMENTS;

        // Dual-frequency organic wave displacement scaled upward by height mask (V).
        final float disp0 =
            waveAmp
                * ((float) Math.sin(a0 * primaryWaves + phase)
                    + 0.45F * (float) Math.sin(a0 * (primaryWaves + 2) - phase * 1.35F));
        final float disp1 =
            waveAmp
                * ((float) Math.sin(a1 * primaryWaves + phase)
                    + 0.45F * (float) Math.sin(a1 * (primaryWaves + 2) - phase * 1.35F));

        // Vertical aurora "rays" shimmering horizontally along the curtain.
        final float ray0 = 0.52F + 0.48F * (float) Math.sin(a0 * 11.0 + phase * 2.2);
        final float ray1 = 0.52F + 0.48F * (float) Math.sin(a1 * 11.0 + phase * 2.2);

        final float r00 = Math.max(0.4F, baseRadius + disp0 * (0.35F + 0.65F * v0));
        final float r01 = Math.max(0.4F, baseRadius + disp0 * (0.35F + 0.65F * v1));
        final float r10 = Math.max(0.4F, baseRadius + disp1 * (0.35F + 0.65F * v0));
        final float r11 = Math.max(0.4F, baseRadius + disp1 * (0.35F + 0.65F * v1));

        final float cos0 = (float) Math.cos(a0);
        final float sin0 = (float) Math.sin(a0);
        final float cos1 = (float) Math.cos(a1);
        final float sin1 = (float) Math.sin(a1);

        final int alpha00 = Math.clamp((int) (mask0 * ray0 * opacityScale * 255.0F), 0, 255);
        final int alpha01 = Math.clamp((int) (mask1 * ray0 * opacityScale * 255.0F), 0, 255);
        final int alpha10 = Math.clamp((int) (mask0 * ray1 * opacityScale * 255.0F), 0, 255);
        final int alpha11 = Math.clamp((int) (mask1 * ray1 * opacityScale * 255.0F), 0, 255);

        final float u0 = (float) i / AURORA_SEGMENTS;
        final float u1 = (float) (i + 1) / AURORA_SEGMENTS;

        emitVertex(buffer, matrix, pose, cos0 * r00, y0, sin0 * r00, rgb0, alpha00, u0, 0.5F);
        emitVertex(buffer, matrix, pose, cos0 * r01, y1, sin0 * r01, rgb1, alpha01, u0, 0.5F);
        emitVertex(buffer, matrix, pose, cos1 * r11, y1, sin1 * r11, rgb1, alpha11, u1, 0.5F);
        emitVertex(buffer, matrix, pose, cos1 * r10, y0, sin1 * r10, rgb0, alpha10, u1, 0.5F);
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

  private static float verticalEdgeMask(final float v) {
    // Peaks bright near v = 0.22 (lower aurora crown) and fades smoothly to 0 at v = 0 and v = 1.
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
