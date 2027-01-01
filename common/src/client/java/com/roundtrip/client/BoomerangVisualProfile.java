package com.roundtrip.client;

import com.roundtrip.registry.ModItems;
import java.util.Objects;
import net.minecraft.world.item.Item;

/**
 * Per-weapon visual silhouette profile shared by {@link BoomerangRenderer} and {@link
 * BoomerangEffects} so scale, spin speed, lighting, afterimages, and trail themes stay in sync.
 */
public record BoomerangVisualProfile(
    float renderScale,
    float spinDegreesPerTick,
    boolean fullBright,
    boolean hasAfterimage,
    BoomerangTrailStyle trailStyle) {

  private static final BoomerangVisualProfile WOODEN =
      new BoomerangVisualProfile(1.20F, 38.0F, false, false, BoomerangTrailStyle.WIND);

  /** Default visual profile used before an entity's synced item stack is extracted. */
  public static final BoomerangVisualProfile DEFAULT = WOODEN;

  private static final BoomerangVisualProfile ENCHANTED =
      new BoomerangVisualProfile(1.32F, 48.0F, true, false, BoomerangTrailStyle.ARCANE);
  private static final BoomerangVisualProfile ICE =
      new BoomerangVisualProfile(1.34F, 46.0F, true, false, BoomerangTrailStyle.FROST);
  private static final BoomerangVisualProfile FLAMARANG =
      new BoomerangVisualProfile(1.38F, 52.0F, true, false, BoomerangTrailStyle.MOLTEN);
  private static final BoomerangVisualProfile THORN =
      new BoomerangVisualProfile(1.32F, 58.0F, false, false, BoomerangTrailStyle.THORN);
  private static final BoomerangVisualProfile PRISMARINE =
      new BoomerangVisualProfile(1.36F, 56.0F, true, false, BoomerangTrailStyle.PRISMARINE);
  private static final BoomerangVisualProfile LIGHT =
      new BoomerangVisualProfile(1.45F, 72.0F, true, true, BoomerangTrailStyle.RADIANT);

  public BoomerangVisualProfile {
    Objects.requireNonNull(trailStyle, "trailStyle must not be null");
  }

  public static BoomerangVisualProfile forItem(final Item item) {
    if (item == ModItems.LIGHT_DISC) {
      return LIGHT;
    }
    if (item == ModItems.PRISMARINE_DISC) {
      return PRISMARINE;
    }
    if (item == ModItems.THORN_CHAKRAM) {
      return THORN;
    }
    if (item == ModItems.FLAMARANG) {
      return FLAMARANG;
    }
    if (item == ModItems.ICE_BOOMERANG) {
      return ICE;
    }
    if (item == ModItems.ENCHANTED_BOOMERANG) {
      return ENCHANTED;
    }
    return WOODEN;
  }
}
