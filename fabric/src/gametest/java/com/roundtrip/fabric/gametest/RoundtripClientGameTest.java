package com.roundtrip.fabric.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Automated Fabric client test that boots into a real singleplayer world, builds the Roundtrip demo
 * arena, throws multiple weapons, and saves PNG screenshots for visual polish verification.
 */
public final class RoundtripClientGameTest implements FabricClientGameTest {
  @Override
  public void runTest(final ClientGameTestContext context) {
    try (TestSingleplayerContext world = context.worldBuilder().create()) {
      world.getServer().runCommand("gamemode creative @p");
      world.getServer().runCommand("time set night");
      world.getServer().runCommand("execute as @p at @s run function roundtrip:demo_arena");
      context.waitTicks(12);

      // 1. Capture the stocked hotbar + demo arena (dark tunnel left, targets center, bounce walls
      // right).
      context.takeScreenshot("roundtrip_arena_and_hotbar");

      // 2. Throw a glowing Light Disc (slot 7 -> index 6) and capture it mid-flight.
      context.getInput().pressKey(options -> options.keyHotbarSlots[6]);
      context.waitTicks(2);
      context.getInput().pressKey(options -> options.keyUse);
      context.waitTicks(4);
      context.takeScreenshot("roundtrip_light_disc_flight");

      // 3. Throw a Flamarang (slot 4 -> index 3) and capture its ember trail mid-flight.
      context.getInput().pressKey(options -> options.keyHotbarSlots[3]);
      context.waitTicks(2);
      context.getInput().pressKey(options -> options.keyUse);
      context.waitTicks(4);
      context.takeScreenshot("roundtrip_flamarang_flight");

      // 4. Throw a Thorn Chakram (slot 5 -> index 4) and capture it spinning mid-flight.
      context.getInput().pressKey(options -> options.keyHotbarSlots[4]);
      context.waitTicks(2);
      context.getInput().pressKey(options -> options.keyUse);
      context.waitTicks(4);
      context.takeScreenshot("roundtrip_thorn_chakram_flight");
    }
  }
}
