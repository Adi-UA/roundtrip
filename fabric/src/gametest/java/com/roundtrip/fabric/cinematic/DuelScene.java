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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import net.minecraft.world.phys.Vec3;

/**
 * Scene 5: Jade against Aether on a bridge over lava. Jade is blasted off the edge, blinks up to
 * the broken arch, dives back in, then blinks behind Aether for the last clash.
 */
final class DuelScene {
  private static final int TOTAL_TICKS = 162;
  private static final double RUN_SPEED = 0.36;
  private static final int OPENING_JADE_THROW_TICK = 11;
  private static final int OPENING_AETHER_THROW_TICK = 14;
  private static final int SECOND_CUT_TICK = 28;
  private static final int BURST_THROW_TICK = 30;
  private static final int BURST_TICK = 36;
  private static final int BLAST_OFF_TICK = BURST_TICK + 4;
  private static final int RESCUE_THROW_TICK = 46;
  private static final int RESCUE_BLINK_TICK = 53;
  private static final int DIVE_TICK = 70;
  private static final int DIVE_THROW_TICK = 74;
  private static final int DAIS_LEAP_TICK = 90;
  private static final int FLANK_VOLLEY_TICK = 98;
  private static final int FLANK_THROW_TICK = 108;
  private static final int FLANK_BLINK_TICK = 114;
  private static final int LAST_THROW_TICK = 132;
  private static final int LAST_BURST_TICK = 136;

  private final CinematicDirector director;
  private final TestSingleplayerContext world;
  private final BlockPos origin;
  private Mannequin jade;
  private Mannequin aether;
  private BoomerangEntity chakram;
  private BoomerangEntity disc;

  DuelScene(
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
        .runOnServer(s -> CinematicSetBuilder.buildGorgeDuelStage(s.overworld(), origin));
    director.setAtmosphere(23900, false);
    world.getServer().runOnServer(s -> spawnCast(s.overworld()));

    final List<CameraCut> cuts = cameraCuts();
    director.moveCameraAndSettle(cuts.get(0).spline().sample(0.0), 10);
    director.captureMultiCut(
        "clash_of_rings", TOTAL_TICKS, DuelScene::isSlowMoTick, cuts, this::onTick);
  }

  private static boolean isSlowMoTick(final int tick) {
    return (tick >= BURST_TICK + 2 && tick < BURST_TICK + 7)
        || (tick >= RESCUE_BLINK_TICK - 2 && tick < RESCUE_BLINK_TICK + 4)
        || (tick >= FLANK_BLINK_TICK - 2 && tick < FLANK_BLINK_TICK + 4)
        || (tick >= LAST_BURST_TICK + 2 && tick < LAST_BURST_TICK + 8);
  }

  private void spawnCast(final ServerLevel level) {
    jade =
        CinematicActor.spawnFighter(
            level,
            p(0.0, 3.0, 3.0),
            p(0.0, 4.0, 22.0),
            ModItems.THORN_CHAKRAM,
            Items.AIR,
            Items.AIR,
            Items.AIR);
    CinematicActor.equipTrimmedArmor(
        jade,
        Items.DIAMOND_CHESTPLATE,
        Items.DIAMOND_LEGGINGS,
        Items.DIAMOND_BOOTS,
        TrimMaterials.EMERALD,
        TrimPatterns.SILENCE);
    aether =
        CinematicActor.spawnFighter(
            level,
            p(0.0, 3.0, 21.0),
            p(0.0, 4.0, 2.0),
            ModItems.LIGHT_DISC,
            Items.AIR,
            Items.AIR,
            Items.AIR);
    CinematicActor.equipTrimmedArmor(
        aether,
        Items.NETHERITE_CHESTPLATE,
        Items.NETHERITE_LEGGINGS,
        Items.NETHERITE_BOOTS,
        TrimMaterials.GOLD,
        TrimPatterns.SILENCE);
  }

