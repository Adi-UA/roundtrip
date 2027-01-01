package com.roundtrip.neoforge.gametest;

import com.roundtrip.gametest.BoomerangGameTests;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Registers shared Roundtrip in-world GameTests on NeoForge. */
@Mod("roundtrip_gametest")
public final class RoundtripNeoForgeGameTests {
  public RoundtripNeoForgeGameTests(final IEventBus modBus) {
    modBus.addListener(
        (final RegisterEvent event) ->
            event.register(
                Registries.TEST_FUNCTION,
                helper -> BoomerangGameTests.tests().forEach(helper::register)));
  }
}
