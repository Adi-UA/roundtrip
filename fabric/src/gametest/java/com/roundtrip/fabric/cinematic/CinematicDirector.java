package com.roundtrip.fabric.cinematic;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.IntPredicate;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Dev-only multi-cut cinematic camera and frame-stepped capture director. Captures 60fps frames
 * with C2-continuous slow-motion speed ramps and dynamic light-block flashes.
 */
public final class CinematicDirector {
  private final ClientGameTestContext context;
  private final TestSingleplayerContext world;
  private final Path outputRoot;
  private final int width;
  private final int height;

  public CinematicDirector(
      final ClientGameTestContext context,
      final TestSingleplayerContext world,
      final Path outputRoot,
      final int width,
      final int height) {
    this.context = context;
    this.world = world;
    this.outputRoot = outputRoot;
    this.width = width;
    this.height = height;
  }

  /** Prepares spectator camera mode and hides all HUD elements. */
  public void beginSession() {
    world.getServer().runCommand("gamemode spectator @p");
    context.runOnClient(
        mc -> {
          mc.options.bobView().set(false);
          mc.options.fovEffectScale().set(0.0);
        });
    context.getInput().pressKey(options -> options.keyToggleGui);
    context.waitTicks(4);
  }

  /** Clears all non-player entities around {@code origin} before setting up a new scene. */
  public void resetEntitiesAround(final BlockPos origin) {
    world
        .getServer()
        .runOnServer(
            server -> {
              final ServerLevel level = server.overworld();
              final AABB area = AABB.ofSize(Vec3.atCenterOf(origin), 96.0, 64.0, 96.0);
              for (final Entity entity :
                  level.getEntities((Entity) null, area, e -> !(e instanceof ServerPlayer))) {
                entity.discard();
              }
            });
    context.waitTicks(2);
  }

  /** Sets exact time of day and weather for high-contrast directional shader lighting. */
  public void setAtmosphere(final int timeOfDay, final boolean rain) {
    world.getServer().runCommand("time set " + timeOfDay);
    world.getServer().runCommand(rain ? "weather rain 999999" : "weather clear 999999");
    // Skip the slow fade so rain from one scene never shows up in the next.
    world.getServer().runOnServer(server -> server.overworld().setRainLevel(rain ? 1.0F : 0.0F));
    context.waitTicks(6);
  }

  /** Moves the spectator camera immediately to {@code pose} and lets chunks & shaders settle. */
  public void moveCameraAndSettle(final CameraSpline.Pose pose, final int settleTicks) {
    syncCameraPose(pose, true);
    context.waitTicks(settleTicks);
  }

  /**
   * Places or clears an invisible level-15 light block so shader scenes physically flash on blast.
   */
  public static void setFlashLight(final ServerLevel level, final BlockPos pos, final boolean on) {
    if (on) {
      level.setBlock(pos, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15), 2);
    } else if (level.getBlockState(pos).is(Blocks.LIGHT)) {
      level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
    }
  }

  /** Defines one camera cut inside a multi-cut scene (startTick inclusive, spline for that cut). */
  public record CameraCut(int startTick, CameraSpline spline) {}

  /**
   * Captures a multi-cut or continuous-arc choreographed scene using C2-continuous speed ramping
   * into and out of slow-motion windows so pacing eases naturally without abrupt speed cuts.
   */
  public int captureMultiCut(
      final String sceneName,
      final int totalTicks,
      final IntPredicate isSlowMoTick,
      final List<CameraCut> cuts,
      final BiConsumer<ServerLevel, Integer> onServerTick) {
    final Path sceneDir = outputRoot.resolve(sceneName);
    cleanDirectory(sceneDir);
    final SpeedRamp speedRamp = SpeedRamp.fromPredicate(totalTicks, isSlowMoTick);

    int frameIdx = 0;
    int activeCutIdx = 0;
    int currentTick = 0;
    int lastSyncedServerTick = -1;
    double simTime = 0.0;
    // Freeze the simulation clock so shader screenshot time never drifts server physics!
    world.getServer().runOnServer(server -> server.tickRateManager().setFrozen(true));
    context.waitTicks(2);
    try {
      world.getServer().runOnServer(server -> onServerTick.accept(server.overworld(), 0));
      while (simTime < totalTicks) {
        final int targetTick = (int) Math.floor(simTime);
        while (currentTick < targetTick) {
          world.getServer().runOnServer(server -> server.tickRateManager().stepGameIfPaused(1));
          context.waitTicks(2);
          currentTick++;
          if (currentTick < totalTicks) {
            final int tickForHook = currentTick;
            world
                .getServer()
                .runOnServer(server -> onServerTick.accept(server.overworld(), tickForHook));
          }
        }
        while (activeCutIdx + 1 < cuts.size()
            && currentTick >= cuts.get(activeCutIdx + 1).startTick()) {
          activeCutIdx++;
        }
        final CameraCut cut = cuts.get(activeCutIdx);
        final int cutEnd =
            activeCutIdx + 1 < cuts.size() ? cuts.get(activeCutIdx + 1).startTick() : totalTicks;
        final int cutDuration = Math.max(1, cutEnd - cut.startTick());

        final float dt = (float) Math.clamp(simTime - currentTick, 0.0, 0.999);
        final double u = (simTime - cut.startTick()) / cutDuration;
        final CameraSpline.Pose pose = cut.spline().sample(u);
        final boolean syncServer = currentTick != lastSyncedServerTick;
        lastSyncedServerTick = currentTick;
        syncCameraPose(pose, syncServer);

        final String name = String.format("frame_%04d", frameIdx++);
        context.takeScreenshot(
            TestScreenshotOptions.of(name)
                .disableCounterPrefix()
                .withDeltaTicks(dt)
                .withSize(width, height)
                .withDestinationDir(sceneDir));

        simTime += speedRamp.ticksPerFrameAt(simTime);
      }
    } finally {
      world.getServer().runOnServer(server -> server.tickRateManager().setFrozen(false));
    }
    return frameIdx;
  }

  private void syncCameraPose(final CameraSpline.Pose pose, final boolean syncServer) {
    if (syncServer) {
      world
          .getServer()
          .runOnServer(
              server -> {
                for (final ServerPlayer player : server.getPlayerList().getPlayers()) {
                  player.teleportTo(pose.position().x, pose.position().y, pose.position().z);
                  player.setYRot(pose.yaw());
                  player.setXRot(pose.pitch());
                }
              });
    }
    context.runOnClient(
        mc -> {
          mc.options.fov().set(pose.fov());
          final LocalPlayer player = mc.player;
          if (player != null) {
            player.setPos(pose.position().x, pose.position().y, pose.position().z);
            player.xo = pose.position().x;
            player.yo = pose.position().y;
            player.zo = pose.position().z;
            player.setYRot(pose.yaw());
            player.yRotO = pose.yaw();
            player.yHeadRot = pose.yaw();
            player.yHeadRotO = pose.yaw();
            player.setXRot(pose.pitch());
            player.xRotO = pose.pitch();
          }
        });
  }

  private static void cleanDirectory(final Path dir) {
    try {
      if (Files.exists(dir)) {
        try (Stream<Path> walk = Files.walk(dir)) {
          walk.sorted(Comparator.reverseOrder())
              .forEach(
                  p -> {
                    try {
                      Files.deleteIfExists(p);
                    } catch (final IOException ignored) {
                    }
                  });
        }
      }
      Files.createDirectories(dir);
    } catch (final IOException e) {
      throw new RuntimeException("Failed to prepare cinematic output dir " + dir, e);
    }
  }
}
