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
- **Use 1-step native interpolation and ray-AABB hit checks.** For server-driven moving entities with `updateInterval(1)`, use 1 interpolation step (`LinearInterpolationHandler.create(this, 1)` on 26.3, `INTERPOLATION_STEPS = 1` on older ports) and do **not** manually dead-reckon `setPos` on client ticks — 2+ steps leave fast projectiles ~2 blocks behind server hit flashes, while 1 step preserves smooth sub-tick `Mth.lerp` glide. Use `snapTo`/`moveTo` on spawn and narrow-phase ray-vs-expanded-AABB (`clip`) for mob hits so diagonal flights never cause phantom AABB-corner hits.
- **Harden server-side abilities.** Throttle incoming ability packets per player *before* scanning entities, scan the AABB once per request, prune static player maps, verify teleport destinations (loaded chunk, build height, full AABB inside world border, vertical path clip, `stopRiding()`, no wall-clipping bypass), and check `TAG_ANY_NUMERIC` on older NBT boolean reads.
- **Keep port branches thin and in parity.** Propagate every gameplay, security, and test fix to all active port branches (`26.2`, `26.1`, `1.21.4`, `1.21.1`, `1.20.1`). Keep `common/` pure-Java rules byte-identical and keep `docs/`/`README.md` (including `docs/openspec/`) on `main`. Check actual target MC JARs instead of guessing (e.g., `#minecraft:enchantable/melee_weapon` on 26.x vs `#minecraft:enchantable/sword` on 1.21.x; `light_emission` is 1.21.2+ only; cache Forge 1.20.1 `EnchantmentCategory.create(...)` once in a static field).
- **Verify with strict tests, client checks, and JAR hygiene.** Put invariant checks (like anti-tunneling) in `onEachTick` fail-fast hooks rather than `succeedWhen`, call real dispatchers (`ExpandRules.triggerForOwner`), test real enchanting-table rolls (`EnchantmentHelper.selectEnchantment`) and Survival `AnvilMenu` instead of only `.canEnchant()`, keep written-book lang pages within ~240 characters (14 lines), isolate GameTest batches on 1.20.1–1.21.4, add negative off-axis/rejection assertions, run `python3 scripts/client_log_check.py`, and confirm shipped JARs exclude `gametest/` and `cinematic/` via `jar tf`.
