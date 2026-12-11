<p align="center"><img src="src/main/resources/voxpaint_logo.png" width="128" alt="VoxPaint"></p>

# VoxPaint

**Late-mid game Voxs Brush for Minecraft 26.3 (NeoForge): paint any vanilla or modded block (including grass, flowers, plants, leaves, and machines) with a handcrafted two-ring radial color wheel.**

*Inspired by [Voxium](https://x.com/BorgesDev) by `@BorgesDev`.*

![Overview of painted grass and flowers](docs/screenshots/overview.png)

## ✨ Showcase

| Painting Any Block & Plant | Two-Ring Radial Color Wheel |
|---|---|
| ![Painting grass, tall grass, and flowers](docs/gifs/brush-painting.gif) | ![Animated radial color wheel](docs/gifs/brush-wheel.gif) |

## 🎨 Features
- **Universal Block Compatibility:** Works automatically on **any vanilla or modded block** (grass, short/tall grass, flowers, leaves, stairs, slabs, fences, chests, and modded machines with `BlockEntity`) without replacing the underlying `BlockState`.
- **Voxs Brush (`voxpaint:brush`):**
  - **30-color concentric radial wheel** (10 inner neutrals/naturals + 20 outer spectrum hues + center Clear option).
  - **Tint Mode** preserves the block's original texture details; **Solid Coat Mode** applies a clean matte painted finish.
  - **Animated bristles** dynamically tinted to your selected color.
- **Silk Touch & Pick Block Preservation:** Breaking with Silk Touch (configurable) or middle-clicking in Creative keeps paint data on the item, with a subtle inventory badge and tooltip.

## ✋ Controls
| Action | Result |
|---|---|
| **R** or **Right-Click air** | Open the Brush radial wheel (tap to keep open, hold & release to quick-pick, click any swatch) |
| **Scroll** (in wheel) | Cycle smoothly through colors |
| **Shift + Scroll** (in-game or wheel) | Cycle area size (`1x1`, `3x3`, `5x5`) |
| **Right-Click block** | Paint target area (pairs double plants, doors, and beds). Works on functional blocks too (furnaces, machines, reactor controllers): the brush acts before the block's menu opens. Blocks in `#voxpaint:use_block_first` (doors, trapdoors, fence gates, buttons, levers) keep their normal interaction. |
| **Shift + Right-Click block** | Eyedropper: copy paint color/mode from the world |

![Color wheel screenshot](docs/screenshots/brush-wheel.png)

## 🛠 Crafting (Late-Mid Game, Rare & Fire-Resistant)
- **Voxs Brush:** `Amethyst Shard`, `#minecraft:wool`, `Diamond`, `Gold Ingot`, `Blaze Rod` (`" AW"`, `" DG"`, `"B  "`)

## 🧩 Modpack, Datapack & Addon Support
- **Block Tags:** `#voxpaint:unpaintable`, `#voxpaint:use_block_first`
- **Data-driven Palettes:** Add JSON definitions under `data/<namespace>/voxpaint/palettes/*.json`
- **Java API:** `com.voxpaint.api.VoxPaintAPI` and `BlockPaintEvent` on `NeoForge.EVENT_BUS`
- **Server Config (`voxpaint-server.toml`):** optional Survival dye consumption (`consumeDyes`, `usesPerDye`), optional tool durability (`brushDurability`), `maxRadius`, `preserveOnBreak` (`SILK_TOUCH_ONLY` / `ALWAYS` / `NEVER`), `preserveOnPickBlock`, and `paintDoubleBlocks`.

---

## Build & Assets
```bash
./gradlew build                # jar in build/libs/voxpaint-<version>.jar
./gradlew runGameTestServer    # automated in-game tests
./gradlew runClient            # launch dev client
./gradlew runShots             # regenerate README/CurseForge GIFs and screenshots
```
Editable animated item sources created in Pontilha live in `art-src/voxs_brush.pontilha`. MIT License.
