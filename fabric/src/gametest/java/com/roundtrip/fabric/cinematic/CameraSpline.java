package com.roundtrip.fabric.cinematic;

import java.util.List;
import net.minecraft.world.phys.Vec3;

/**
 * Pure Catmull-Rom spline and smoothstep camera math for fluid cinematic dolly, orbit, crane, and
 * tracking shots without 20Hz stair-stepping.
 */
public final class CameraSpline {
  private final List<Vec3> positions;
  private final List<Vec3> lookTargets;
  private final double startFov;
  private final double endFov;

  public CameraSpline(
      final List<Vec3> positions,
      final List<Vec3> lookTargets,
      final double startFov,
      final double endFov) {
    if (positions.size() < 2 || lookTargets.size() < 2) {
      throw new IllegalArgumentException("CameraSpline requires at least 2 control points");
    }
    this.positions = List.copyOf(positions);
    this.lookTargets = List.copyOf(lookTargets);
    this.startFov = startFov;
    this.endFov = endFov;
  }

  public static CameraSpline linear(
      final Vec3 fromPos,
      final Vec3 toPos,
      final Vec3 fromLook,
      final Vec3 toLook,
      final double startFov,
      final double endFov) {
    return new CameraSpline(List.of(fromPos, toPos), List.of(fromLook, toLook), startFov, endFov);
  }

  /** Evaluates the camera pose at normalized time {@code t} in {@code [0, 1]}. */
  public Pose sample(final double t) {
    final double clamped = Math.clamp(t, 0.0, 1.0);
    final double eased = smoothstep(clamped);
    final Vec3 pos = evaluateCatmullRom(positions, eased);
    final Vec3 look = evaluateCatmullRom(lookTargets, eased);
    final Vec3 delta = look.subtract(pos);
    final double horiz = Math.hypot(delta.x, delta.z);
    final float yaw = (float) (Math.toDegrees(Math.atan2(-delta.x, delta.z)));
    final float pitch = (float) (Math.toDegrees(-Math.atan2(delta.y, Math.max(1e-5, horiz))));
    final int fov = (int) Math.round(startFov + (endFov - startFov) * eased);
    return new Pose(pos, yaw, pitch, fov);
  }

  private static Vec3 evaluateCatmullRom(final List<Vec3> pts, final double u) {
    final int n = pts.size();
    if (n == 2) {
      return pts.get(0).lerp(pts.get(1), u);
    }
    final double scaled = u * (n - 1);
    final int seg = Math.min((int) Math.floor(scaled), n - 2);
    final double t = scaled - seg;

    final Vec3 p0 = pts.get(Math.max(0, seg - 1));
    final Vec3 p1 = pts.get(seg);
    final Vec3 p2 = pts.get(seg + 1);
    final Vec3 p3 = pts.get(Math.min(n - 1, seg + 2));

    final double t2 = t * t;
    final double t3 = t2 * t;
    final double x = catmullScalar(p0.x, p1.x, p2.x, p3.x, t, t2, t3);
    final double y = catmullScalar(p0.y, p1.y, p2.y, p3.y, t, t2, t3);
    final double z = catmullScalar(p0.z, p1.z, p2.z, p3.z, t, t2, t3);
    return new Vec3(x, y, z);
  }

  private static double catmullScalar(
      final double p0,
      final double p1,
      final double p2,
      final double p3,
      final double t,
      final double t2,
      final double t3) {
    return 0.5
        * ((2.0 * p1)
            + (-p0 + p2) * t
            + (2.0 * p0 - 5.0 * p1 + 4.0 * p2 - p3) * t2
            + (-p0 + 3.0 * p1 - 3.0 * p2 + p3) * t3);
  }

  private static double smoothstep(final double x) {
    return x * x * (3.0 - 2.0 * x);
  }

  public record Pose(Vec3 position, float yaw, float pitch, int fov) {}
}
