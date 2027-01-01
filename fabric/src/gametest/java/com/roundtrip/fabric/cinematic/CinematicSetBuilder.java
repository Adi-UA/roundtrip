package com.roundtrip.fabric.cinematic;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Builds expansive, grounded adventure environments (badlands canyon mesas, overgrown jungle
 * temple, snowy pine mountain pass, moonlit ocean cove, volcanic basalt gorge, alpine obsidian
 * ridge) with wide surrounding hills, trees, and cliffs so no floating platform edges ever appear
 * in frame.
 */
public final class CinematicSetBuilder {
  private static final int HORIZON_RADIUS = 44;

  private CinematicSetBuilder() {}

  public static void fill(
      final ServerLevel level,
      final BlockPos origin,
      final int x1,
      final int y1,
      final int z1,
      final int x2,
      final int y2,
      final int z2,
      final Block block) {
    final BlockState state = block.defaultBlockState();
    final int minX = Math.min(x1, x2);
    final int maxX = Math.max(x1, x2);
    final int minY = Math.min(y1, y2);
    final int maxY = Math.max(y1, y2);
    final int minZ = Math.min(z1, z2);
    final int maxZ = Math.max(z1, z2);
    for (int x = minX; x <= maxX; x++) {
      for (int y = minY; y <= maxY; y++) {
        for (int z = minZ; z <= maxZ; z++) {
          level.setBlock(origin.offset(x, y, z), state, 2);
        }
      }
    }
  }

  public static void clearStage(final ServerLevel level, final BlockPos origin) {
    fill(level, origin, -HORIZON_RADIUS, -4, -22, HORIZON_RADIUS, 24, 52, Blocks.AIR);
  }

  /** Builds rolling natural terrain extending out to the horizon around a flat center clearing. */
  private static void buildRollingTerrain(
      final ServerLevel level,
      final BlockPos origin,
      final int clearRadius,
      final Block surface,
      final Block sub,
      final double maxHillHeight) {
    final BlockState surfState = surface.defaultBlockState();
    final BlockState subState = sub.defaultBlockState();
    for (int x = -HORIZON_RADIUS; x <= HORIZON_RADIUS; x++) {
      for (int z = -22; z <= 52; z++) {
        final double dist = Math.hypot(x, z - 12.0);
        int topY = 0;
        if (dist > clearRadius) {
          final double blend = Math.min(1.0, (dist - clearRadius) / 14.0);
          final double wave =
              0.55 + 0.30 * Math.sin(x * 0.14 + z * 0.11) + 0.25 * Math.cos(x * 0.09 - z * 0.17);
          topY = (int) Math.round(blend * wave * maxHillHeight);
        }
        for (int y = -3; y < topY; y++) {
          level.setBlock(origin.offset(x, y, z), subState, 2);
        }
        level.setBlock(origin.offset(x, topY, z), surfState, 2);
      }
    }
  }

  /** Places a simple natural Minecraft tree (trunk + layered canopy) grounded at {@code base}. */
  private static void placeTree(
      final ServerLevel level,
      final BlockPos base,
      final Block log,
      final Block leaves,
      final int height) {
    final BlockState logState = log.defaultBlockState();
    final BlockState leafState = leaves.defaultBlockState();
    for (int y = 0; y < height; y++) {
      level.setBlock(base.above(y), logState, 2);
    }
    for (int dy = height - 3; dy <= height + 1; dy++) {
      final int r = dy >= height ? 1 : 2;
      for (int dx = -r; dx <= r; dx++) {
        for (int dz = -r; dz <= r; dz++) {
          if (Math.abs(dx) == r && Math.abs(dz) == r && dy >= height - 1) {
            continue;
          }
          final BlockPos lp = base.offset(dx, dy, dz);
          if (level.getBlockState(lp).isAir()) {
            level.setBlock(lp, leafState, 2);
          }
        }
      }
    }
  }

