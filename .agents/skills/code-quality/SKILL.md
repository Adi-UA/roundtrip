---
name: code-quality
description: Anti-slop engineering standards for Roundtrip. Use before designing, writing, or refactoring any Java or Gradle code.
---

# Code Quality & Module Design

Write code that a human Minecraft modder can read in one pass without fighting layers of boilerplate.

## Design before coding

- **Agree on shape first** before creating new packages, public classes, or saved data formats.
- **One job per class and method.** Split flight physics, hit/bounce rules, inventory return, and visual/particle effects into focused, cohesive classes instead of one giant entity class. Keep files calm and scannable, but do **not** shatter cohesive code into tiny superfluous files just to chase a line count.
- **Keep pure math pure.** Put trajectory, bounce, return curve, and damage math in plain Java classes with zero Minecraft world dependencies so JUnit tests run in milliseconds and future MC version ports (26.2, 26.1, 1.21.x) barely touch core logic.
- **Prefer data over subclasses.** Different boomerangs and discs should differ by a data record (`BoomerangStats`) and small behavior hooks — not a deep inheritance tree.

## Anti-slop rules

- **No speculative abstractions.** Do not add factories, managers, or single-use interfaces "just in case." Add an abstraction only when two real callers need it.
- **No magic numbers.** Name every tuning constant (range, speed, spin rate, return threshold) and put it in one obvious place.
- **No silent catches or dead code.** Never swallow exceptions, leave unused parameters, or keep commented-out attempts.
- **Minimize mixins.** Use vanilla APIs and each loader's hooks first. Any mixin needs a one-line comment explaining why no loader hook covers it.
- **Plain names and short comments.** Name things for what they mean in the game (`maxRangeBlocks`, `isReturning`, `bounceCount`). Comment *why* something non-obvious exists, never *what* the next line literally does.
- **Use MC 26.3's native entity interpolation.** For server-driven moving entities with `updateInterval(1)`, override `createInterpolationHandler()` to return `LinearInterpolationHandler.create(this, 2)` and do **not** manually dead-reckon `setPos` on client ticks (which double-steps and fights incoming server packets). Use `snapTo(...)` on spawn so `xOld/yOld/zOld` start at the launch origin.
- **Verify with real tests and client checks.** Every behavior change gets unit tests for its pure logic and GameTests for in-world behavior. Whenever a playtest uncovers a bug, add a regression test that would have caught it, and run `python3 scripts/client_log_check.py` after any client or asset change.
