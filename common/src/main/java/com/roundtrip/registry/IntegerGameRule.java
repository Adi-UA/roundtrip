package com.roundtrip.registry;

import java.util.function.BiConsumer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;

/** A whole-number gamerule whose stored value is always read inside its allowed range. */
public record IntegerGameRule(GameRules.Key<GameRules.IntegerValue> key, int min, int max) {
  /** Clamps because a hand-edited world file can hold any number. */
  public int get(final ServerLevel level) {
    return Math.clamp(level.getGameRules().getInt(key), min, max);
  }

  /** A change listener that pulls an out-of-range value back to the nearest allowed one. */
  public static BiConsumer<MinecraftServer, GameRules.IntegerValue> clampOnChange(
      final int min, final int max) {
    return (server, value) -> {
      final int allowed = Math.clamp(value.get(), min, max);
      if (allowed != value.get()) {
        value.set(allowed, server);
      }
    };
  }
}
