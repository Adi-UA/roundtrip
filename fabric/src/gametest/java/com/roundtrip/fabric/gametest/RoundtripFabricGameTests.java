package com.roundtrip.fabric.gametest;

import com.roundtrip.gametest.BoomerangGameTests;
import java.util.List;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;

/** Registers shared Roundtrip in-world GameTests on Fabric. */
public final class RoundtripFabricGameTests {
  private static final String EMPTY_STRUCTURE = BoomerangGameTests.NAMESPACE + ":empty";
  private static final int MAX_TICKS = 160;

  /** Gives every test its own batch, so discs and mobs never reach a neighboring test. */
  @GameTestGenerator
  public List<TestFunction> tests() {
    return BoomerangGameTests.tests().entrySet().stream()
        .map(
            test -> {
              final String name = test.getKey().getPath();
              return new TestFunction(
                  name, name, EMPTY_STRUCTURE, MAX_TICKS, 0L, true, test.getValue());
            })
        .toList();
  }
}
