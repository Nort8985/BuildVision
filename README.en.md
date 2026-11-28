# BuildVision

**English** · [Русский](README.md)

A client-side building assistant for **Minecraft 1.21.11 (Fabric)**. It loads a schematic file and projects it into
the world as semi-transparent **ghost blocks**, then tracks how much of it you have actually built — block by block,
in real time.

BuildVision **never places, breaks or modifies blocks**. It only reads the world around you on the client, so it works
in singleplayer and on any multiplayer server where the server does not have the mod installed.

---

## Features

### Schematic loading
| Format | Extension | Notes |
| --- | --- | --- |
| Sponge schematic | `.schem` | versions 1–3, `Blocks.Palette` + var-int `BlockData`, legacy `Palette`/`BlockData`, list style palettes |
| MCEdit schematic | `.schematic` | modern palette/var-int dialect **and** the classic `Blocks`/`Data`/`AddBlocks` dialect |
| Litematica | `.litematic` | multi-region files, negative region sizes, bit-packed `BlockStates` (2–32 bits per entry) |

* Full **block states** are preserved: `minecraft:oak_stairs[facing=east,half=top,shape=straight]` keeps its
  orientation, slabs keep their type, logs keep their axis, etc.
* Unknown / modded blocks are kept as *unknown* (yellow) instead of silently becoming air or stone, so nothing is
  hidden from you.
* Corrupt, truncated or unsupported files produce a readable chat error; the mod never crashes and never swallows the
  reason. Files bigger than 512 MiB, or schematics larger than 33.5 million cells, are rejected with a clear message.
* All disk I/O happens off the render thread; world access always happens on the client thread.

### Ghost rendering
* Ghost blocks use the real baked block models, so shapes are exact — stairs, fences, torches and doors look right.
* **No BlockEntities are created.** The ghosts are plain geometry written into one translucent render buffer.
* Status colours (configurable): green = correct, red = wrong block, white/cyan = still to place, yellow = unknown.
* Transparency, tint strength, render distance, per-frame budget and per-status visibility are configurable.
* Three render modes: `TINTED` (models + colour), `TEXTURED` (models, no colour), `BOX` (cheap boxes for huge builds).
* View-frustum + distance culling, nearest-first section ordering, per-rotation/mirror palette cache, hard frame budget.

### Progress tracking
For every non-air cell the mod compares the schematic with the world: `CORRECT`, `WRONG_BLOCK`, `WRONG_STATE`,
`MISSING` or `UNKNOWN`. The scan is budgeted per tick (default 8192 cells/tick) so even million-block schematics never
stall the game, and all statistics update live.

### Build helper
* Highlights the next block to place with a soft glow box.
* Shows distance to that block and which block is required.
* Material list: how many of each block are still needed, how many you already carry, how many are missing.
* Click any material row to hide/show that block type in the world; filter by status; hide correctly placed blocks.
* **Export what is missing**: `/buildvision export` (or the *Export* button in the material list) prints the progress
  and up to 10 most needed materials into chat and copies the complete list to the clipboard.

### GUI (Minecraft styled, scalable)
Main menu (status, dimensions, progress bar, buttons) → schematic browser (folder navigation, search path, paging) →
loaded schematic list → position control (X/Y/Z move, rotate, mirror, snap, anchor to player, reset) → display
settings (transparency, tint, distance, budget, grid, colours, filters) → material list.

### Position control
Move on X/Y/Z, rotate clockwise/counter-clockwise in 90° steps, mirror on X or Z, change the anchor, snap to the block
grid, reset under the player. Everything is available both as hotkeys and in the GUI.

---

## Installation

