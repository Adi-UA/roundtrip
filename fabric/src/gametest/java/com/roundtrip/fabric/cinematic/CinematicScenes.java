package com.roundtrip.fabric.cinematic;

import com.roundtrip.boomerang.BoomerangEntity;
import com.roundtrip.boomerang.BoomerangItem;
import com.roundtrip.fabric.cinematic.CinematicDirector.CameraCut;
import com.roundtrip.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Stages the Roundtrip showcase scenes: real mobs chase scripted heroes while each scene uses its
 * own camera style, with slow motion on the key moments.
 */
public final class CinematicScenes {
  private static final BlockPos STAGE_ORIGIN = new BlockPos(0, 120, 0);

  /** Low enough that a single Cinderwing or Glacier hit finishes a mob. */
  private static final float ONE_HIT_HEALTH = 5.0F;

  private CinematicScenes() {}

  public static void runSelected(
      final CinematicDirector director,
      final TestSingleplayerContext world,
      final Set<String> filter) {
    director.beginSession();
    if (shouldRun("bank_shot", filter)) {
      shootBankShot(director, world);
    }
    if (shouldRun("ricochet_blink", filter)) {
      new CreeperEscapeScene(director, world, STAGE_ORIGIN).shoot();
    }
    if (shouldRun("fire_and_ice", filter)) {
      shootFireAndIce(director, world);
    }
    if (shouldRun("tidal_vortex", filter)) {
      shootTidalVortex(director, world);
    }
    if (shouldRun("clash_of_rings", filter)) {
      new DuelScene(director, world, STAGE_ORIGIN).shoot();
    }
    if (shouldRun("solar_burst", filter)) {
      shootSolarBurst(director, world);
    }
  }

  private static boolean shouldRun(final String name, final Set<String> filter) {
    return filter.isEmpty() || filter.contains(name);
  }

  private static Vec3 p(final double x, final double y, final double z) {
    return new Vec3(STAGE_ORIGIN.getX() + x, STAGE_ORIGIN.getY() + y, STAGE_ORIGIN.getZ() + z);
  }

  private static BlockPos bp(final int x, final int y, final int z) {
    return STAGE_ORIGIN.offset(x, y, z);
  }

