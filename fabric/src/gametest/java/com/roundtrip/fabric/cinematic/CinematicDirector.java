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
 * with damped micro-camera shake, signed FOV punch-in, climax hitstop holds, and dynamic
 * light-block flashes.
 */
public final class CinematicDirector {
  private static final int NORMAL_SUBFRAMES = 4;
  private static final int SLOW_MO_SUBFRAMES = 10;

  private final ClientGameTestContext context;
  private final TestSingleplayerContext world;
  private final Path outputRoot;
  private final int width;
  private final int height;
  private double shakeAmplitude = 0.0;
  private double fovPunch = 0.0;
  private int hitstopFramesRemaining = 0;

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
   * Injects a damped micro-camera shake, signed FOV punch (negative = punch in!), and climax
   * hitstop hold frames.
   */
  public void triggerImpactImpulse(
      final double shakeAmplitude, final double fovPunch, final int hitstopFrames) {
    this.shakeAmplitude = Math.max(this.shakeAmplitude, shakeAmplitude);
    if (Math.abs(fovPunch) >= Math.abs(this.fovPunch)) {
      this.fovPunch = fovPunch;
    }
    this.hitstopFramesRemaining = Math.max(this.hitstopFramesRemaining, hitstopFrames);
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
   * Captures a multi-cut or continuous-arc choreographed scene with zero artificial shake or
   * hitstop, using sub-tick interpolation (more frames per tick during slow-mo) so every ricochet,
   * arm ring, and burst reads effortlessly.
   */
  public int captureMultiCut(
      final String sceneName,
      final int totalTicks,
      final IntPredicate isSlowMoTick,
      final List<CameraCut> cuts,
      final BiConsumer<ServerLevel, Integer> onServerTick) {
    final Path sceneDir = outputRoot.resolve(sceneName);
    cleanDirectory(sceneDir);

    int frameIdx = 0;
    int activeCutIdx = 0;
    // Freeze the simulation clock so shader screenshot time never drifts server physics!
    world.getServer().runOnServer(server -> server.tickRateManager().setFrozen(true));
    context.waitTicks(2);
    try {
      for (int tick = 0; tick < totalTicks; tick++) {
        final int currentTick = tick;
        while (activeCutIdx + 1 < cuts.size() && tick >= cuts.get(activeCutIdx + 1).startTick()) {
          activeCutIdx++;
        }
        final CameraCut cut = cuts.get(activeCutIdx);
        final int cutEnd =
            activeCutIdx + 1 < cuts.size() ? cuts.get(activeCutIdx + 1).startTick() : totalTicks;
        final int cutDuration = Math.max(1, cutEnd - cut.startTick());

        world
            .getServer()
            .runOnServer(server -> onServerTick.accept(server.overworld(), currentTick));

        final int subFrames = isSlowMoTick.test(tick) ? SLOW_MO_SUBFRAMES : NORMAL_SUBFRAMES;
        for (int s = 0; s < subFrames; s++) {
          final float dt = (float) s / subFrames;
          final double u = ((tick - cut.startTick()) + dt) / cutDuration;
          final CameraSpline.Pose pose = cut.spline().sample(u);
          syncCameraPose(pose, s == 0);
          final String name = String.format("frame_%04d", frameIdx++);
          context.takeScreenshot(
              TestScreenshotOptions.of(name)
                  .disableCounterPrefix()
                  .withDeltaTicks(dt)
                  .withSize(width, height)
                  .withDestinationDir(sceneDir));
        }
        // Advance the simulation by EXACTLY 1 deterministic tick, then let client sync packets.
        world.getServer().runOnServer(server -> server.tickRateManager().stepGameIfPaused(1));
        context.waitTicks(2);
      }
    } finally {
      world.getServer().runOnServer(server -> server.tickRateManager().setFrozen(false));
      this.shakeAmplitude = 0.0;
      this.fovPunch = 0.0;
      this.hitstopFramesRemaining = 0;
    }
    return frameIdx;
  }

  private CameraSpline.Pose applyImpactImpulse(final CameraSpline.Pose base, final int frameIndex) {
    if (shakeAmplitude < 1e-3 && Math.abs(fovPunch) < 0.05) {
      return base;
    }
    final double sx = Math.sin(frameIndex * 2.7) * shakeAmplitude;
    final double sy = Math.cos(frameIndex * 3.9) * shakeAmplitude * 0.75;
    final float yawJitter = (float) (Math.sin(frameIndex * 3.1) * shakeAmplitude * 2.0);
    final float pitchJitter = (float) (Math.cos(frameIndex * 4.3) * shakeAmplitude * 1.6);
    final int punchedFov = Math.clamp((int) Math.round(base.fov() + fovPunch), 36, 95);
    shakeAmplitude *= 0.80;
    fovPunch *= 0.82;
    return new CameraSpline.Pose(
        base.position().add(sx, sy, 0.0),
        base.yaw() + yawJitter,
        base.pitch() + pitchJitter,
        punchedFov);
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
