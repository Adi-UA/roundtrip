package com.roundtrip.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.roundtrip.boomerang.BoomerangEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Draws thrown boomerangs and spinning discs flat, spinning at tier-specific speeds, glowing at
 * full brightness for luminous tiers, trailing afterimages on the Aether Disc, and delegating
 * mythic Solar Burst / Tidal Vortex rings and overhead aurora curtains to {@link BurstVfxRenderer}.
 */
public final class BoomerangRenderer extends EntityRenderer<BoomerangEntity, BoomerangRenderState> {
  private static final float SHADOW_RADIUS = 0.25F;
  private static final float FLIGHT_TILT_DEGREES = 68.0F;
  private static final float LAUNCH_KICK_DEGREES = 95.0F;
  private static final float LAUNCH_KICK_DECAY_TICKS = 6.0F;
  private static final double BLADE_Y_OFFSET = 0.15;
  private static final int FULL_BRIGHT_LIGHT = 15;
  private static final double MIN_DIRECTION_SPEED_SQR = 1e-4;
  private static final float AFTERIMAGE_MIN_AGE_TICKS = 2.0F;
  private static final float EXPANDED_SPIN_MULTIPLIER = 2.15F;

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
    state.caughtVisualOnly = entity.isCaughtVisualOnly();
    state.burstAge = state.expanded ? entity.burstAgeTicks() + partialTick : 0.0F;
    final Vec3 burstOrigin = entity.clientBurstOrigin();
    if (state.expanded && burstOrigin != null) {
      state.burstOffsetX = burstOrigin.x - state.x;
      state.burstOffsetY = burstOrigin.y - state.y;
      state.burstOffsetZ = burstOrigin.z - state.z;
    } else {
      state.burstOffsetX = 0.0;
      state.burstOffsetY = 0.0;
      state.burstOffsetZ = 0.0;
    }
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
  public void render(
      final BoomerangRenderState state,
      final PoseStack poseStack,
      final MultiBufferSource buffers,
      final int packedLight) {
    final BoomerangVisualProfile profile = state.profile;
    // Continuous spin phase with a crisp launch wrist-snap that eases into cruising spin.
    final float launchKick =
        LAUNCH_KICK_DEGREES
            * (1.0F
                - (float) Math.exp(-Math.max(0.0F, state.ageInTicks) / LAUNCH_KICK_DECAY_TICKS));
    final float extraBurstSpin =
        state.expanded
            ? state.burstAge * profile.spinDegreesPerTick() * (EXPANDED_SPIN_MULTIPLIER - 1.0F)
            : 0.0F;
    final float baseSpin =
        state.ageInTicks * profile.spinDegreesPerTick() + launchKick + extraBurstSpin;

    if (!state.caughtVisualOnly) {
      final float scale =
          BurstVfxRenderer.computeDynamicBladeScale(profile, state.expanded, state.burstAge);
      renderBlade(
          poseStack, buffers, packedLight, state, 0.0, BLADE_Y_OFFSET, 0.0, baseSpin, scale);

      if (profile.hasAfterimage()
          && state.hasTrailDirection
          && state.ageInTicks >= AFTERIMAGE_MIN_AGE_TICKS) {
        for (int i = 0; i < AFTERIMAGE_OFFSETS.length; i++) {
          final double back = AFTERIMAGE_OFFSETS[i];
          renderBlade(
              poseStack,
              buffers,
              packedLight,
              state,
              -state.dirX * back,
              BLADE_Y_OFFSET - state.dirY * back,
              -state.dirZ * back,
              baseSpin - AFTERIMAGE_SPIN_LAG[i],
              scale * AFTERIMAGE_SCALES[i]);
        }
      }
    }

    if (state.expanded) {
      poseStack.pushPose();
      poseStack.translate(state.burstOffsetX, state.burstOffsetY, state.burstOffsetZ);
      BurstVfxRenderer.renderBurst(
          poseStack,
          buffers,
          entityRenderDispatcher.cameraOrientation(),
          profile.hasAfterimage(),
          state.burstAge,
          BLADE_Y_OFFSET);
      poseStack.popPose();
    }
    super.render(state, poseStack, buffers, packedLight);
  }

  private static void renderBlade(
      final PoseStack poseStack,
      final MultiBufferSource buffers,
      final int packedLight,
      final BoomerangRenderState state,
      final double offsetX,
      final double offsetY,
      final double offsetZ,
      final float spinDegrees,
      final float scale) {
    poseStack.pushPose();
    poseStack.translate(offsetX, offsetY, offsetZ);
    // Slight aerodynamic pitch bank into climb/dive gives throws physical weight in flight.
    final float pitchBank =
        state.hasTrailDirection ? (float) Math.clamp(state.dirY * 18.0, -16.0, 16.0) : 0.0F;
    poseStack.mulPose(Axis.XP.rotationDegrees(FLIGHT_TILT_DEGREES - pitchBank));
    poseStack.mulPose(Axis.ZP.rotationDegrees(spinDegrees));
    poseStack.scale(scale, scale, scale);
    state.item.render(poseStack, buffers, packedLight, OverlayTexture.NO_OVERLAY);
    poseStack.popPose();
  }

  @Override
  protected AABB getBoundingBoxForCulling(final BoomerangEntity entity) {
    final AABB base = super.getBoundingBoxForCulling(entity).inflate(1.5);
    if (!entity.isExpanded()) {
      return base;
    }
    final Vec3 origin = entity.clientBurstOrigin();
    final AABB burstBox =
        origin != null
            ? AABB.ofSize(origin, 56.0, 48.0, 56.0)
            : super.getBoundingBoxForCulling(entity).inflate(28.0);
    return base.minmax(burstBox);
  }

  @Override
  protected int getBlockLightLevel(final BoomerangEntity entity, final BlockPos pos) {
    return BoomerangVisualProfile.forItem(entity.renderedItem().getItem()).fullBright()
        ? FULL_BRIGHT_LIGHT
        : super.getBlockLightLevel(entity, pos);
  }
}
