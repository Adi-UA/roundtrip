package com.roundtrip.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.roundtrip.Roundtrip;
import com.roundtrip.boomerang.BoomerangEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Draws thrown boomerangs and spinning discs flat, spinning at tier-specific speeds, glowing at
 * full brightness for luminous tiers, trailing afterimages on the Aether Disc, and expanding into
 * colossal shockwave wheels with 3D emissive rings during Solar Burst and Tidal Vortex.
 */
public final class BoomerangRenderer extends EntityRenderer<BoomerangEntity, BoomerangRenderState> {
  private static final Identifier RING_TEXTURE = Roundtrip.id("textures/misc/arm_ring.png");
  private static final RenderType SHOCKWAVE_RENDER_TYPE =
      RenderTypes.entityTranslucentEmissive(RING_TEXTURE);

  private static final float SHADOW_RADIUS = 0.25F;
  private static final float FLIGHT_TILT_DEGREES = 68.0F;
  private static final double BLADE_Y_OFFSET = 0.15;
  private static final int FULL_BRIGHT_LIGHT = 15;
  private static final double MIN_DIRECTION_SPEED_SQR = 1e-4;
  private static final float AFTERIMAGE_MIN_AGE_TICKS = 2.0F;

  private static final float SWELL_DURATION_TICKS = 6.0F;
  private static final float SHOCKWAVE_DURATION_TICKS = 16.0F;
  private static final float EXPANDED_AETHER_SCALE_MULTIPLIER = 3.60F;
  private static final float EXPANDED_VORTEX_SCALE_MULTIPLIER = 2.80F;
  private static final float EXPANDED_SPIN_MULTIPLIER = 2.10F;
  private static final int SHOCKWAVE_SEGMENTS = 36;
  private static final float SHOCKWAVE_BAND_HALF_HEIGHT = 0.24F;
  private static final int AETHER_RING_RGB = 0xFFF0B3;
  private static final int VORTEX_RING_RGB = 0x7CE6E0;

  private static final double[] AFTERIMAGE_OFFSETS = {0.24, 0.48};
  private static final float[] AFTERIMAGE_SCALES = {0.82F, 0.62F};
  private static final float[] AFTERIMAGE_SPIN_LAG = {26.0F, 52.0F};

  private final ItemModelResolver itemModelResolver;

  public BoomerangRenderer(final EntityRendererProvider.Context context) {
    super(context);
    this.itemModelResolver = context.getItemModelResolver();
    this.shadowRadius = SHADOW_RADIUS;
  }

  @Override
  public BoomerangRenderState createRenderState() {
    return new BoomerangRenderState();
  }

  @Override
  public void extractRenderState(
      final BoomerangEntity entity, final BoomerangRenderState state, final float partialTick) {
    super.extractRenderState(entity, state, partialTick);
    final ItemStack rendered = entity.renderedItem();
    state.profile = BoomerangVisualProfile.forItem(rendered.getItem());
    state.expanded = entity.isExpanded();
    state.burstAge = state.expanded ? entity.burstAgeTicks() + partialTick : 0.0F;
    this.itemModelResolver.updateForNonLiving(
        state.item, rendered, ItemDisplayContext.GROUND, entity);

    double dx = entity.getX() - entity.xOld;
    double dy = entity.getY() - entity.yOld;
    double dz = entity.getZ() - entity.zOld;
    double lenSqr = dx * dx + dy * dy + dz * dz;
    if (lenSqr <= MIN_DIRECTION_SPEED_SQR) {
      final Vec3 vel = entity.getDeltaMovement();
      dx = vel.x;
      dy = vel.y;
      dz = vel.z;
      lenSqr = dx * dx + dy * dy + dz * dz;
    }
    if (lenSqr > MIN_DIRECTION_SPEED_SQR) {
      final double invLen = 1.0 / Math.sqrt(lenSqr);
      state.dirX = dx * invLen;
      state.dirY = dy * invLen;
      state.dirZ = dz * invLen;
      state.hasTrailDirection = true;
    } else {
      state.hasTrailDirection = false;
    }
  }