  private List<CameraCut> cameraCuts() {
    return List.of(
        cut(
            0,
            List.of(p(1.5, 4.0, -1.0), p(-3.0, 4.8, 5.0), p(-5.2, 4.7, 11.5)),
            List.of(p(0.0, 4.2, 14.0), p(0.0, 4.1, 13.0), p(-0.3, 4.2, 12.5))),
        cut(
            SECOND_CUT_TICK,
            List.of(p(-8.0, 5.2, 3.5), p(-10.5, 5.0, 3.0), p(-12.5, 5.2, 3.5)),
            List.of(p(-1.2, 4.2, 10.0), p(-2.5, 4.3, 9.0), p(-7.2, 5.6, 8.4))),
        cut(
            47,
            List.of(p(-12.5, 6.5, 3.5), p(-8.5, 9.6, 6.0), p(-4.0, 10.6, 8.2)),
            List.of(p(-8.4, 5.9, 8.4), p(-3.0, 8.2, 10.5), p(1.0, 9.9, 12.2))),
        cut(
            DIVE_TICK - 4,
            List.of(p(-2.8, 3.8, 21.8), p(-4.6, 4.2, 20.8), p(-5.6, 4.6, 18.5)),
            List.of(p(0.8, 9.6, 12.8), p(0.5, 8.6, 15.5), p(0.4, 4.2, 18.2))),
        cut(
            DAIS_LEAP_TICK,
            List.of(p(-3.4, 4.4, 13.0), p(-4.6, 5.8, 16.5), p(-5.4, 7.2, 20.5)),
            List.of(p(0.0, 4.6, 20.0), p(0.0, 5.8, 23.5), p(0.9, 5.6, 24.2))),
        cut(
            LAST_THROW_TICK - 6,
            List.of(p(-5.6, 5.6, 18.0), p(-7.0, 7.2, 20.0), p(-10.0, 10.0, 18.0)),
            List.of(p(0.6, 5.0, 23.0), p(0.4, 5.0, 23.0), p(0.0, 4.8, 22.5))));
  }

  private static CameraCut cut(
      final int startTick, final List<Vec3> positions, final List<Vec3> lookTargets) {
    return new CameraCut(startTick, new CameraSpline(positions, lookTargets, 60, 60));
  }

  private void onTick(final ServerLevel level, final int tick) {
    jade.setHealth(jade.getMaxHealth());
    aether.setHealth(aether.getMaxHealth());
    CinematicActor.swingAheadOfThrows(
        jade,
        tick,
        OPENING_JADE_THROW_TICK,
        RESCUE_THROW_TICK,
        DIVE_THROW_TICK,
        FLANK_THROW_TICK,
        LAST_THROW_TICK);
    CinematicActor.swingAheadOfThrows(
        aether,
        tick,
        OPENING_AETHER_THROW_TICK,
        BURST_THROW_TICK,
        DIVE_TICK - 5,
        FLANK_VOLLEY_TICK,
        LAST_THROW_TICK);
    if (tick < SECOND_CUT_TICK) {
      openingCharge(level, tick);
    } else if (tick < RESCUE_BLINK_TICK + 6) {
      blastOffBridgeAndBlinkBack(level, tick);
    } else if (tick < DAIS_LEAP_TICK) {
      diveFromArch(level, tick);
    } else if (tick < LAST_THROW_TICK - 6) {
      flankOnDais(level, tick);
    } else {
      lastClash(level, tick);
    }
  }

  private void openingCharge(final ServerLevel level, final int tick) {
    if (tick < 15) {
      faceEachOther();
      CinematicActor.runToward(jade, p(0.0, 3.0, 8.0), RUN_SPEED);
      CinematicActor.runToward(aether, p(0.0, 3.0, 16.0), RUN_SPEED);
    }
    if (tick == OPENING_JADE_THROW_TICK) {
      chakram = throwLevel(level, jade, ModItems.THORN_CHAKRAM, p(5.0, 4.2, 12.3));
    } else if (tick == OPENING_AETHER_THROW_TICK) {
      disc = throwLevel(level, aether, ModItems.LIGHT_DISC, jade.position());
    } else if (tick == 16) {
      CinematicActor.leapToward(jade, p(-3.0, 3.0, 9.0), 0.70, 0.36);
    }
  }

  private void blastOffBridgeAndBlinkBack(final ServerLevel level, final int tick) {
    if (tick < BURST_TICK) {
      faceEachOther();
      CinematicActor.runToward(aether, p(2.2, 3.0, 15.0), RUN_SPEED);
      CinematicActor.runToward(jade, p(-2.6, 3.0, 8.5), RUN_SPEED);
    }
    if (tick == BURST_THROW_TICK) {
      disc = throwLevel(level, aether, ModItems.LIGHT_DISC, p(0.6, 4.2, 8.0));
    } else if (tick == BURST_TICK) {
      solarBurst(level);
    } else if (tick == BLAST_OFF_TICK) {
      CinematicActor.leapToward(jade, p(-14.0, 3.0, 8.3), 0.72, 0.56);
    } else if (tick == RESCUE_THROW_TICK) {
      chakram =
          CinematicActor.throwWeaponAt(
              level, jade, (BoomerangItem) ModItems.THORN_CHAKRAM, p(1.0, 10.1, 12.2), 1.2F);
    } else if (tick == RESCUE_BLINK_TICK) {
      jadeBlink(level);
      jade.setDeltaMovement(Vec3.ZERO);
      faceEachOther();
      CinematicActor.crouchAnticipate(jade, true);
    }
  }

