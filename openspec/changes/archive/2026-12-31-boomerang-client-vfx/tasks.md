# Tasks: Boomerang Client Renderer & VFX

- [ ] 3.1 Add `BoomerangRenderer` and `BoomerangEffects` in `common/src/client/java/com/roundtrip/client/`.
- [ ] 3.2 Hook `BoomerangEffects` into `BoomerangEntity` client ticks cleanly without importing client classes from `common/src/main/`.
- [ ] 3.3 Register `BoomerangRenderer` in `RoundtripFabricClient`, `RoundtripNeoForgeClient`, and `RoundtripForgeClient`.
- [ ] 3.4 Verify clean multi-loader client compilation (`:common:compileClientJava`, `:fabric:compileClientJava`, `:neoforge:compileJava`, `:forge:compileJava`) and `spotlessCheck`.
