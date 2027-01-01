---
name: asset-sourcing
description: Rules for finding, editing, and crediting non-AI pixel art and audio assets in Roundtrip. Use before adding any texture, model texture, or sound file.
---

# Asset Sourcing (No AI Art)

Roundtrip uses **zero AI-generated art or audio**. Every visual and sound asset must be created by a human artist and released under an open license compatible with a free open-source Minecraft mod.

## Allowed licenses

- **Preferred:** CC0 (Public Domain), MIT, or CC-BY 3.0 / 4.0 (attribution only).
- **Avoid:** Non-Commercial (NC) unless explicitly approved by the maintainer, ShareAlike (SA) if it conflicts with asset packaging, or "free to use" pages with no clear license text.

## Good sources

- [OpenGameArt.org](https://opengameart.org/) (filter by CC0 or CC-BY, 16×16 pixel art)
- [itch.io](https://itch.io/game-assets/free/tag-pixel-art) (check the license section on each asset page)
- [Kenney.nl](https://kenney.nl/assets) (CC0)
- [Freesound.org](https://freesound.org/) (filter by CC0 / CC-BY for whoosh, spin, and clang SFX)

## Workflow when adding an asset

1. Save the unmodified original download (or license + original sprite sheet) in `art_source/<pack-name>/`.
2. Make only light local edits needed for Minecraft (nearest-neighbor resizing or discrete palette remapping) without changing the spirit of the artist's work. **Always preserve true RGBA alpha transparency** (never run alpha-stripping filters like `ffmpeg -vf hue=...`), **quantize recolors to a strict discrete pixel-art palette** (no smooth interpolated gradients or blurry transitions), and visually inspect every generated PNG before committing.
3. **In-game visual polish is encouraged.** Pair open-licensed base sprites with code-driven Minecraft effects — particle trails, emissive/glowing render layers, spin motion, impact sparks, and return glints — so weapons feel crisp and eye-catching in motion.
4. Add a row to `CREDITS.md` with: mod asset path, original work title, artist name, exact license, source URL, and a short note on any local edits.
5. Verify with `./gradlew :common:test` (including PNG alpha checks in `AssetConsistencyTest`) and `python3 scripts/client_log_check.py` before committing. Keep asset imports in their own `assets:` commit so review is easy.