  /**
   * Scene 1: Golden-hour starter cabin — early-game player defends their front yard with a Wooden
   * Boomerang and Starbound Boomerang against approaching zombies and skeletons.
   */
  private static void shootBankShot(
      final CinematicDirector director, final TestSingleplayerContext world) {
    director.resetEntitiesAround(STAGE_ORIGIN);
    world
        .getServer()
        .runOnServer(s -> CinematicSetBuilder.buildCanyonBankStage(s.overworld(), STAGE_ORIGIN));
    director.setAtmosphere(12150, false);

    final AtomicReference<Mannequin> ranger = new AtomicReference<>();
    world
        .getServer()
        .runOnServer(
            s -> {
              final ServerLevel lvl = s.overworld();
              ranger.set(
                  CinematicActor.spawnFighter(
                      lvl,
                      p(0.0, 1.0, 3.0),
                      p(0.0, 2.0, 11.5),
                      ModItems.WOODEN_BOOMERANG,
                      Items.LEATHER_CHESTPLATE,
                      Items.LEATHER_LEGGINGS,
                      Items.LEATHER_BOOTS));
              // Early-game mobs rushing the starter cabin along the dirt path
              CinematicActor.spawnZombie(lvl, p(-0.5, 1.0, 12.0), ranger.get(), false);
              CinematicActor.spawnZombie(lvl, p(0.9, 1.0, 15.5), ranger.get(), false);
              CinematicActor.spawnArmoredSkeleton(lvl, p(-2.2, 1.0, 20.0), ranger.get());
            });

    // Side tracking shot, over the shoulder, then from behind the mobs back at the cabin.
    final List<CameraCut> cuts =
        List.of(
            new CameraCut(
                0,
                new CameraSpline(
                    List.of(p(-4.4, 2.4, 4.0), p(-4.6, 2.3, 6.0), p(-4.2, 2.2, 8.0)),
                    List.of(p(0.2, 1.9, 6.5), p(-0.2, 1.8, 8.6), p(-0.3, 1.9, 10.0)),
                    60,
                    56)),
            new CameraCut(
                34,
                new CameraSpline(
                    List.of(p(3.0, 2.9, 1.7), p(3.0, 2.8, 2.0), p(2.9, 2.7, 2.4)),
                    List.of(p(0.8, 1.9, 7.0), p(0.6, 1.9, 8.0), p(0.5, 1.9, 8.5)),
                    60,
                    54)),
            new CameraCut(
                60,
                new CameraSpline(
                    List.of(p(-4.2, 1.9, 10.0), p(-4.6, 2.2, 9.4), p(-5.0, 2.8, 9.0)),
                    List.of(p(0.6, 1.9, 5.6), p(0.7, 1.9, 5.6), p(0.6, 1.9, 5.8)),
                    62,
                    60)));
    director.moveCameraAndSettle(cuts.get(0).spline().sample(0.0), 10);

    director.captureMultiCut(
        "bank_shot",
        92,
        tick -> (tick >= 22 && tick < 26) || (tick >= 48 && tick < 52),
        cuts,
        (lvl, tick) -> {
          CinematicActor.swingAheadOfThrows(ranger.get(), tick, 14, 41, 62);
          if (tick == 8) {
            CinematicActor.crouchAnticipate(ranger.get(), true);
          } else if (tick == 14) {
            CinematicActor.leapToward(ranger.get(), p(0.0, 1.0, 6.0), 0.20, 0.24);
            CinematicActor.throwWeapon(
                lvl,
                ranger.get(),
                (BoomerangItem) ModItems.WOODEN_BOOMERANG,
                p(-0.4, 2.1, 10.0),
                0.98F);
          } else if (tick > 24 && tick < 38) {
            CinematicActor.runToward(ranger.get(), p(1.6, 1.0, 3.4), 0.18);
          } else if (tick == 41) {
            CinematicActor.throwWeapon(
                lvl,
                ranger.get(),
                (BoomerangItem) ModItems.ENCHANTED_BOOMERANG,
                p(0.6, 2.1, 9.0),
                1.08F);
          } else if (tick == 62) {
            CinematicActor.leapToward(ranger.get(), p(-1.0, 1.0, 5.0), 0.26, 0.32);
            CinematicActor.throwWeapon(
                lvl,
                ranger.get(),
                (BoomerangItem) ModItems.ENCHANTED_BOOMERANG,
                p(-0.6, 2.1, 9.0),
                1.16F);
          }
        });
  }

