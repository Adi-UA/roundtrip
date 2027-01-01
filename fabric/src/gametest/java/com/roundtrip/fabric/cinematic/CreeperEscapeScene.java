package com.roundtrip.fabric.cinematic;

import com.roundtrip.boomerang.BoomerangEntity;
import com.roundtrip.boomerang.BoomerangItem;
import com.roundtrip.fabric.cinematic.CinematicDirector.CameraCut;
import com.roundtrip.registry.ModItems;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Scene 2: zombies and a lit creeper corner the hero in a jungle temple. The hero banks a Jade
 * Chakram off the wall and blinks to it just before the creeper blows up among the zombies.
 */
final class CreeperEscapeScene {
  private static final int TOTAL_TICKS = 80;
  private static final int IGNITE_TICK = 8;
  private static final int THROW_TICK = 25;
  private static final int BLINK_TICK = 35;
  private static final int COUNTER_THROW_TICK = 62;
  private static final double BACKPEDAL_SPEED = 0.10;
  private static final double CREEPER_SPEED = 0.20;

  private final CinematicDirector director;
  private final TestSingleplayerContext world;
  private final BlockPos origin;
  private Mannequin hero;
  private Creeper creeper;
  private BoomerangEntity chakram;

  CreeperEscapeScene(
      final CinematicDirector director,
      final TestSingleplayerContext world,
      final BlockPos origin) {
    this.director = director;
    this.world = world;
    this.origin = origin;
  }

  void shoot() {
    director.resetEntitiesAround(origin);
    world
        .getServer()
        .runOnServer(s -> CinematicSetBuilder.buildJungleTempleStage(s.overworld(), origin));
    director.setAtmosphere(12000, false);
    world.getServer().runOnServer(s -> spawnCast(s.overworld()));

    final List<CameraCut> cuts = cameraCuts();
    director.moveCameraAndSettle(cuts.get(0).spline().sample(0.0), 10);
    director.captureMultiCut(
        "ricochet_blink",
        TOTAL_TICKS,
        tick -> tick >= BLINK_TICK - 3 && tick < BLINK_TICK + 7,
        cuts,
        this::onTick);
  }

  private void spawnCast(final ServerLevel level) {
    hero =
        CinematicActor.spawnFighter(
            level,
            p(0.0, 1.0, 5.0),
            p(0.0, 2.2, 12.0),
            ModItems.THORN_CHAKRAM,
            Items.CHAINMAIL_CHESTPLATE,
            Items.LEATHER_LEGGINGS,
            Items.IRON_BOOTS);
    creeper = CinematicActor.spawnCreeper(level, p(-1.0, 1.0, 9.5), hero);
    CinematicActor.spawnZombie(level, p(-2.6, 1.0, 11.0), hero, true);
    CinematicActor.spawnZombie(level, p(1.3, 1.0, 11.6), hero, false);
    CinematicActor.spawnZombie(level, p(-1.5, 1.0, 13.4), hero, false);
    CinematicActor.spawnZombie(level, p(0.6, 1.0, 14.2), hero, true);
  }

  private List<CameraCut> cameraCuts() {
    return List.of(
        new CameraCut(
            0,
            new CameraSpline(
                List.of(p(2.6, 2.2, 13.0), p(2.4, 2.1, 11.0), p(2.2, 2.0, 9.0)),
                List.of(p(-0.2, 1.9, 5.5), p(-0.2, 1.8, 4.5), p(-0.2, 1.8, 3.5)),
                60,
                54)),
        new CameraCut(
            20,
            new CameraSpline(
                List.of(p(-2.0, 2.9, -0.6), p(-2.2, 2.9, -0.3), p(-2.4, 2.8, 0.0)),
                List.of(p(0.3, 1.9, 5.0), p(0.5, 1.9, 5.5), p(0.6, 1.9, 6.0)),
                60,
                60)),
        new CameraCut(
            32,
            new CameraSpline(
                List.of(p(-3.4, 4.6, 17.6), p(-3.3, 3.8, 17.4), p(-3.0, 2.8, 17.2)),
                List.of(p(0.3, 1.9, 8.0), p(0.6, 1.9, 9.0), p(0.6, 2.0, 10.0)),
                60,
                60)));
  }

  private void onTick(final ServerLevel level, final int tick) {
    CinematicActor.swingAheadOfThrows(hero, tick, THROW_TICK, COUNTER_THROW_TICK);
    if (tick < THROW_TICK) {
      CinematicActor.aimAt(hero, creeper.getEyePosition());
      CinematicActor.runToward(hero, p(0.0, 1.0, 2.0), BACKPEDAL_SPEED);
    }
    if (tick < BLINK_TICK) {
      CinematicActor.runToward(creeper, p(-1.0, 1.0, 4.9), CREEPER_SPEED);
    }
    if (tick == IGNITE_TICK) {
      creeper.ignite();
    } else if (tick == THROW_TICK) {
      chakram =
          CinematicActor.throwWeapon(
              level, hero, (BoomerangItem) ModItems.THORN_CHAKRAM, p(5.0, 2.2, 9.0), 1.15F);
    } else if (tick == BLINK_TICK) {
      if (!chakram.triggerJadeBlink(level, hero)) {
        throw new IllegalStateException("Expected Jade Blink to trigger at tick " + tick);
      }
      CinematicActor.aimAt(hero, p(0.0, 2.0, 24.0));
    } else if (tick == BLINK_TICK + 12) {
      CinematicActor.aimAt(hero, p(0.0, 2.2, 4.0));
    } else if (tick == COUNTER_THROW_TICK) {
      CinematicActor.leapToward(hero, p(0.0, 1.0, 9.0), 0.22, 0.30);
      CinematicActor.throwWeapon(
          level, hero, (BoomerangItem) ModItems.THORN_CHAKRAM, p(0.0, 2.0, 5.0), 1.05F);
    }
  }

  private Vec3 p(final double x, final double y, final double z) {
    return new Vec3(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
  }
}