  @Override
  public void submit(
      final BoomerangRenderState state,
      final PoseStack poseStack,
      final SubmitNodeCollector collector,
      final CameraRenderState camera) {
    final BoomerangVisualProfile profile = state.profile;
    final float spinRate =
        state.expanded
            ? profile.spinDegreesPerTick() * EXPANDED_SPIN_MULTIPLIER
            : profile.spinDegreesPerTick();
    final float scale = computeRenderScale(profile, state.expanded, state.burstAge);
    final float baseSpin = state.ageInTicks * spinRate;

    submitBlade(poseStack, collector, state, 0.0, BLADE_Y_OFFSET, 0.0, baseSpin, scale);

    if (profile.hasAfterimage()
        && state.hasTrailDirection
        && state.ageInTicks >= AFTERIMAGE_MIN_AGE_TICKS) {
      for (int i = 0; i < AFTERIMAGE_OFFSETS.length; i++) {
        final double back = AFTERIMAGE_OFFSETS[i];
        submitBlade(
            poseStack,
            collector,
            state,
            -state.dirX * back,
            BLADE_Y_OFFSET - state.dirY * back,
            -state.dirZ * back,
            baseSpin - AFTERIMAGE_SPIN_LAG[i],
            scale * AFTERIMAGE_SCALES[i]);
      }
    }

    if (state.expanded && state.burstAge < SHOCKWAVE_DURATION_TICKS) {
      submitShockwaveRings(poseStack, collector, profile.hasAfterimage(), state.burstAge);
    }
    super.submit(state, poseStack, collector, camera);
  }

  private static float computeRenderScale(
      final BoomerangVisualProfile profile, final boolean expanded, final float burstAge) {
    if (!expanded) {
      return profile.renderScale();
    }
    final float targetMult =
        profile.hasAfterimage()
            ? EXPANDED_AETHER_SCALE_MULTIPLIER
            : EXPANDED_VORTEX_SCALE_MULTIPLIER;
    // Smooth cubic ease-out swell from normal scale to colossal mythic disc.
    final float t = Math.clamp(burstAge / SWELL_DURATION_TICKS, 0.0F, 1.0F);
    final float eased = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
    return profile.renderScale() * (1.0F + (targetMult - 1.0F) * eased);
  }

  private static void submitShockwaveRings(
      final PoseStack poseStack,
      final SubmitNodeCollector collector,
      final boolean isAetherSolarBurst,
      final float burstAge) {
    final float progress = Math.clamp(burstAge / SHOCKWAVE_DURATION_TICKS, 0.0F, 1.0F);
    final float eased = 1.0F - (1.0F - progress) * (1.0F - progress);
    final float fade = (1.0F - progress) * (1.0F - progress);
    final int alpha = Math.clamp((int) (fade * 235.0F), 0, 255);
    if (alpha <= 2) {
      return;
    }

    final int rgb = isAetherSolarBurst ? AETHER_RING_RGB : VORTEX_RING_RGB;
    final int r = (rgb >> 16) & 0xFF;
    final int g = (rgb >> 8) & 0xFF;
    final int b = rgb & 0xFF;

    // Solar Burst rings erupt outward to 7.5 blocks; Tidal Vortex rings sweep inward from 7.0.
    final float outerRadius = isAetherSolarBurst ? (0.9F + eased * 6.6F) : (7.0F - eased * 5.8F);
    final float innerRadius = isAetherSolarBurst ? (0.6F + eased * 4.4F) : (4.8F - eased * 3.8F);

    submitRing(poseStack, collector, outerRadius, 0.0F, burstAge * 8.0F, r, g, b, alpha);
    submitRing(poseStack, collector, innerRadius, 32.0F, -burstAge * 12.0F, r, g, b, alpha);
  }