1. Install **Fabric Loader 0.20.1+** for Minecraft **1.21.11**.
2. Put into your `mods` folder:
   * `buildvision-1.0.4.jar` (this mod)
   * `fabric-api-0.141.6+1.21.11.jar` or newer for 1.21.11 ([Fabric API](https://modrinth.com/mod/fabric-api))
3. Launch the game. BuildVision is client-only — do **not** install it on the server.

Requires Java 21+. Minecraft 1.21.11 only (the mod targets the current rendering and NBT APIs).

### Schematic folder
On first start the mod creates `<game directory>/schematics`. Drop your `.schem`, `.schematic` and `.litematic` files
there and open them from the in-game browser. The folder name is configurable (`schematicFolder`), and the browser can
also load any absolute path you type into its path field.

Two ready-made examples live in [`examples/`](examples) — copy them into your schematic folder to try the mod
immediately (`demo-house.schem` and the equivalent legacy `demo-house-legacy.schematic`).

---

## Controls

Every key can be rebound in *Options → Controls → Key Binds* under the **BuildVision** category.

| Action | Default key |
| --- | --- |
| Open BuildVision | `B` |
| Show / hide ghosts | `H` |
| Rotate 90° clockwise | `R` |
| Rotate 90° counter-clockwise | `T` |
| Cycle mirror (none → X → Z) | `M` |
| Move −X / +X | `←` / `→` |
| Move −Z / +Z | `↑` / `↓` |
| Move −Y / +Y | `Page Down` / `Page Up` |
| Cycle render mode | `O` |
| Toggle highlight | `L` |
| Toggle overlay | `U` |
| Reset position under player | `Numpad 0` |

Schematic moves are relative to the world axes; hold the key to move continuously.

**The schematic and its position are remembered.** After restarting the game just enter the world - BuildVision
reloads the last schematic and puts it back at the same place, rotation and mirror (the file has to be at the same
path). If it is gone, the mod logs that and starts without a schematic.

## Commands

Client-side, so they work on any server (`/buildvision` requires no permissions):

```
/buildvision load <path>       load a schematic (relative to the schematic folder or absolute)
/buildvision list              list loaded schematics
/buildvision toggle            show/hide the active schematic
/buildvision rotate <degrees>  rotate by 90/180/270
/buildvision mirror <x|z|none> mirror the placement
/buildvision move <dx> <dy> <dz>
/buildvision export            what is still missing (chat + full list on the clipboard)
```

## Configuration

`config/buildvision.json` is written on first launch. Everything can also be changed in the GUI.

| Option | Default | Meaning |
| --- | --- | --- |
| `renderEnabled` | `true` | master switch for ghost rendering |
| `renderMode` | `TINTED` | `TINTED`, `TEXTURED` or `BOX` |
| `ghostAlpha` | `0.45` | ghost transparency |
| `tintStrength` | `0.65` | how strongly the status colour replaces the texture |
| `renderDistance` | `96` | maximum distance (blocks) at which ghosts are drawn |
| `maxBlocksPerFrame` | `6000` | hard per-frame budget |
| `hideCorrectBlocks` | `false` | hide blocks that are already correct |
| `colorMissing` | `0x7FD8FF` | colour of blocks still to place |
| `colorCorrect` | `0x35D96B` | colour of correctly placed blocks |
| `colorWrong` | `0xFF4D4D` | colour of wrong blocks/states |
| `colorUnknown` | `0xFFD24A` | colour of unknown/undeterminable cells |
| `colorHighlight` | `0xFFF2A0` | colour of the next-block highlight |
| `highlightEnabled` | `true` | enable the highlight box |
| `showTargetDistance` | `true` | show the distance to the next block |
| `helperRadius` | `24` | radius searched for the next block to place |
| `overlayEnabled` | `true` | Build overlay (HUD) |
| `overlayCompact` | `false` | compact overlay layout |
| `overlayX`, `overlayY` | `6`, `6` | overlay position |
| `overlayMaterialLines` | `3` | material lines in the overlay |
| `snapToGrid` | `true` | allow the “Snap to grid” button |
| `gridSize` | `4` | grid step used by “snap to grid” |
| `scanBudgetPerTick` | `8192` | cells compared with the world per tick |
| `schematicFolder` | `schematics` | folder scanned by the browser |
| `lastSchematic`, `lastOriginX/Y/Z`, `lastRotation`, `lastMirror` | — | bookkeeping for restoring the last schematic |
| `chatFeedback` | `true` | print status messages in chat |

---

## Building from source

```bash
./gradlew build          # -> build/libs/buildvision-1.0.4.jar
./gradlew test           # parser, transform and palette unit tests
./gradlew runClient      # dev client (needs a full JDK 25 to run Loom 1.19)
```

The build script uses [fabric-loom-remap](https://github.com/FabricMC/fabric-loom) `1.19-SNAPSHOT`, Minecraft `1.21.11`,
Fabric Loader `0.20.1` and Fabric API `0.141.6+1.21.11`. Loom 1.19 needs **JDK 25** to run Gradle; the produced jar
targets Java 21+ just like vanilla 1.21.11.

CI (`.github/workflows/build.yml`) builds and tests the mod on every push and uploads both the jar artifact and a
`dist/` copy; it also dumps the Minecraft/Fabric API surface to `ci/api.txt` so API usage can be verified.

## Architecture

```
BuildVisionClient          entrypoint: config, wiring, event registration
├── ConfigManager          JSON config, save/load, change notification
├── SchematicManager       folder scanning, async loading, loaded schematic registry
│   ├── SchematicLoader    file checks, gzip sniffing, NBT reading, error reporting
│   └── SchematicParser    SPI  ── SpongeSchematicParser
│                                ── MceditSchematicParser
│                                ── LitematicaSchematicParser
├── Schematic              immutable palette model (short[] indices, index 0 = air)
├── PlacementManager       origin, rotation, mirror, snapping, change listeners
│   └── SchematicPlacement  transform math, transformed palette cache
├── BuildProgressTracker   budgeted world scan → per-cell BlockStatus + statistics
│   └── BlockComparator    state comparison rules
├── BuildHelper            nearest next block, cached material list
├── GhostBlockRenderer     BlockIndex-driven ghost geometry (no BlockEntities)
│   ├── BlockIndex         16³ sections, CSR cell layout, nearest-first traversal
│   ├── GhostBufferSource  single translucent block-atlas buffer + tint consumer
│   └── HighlightRenderer  next-block glow box
├── RenderFilter           per-status and per-block visibility, shared by renderer and GUI
├── BuildOverlay           HUD element
├── BuildVisionScreen      GUI screens (browser, list, placement, settings, colours, materials)
├── KeyBindings            rebindable key mappings
└── BuildVisionCommand     /buildvision
```

**Adding a new format** requires no changes to the core: implement `SchematicParser`
(`id()`, `displayName()`, `extensions()`, `matches(fileName, root)`, `parse(path, tag)`) and add it to
`SchematicParsers.ALL`. Parsers only build a `Schematic` through `Schematic.Builder`, so rendering, comparison,
the helper and the GUI pick it up automatically.

### Performance notes
* Model baking belongs to vanilla; we only emit geometry, so models are never rebuilt.
* Block states are transformed once per rotation/mirror into a cached palette array.
* `BlockIndex` stores non-air cells only, grouped in 16³ sections, so empty space costs nothing.
* Each frame a section is described by its world-space AABB (8 corners through mirror and rotation), sorted by the
  distance to its nearest point and rejected by distance and a "whole box behind the camera" test - which is why
  parts of the schematic no longer vanish while you stand inside or right next to the build.
* A hard budget (`maxBlocksPerFrame`) bounds the cost; in `BOX` mode even a million-block schematic stays smooth.
* The comparison scan runs in the client tick with a fixed budget; no world objects are touched from other threads.

## Troubleshooting

* **No ghosts visible** — press `H`, check *Settings → Show ghosts*, make sure the placement is inside your render
  distance, and check that the schematic is selected in *Loaded schematics*.
* **Ghosts are too dark/too bright** — lower `tintStrength` (or use `TEXTURED` mode) and adjust `ghostAlpha`.
* **Large schematic is slow** — use `BOX` mode, lower `renderDistance` and `maxBlocksPerFrame`.
* **File does not load** — the chat message contains the reason; unsupported extensions are listed in the message.

## License

MIT — see [LICENSE](LICENSE).
