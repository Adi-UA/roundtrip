package com.roundtrip.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.roundtrip.boomerang.BoomerangEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Draws thrown boomerangs and spinning discs flat, spinning at tier-specific speeds, glowing at
 * full brightness for luminous tiers, trailing afterimages on the Aether Disc, and delegating
 * mythic Solar Burst / Tidal Vortex rings and overhead aurora curtains to {@link BurstVfxRenderer}.
 */
public final class BoomerangRenderer extends EntityRenderer<BoomerangEntity> {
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

  private final ItemRenderer itemRenderer;

  public BoomerangRenderer(final EntityRendererProvider.Context context) {
    super(context);
    this.itemRenderer = context.getItemRenderer();
    this.shadowRadius = SHADOW_RADIUS;
  }

  @Override
  public ResourceLocation getTextureLocation(final BoomerangEntity entity) {
    return InventoryMenu.BLOCK_ATLAS;
  }

  @Override
  public void render(
      final BoomerangEntity entity,
      final float entityYaw,
      final float partialTick,
      final PoseStack poseStack,
      final MultiBufferSource buffers,
      final int packedLight) {
    final BoomerangVisualProfile profile =
        BoomerangVisualProfile.forItem(entity.renderedItem().getItem());
    final boolean expanded = entity.isExpanded();
    final float ageInTicks = entity.tickCount + partialTick;
    final float burstAge = expanded ? entity.burstAgeTicks() + partialTick : 0.0F;
    // Continuous spin phase with a crisp launch wrist-snap that eases into cruising spin.
    final float launchKick =
        LAUNCH_KICK_DEGREES
            * (1.0F - (float) Math.exp(-Math.max(0.0F, ageInTicks) / LAUNCH_KICK_DECAY_TICKS));
    final float extraBurstSpin =
        expanded
            ? burstAge * profile.spinDegreesPerTick() * (EXPANDED_SPIN_MULTIPLIER - 1.0F)
            : 0.0F;
    final float baseSpin = ageInTicks * profile.spinDegreesPerTick() + launchKick + extraBurstSpin;

    if (!entity.isCaughtVisualOnly()) {
      final Vec3 direction = flightDirection(entity);
      final float scale = BurstVfxRenderer.computeDynamicBladeScale(profile, expanded, burstAge);
      submitBlade(poseStack, buffers, entity, packedLight, direction, Vec3.ZERO, baseSpin, scale);

      if (profile.hasAfterimage()
          && !direction.equals(Vec3.ZERO)
          && ageInTicks >= AFTERIMAGE_MIN_AGE_TICKS) {
        for (int i = 0; i < AFTERIMAGE_OFFSETS.length; i++) {
          submitBlade(
              poseStack,
              buffers,
              entity,
              packedLight,
              direction,
              direction.scale(-AFTERIMAGE_OFFSETS[i]),
              baseSpin - AFTERIMAGE_SPIN_LAG[i],
              scale * AFTERIMAGE_SCALES[i]);
        }
      }
    }

    if (expanded) {
      final Vec3 burstOrigin = entity.clientBurstOrigin();
      final Vec3 burstOffset =
          burstOrigin != null ? burstOrigin.subtract(entity.getPosition(partialTick)) : Vec3.ZERO;
      poseStack.pushPose();
      poseStack.translate(burstOffset.x, burstOffset.y, burstOffset.z);
      BurstVfxRenderer.submitBurst(
          poseStack,
          buffers,
          this.entityRenderDispatcher.cameraOrientation(),
          profile.hasAfterimage(),
          burstAge,
          BLADE_Y_OFFSET);
      poseStack.popPose();
    }
    super.render(entity, entityYaw, partialTick, poseStack, buffers, packedLight);
  }

  /** Returns the unit flight direction, or {@link Vec3#ZERO} when the blade is hovering. */
  private static Vec3 flightDirection(final BoomerangEntity entity) {
    final Vec3 moved = entity.position().subtract(entity.xOld, entity.yOld, entity.zOld);
    final Vec3 motion =
        moved.lengthSqr() > MIN_DIRECTION_SPEED_SQR ? moved : entity.getDeltaMovement();
    return motion.lengthSqr() > MIN_DIRECTION_SPEED_SQR ? motion.normalize() : Vec3.ZERO;
  }

  private void submitBlade(
      final PoseStack poseStack,
      final MultiBufferSource buffers,
      final BoomerangEntity entity,
      final int packedLight,
      final Vec3 direction,
      final Vec3 offset,
      final float spinDegrees,
      final float scale) {
    poseStack.pushPose();
    poseStack.translate(offset.x, BLADE_Y_OFFSET + offset.y, offset.z);
    // Slight aerodynamic pitch bank into climb/dive gives throws physical weight in flight.
    final float pitchBank = (float) Mth.clamp(direction.y * 18.0, -16.0, 16.0);
    poseStack.mulPose(Axis.XP.rotationDegrees(FLIGHT_TILT_DEGREES - pitchBank));
    poseStack.mulPose(Axis.ZP.rotationDegrees(spinDegrees));
    poseStack.scale(scale, scale, scale);
    this.itemRenderer.renderStatic(
        entity.renderedItem(),
        ItemDisplayContext.GROUND,
        packedLight,
        OverlayTexture.NO_OVERLAY,
        poseStack,
        buffers,
        entity.level(),
        entity.getId());
    poseStack.popPose();
  }

  @Override
  public boolean shouldRender(
      final BoomerangEntity entity,
      final Frustum frustum,
      final double cameraX,
      final double cameraY,
      final double cameraZ) {
    return entity.shouldRender(cameraX, cameraY, cameraZ) && frustum.isVisible(cullingBox(entity));
  }

  private static AABB cullingBox(final BoomerangEntity entity) {
    final AABB base = entity.getBoundingBoxForCulling();
    if (!entity.isExpanded()) {
      return base.inflate(1.5);
    }
    final Vec3 origin = entity.clientBurstOrigin();
    final AABB burstBox =
        origin != null ? AABB.ofSize(origin, 56.0, 48.0, 56.0) : base.inflate(28.0);
    return base.inflate(1.5).minmax(burstBox);
  }

  @Override
  protected int getBlockLightLevel(final BoomerangEntity entity, final BlockPos pos) {
    return BoomerangVisualProfile.forItem(entity.renderedItem().getItem()).fullBright()
        ? FULL_BRIGHT_LIGHT
        : super.getBlockLightLevel(entity, pos);
  }
}