  private static void submitRing(
      final PoseStack poseStack,
      final SubmitNodeCollector collector,
      final float radius,
      final float tiltDegrees,
      final float spinDegrees,
      final int r,
      final int g,
      final int b,
      final int alpha) {
    poseStack.pushPose();
    poseStack.translate(0.0, BLADE_Y_OFFSET, 0.0);
    poseStack.rotateDegrees(Axis.XP, tiltDegrees);
    poseStack.rotateDegrees(Axis.YP, spinDegrees);
    collector.submitCustomGeometry(
        poseStack,
        SHOCKWAVE_RENDER_TYPE,
        (pose, buffer) -> emitShockwaveStrip(pose, buffer, radius, r, g, b, alpha));
    poseStack.popPose();
  }

  private static void emitShockwaveStrip(
      final PoseStack.Pose pose,
      final VertexConsumer buffer,
      final float radius,
      final int r,
      final int g,
      final int b,
      final int alpha) {
    final Matrix4f matrix = pose.pose();
    for (int i = 0; i < SHOCKWAVE_SEGMENTS; i++) {
      final double a0 = (Math.PI * 2.0 * i) / SHOCKWAVE_SEGMENTS;
      final double a1 = (Math.PI * 2.0 * (i + 1)) / SHOCKWAVE_SEGMENTS;
      final float x0 = (float) (Math.cos(a0) * radius);
      final float z0 = (float) (Math.sin(a0) * radius);
      final float x1 = (float) (Math.cos(a1) * radius);
      final float z1 = (float) (Math.sin(a1) * radius);
      final float u0 = (float) i / SHOCKWAVE_SEGMENTS;
      final float u1 = (float) (i + 1) / SHOCKWAVE_SEGMENTS;

      emitRingVertex(
          buffer, matrix, pose, x0, -SHOCKWAVE_BAND_HALF_HEIGHT, z0, r, g, b, alpha, u0, 0.0F);
      emitRingVertex(
          buffer, matrix, pose, x0, SHOCKWAVE_BAND_HALF_HEIGHT, z0, r, g, b, alpha, u0, 1.0F);
      emitRingVertex(
          buffer, matrix, pose, x1, SHOCKWAVE_BAND_HALF_HEIGHT, z1, r, g, b, alpha, u1, 1.0F);
      emitRingVertex(
          buffer, matrix, pose, x1, -SHOCKWAVE_BAND_HALF_HEIGHT, z1, r, g, b, alpha, u1, 0.0F);
    }
  }

  private static void emitRingVertex(
      final VertexConsumer buffer,
      final Matrix4f matrix,
      final PoseStack.Pose pose,
      final float x,
      final float y,
      final float z,
      final int r,
      final int g,
      final int b,
      final int alpha,
      final float u,
      final float v) {
    buffer
        .addVertex(matrix, x, y, z)
        .setColor(r, g, b, alpha)
        .setUv(u, v)
        .setOverlay(OverlayTexture.NO_OVERLAY)
        .setLight(LightCoordsUtil.FULL_BRIGHT)
        .setNormal(pose, 0.0F, 1.0F, 0.0F);
  }

  private static void submitBlade(
      final PoseStack poseStack,
      final SubmitNodeCollector collector,
      final BoomerangRenderState state,
      final double offsetX,
      final double offsetY,
      final double offsetZ,
      final float spinDegrees,
      final float scale) {
    poseStack.pushPose();
    poseStack.translate(offsetX, offsetY, offsetZ);
    poseStack.rotateDegrees(Axis.XP, FLIGHT_TILT_DEGREES);
    poseStack.rotateDegrees(Axis.ZP, spinDegrees);
    poseStack.scale(scale, scale, scale);
    state.item.submit(
        poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
    poseStack.popPose();
  }

  @Override
  protected AABB getBoundingBoxForCulling(final BoomerangEntity entity, final float partialTicks) {
    final double inflate = entity.isExpanded() ? 8.5 : 1.5;
    return super.getBoundingBoxForCulling(entity, partialTicks).inflate(inflate);
  }

  @Override
  protected int getBlockLightLevel(final BoomerangEntity entity, final BlockPos pos) {
    return BoomerangVisualProfile.forItem(entity.renderedItem().getItem()).fullBright()
        ? FULL_BRIGHT_LIGHT
        : super.getBlockLightLevel(entity, pos);
  }
}
