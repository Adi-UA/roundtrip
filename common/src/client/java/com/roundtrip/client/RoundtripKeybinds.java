package com.roundtrip.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.roundtrip.boomerang.BoomerangEntity;
import com.roundtrip.registry.ModEntities;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;

/**
 * Client keybind and tick handler for boomerang special abilities (Aether Disc Solar Burst,
 * Tideglass Disc Tidal Vortex, and Jade Chakram Blink).
 */
public final class RoundtripKeybinds {
  private static final double LOCAL_SCAN_DIAMETER = 128.0;

  public static final KeyMapping AETHER_BURST =
      new KeyMapping(
          "key.roundtrip.aether_burst",
          InputConstants.Type.KEYBOARD,
          InputConstants.KEY_R,
          KeyMapping.Category.GAMEPLAY);

  private RoundtripKeybinds() {}

  public static void onClientTick(final Minecraft mc, final Runnable sendSpecialPacket) {
    SkyFlashEffect.tick();
    while (AETHER_BURST.consumeClick()) {
      if (mc.player == null || mc.level == null) {
        continue;
      }
      final int ability = detectEligibleAirborneAbility(mc);
      if (ability == 0) {
        continue;
      }
      if (ability == 1) {
        SkyFlashEffect.triggerGold();
      } else if (ability == 2) {
        SkyFlashEffect.triggerAqua();
      } else {
        SkyFlashEffect.triggerJade();
      }
      sendSpecialPacket.run();
    }
  }

  /**
   * Returns 1 for Aether Disc Solar Burst, 2 for Tideglass Disc Tidal Vortex, 3 for Jade Chakram
   * Blink, or 0 if no eligible weapon is airborne.
   */
  private static int detectEligibleAirborneAbility(final Minecraft mc) {
    final AABB box =
        AABB.ofSize(
            mc.player.position(), LOCAL_SCAN_DIAMETER, LOCAL_SCAN_DIAMETER, LOCAL_SCAN_DIAMETER);
    boolean hasTideglass = false;
    boolean hasJade = false;
    for (final BoomerangEntity entity :
        mc.level.getEntities(ModEntities.BOOMERANG, box, e -> true)) {
      if (entity.canSolarBurst()) {
        return 1;
      }
      if (entity.canTidalVortex()) {
        hasTideglass = true;
      } else if (entity.canJadeBlink()) {
        hasJade = true;
      }
    }
    if (hasTideglass) {
      return 2;
    }
    return hasJade ? 3 : 0;
  }
}
