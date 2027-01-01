package com.roundtrip.fabric.gametest;

import com.roundtrip.gametest.BoomerangGameTests;
import java.util.List;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;

/** Hands the shared Roundtrip in-world GameTests to Fabric's test runner. */
public final class RoundtripFabricGameTests {
  private static final String EMPTY_STRUCTURE = BoomerangGameTests.NAMESPACE + ":empty";
  private static final int MAX_TICKS = 160;

  @GameTestGenerator
  public List<TestFunction> tests() {
    // Give every test its own batch so discs and AoE abilities never bleed into neighboring tests.
    return BoomerangGameTests.tests().entrySet().stream()
        .map(
            test ->
                new TestFunction(
                    test.getKey().getPath(),
                    test.getKey().toString(),
                    EMPTY_STRUCTURE,
                    MAX_TICKS,
                    0L,
                    true,
                    test.getValue()))
        .toList();
  }
}
