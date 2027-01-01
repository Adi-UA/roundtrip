package com.roundtrip;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Shared entry point and constants for Roundtrip across all mod loaders. */
public final class Roundtrip {
  public static final String MOD_ID = "roundtrip";
  public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

  private Roundtrip() {}

  public static void init() {
    LOGGER.info("Roundtrip initializing");
  }
}
