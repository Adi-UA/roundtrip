package com.roundtrip.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.roundtrip.Roundtrip;
import com.roundtrip.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/**
 * Renders luminous concentric rings orbiting each arm of a player holding high-tier weapons: 1 jade
 * ring for Jade Chakram, 2 aqua rings for Tideglass Disc, and 3 starlight-gold rings for Aether
 * Disc. Uses standard emissive entity rendering so it stays compatible with Sodium and Iris
 * shaders.
 */
public final class ArmRingsLayer extends RenderLayer<PlayerRenderState, PlayerModel> {
  private static final ResourceLocation RING_TEXTURE = Roundtrip.id("textures/misc/arm_ring.png");
  private static final RenderType RING_RENDER_TYPE =
      RenderType.entityTranslucentEmissive(RING_TEXTURE);

  private static final int RING_SEGMENTS = 20;
  private static final float RING_RADIUS = 0.24F;
  private static final float ONE_RING_HALF_HEIGHT = 0.042F;
  private static final float HALF_HEIGHT_PER_EXTRA_RING = 0.009F;
  private static final float FIRST_RING_Y = 0.22F;
  private static final float RING_Y_SPACING = 0.15F;
  private static final float RING_TILT_DEGREES = 11.0F;
  private static final float RING_SPIN_SPEED = 5.5F;

  private static final int JADE_COLOR = 0x8BD99F;
  private static final int TIDEGLASS_COLOR = 0x94E6E2;
  private static final int AETHER_COLOR = 0xFFF0BD;
  private static final int RING_ALPHA = 215;

  public ArmRingsLayer(final RenderLayerParent<PlayerRenderState, PlayerModel> parent) {
    super(parent);
  }

  @Override
  public void render(
      final PoseStack poseStack,
      final MultiBufferSource buffers,
      final int lightCoords,
      final PlayerRenderState state,
      final float yRot,
      final float xRot) {
    if (state.isInvisible) {
      return;
    }
    final int ringCount = heldRingCount(state);
    if (ringCount <= 0) {
      return;
    }
    final int rgb = ringColorFor(ringCount);
    final PlayerModel model = getParentModel();
    final VertexConsumer buffer = buffers.getBuffer(RING_RENDER_TYPE);
    renderArmRings(poseStack, buffer, model.rightArm, ringCount, rgb, state.ageInTicks, 1.0F);
    renderArmRings(poseStack, buffer, model.leftArm, ringCount, rgb, state.ageInTicks, -1.0F);
  }

  /** Looks the player up by id because this version's render state only keeps baked item models. */
  private static int heldRingCount(final PlayerRenderState state) {
    final ClientLevel level = Minecraft.getInstance().level;
    return level != null && level.getEntity(state.id) instanceof LivingEntity holder
        ? ringCountFor(holder.getMainHandItem(), holder.getOffhandItem())
        : 0;
  }

  public static int ringCountFor(final ItemStack mainOrRight, final ItemStack offOrLeft) {
    return Math.max(ringCountForItem(mainOrRight.getItem()), ringCountForItem(offOrLeft.getItem()));
  }

  public static int ringCountForItem(final Item item) {
    if (item == ModItems.LIGHT_DISC) {
      return 3;
    }
    if (item == ModItems.PRISMARINE_DISC) {
      return 2;
    }
    if (item == ModItems.THORN_CHAKRAM) {
      return 1;
    }
    return 0;
  }

  /** Every band in a set gets wider as the ring count grows, so a higher tier looks stronger. */
  public static float ringHalfHeightFor(final int ringCount) {
    return ONE_RING_HALF_HEIGHT + (ringCount - 1) * HALF_HEIGHT_PER_EXTRA_RING;
  }

  private static int ringColorFor(final int ringCount) {
    if (ringCount >= 3) {
      return AETHER_COLOR;
    }
    if (ringCount == 2) {
      return TIDEGLASS_COLOR;
    }
    return JADE_COLOR;
  }

  private static void renderArmRings(
      final PoseStack poseStack,
      final VertexConsumer buffer,
      final ModelPart arm,
      final int ringCount,
      final int rgb,
      final float ageInTicks,
      final float spinDir) {
    final int r = (rgb >> 16) & 0xFF;
    final int g = (rgb >> 8) & 0xFF;
    final int b = rgb & 0xFF;
    final float halfHeight = ringHalfHeightFor(ringCount);

    poseStack.pushPose();
    arm.translateAndRotate(poseStack);
    // Offset slightly inward to center around the forearm column.
    final float armCenterX = spinDir > 0.0F ? -0.06F : 0.06F;
    poseStack.translate(armCenterX, 0.0F, 0.0F);

    for (int i = 0; i < ringCount; i++) {
      poseStack.pushPose();
      poseStack.translate(0.0F, FIRST_RING_Y + i * RING_Y_SPACING, 0.0F);
      final float tiltSign = (i % 2 == 0) ? 1.0F : -1.0F;
      poseStack.mulPose(Axis.XP.rotationDegrees(RING_TILT_DEGREES * tiltSign));
      poseStack.mulPose(
          Axis.YP.rotationDegrees(ageInTicks * RING_SPIN_SPEED * spinDir + i * 55.0F));
      final float radius = RING_RADIUS + i * 0.014F;

      emitRingQuadStrip(poseStack.last(), buffer, radius, halfHeight, r, g, b);
      poseStack.popPose();
    }
    poseStack.popPose();
  }

  private static void emitRingQuadStrip(
      final PoseStack.Pose pose,
      final VertexConsumer buffer,
      final float radius,
      final float halfHeight,
      final int r,
      final int g,
      final int b) {
    final Matrix4f matrix = pose.pose();
    for (int i = 0; i < RING_SEGMENTS; i++) {
      final double a0 = (Math.PI * 2.0 * i) / RING_SEGMENTS;
      final double a1 = (Math.PI * 2.0 * (i + 1)) / RING_SEGMENTS;
      final float x0 = (float) (Math.cos(a0) * radius);
      final float z0 = (float) (Math.sin(a0) * radius);
      final float x1 = (float) (Math.cos(a1) * radius);
      final float z1 = (float) (Math.sin(a1) * radius);
      final float u0 = (float) i / RING_SEGMENTS;
      final float u1 = (float) (i + 1) / RING_SEGMENTS;

      emitVertex(buffer, matrix, pose, x0, -halfHeight, z0, r, g, b, u0, 0.0F);
      emitVertex(buffer, matrix, pose, x0, halfHeight, z0, r, g, b, u0, 1.0F);
      emitVertex(buffer, matrix, pose, x1, halfHeight, z1, r, g, b, u1, 1.0F);
      emitVertex(buffer, matrix, pose, x1, -halfHeight, z1, r, g, b, u1, 0.0F);
    }
  }

  private static void emitVertex(
      final VertexConsumer buffer,
      final Matrix4f matrix,
      final PoseStack.Pose pose,
      final float x,
      final float y,
      final float z,
      final int r,
      final int g,
      final int b,
      final float u,
      final float v) {
    buffer
        .addVertex(matrix, x, y, z)
        .setColor(r, g, b, RING_ALPHA)
        .setUv(u, v)
        .setOverlay(OverlayTexture.NO_OVERLAY)
        .setLight(LightTexture.FULL_BRIGHT)
        .setNormal(pose, 0.0F, 1.0F, 0.0F);
  }
}
