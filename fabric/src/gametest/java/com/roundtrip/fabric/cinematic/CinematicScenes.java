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
 * Six multi-cut Roundtrip showcase scenes directed with tight low hero close-ups, locked close
 * bounce angles, directional shader sunlight/moonlight, dynamic blast light flashes, and true 60fps
 * real-time + 3x bullet-time slow motion.
 */
public final class CinematicScenes {
  private static final BlockPos STAGE_ORIGIN = new BlockPos(0, 120, 0);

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
      shootRicochetBlink(director, world);
    }
    if (shouldRun("fire_and_ice", filter)) {
      shootFireAndIce(director, world);
    }
    if (shouldRun("tidal_vortex", filter)) {
      shootTidalVortex(director, world);
    }
    if (shouldRun("clash_of_rings", filter)) {
      shootClashOfRings(director, world);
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
              // Normal early-game mobs approaching the starter cabin along the dirt path
              CinematicActor.spawnZombie(lvl, p(-0.5, 1.0, 9.8), p(0.0, 1.0, 3.0), false);
              CinematicActor.spawnZombie(lvl, p(0.9, 1.0, 11.6), p(0.0, 1.0, 3.0), false);
              CinematicActor.spawnArmoredSkeleton(lvl, p(-1.1, 1.0, 13.0), p(0.0, 1.0, 3.0));
            });

    // Smooth sunlit sweep from the starter cabin porch out across the yard as both throws land!
    final List<CameraCut> cuts =
        List.of(
            new CameraCut(
                0,
                new CameraSpline(
                    List.of(
                        p(-4.8, 3.0, 1.0),
                        p(-5.6, 3.6, 5.5),
                        p(-5.2, 4.0, 10.5),
                        p(-3.8, 3.8, 14.5)),
                    List.of(
                        p(0.0, 2.2, 3.5), p(0.0, 2.1, 8.0), p(0.0, 2.0, 10.5), p(0.0, 2.1, 9.5)),
                    58,
                    58)));
    director.moveCameraAndSettle(cuts.get(0).spline().sample(0.0), 10);

    director.captureMultiCut(
        "bank_shot",
        54,
        -1,
        -1,
        cuts,
        (lvl, tick) -> {
          if (tick == 6) {
            CinematicActor.crouchAnticipate(ranger.get(), true);
          } else if (tick == 11) {
            CinematicActor.crouchAnticipate(ranger.get(), false);
            CinematicActor.leapToward(ranger.get(), p(0.0, 1.0, 4.5), 0.20, 0.24);
            CinematicActor.throwWeapon(
                lvl,
                ranger.get(),
                (BoomerangItem) ModItems.WOODEN_BOOMERANG,
                p(-0.4, 2.1, 10.0),
                0.98F);
          } else if (tick == 27) {
            CinematicActor.throwWeapon(
                lvl,
                ranger.get(),
                (BoomerangItem) ModItems.ENCHANTED_BOOMERANG,
                p(0.6, 2.1, 12.2),
                1.08F);
          }
        });
  }

  /**
   * Scene 2: Sun-shafted mossy temple corridor — Jade Chakram ricochets off the stone walls past
   * iron-armored skeletons, then triggers slow-mo Jade Blink right behind them.
   */
  private static void shootRicochetBlink(
      final CinematicDirector director, final TestSingleplayerContext world) {
    director.resetEntitiesAround(STAGE_ORIGIN);
    world
        .getServer()
        .runOnServer(s -> CinematicSetBuilder.buildJungleTempleStage(s.overworld(), STAGE_ORIGIN));
    // Low sun sending crisp shafts through the slatted temple roof
    director.setAtmosphere(12000, false);

    final AtomicReference<Mannequin> jadeHero = new AtomicReference<>();
    final AtomicReference<BoomerangEntity> chakram = new AtomicReference<>();
    world
        .getServer()
        .runOnServer(
            s -> {
              final ServerLevel lvl = s.overworld();
              jadeHero.set(
                  CinematicActor.spawnFighter(
                      lvl,
                      p(0.0, 1.0, 2.0),
                      p(4.8, 2.2, 7.5),
                      ModItems.THORN_CHAKRAM,
                      Items.CHAINMAIL_CHESTPLATE,
                      Items.LEATHER_LEGGINGS,
                      Items.IRON_BOOTS));
              // Frontline zombie wall blocking mid-corridor (z = 9..10)
              CinematicActor.spawnZombie(lvl, p(-2.0, 1.0, 9.2), p(0.0, 1.0, 2.0), false);
              CinematicActor.spawnZombie(lvl, p(-0.6, 1.0, 9.8), p(0.0, 1.0, 2.0), true);
              CinematicActor.spawnZombie(lvl, p(0.8, 1.0, 9.6), p(0.0, 1.0, 2.0), false);
              CinematicActor.spawnZombie(lvl, p(2.1, 1.0, 9.2), p(0.0, 1.0, 2.0), true);
              // Backline sniper skeletons hiding behind the zombie wave (z = 16.5..17.5)
              CinematicActor.spawnArmoredSkeleton(lvl, p(-0.9, 1.0, 16.8), p(0.0, 1.0, 2.0));
              CinematicActor.spawnArmoredSkeleton(lvl, p(0.9, 1.0, 17.2), p(0.0, 1.0, 2.0));
            });

    // Continuous smooth corridor tracking shot: low behind fighter -> glides high past zombies ->
    // backline!
    final List<CameraCut> cuts =
        List.of(
            new CameraCut(
                0,
                new CameraSpline(
                    List.of(
                        p(-2.6, 2.4, -0.5),
                        p(-3.2, 3.8, 6.2),
                        p(-3.2, 4.4, 13.5),
                        p(-2.4, 3.8, 21.0)),
                    List.of(
                        p(0.4, 2.2, 4.0), p(4.2, 2.3, 9.5), p(0.0, 2.2, 15.0), p(0.0, 2.0, 16.5)),
                    58,
                    58)));
    director.moveCameraAndSettle(cuts.get(0).spline().sample(0.0), 10);

    director.captureMultiCut(
        "ricochet_blink",
        58,
        21,
        30,
        cuts,
        (lvl, tick) -> {
          if (tick == 6) {
            CinematicActor.crouchAnticipate(jadeHero.get(), true);
          } else if (tick == 12) {
            CinematicActor.crouchAnticipate(jadeHero.get(), false);
            CinematicActor.leapToward(jadeHero.get(), p(-0.8, 1.0, 4.0), 0.26, 0.30);
            // Bank off right wall (x=+5, z=9.5) past the zombie frontline toward the backline!
            chakram.set(
                CinematicActor.throwWeapon(
                    lvl,
                    jadeHero.get(),
                    (BoomerangItem) ModItems.THORN_CHAKRAM,
                    p(5.0, 2.2, 9.5),
                    1.15F));
          } else if (tick == 24) {
            final BoomerangEntity disc = chakram.get();
            if (disc == null
                || !disc.canJadeBlink()
                || !disc.triggerJadeBlink(lvl, jadeHero.get())) {
              throw new IllegalStateException("Expected Jade Blink to trigger at tick 24");
            }
            CinematicDirector.setFlashLight(lvl, jadeHero.get().blockPosition().above(), true);
            CinematicActor.aimAt(jadeHero.get(), p(0.0, 2.0, 17.0));
          } else if (tick == 28) {
            CinematicDirector.setFlashLight(lvl, jadeHero.get().blockPosition().above(), false);
          }
        });
  }

  /**
   * Scene 3: Two companions back-to-back on a snowy twilight bridge — Cinderwing ignites the east
   * wave while Glacier Boomerang banks off the north snow parapet to chill the western flank.
   */
  private static void shootFireAndIce(
      final CinematicDirector director, final TestSingleplayerContext world) {
    director.resetEntitiesAround(STAGE_ORIGIN);
    world
        .getServer()
        .runOnServer(s -> CinematicSetBuilder.buildSnowyBridgeStage(s.overworld(), STAGE_ORIGIN));
    director.setAtmosphere(13350, false);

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
                      p(1.2, 4.0, 6.0),
                      p(13.0, 5.2, 6.0),
                      ModItems.FLAMARANG,
                      Items.NETHERITE_CHESTPLATE,
                      Items.NETHERITE_LEGGINGS,
                      Items.NETHERITE_BOOTS));
              iceHero.set(
                  CinematicActor.spawnFighter(
                      lvl,
                      p(-1.2, 4.0, 6.0),
                      p(-13.0, 5.2, 9.8),
                      ModItems.ICE_BOOMERANG,
                      Items.DIAMOND_CHESTPLATE,
                      Items.DIAMOND_LEGGINGS,
                      Items.DIAMOND_BOOTS));
              // Tight eastern wave directly in Cinderwing's swept flight path
              CinematicActor.spawnZombie(lvl, p(9.5, 4.0, 5.8), p(1.2, 4.0, 6.0), false);
              CinematicActor.spawnZombie(lvl, p(10.6, 4.0, 6.3), p(1.2, 4.0, 6.0), true);
              CinematicActor.spawnZombie(lvl, p(11.8, 4.0, 5.9), p(1.2, 4.0, 6.0), false);
              // Tight western wave directly in Glacier Boomerang's swept flight path
              CinematicActor.spawnZombie(lvl, p(-9.5, 4.0, 5.9), p(-1.2, 4.0, 6.0), true);
              CinematicActor.spawnArmoredSkeleton(lvl, p(-10.6, 4.0, 6.3), p(-1.2, 4.0, 6.0));
              CinematicActor.spawnZombie(lvl, p(-11.8, 4.0, 5.8), p(-1.2, 4.0, 6.0), false);
            });

    // One sweeping arc along the snowy bridge: close behind duo -> pulls back wide across both
    // arcs!
    final List<CameraCut> cuts =
        List.of(
            new CameraCut(
                0,
                new CameraSpline(
                    List.of(
                        p(-2.5, 5.4, 0.2),
                        p(-4.5, 6.8, -4.2),
                        p(1.5, 7.6, -5.8),
                        p(6.5, 7.8, -4.2)),
                    List.of(
                        p(0.0, 5.2, 6.0), p(-2.5, 5.2, 6.2), p(0.5, 5.2, 6.4), p(3.5, 5.2, 6.2)),
                    60,
                    60)));
    director.moveCameraAndSettle(cuts.get(0).spline().sample(0.0), 10);

    director.captureMultiCut(
        "fire_and_ice",
        56,
        19,
        27,
        cuts,
        (lvl, tick) -> {
          if (tick == 6) {
            CinematicActor.crouchAnticipate(fireHero.get(), true);
            CinematicActor.crouchAnticipate(iceHero.get(), true);
          } else if (tick == 12) {
            CinematicActor.leapToward(fireHero.get(), p(3.0, 4.0, 6.0), 0.28, 0.30);
            CinematicActor.throwWeapon(
                lvl, fireHero.get(), (BoomerangItem) ModItems.FLAMARANG, p(11.0, 5.3, 6.0), 1.0F);
          } else if (tick == 13) {
            CinematicActor.leapToward(iceHero.get(), p(-3.0, 4.0, 6.0), 0.28, 0.30);
            CinematicActor.throwWeapon(
                lvl,
                iceHero.get(),
                (BoomerangItem) ModItems.ICE_BOOMERANG,
                p(-11.0, 5.3, 6.0),
                1.12F);
          } else if (tick == 28) {
            // Second synchronized volley finishes off both waves with fire & frost!
            CinematicActor.throwWeapon(
                lvl, fireHero.get(), (BoomerangItem) ModItems.FLAMARANG, p(11.5, 5.3, 6.2), 1.08F);
            CinematicActor.throwWeapon(
                lvl,
                iceHero.get(),
                (BoomerangItem) ModItems.ICE_BOOMERANG,
                p(-11.5, 5.3, 6.2),
                1.18F);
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
    director.setAtmosphere(13800, true);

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
              CinematicActor.spawnDrowned(lvl, p(-1.5, 2.0, 13.5), p(0.0, 2.0, 2.0));
              CinematicActor.spawnDrowned(lvl, p(1.6, 2.0, 14.0), p(0.0, 2.0, 2.0));
              CinematicActor.spawnZombie(lvl, p(0.0, 2.0, 15.2), p(0.0, 2.0, 2.0), false);
              CinematicActor.spawnDrowned(lvl, p(-2.2, 2.0, 16.0), p(0.0, 2.0, 2.0));
              CinematicActor.spawnZombie(lvl, p(2.0, 2.0, 16.2), p(0.0, 2.0, 2.0), false);
            });

    // Smooth unobstructed coastal crane-orbit around the moonlit pier (never blocked by the
    // sea-arch!)
    final List<CameraCut> cuts =
        List.of(
            new CameraCut(
                0,
                new CameraSpline(
                    List.of(
                        p(-3.0, 3.3, -1.0),
                        p(-9.5, 5.8, 12.5),
                        p(-10.5, 8.2, 17.5),
                        p(-7.5, 9.6, 20.5)),
                    List.of(
                        p(0.0, 3.3, 4.0), p(0.0, 4.2, 12.5), p(0.0, 5.0, 14.0), p(0.0, 5.2, 13.5)),
                    60,
                    60)));
    director.moveCameraAndSettle(cuts.get(0).spline().sample(0.0), 10);

    director.captureMultiCut(
        "tidal_vortex",
        60,
        22,
        34,
        cuts,
        (lvl, tick) -> {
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
          } else if (tick == 24) {
            final BoomerangEntity disc = centerDisc.get();
            if (disc == null
                || !disc.canTidalVortex()
                || !disc.triggerTidalVortex(lvl, tideHero.get())) {
              throw new IllegalStateException("Expected Tidal Vortex to trigger at tick 24");
            }
            flashPos.set(disc.blockPosition().above());
          } else if (tick == 26 && flashPos.get() != null) {
            CinematicDirector.setFlashLight(lvl, flashPos.get(), true);
          } else if (tick == 31 && flashPos.get() != null) {
            CinematicDirector.setFlashLight(lvl, flashPos.get(), false);
          }
        });
  }

  /**
   * Scene 5: Multiplayer-style duel across a sunrise gorge bridge — Jade Chakram banks off a pillar
   * and blinks through an incoming Aether volley as Solar Burst detonates mid-bridge.
   */
  private static void shootClashOfRings(
      final CinematicDirector director, final TestSingleplayerContext world) {
    director.resetEntitiesAround(STAGE_ORIGIN);
    world
        .getServer()
        .runOnServer(s -> CinematicSetBuilder.buildGorgeDuelStage(s.overworld(), STAGE_ORIGIN));
    // Backlit sunrise (23500) across the basalt gorge bridge
    director.setAtmosphere(23500, false);

    final AtomicReference<Mannequin> jadeRival = new AtomicReference<>();
    final AtomicReference<Mannequin> aetherRival = new AtomicReference<>();
    final AtomicReference<BoomerangEntity> jadeChakram = new AtomicReference<>();
    final AtomicReference<BoomerangEntity> aetherLead = new AtomicReference<>();
    final AtomicReference<BlockPos> flashPos = new AtomicReference<>();
    world
        .getServer()
        .runOnServer(
            s -> {
              final ServerLevel lvl = s.overworld();
              jadeRival.set(
                  CinematicActor.spawnFighter(
                      lvl,
                      p(0.0, 3.0, 3.0),
                      p(0.0, 4.0, 21.0),
                      ModItems.THORN_CHAKRAM,
                      Items.CHAINMAIL_CHESTPLATE,
                      Items.IRON_LEGGINGS,
                      Items.IRON_BOOTS));
              aetherRival.set(
                  CinematicActor.spawnFighter(
                      lvl,
                      p(0.0, 3.0, 21.0),
                      p(0.0, 4.0, 3.0),
                      ModItems.LIGHT_DISC,
                      Items.GOLDEN_CHESTPLATE,
                      Items.NETHERITE_LEGGINGS,
                      Items.GOLDEN_BOOTS));
            });

    // Smooth high sweeping sunrise orbit over the basalt gorge bridge (both duelists + Solar Burst
    // clear!)
    final List<CameraCut> cuts =
        List.of(
            new CameraCut(
                0,
                new CameraSpline(
                    List.of(
                        p(-11.5, 7.6, 6.5),
                        p(-12.2, 9.8, 12.0),
                        p(-10.5, 12.2, 16.5),
                        p(-7.5, 13.5, 19.5)),
                    List.of(
                        p(0.0, 4.2, 11.5), p(0.0, 4.4, 12.0), p(0.0, 4.6, 12.0), p(0.0, 4.6, 12.0)),
                    62,
                    62)));
    director.moveCameraAndSettle(cuts.get(0).spline().sample(0.0), 10);

    director.captureMultiCut(
        "clash_of_rings",
        60,
        22,
        34,
        cuts,
        (lvl, tick) -> {
          if (tick == 6) {
            CinematicActor.crouchAnticipate(jadeRival.get(), true);
            CinematicActor.crouchAnticipate(aetherRival.get(), true);
          } else if (tick == 11) {
            CinematicActor.leapToward(jadeRival.get(), p(-0.8, 3.0, 5.5), 0.28, 0.30);
            jadeChakram.set(
                CinematicActor.throwWeapon(
                    lvl,
                    jadeRival.get(),
                    (BoomerangItem) ModItems.THORN_CHAKRAM,
                    p(5.0, 4.2, 12.0),
                    1.15F));
          } else if (tick == 13) {
            CinematicActor.leapToward(aetherRival.get(), p(0.0, 3.0, 18.5), 0.26, 0.30);
            CinematicActor.throwWeapon(
                lvl,
                aetherRival.get(),
                (BoomerangItem) ModItems.LIGHT_DISC,
                p(-5.0, 4.2, 12.0),
                1.00F);
          } else if (tick == 15) {
            aetherLead.set(
                CinematicActor.throwWeapon(
                    lvl,
                    aetherRival.get(),
                    (BoomerangItem) ModItems.LIGHT_DISC,
                    p(0.0, 4.2, 11.5),
                    1.16F));
          } else if (tick == 17) {
            CinematicActor.throwWeapon(
                lvl,
                aetherRival.get(),
                (BoomerangItem) ModItems.LIGHT_DISC,
                p(5.0, 4.2, 12.0),
                1.28F);
          } else if (tick == 21) {
            final BoomerangEntity disc = jadeChakram.get();
            if (disc == null
                || !disc.canJadeBlink()
                || !disc.triggerJadeBlink(lvl, jadeRival.get())) {
              throw new IllegalStateException("Expected duel Jade Blink at tick 21");
            }
            CinematicActor.aimAt(jadeRival.get(), aetherRival.get().getEyePosition());
          } else if (tick == 23) {
            final BoomerangEntity lead = aetherLead.get();
            if (lead == null
                || !lead.canSolarBurst()
                || !lead.triggerSolarBurst(lvl, aetherRival.get())) {
              throw new IllegalStateException("Expected duel Solar Burst at tick 23");
            }
            flashPos.set(lead.blockPosition().above());
          } else if (tick == 25 && flashPos.get() != null) {
            CinematicDirector.setFlashLight(lvl, flashPos.get(), true);
          } else if (tick == 30 && flashPos.get() != null) {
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
              CinematicActor.spawnArmoredSkeleton(lvl, p(-2.5, 1.0, 13.5), p(0.0, 2.0, 0.5));
              CinematicActor.spawnZombie(lvl, p(-1.0, 1.0, 14.5), p(0.0, 2.0, 0.5), false);
              CinematicActor.spawnArmoredSkeleton(lvl, p(1.0, 1.0, 14.5), p(0.0, 2.0, 0.5));
              CinematicActor.spawnZombie(lvl, p(2.6, 1.0, 13.5), p(0.0, 2.0, 0.5), false);
              CinematicActor.spawnZombie(lvl, p(0.0, 1.0, 15.8), p(0.0, 2.0, 0.5), false);
            });

    // One grand continuous crane-up reveal: low behind 3 golden arm rings -> wide over the starry
    // Solar Burst!
    final List<CameraCut> cuts =
        List.of(
            new CameraCut(
                0,
                new CameraSpline(
                    List.of(
                        p(-2.5, 3.0, -2.5),
                        p(-3.8, 4.8, 1.5),
                        p(-4.8, 7.2, 4.5),
                        p(-3.5, 9.2, 5.5)),
                    List.of(
                        p(0.0, 3.1, 1.0), p(0.0, 3.2, 8.5), p(0.0, 3.4, 13.5), p(0.0, 3.8, 13.5)),
                    62,
                    62)));
    director.moveCameraAndSettle(cuts.get(0).spline().sample(0.0), 10);

    director.captureMultiCut(
        "solar_burst",
        64,
        26,
        38,
        cuts,
        (lvl, tick) -> {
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
