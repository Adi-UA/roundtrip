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
    while (AETHER_BURST.consumeClick()) {
      if (mc.player == null || mc.level == null) {
        continue;
      }
      if (hasEligibleAirborneWeapon(mc)) {
        sendSpecialPacket.run();
      }
    }
  }

  private static boolean hasEligibleAirborneWeapon(final Minecraft mc) {
    final AABB box =
        AABB.ofSize(
            mc.player.position(), LOCAL_SCAN_DIAMETER, LOCAL_SCAN_DIAMETER, LOCAL_SCAN_DIAMETER);
    for (final BoomerangEntity entity :
        mc.level.getEntities(ModEntities.BOOMERANG, box, e -> true)) {
      if (entity.canSolarBurst() || entity.canTidalVortex() || entity.canJadeBlink()) {
        return true;
      }
    }
    return false;
  }
}