  /**
   * Scene 3: Two companions back to back on a snowy twilight bridge, caught in one steady pull-back
   * shot. Glacier Boomerang clears the west side while Cinderwing clears the east.
   */
  private static void shootFireAndIce(
      final CinematicDirector director, final TestSingleplayerContext world) {
    director.resetEntitiesAround(STAGE_ORIGIN);
    world
        .getServer()
        .runOnServer(s -> CinematicSetBuilder.buildSnowyBridgeStage(s.overworld(), STAGE_ORIGIN));
    director.setAtmosphere(12350, false);

    final AtomicReference<Mannequin> fireHero = new AtomicReference<>();
    final AtomicReference<Mannequin> iceHero = new AtomicReference<>();
    world
        .getServer()
        .runOnServer(
            s -> {
              final ServerLevel lvl = s.overworld();
              fireHero.set(
                  CinematicActor.spawnFighter(
                      lvl,
                      p(-0.9, 4.0, 6.0),
                      p(-13.0, 5.2, 6.0),
                      ModItems.FLAMARANG,
                      Items.NETHERITE_CHESTPLATE,
                      Items.NETHERITE_LEGGINGS,
                      Items.NETHERITE_BOOTS));
              iceHero.set(
                  CinematicActor.spawnFighter(
                      lvl,
                      p(0.9, 4.0, 6.0),
                      p(13.0, 5.2, 6.0),
                      ModItems.ICE_BOOMERANG,
                      Items.DIAMOND_CHESTPLATE,
                      Items.DIAMOND_LEGGINGS,
                      Items.DIAMOND_BOOTS));
              // One hit each, so nothing reaches the heroes and every throw pays off.
              for (final double distance : new double[] {7.5, 12.0}) {
                CinematicActor.spawnZombie(lvl, p(-distance, 4.0, 6.0), fireHero.get(), false)
                    .setHealth(ONE_HIT_HEALTH);
                CinematicActor.spawnZombie(lvl, p(distance, 4.0, 6.0), iceHero.get(), false)
                    .setHealth(ONE_HIT_HEALTH);
              }
            });

    final List<CameraCut> cuts =
        List.of(
            new CameraCut(
                0,
                new CameraSpline(
                    List.of(p(-1.4, 3.6, 2.2), p(-0.5, 4.0, 0.6), p(0.0, 4.6, -1.4)),
                    List.of(p(0.0, 3.5, 6.0), p(0.0, 3.5, 6.0), p(0.0, 3.5, 6.0)),
                    58,
                    68)));
    director.moveCameraAndSettle(cuts.get(0).spline().sample(0.0), 10);

    director.captureMultiCut(
        "fire_and_ice",
        70,
        tick -> tick >= 50 && tick < 55,
        cuts,
        (lvl, tick) -> {
          CinematicActor.swingAheadOfThrows(fireHero.get(), tick, 16, 44);
          CinematicActor.swingAheadOfThrows(iceHero.get(), tick, 16, 44);
          if (tick == 8 || tick == 36) {
            CinematicActor.crouchAnticipate(fireHero.get(), true);
            CinematicActor.crouchAnticipate(iceHero.get(), true);
          } else if (tick == 16 || tick == 44) {
            CinematicActor.throwWeapon(
                lvl, fireHero.get(), (BoomerangItem) ModItems.FLAMARANG, p(-11.0, 5.3, 6.0), 1.0F);
            CinematicActor.throwWeapon(
                lvl,
                iceHero.get(),
                (BoomerangItem) ModItems.ICE_BOOMERANG,
                p(11.0, 5.3, 6.0),
                1.1F);
          }
        });
  }

