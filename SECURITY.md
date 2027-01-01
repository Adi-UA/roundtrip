# Security Policy

## Supported Versions

Security fixes are provided for the latest release targeting Minecraft 26.3 on Fabric, NeoForge, and Forge:

| Version | Supported |
| :--- | :--- |
| `0.8.x` (Minecraft 26.3) | Yes |

## Reporting a Vulnerability

If you discover a security issue, server crash vector, griefing bypass, or item duplication bug in Roundtrip, **please do not open a public GitHub issue**.

Instead, report it privately using **GitHub Security Advisories** (the **Security -> Report a vulnerability** tab on this repository).

Please include:
- Loader (Fabric, NeoForge, or Forge) and Minecraft / mod version
- Clear steps to reproduce (or a minimal world/command reproducer)
- Expected vs. actual behavior and any relevant server log excerpt

We aim to acknowledge reports within 72 hours and coordinate a fix before public disclosure.

## Server-Safety Guarantees

Roundtrip is designed for multiplayer survival servers and modpacks:

- **Zero mixins:** Roundtrip uses no mixins, coremods, or bytecode injection. All behavior runs through official Minecraft, Fabric, NeoForge, and Forge APIs.
- **Vanilla `hurtServer` gating:** Every boomerang hit and active ability (**Solar Burst**, **Tidal Vortex**, and **Jade Blink** arrival slash) applies damage and secondary effects only when `LivingEntity#hurtServer` succeeds, respecting PvP rules, spawn protection, and claim plugins.
- **Server-validated active abilities:** Client ability keybind packets are checked server-side for player liveness, spectator state, per-player cooldowns, entity ownership, and collision/world-border safety so **Jade Blink** cannot clip through solid blocks or cross the world border.
- **NBT and enchantment clamping:** Entity save data loaded from disk or commands sanitizes non-finite or negative values, clamps projectile velocity to safe bounds, and caps **Windthrow** and **Ricochet** levels to prevent crafted-item exploits or server stalls.
- **Bounded gamerules:** All server gamerules enforce hard integer limits (`roundtrip:damage_multiplier_percent` in `10..500`, `roundtrip:range_multiplier_percent` in `25..300`, `roundtrip:max_bounce_cap` in `0..16`).
