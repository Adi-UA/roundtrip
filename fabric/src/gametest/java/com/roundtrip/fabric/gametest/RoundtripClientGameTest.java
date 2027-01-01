package com.roundtrip.fabric.gametest;

import com.roundtrip.client.ArmRingsLayer;
import com.roundtrip.client.BoomerangEffects;
import com.roundtrip.client.BoomerangVisualProfile;
import com.roundtrip.fabric.cinematic.CinematicDirector;
import com.roundtrip.fabric.cinematic.CinematicScenes;
import com.roundtrip.registry.ModItems;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Automated Fabric client test that boots into a real singleplayer world, builds the Roundtrip demo
 * arena, throws multiple weapons, and saves PNG screenshots for visual polish verification. When
 * invoked with {@code -Droundtrip.cinematic=true}, runs the dev-only {@link CinematicDirector} to
 * capture shader-lit showcase footage instead.
 */
public final class RoundtripClientGameTest implements FabricClientGameTest {
  @Override
  public void runTest(final ClientGameTestContext context) {
    assertClientVisualInvariants();
    if (Boolean.getBoolean("roundtrip.cinematic")) {
      runCinematics(context);
      return;
    }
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

  private static void runCinematics(final ClientGameTestContext context) {
    final boolean hd = Boolean.getBoolean("roundtrip.cinematic.hd");
    final int width = hd ? 1920 : 1280;
    final int height = hd ? 1080 : 720;
    final String sceneProp = System.getProperty("roundtrip.cinematic.scene", "").trim();
    final Set<String> filter =
        sceneProp.isEmpty()
            ? Set.of()
            : Arrays.stream(sceneProp.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    final Path outRoot = Path.of("cinematic").toAbsolutePath();

    try (TestSingleplayerContext world = context.worldBuilder().create()) {
      final CinematicDirector director =
          new CinematicDirector(context, world, outRoot, width, height);
      CinematicScenes.runSelected(director, world, filter);
    }
  }

  private static void assertClientVisualInvariants() {
    if (BoomerangEffects.shouldSpawnTrail(1, 25.0)) {
      throw new AssertionError("Trail must stay suppressed during launch tick < 2");
    }
    if (BoomerangEffects.shouldSpawnTrail(20, 6.75)) {
      throw new AssertionError("Trail must stay suppressed just inside 2.6-block camera radius");
    }
    if (!BoomerangEffects.shouldSpawnTrail(20, 6.77)) {
      throw new AssertionError("Trail must spawn once past 2.6-block camera radius");
    }
    if (!BoomerangVisualProfile.forItem(ModItems.LIGHT_DISC).hasAfterimage()
        || !BoomerangVisualProfile.forItem(ModItems.LIGHT_DISC).fullBright()) {
      throw new AssertionError("Light Disc visual profile must enable afterimages and full-bright");
    }
    if (BoomerangVisualProfile.forItem(ModItems.WOODEN_BOOMERANG).hasAfterimage()
        || BoomerangVisualProfile.forItem(ModItems.WOODEN_BOOMERANG).fullBright()) {
      throw new AssertionError("Wooden Boomerang must stay grounded (no afterimage or glow)");
    }
    if (ArmRingsLayer.ringCountForItem(ModItems.THORN_CHAKRAM) != 1
        || ArmRingsLayer.ringCountForItem(ModItems.PRISMARINE_DISC) != 2
        || ArmRingsLayer.ringCountForItem(ModItems.LIGHT_DISC) != 3
        || ArmRingsLayer.ringCountForItem(ModItems.WOODEN_BOOMERANG) != 0) {
      throw new AssertionError("Arm ring counts must be 1/2/3 for Jade/Tideglass/Aether");
    }
    if (Math.abs(ArmRingsLayer.ringHalfHeightFor(1) - 0.042F) > 1e-6F
        || Math.abs(ArmRingsLayer.ringHalfHeightFor(2) - 0.051F) > 1e-6F
        || Math.abs(ArmRingsLayer.ringHalfHeightFor(3) - 0.060F) > 1e-6F) {
      throw new AssertionError("Arm ring half-heights must match spec widths 0.084/0.102/0.120");
    }
    if (Math.max(
            ArmRingsLayer.ringCountForItem(ModItems.THORN_CHAKRAM),
            ArmRingsLayer.ringCountForItem(ModItems.LIGHT_DISC))
        != 3) {
      throw new AssertionError("Dual-wielding ring weapons must resolve to highest tier");
    }
  }
}