  /** Scene 1: Cozy oak starter cabin in a golden-hour meadow with rolling hills and oak trees. */
  public static void buildCanyonBankStage(final ServerLevel level, final BlockPos o) {
    clearStage(level, o);
    buildRollingTerrain(level, o, 14, Blocks.GRASS_BLOCK, Blocks.DIRT, 7.0);
    // Scattered oak trees framing the meadow horizon
    final int[][] oaks = {
      {-16, 4}, {-14, 18}, {-6, 26}, {8, 25}, {15, 16}, {16, 2}, {-12, -10}, {12, -10}
    };
    for (final int[] oc : oaks) {
      placeTree(level, o.offset(oc[0], 1, oc[1]), Blocks.OAK_LOG, Blocks.OAK_LEAVES, 6);
    }
    // Dirt path leading from the front porch out into the meadow
    fill(level, o, -1, 0, 2, 1, 0, 18, Blocks.DIRT_PATH);
    // Cozy oak & cobblestone starter house behind the player (z = -6..0, x = -4..4)
    fill(level, o, -4, 1, -6, 4, 1, 0, Blocks.COBBLESTONE);
    fill(level, o, -4, 2, -6, 4, 4, 0, Blocks.OAK_PLANKS);
    fill(level, o, -3, 1, -5, 3, 4, -1, Blocks.AIR);
    // Corner oak log pillars
    for (final int cx : new int[] {-4, 4}) {
      for (final int cz : new int[] {-6, 0}) {
        fill(level, o, cx, 1, cz, cx, 5, cz, Blocks.OAK_LOG);
      }
    }
    // Front doorway & warm glass windows
    fill(level, o, 0, 1, 0, 0, 2, 0, Blocks.AIR);
    fill(level, o, -2, 2, 0, -2, 3, 0, Blocks.GLASS);
    fill(level, o, 2, 2, 0, 2, 3, 0, Blocks.GLASS);
    // Pitched spruce/oak roof
    fill(level, o, -5, 5, -7, 5, 5, 1, Blocks.SPRUCE_PLANKS);
    fill(level, o, -4, 6, -6, 4, 6, 0, Blocks.SPRUCE_PLANKS);
    fill(level, o, -3, 7, -5, 3, 7, -1, Blocks.SPRUCE_PLANKS);
    // Warm porch lanterns & wooden yard fence
    level.setBlock(o.offset(-1, 3, 1), Blocks.LANTERN.defaultBlockState(), 2);
    level.setBlock(o.offset(1, 3, 1), Blocks.LANTERN.defaultBlockState(), 2);
    fill(level, o, -7, 1, 2, -3, 1, 2, Blocks.OAK_FENCE);
    fill(level, o, 3, 1, 2, 7, 1, 2, Blocks.OAK_FENCE);
    level.setBlock(o.offset(-7, 2, 2), Blocks.TORCH.defaultBlockState(), 2);
    level.setBlock(o.offset(7, 2, 2), Blocks.TORCH.defaultBlockState(), 2);
  }

  /** Scene 2: Overgrown Jungle Temple embedded inside a lush jungle forest clearing. */
  public static void buildJungleTempleStage(final ServerLevel level, final BlockPos o) {
    clearStage(level, o);
    buildRollingTerrain(level, o, 12, Blocks.GRASS_BLOCK, Blocks.DIRT, 7.0);
    // Lush jungle forest trees surrounding the temple doorway & backdrop
    final int[][] treeCoords = {
      {-14, -8}, {-12, 6}, {-15, 22}, {-8, 30}, {0, 34}, {9, 31}, {14, 22}, {13, 8}, {15, -6},
      {-5, -14}, {6, -15}
    };
    for (final int[] tc : treeCoords) {
      placeTree(level, o.offset(tc[0], 2, tc[1]), Blocks.JUNGLE_LOG, Blocks.JUNGLE_LEAVES, 9);
    }
    // Dark mossy deepslate temple floor so emerald Jade Chakram & Blink glow vividly
    fill(level, o, -6, 0, -2, 6, 0, 24, Blocks.DEEPSLATE_TILES);
    fill(level, o, -6, 1, -2, -5, 9, 24, Blocks.MOSSY_STONE_BRICKS);
    fill(level, o, 5, 1, -2, 6, 9, 24, Blocks.MOSSY_STONE_BRICKS);
    for (int z = 0; z <= 22; z += 4) {
      fill(level, o, -6, 9, z, 6, 9, z + 1, Blocks.MOSSY_COBBLESTONE);
    }
    for (int z = 4; z <= 20; z += 6) {
      level.setBlock(o.offset(-5, 3, z), Blocks.SEA_LANTERN.defaultBlockState(), 2);
      level.setBlock(o.offset(5, 3, z), Blocks.SEA_LANTERN.defaultBlockState(), 2);
      fill(level, o, -5, 1, z - 1, -5, 6, z - 1, Blocks.MOSS_BLOCK);
      fill(level, o, 5, 1, z - 1, 5, 6, z - 1, Blocks.MOSS_BLOCK);
    }
    fill(level, o, -6, 1, 24, 6, 10, 25, Blocks.CRACKED_STONE_BRICKS);
    fill(level, o, -2, 2, 24, 2, 6, 24, Blocks.EMERALD_BLOCK);
  }