  /**
   * Scene 4: Twilight coastal rain — fighter fans 3 Tideglass Discs (two banking off the sea-arch
   * pillars) then erupts into the towering sapphire-and-seafoam Tidal Vortex.
   */
  private static void shootTidalVortex(
      final CinematicDirector director, final TestSingleplayerContext world) {
    director.resetEntitiesAround(STAGE_ORIGIN);
    world
        .getServer()
        .runOnServer(s -> CinematicSetBuilder.buildCoastalPierStage(s.overworld(), STAGE_ORIGIN));
    director.setAtmosphere(13100, true);

    final AtomicReference<Mannequin> tideHero = new AtomicReference<>();
    final AtomicReference<BoomerangEntity> centerDisc = new AtomicReference<>();
    final AtomicReference<BlockPos> flashPos = new AtomicReference<>();
    world
        .getServer()
        .runOnServer(
            s -> {
              final ServerLevel lvl = s.overworld();
              tideHero.set(
                  CinematicActor.spawnFighter(
                      lvl,
                      p(0.0, 2.0, 2.0),
                      p(0.0, 3.2, 14.0),
                      ModItems.PRISMARINE_DISC,
                      Items.DIAMOND_CHESTPLATE,
                      Items.IRON_LEGGINGS,
                      Items.DIAMOND_BOOTS));
              CinematicActor.spawnDrowned(lvl, p(-1.5, 2.0, 15.5), tideHero.get());
              CinematicActor.spawnDrowned(lvl, p(1.6, 2.0, 16.5), tideHero.get());
              CinematicActor.spawnZombie(lvl, p(0.0, 2.0, 18.0), tideHero.get(), false);
              CinematicActor.spawnDrowned(lvl, p(-1.0, 2.0, 19.5), tideHero.get());
              CinematicActor.spawnZombie(lvl, p(2.0, 2.0, 20.0), tideHero.get(), false);
            });

    // From behind the charging mobs, then out over the water on the open side, clear of both
    // arches.
    final List<CameraCut> cuts =
        List.of(
            new CameraCut(
                0,
                new CameraSpline(
                    List.of(p(2.4, 3.0, 20.0), p(1.8, 3.0, 17.5), p(1.0, 3.2, 14.0)),
                    List.of(p(0.0, 3.3, 8.0), p(0.0, 3.3, 5.0), p(0.0, 3.2, 3.0)),
                    62,
                    54)),
            new CameraCut(
                19,
                new CameraSpline(
                    List.of(p(7.5, 3.4, 19.5), p(8.5, 5.0, 18.5), p(6.5, 10.5, 20.0)),
                    List.of(p(0.0, 5.0, 12.0), p(0.0, 6.0, 12.5), p(0.0, 4.5, 12.5)),
                    70,
                    70)));
    director.moveCameraAndSettle(cuts.get(0).spline().sample(0.0), 10);

    director.captureMultiCut(
        "tidal_vortex",
        68,
        tick -> tick >= 27 && tick < 36,
        cuts,
        (lvl, tick) -> {
          CinematicActor.swingAheadOfThrows(tideHero.get(), tick, 12);
          if (tick == 6) {
            CinematicActor.crouchAnticipate(tideHero.get(), true);
          } else if (tick == 12) {
            CinematicActor.leapToward(tideHero.get(), p(0.0, 2.0, 4.5), 0.28, 0.32);
            CinematicActor.throwWeapon(
                lvl,
                tideHero.get(),
                (BoomerangItem) ModItems.PRISMARINE_DISC,
                p(-5.0, 3.3, 9.0),
                1.00F);
          } else if (tick == 15) {
            CinematicActor.throwWeapon(
                lvl,
                tideHero.get(),
                (BoomerangItem) ModItems.PRISMARINE_DISC,
                p(5.0, 3.3, 9.0),
                1.12F);
          } else if (tick == 18) {
            centerDisc.set(
                CinematicActor.throwWeapon(
                    lvl,
                    tideHero.get(),
                    (BoomerangItem) ModItems.PRISMARINE_DISC,
                    p(0.0, 3.2, 14.5),
                    1.24F));
          } else if (tick == 26) {
            final BoomerangEntity disc = centerDisc.get();
            if (disc == null
                || !disc.canTidalVortex()
                || !disc.triggerTidalVortex(lvl, tideHero.get())) {
              throw new IllegalStateException("Expected Tidal Vortex to trigger at tick 26");
            }
            flashPos.set(disc.blockPosition().above());
          } else if (tick == 28 && flashPos.get() != null) {
            CinematicDirector.setFlashLight(lvl, flashPos.get(), true);
          } else if (tick == 33 && flashPos.get() != null) {
            CinematicDirector.setFlashLight(lvl, flashPos.get(), false);
          }
        });
  }

