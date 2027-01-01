package com.roundtrip.fabric.gametest;

import com.roundtrip.gametest.BoomerangGameTests;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/** Registers shared Roundtrip in-world GameTests on Fabric. */
public final class RoundtripFabricGameTests implements ModInitializer {
  @Override
  public void onInitialize() {
    BoomerangGameTests.tests()
        .forEach((id, test) -> Registry.register(BuiltInRegistries.TEST_FUNCTION, id, test));
  }
}