  private void diveFromArch(final ServerLevel level, final int tick) {
    if (tick < DIVE_TICK) {
      faceEachOther();
      CinematicActor.runToward(aether, p(0.5, 3.0, 19.0), RUN_SPEED);
    }
    if (tick == DIVE_TICK - 5) {
      disc = throwAtChest(level, aether, ModItems.LIGHT_DISC, jade);
    } else if (tick == DIVE_TICK) {
      CinematicActor.leapToward(jade, p(0.0, 3.0, 20.0), 0.75, 0.46);
    } else if (tick == DIVE_THROW_TICK) {
      chakram = throwAtChest(level, jade, ModItems.THORN_CHAKRAM, aether);
    }
  }

  private void flankOnDais(final ServerLevel level, final int tick) {
    if (tick < FLANK_BLINK_TICK) {
      faceEachOther();
    }
    if (tick == DAIS_LEAP_TICK) {
      CinematicActor.leapToward(aether, p(0.0, 5.0, 26.5), 0.85, 0.68);
    } else if (tick > DAIS_LEAP_TICK && tick < FLANK_THROW_TICK) {
      CinematicActor.runToward(jade, p(tick < 99 ? -2.5 : 1.5, 3.0, 18.0), RUN_SPEED);
    }
    if (tick == FLANK_VOLLEY_TICK || tick == FLANK_VOLLEY_TICK + 4) {
      disc =
          CinematicActor.throwWeaponAt(
              level,
              aether,
              (BoomerangItem) ModItems.LIGHT_DISC,
              jade.getEyePosition().add(tick == FLANK_VOLLEY_TICK ? 1.6 : -1.6, -0.5, 0.0),
              1.0F + (tick - FLANK_VOLLEY_TICK) * 0.03F);
    } else if (tick == FLANK_THROW_TICK) {
      chakram =
          CinematicActor.throwWeaponAt(
              level, jade, (BoomerangItem) ModItems.THORN_CHAKRAM, p(1.9, 6.6, 27.0), 1.2F);
      CinematicActor.leapToward(jade, p(1.5, 3.0, 20.0), 0.20, 0.36);
    } else if (tick == FLANK_BLINK_TICK) {
      jadeBlink(level);
      faceEachOther();
      CinematicActor.leapToward(aether, p(0.0, 3.0, 14.0), 0.85, 0.42);
    }
  }

  private void lastClash(final ServerLevel level, final int tick) {
    faceEachOther();
    if (tick == LAST_THROW_TICK - 4) {
      CinematicActor.crouchAnticipate(jade, true);
      CinematicActor.crouchAnticipate(aether, true);
    } else if (tick == LAST_THROW_TICK) {
      CinematicActor.leapToward(aether, p(0.0, 3.0, 20.0), 0.22, 0.36);
      disc = throwAtChest(level, aether, ModItems.LIGHT_DISC, jade);
      chakram = throwAtChest(level, jade, ModItems.THORN_CHAKRAM, aether);
    } else if (tick == LAST_BURST_TICK) {
      solarBurst(level);
    } else if (tick == LAST_BURST_TICK + 4) {
      CinematicActor.leapToward(jade, p(-1.5, 5.0, 28.0), 0.16, 0.34);
    } else if (tick == LAST_BURST_TICK + 15) {
      CinematicActor.crouchAnticipate(jade, true);
      CinematicActor.crouchAnticipate(aether, true);
    }
  }

  private void faceEachOther() {
    CinematicActor.aimAt(jade, aether.getEyePosition());
    CinematicActor.aimAt(aether, jade.getEyePosition());
  }

  private static BoomerangEntity throwAtChest(
      final ServerLevel level, final Mannequin thrower, final Item weapon, final Mannequin target) {
    return CinematicActor.throwWeaponAt(
        level, thrower, (BoomerangItem) weapon, target.getEyePosition().add(0.0, -0.4, 0.0), 1.1F);
  }

  private static BoomerangEntity throwLevel(
      final ServerLevel level, final Mannequin thrower, final Item weapon, final Vec3 target) {
    return CinematicActor.throwLevel(level, thrower, (BoomerangItem) weapon, target, 1.1F);
  }

  private void jadeBlink(final ServerLevel level) {
    if (!chakram.triggerJadeBlink(level, jade)) {
      throw new IllegalStateException("Expected the duel Jade Blink to trigger");
    }
  }

  private void solarBurst(final ServerLevel level) {
    if (!disc.triggerSolarBurst(level, aether)) {
      throw new IllegalStateException("Expected the duel Solar Burst to trigger");
    }
  }

  private Vec3 p(final double x, final double y, final double z) {
    return new Vec3(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
  }
}
