package com.roundtrip.registry;

import com.roundtrip.Roundtrip;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/** Sound events for throwing, bouncing, hitting, and catching boomerangs and discs. */
public final class ModSounds {
  public static final SoundEvent BOOMERANG_THROW = register("item.boomerang.throw");
  public static final SoundEvent BOOMERANG_BOUNCE = register("entity.boomerang.bounce");
  public static final SoundEvent BOOMERANG_HIT = register("entity.boomerang.hit");
  public static final SoundEvent BOOMERANG_CATCH = register("entity.boomerang.catch");

  private ModSounds() {}

  public static void register() {}

  private static SoundEvent register(final String path) {
    final ResourceLocation id = Roundtrip.id(path);
    return Registry.register(
        BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
  }
}