  /** Scene 3: Snowy Taiga mountain pass with spruce forest, ridges, and stone bridge. */
  public static void buildSnowyBridgeStage(final ServerLevel level, final BlockPos o) {
    clearStage(level, o);
    buildRollingTerrain(level, o, 18, Blocks.SNOW_BLOCK, Blocks.STONE, 14.0);
    // Frozen glacial river beneath the bridge
    fill(level, o, -22, -1, -6, 22, 0, 18, Blocks.PACKED_ICE);
    // Spruce pines lining the snowy mountain slopes
    final int[][] pines = {
      {-24, 16}, {-18, 26}, {-10, 28}, {10, 28}, {19, 25}, {25, 16}, {-22, -10}, {22, -10}
    };
    for (final int[] pt : pines) {
      placeTree(level, o.offset(pt[0], 4, pt[1]), Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES, 8);
    }
    // Bridge deck (z = 2..10, x = -18..18) at y = 3
    fill(level, o, -18, 2, 2, 18, 3, 10, Blocks.DEEPSLATE_BRICKS);
    fill(level, o, -18, 3, 3, 18, 3, 9, Blocks.POLISHED_DEEPSLATE);
    fill(level, o, -16, 4, 10, 16, 4, 10, Blocks.DEEPSLATE_TILES);
    fill(level, o, -16, 5, 10, 16, 5, 10, Blocks.SNOW_BLOCK);
    for (int x = -15; x <= 15; x += 5) {
      level.setBlock(o.offset(x, 6, 10), Blocks.LANTERN.defaultBlockState(), 2);
    }
    for (int x = -14; x <= 14; x += 28) {
      fill(level, o, x, 4, 2, x, 5, 2, Blocks.DEEPSLATE_BRICKS);
      level.setBlock(o.offset(x, 6, 2), Blocks.SOUL_LANTERN.defaultBlockState(), 2);
    }
  }

  /**
   * Scene 4: Expansive moonlit ocean bay with distant rocky cliffs and prismarine sea-arch pier.
   */
  public static void buildCoastalPierStage(final ServerLevel level, final BlockPos o) {
    clearStage(level, o);
    // Deep ocean extending all the way to the horizon
    fill(level, o, -HORIZON_RADIUS, -3, -22, HORIZON_RADIUS, -3, 52, Blocks.PRISMARINE_BRICKS);
    fill(level, o, -HORIZON_RADIUS, -2, -22, HORIZON_RADIUS, 0, 52, Blocks.WATER);
    // Rocky coastal headland behind the pier (z = -22..-6) & distant sea stacks
    fill(level, o, -28, 0, -22, 28, 6, -8, Blocks.STONE);
    fill(level, o, -28, 7, -22, 28, 7, -8, Blocks.GRASS_BLOCK);
    placeTree(level, o.offset(-12, 8, -12), Blocks.OAK_LOG, Blocks.OAK_LEAVES, 7);
    placeTree(level, o.offset(11, 8, -13), Blocks.OAK_LOG, Blocks.OAK_LEAVES, 8);
    // Distant sea stacks framing the moonlit horizon
    fill(level, o, -26, 0, 32, -18, 12, 40, Blocks.DEEPSLATE);
    fill(level, o, 18, 0, 34, 27, 14, 42, Blocks.DEEPSLATE);
    // Wet deepslate & prismarine stone pier (x = -4..4, z = -8..24) at y = 1
    fill(level, o, -4, 0, -8, 4, 1, 24, Blocks.DEEPSLATE_BRICKS);
    fill(level, o, -3, 1, -8, 3, 1, 24, Blocks.DARK_PRISMARINE);
    // Flanking sea-arch bounce pillars at x = -5 and x = +5 (z = 8..10)
    fill(level, o, -6, 1, 8, -5, 10, 10, Blocks.PRISMARINE_BRICKS);
    fill(level, o, 5, 1, 8, 6, 10, 10, Blocks.PRISMARINE_BRICKS);
    fill(level, o, -6, 10, 8, 6, 11, 10, Blocks.PRISMARINE_BRICKS);
    level.setBlock(o.offset(-5, 5, 9), Blocks.SEA_LANTERN.defaultBlockState(), 2);
    level.setBlock(o.offset(5, 5, 9), Blocks.SEA_LANTERN.defaultBlockState(), 2);
    // Distant framing arch at z = 23
    fill(level, o, -7, 1, 23, -6, 11, 24, Blocks.DARK_PRISMARINE);
    fill(level, o, 6, 1, 23, 7, 11, 24, Blocks.DARK_PRISMARINE);
    fill(level, o, -7, 11, 23, 7, 12, 24, Blocks.DARK_PRISMARINE);
  }

