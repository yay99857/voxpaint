# VoxPaint

**Paint any block or plant in Minecraft 26.3 (including grass, flowers, leaves, stairs, and modded blocks) with a handcrafted two-ring radial Color Wheel.**

*Inspired by Voxium by `@BorgesDev`.*

*🇧🇷 Versão em português mais abaixo.*

![Overview of painted grass and flowers](https://media.forgecdn.net/attachments/2287/71/overview-png.png)

## ✨ Features

![Painting grass, tall grass, and flowers](https://media.forgecdn.net/attachments/2287/72/brush-painting-gif.gif)

![Animated radial color wheel](https://media.forgecdn.net/attachments/2287/73/brush-wheel-gif.gif)

- **Artisan's Brush (`voxpaint:brush`):**
  - Two-ring radial color wheel (**30 colors** + Clear) with smooth animations, clickable swatches, and scroll-wheel color cycling.
  - **Tint Mode** keeps original block details; **Solid Coat Mode** gives a clean matte coat.
  - Paints **any block** — grass, short/tall grass, flowers, leaves, stairs, slabs, chests, and modded machines without breaking `BlockEntity` behavior.
  - **Animated purple & gold icon** whose bristles dynamically match your active paint color.
- **Preservation:** Silk Touch drops (configurable) and Creative Pick Block preserve paint data onto the `ItemStack` with an inventory badge and tooltip.
- **Modpack & Addon Friendly:** Supports block tags (`#voxpaint:unpaintable`, `#voxpaint:use_block_first`), datapack JSON palettes, server config options (dye cost, durability, max area), and a Java API (`VoxPaintAPI`, `BlockPaintEvent`).

## ✋ Controls & Crafting

![Color wheel screenshot](https://media.forgecdn.net/attachments/2287/76/brush-wheel-png.png)

- **R** or **Right-Click air:** Open radial wheel (tap to keep open, hold & release to quick-pick, or click)
- **Scroll** inside wheel: Step through colors
- **Shift + Scroll:** Cycle area size (`1x1`, `3x3`, `5x5`)
- **Right-Click block:** Paint — also works on functional blocks (furnaces, machines, reactor controllers) without opening their menu
- **Shift + Right-Click block:** Eyedropper (copies paint color/mode)
- **Late-Mid Game Recipe** (Rare & Fire-Resistant):
  - **Artisan's Brush:** Amethyst Shard + Wool + Diamond + Gold Ingot + Blaze Rod

---

## 🇧🇷 Em Português

**Pinte qualquer bloco ou planta no Minecraft 26.3 (grama, flores, folhas, escadas e blocos de outros mods) com uma roda radial de cores.**

*Inspirado em Voxium por `@BorgesDev`.*

- **Pincel do Artesão:** 30 cores em 2 anéis, modo **Tingir** ou **Tinta Sólida**, cerdas animadas que mudam de cor e conta-gotas (`Shift + Clique Direito`). Pinta também blocos com menu (fornalhas, máquinas, controladores de reator) sem abrir a interface.
- **Controles:** `R` ou clique direito no ar abre a roda; `Scroll` na roda troca de cor; `Shift + Scroll` muda a área (`1x1`, `3x3`, `5x5`).
- **Compatível com mods:** armazena os dados por chunk sem substituir blocos nem quebrar máquinas, com tags, JSON para datapacks e API Java para addons.

---

## Publishing checklist (not part of the page)
- CurseForge project ID: `1835173` (can update the existing project or target a new VoxPaint project ID)
- Avatar: `docs/curseforge_avatar.png` (400×400)
- Media (CDN URLs above; re-record with `./gradlew runShots` if needed to remove old overview shot): `docs/gifs/brush-painting.gif`, `docs/gifs/brush-wheel.gif`, `docs/screenshots/overview.png`, `docs/screenshots/brush-wheel.png`
- Upload beta release:
  ```bash
  ./gradlew build runGameTestServer
  python tools/publish_curseforge.py <PROJECT_ID> --release-type beta
  ```
