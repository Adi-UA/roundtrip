package com.roundtrip.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.roundtrip.boomerang.BoomerangEntity;
import com.roundtrip.registry.ModItems;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ThrownItemRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;

/**
 * Draws thrown boomerangs and spinning discs flat, spinning rapidly in 3D space, and glowing at
 * full brightness in dark caves for luminous tiers.
 */
public final class BoomerangRenderer
    extends EntityRenderer<BoomerangEntity, ThrownItemRenderState> {
  private static final float SHADOW_RADIUS = 0.25F;
  private static final float RENDER_SCALE = 1.35F;
  private static final float SPIN_DEGREES_PER_TICK = 48.0F;
  private static final float FLIGHT_TILT_DEGREES = 68.0F;
  private static final int FULL_BRIGHT_LIGHT = 15;

  private final ItemModelResolver itemModelResolver;

  public BoomerangRenderer(final EntityRendererProvider.Context context) {
    super(context);
    this.itemModelResolver = context.getItemModelResolver();
    this.shadowRadius = SHADOW_RADIUS;
  }

  @Override
  public ThrownItemRenderState createRenderState() {
    return new ThrownItemRenderState();
  }

  @Override
  public void extractRenderState(
      final BoomerangEntity entity, final ThrownItemRenderState state, final float partialTick) {
    super.extractRenderState(entity, state, partialTick);
    this.itemModelResolver.updateForNonLiving(
        state.item, entity.renderedItem(), ItemDisplayContext.GROUND, entity);
  }

  @Override
  public void submit(
      final ThrownItemRenderState state,
      final PoseStack poseStack,
      final SubmitNodeCollector collector,
      final CameraRenderState camera) {
    poseStack.pushPose();
    poseStack.translate(0.0, 0.15, 0.0);
    poseStack.rotateDegrees(Axis.XP, FLIGHT_TILT_DEGREES);
    poseStack.rotateDegrees(Axis.ZP, state.ageInTicks * SPIN_DEGREES_PER_TICK);
    poseStack.scale(RENDER_SCALE, RENDER_SCALE, RENDER_SCALE);
    state.item.submit(
        poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
    poseStack.popPose();
    super.submit(state, poseStack, collector, camera);
  }

  @Override
  protected AABB getBoundingBoxForCulling(final BoomerangEntity entity, final float partialTicks) {
    return super.getBoundingBoxForCulling(entity, partialTicks).inflate(1.5);
  }

  @Override
  protected int getBlockLightLevel(final BoomerangEntity entity, final BlockPos pos) {
    return isLuminous(entity.renderedItem().getItem())
        ? FULL_BRIGHT_LIGHT
        : super.getBlockLightLevel(entity, pos);
  }

  private static boolean isLuminous(final Item item) {
    return item == ModItems.ENCHANTED_BOOMERANG
        || item == ModItems.ICE_BOOMERANG
        || item == ModItems.FLAMARANG
        || item == ModItems.PRISMARINE_DISC
        || item == ModItems.LIGHT_DISC;
  }
}