  /** Scene 5: Expansive volcanic basalt caldera gorge with rising canyon cliffs above lava. */
  public static void buildGorgeDuelStage(final ServerLevel level, final BlockPos o) {
    clearStage(level, o);
    // Wide glowing lava sea stretching to the canyon walls
    fill(level, o, -HORIZON_RADIUS, -3, -22, HORIZON_RADIUS, -3, 52, Blocks.LAVA);
    // Towering volcanic basalt walls framing the far sides of the gorge
    fill(level, o, -HORIZON_RADIUS, -2, -22, -20, 16, 52, Blocks.BASALT);
    fill(level, o, 20, -2, -22, HORIZON_RADIUS, 2, 52, Blocks.BASALT);
    fill(level, o, -24, -2, 31, 24, 6, 52, Blocks.BLACKSTONE);
    // Grand basalt/deepslate bridge spanning z = -6..30, x = -5..5
    fill(level, o, -5, 1, -6, 5, 2, 30, Blocks.DEEPSLATE_BRICKS);
    fill(level, o, -4, 2, -6, 4, 2, 30, Blocks.POLISHED_BLACKSTONE_BRICKS);
    // Tall bounce pillars only on the far (+X) edge; low lantern posts on the camera (-X) edge so
    // both duelists and every disc/burst stay 100% unobstructed!
    for (int z = 4; z <= 20; z += 8) {
      level.setBlock(o.offset(-5, 3, z), Blocks.POLISHED_BLACKSTONE.defaultBlockState(), 2);
      level.setBlock(o.offset(-5, 4, z), Blocks.SOUL_LANTERN.defaultBlockState(), 2);
      fill(level, o, 5, 3, z, 6, 8, z + 1, Blocks.POLISHED_BLACKSTONE);
      level.setBlock(o.offset(5, 9, z), Blocks.SOUL_LANTERN.defaultBlockState(), 2);
    }
    // High ground: a broken arch over mid-bridge and a raised dais at the far end
    fill(level, o, -1, 8, 11, 6, 8, 13, Blocks.POLISHED_BLACKSTONE_BRICKS);
    fill(level, o, 5, 9, 11, 6, 9, 13, Blocks.GILDED_BLACKSTONE);
    fill(level, o, -4, 3, 24, 4, 4, 29, Blocks.POLISHED_BLACKSTONE);
    fill(level, o, -4, 4, 24, 4, 4, 24, Blocks.GILDED_BLACKSTONE);
  }

  /** Scene 6: Expansive starry alpine obsidian summit ringed by jagged mountain peaks. */
  public static void buildStarrySummitStage(final ServerLevel level, final BlockPos o) {
    clearStage(level, o);
    buildRollingTerrain(level, o, 14, Blocks.BLACKSTONE, Blocks.DEEPSLATE, 13.0);
    // Polished blackstone summit plateau
    fill(level, o, -13, 0, -4, 13, 0, 23, Blocks.POLISHED_BLACKSTONE_BRICKS);
    // Raised hero launch dais at z = 0
    fill(level, o, -4, 1, -2, 4, 1, 2, Blocks.POLISHED_BLACKSTONE);
    fill(level, o, -2, 1, 0, 2, 1, 0, Blocks.GILDED_BLACKSTONE);
    // Standing monoliths at x = -7 and x = +7 (z = 9..11) for dramatic Aether bank-shots
    fill(level, o, -8, 1, 9, -7, 11, 11, Blocks.POLISHED_BLACKSTONE_BRICKS);
    fill(level, o, 7, 1, 9, 8, 11, 11, Blocks.POLISHED_BLACKSTONE_BRICKS);
    level.setBlock(o.offset(-7, 6, 10), Blocks.SHROOMLIGHT.defaultBlockState(), 2);
    level.setBlock(o.offset(7, 6, 10), Blocks.SHROOMLIGHT.defaultBlockState(), 2);
  }
}
