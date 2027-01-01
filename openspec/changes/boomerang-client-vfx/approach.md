# Approach: Boomerang Client Renderer & VFX

## Architecture

Everything in this change lives in `common/src/client/java/com/roundtrip/client/` (a separate Gradle source set so server code can never import it):

- `BoomerangRenderer` extends MC 26.3's `EntityRenderer<BoomerangEntity, BoomerangRenderState>` and submits the item's `ItemStackRenderState` rotated flat (`90°` on X) and continuously spinning around Y (`ageInTicks * spinRate`).
- Luminous weapons (`Enchanted Boomerang`, `Ice Boomerang`, `Flamarang`, `Prismarine Disc`, `Light Disc`) override `getBlockLightLevel` to return `15` so they glow vividly in dark caves without requiring shader mods or mixins.
- `BoomerangEffects` spawns gentle, weapon-specific client particles along the boomerang's flight path on client ticks.