  /**
   * Scene 6 (Grand Climax): Starry night summit — low hero reveal of the 3 golden arm rings,
   * athletic leap + 5-disc volley banking off blackstone monoliths, and bullet-time Solar Burst
   * lighting up the dark plateau as the entire horde is erased.
   */
  private static void shootSolarBurst(
      final CinematicDirector director, final TestSingleplayerContext world) {
    director.resetEntitiesAround(STAGE_ORIGIN);
    world
        .getServer()
        .runOnServer(s -> CinematicSetBuilder.buildStarrySummitStage(s.overworld(), STAGE_ORIGIN));
    director.setAtmosphere(17600, false);

    final AtomicReference<Mannequin> aetherHero = new AtomicReference<>();
    final List<BoomerangEntity> volley = new ArrayList<>();
    final AtomicReference<BlockPos> flashPos = new AtomicReference<>();
    world
        .getServer()
        .runOnServer(
            s -> {
              final ServerLevel lvl = s.overworld();
              aetherHero.set(
                  CinematicActor.spawnFighter(
                      lvl,
                      p(0.0, 2.0, 0.5),
                      p(0.0, 3.2, 15.0),
                      ModItems.LIGHT_DISC,
                      Items.GOLDEN_CHESTPLATE,
                      Items.NETHERITE_LEGGINGS,
                      Items.GOLDEN_BOOTS));
              // Invisible lights keep the hero and the horde readable at night.
              CinematicDirector.setFlashLight(lvl, bp(1, 5, 3), true);
              CinematicDirector.setFlashLight(lvl, bp(0, 5, 13), true);
              CinematicActor.spawnArmoredSkeleton(lvl, p(-2.5, 1.0, 16.5), aetherHero.get());
              CinematicActor.spawnZombie(lvl, p(-1.0, 1.0, 17.0), aetherHero.get(), false);
              CinematicActor.spawnArmoredSkeleton(lvl, p(1.0, 1.0, 18.0), aetherHero.get());
              CinematicActor.spawnZombie(lvl, p(2.6, 1.0, 16.5), aetherHero.get(), false);
              CinematicActor.spawnZombie(lvl, p(0.0, 1.0, 19.0), aetherHero.get(), false);
            });

    // Hero close-up on the three arm rings, then a crane up behind the volley.
    final List<CameraCut> cuts =
        List.of(
            new CameraCut(
                0,
                new CameraSpline(
                    List.of(p(2.4, 1.7, 3.4), p(1.3, 1.7, 3.7), p(-0.6, 1.8, 3.8)),
                    List.of(p(0.0, 1.5, 0.5), p(0.0, 1.5, 0.5), p(0.0, 1.5, 0.5)),
                    52,
                    46)),
            new CameraCut(
                11,
                new CameraSpline(
                    List.of(p(-1.8, 3.4, -3.0), p(-0.6, 5.6, -2.4), p(0.0, 10.5, 0.5)),
                    List.of(p(0.0, 3.2, 7.0), p(0.0, 3.2, 12.0), p(0.0, 2.4, 13.0)),
                    64,
                    64)));
    director.moveCameraAndSettle(cuts.get(0).spline().sample(0.0), 10);

    director.captureMultiCut(
        "solar_burst",
        74,
        tick -> tick >= 27 && tick < 37,
        cuts,
        (lvl, tick) -> {
          CinematicActor.swingAheadOfThrows(aetherHero.get(), tick, 12);
          if (tick == 7) {
            CinematicActor.crouchAnticipate(aetherHero.get(), true);
          } else if (tick == 12) {
            CinematicActor.leapToward(aetherHero.get(), p(0.0, 2.0, 3.5), 0.30, 0.34);
            volley.add(
                CinematicActor.throwWeapon(
                    lvl,
                    aetherHero.get(),
                    (BoomerangItem) ModItems.LIGHT_DISC,
                    p(-7.0, 3.2, 10.0),
                    1.00F));
          } else if (tick == 14) {
            volley.add(
                CinematicActor.throwWeapon(
                    lvl,
                    aetherHero.get(),
                    (BoomerangItem) ModItems.LIGHT_DISC,
                    p(7.0, 3.2, 10.0),
                    1.08F));
          } else if (tick == 16) {
            volley.add(
                CinematicActor.throwWeapon(
                    lvl,
                    aetherHero.get(),
                    (BoomerangItem) ModItems.LIGHT_DISC,
                    p(-2.5, 3.0, 14.5),
                    1.16F));
          } else if (tick == 18) {
            volley.add(
                CinematicActor.throwWeapon(
                    lvl,
                    aetherHero.get(),
                    (BoomerangItem) ModItems.LIGHT_DISC,
                    p(2.5, 3.0, 14.5),
                    1.24F));
          } else if (tick == 20) {
            volley.add(
                CinematicActor.throwWeapon(
                    lvl,
                    aetherHero.get(),
                    (BoomerangItem) ModItems.LIGHT_DISC,
                    p(0.0, 3.0, 14.5),
                    1.32F));
          } else if (tick == 26) {
            final BoomerangEntity lead = volley.get(volley.size() - 1);
            if (!lead.canSolarBurst() || !lead.triggerSolarBurst(lvl, aetherHero.get())) {
              throw new IllegalStateException("Expected Solar Burst to trigger at tick 26");
            }
            flashPos.set(lead.blockPosition().above());
          } else if (tick == 28 && flashPos.get() != null) {
            CinematicDirector.setFlashLight(lvl, flashPos.get(), true);
          } else if (tick == 33 && flashPos.get() != null) {
            CinematicDirector.setFlashLight(lvl, flashPos.get(), false);
          }
        });
  }
}
