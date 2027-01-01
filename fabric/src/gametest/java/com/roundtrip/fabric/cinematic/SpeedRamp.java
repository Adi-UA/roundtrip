package com.roundtrip.fabric.cinematic;

import java.util.function.IntPredicate;

/**
 * Computes C2-continuous simulation-ticks-per-frame speed ramps into and out of slow-motion windows
 * so cinematic pacing eases smoothly instead of snapping at tick boundaries.
 */
final class SpeedRamp {
  private static final double NORMAL_TICKS_PER_FRAME = 1.0 / 3.5;
  private static final double SLOW_MO_TICKS_PER_FRAME = 1.0 / 8.0;
  private static final double RAMP_IN_TICKS = 4.0;
  private static final double RAMP_OUT_TICKS = 5.0;

  private final double[] starts;
  private final double[] ends;

  private SpeedRamp(final double[] starts, final double[] ends) {
    this.starts = starts;
    this.ends = ends;
  }

  static SpeedRamp fromPredicate(final int totalTicks, final IntPredicate isSlowMoTick) {
    int count = 0;
    boolean inWindow = false;
    for (int t = 0; t < totalTicks; t++) {
      final boolean slow = isSlowMoTick.test(t);
      if (slow && !inWindow) {
        count++;
      }
      inWindow = slow;
    }
    final double[] starts = new double[count];
    final double[] ends = new double[count];
    int idx = 0;
    int start = -1;
    for (int t = 0; t < totalTicks; t++) {
      if (isSlowMoTick.test(t)) {
        if (start < 0) {
          start = t;
        }
      } else if (start >= 0) {
        starts[idx] = start;
        ends[idx] = t;
        idx++;
        start = -1;
      }
    }
    if (start >= 0) {
      starts[idx] = start;
      ends[idx] = totalTicks;
    }
    return new SpeedRamp(starts, ends);
  }

  double ticksPerFrameAt(final double simTime) {
    double slowWeight = 0.0;
    for (int i = 0; i < starts.length; i++) {
      final double w;
      if (simTime >= starts[i] && simTime <= ends[i]) {
        w = 1.0;
      } else if (simTime < starts[i]) {
        final double dist = starts[i] - simTime;
        w = dist >= RAMP_IN_TICKS ? 0.0 : 1.0 - smootherstep(dist / RAMP_IN_TICKS);
      } else {
        final double dist = simTime - ends[i];
        w = dist >= RAMP_OUT_TICKS ? 0.0 : 1.0 - smootherstep(dist / RAMP_OUT_TICKS);
      }
      if (w > slowWeight) {
        slowWeight = w;
      }
    }
    return NORMAL_TICKS_PER_FRAME + (SLOW_MO_TICKS_PER_FRAME - NORMAL_TICKS_PER_FRAME) * slowWeight;
  }

  private static double smootherstep(final double x) {
    final double t = Math.clamp(x, 0.0, 1.0);
    return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
  }
}
