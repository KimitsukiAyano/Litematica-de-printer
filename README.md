# Litematica Deprinter

**The inverse of [Litematica Printer](https://github.com/aleksilassila/litematica-printer).**
Where Printer automatically *places* blocks to match a schematic, **Deprinter automatically
*breaks* blocks** to match a schematic — using **fully vanilla-faithful, fair mining**.

It is a client-side Fabric mod that hooks into [Litematica](https://github.com/maruohon/litematica)
and reuses Litematica's own schematic-vs-world comparison (the same classification the
Schematic Verifier uses) to decide what to remove.

---

## ⚖️ Fairness policy (the core design goal)

This mod is deliberately built to behave like a very fast, very patient **vanilla player**.
It does **not** cheat, and it is **not** designed to defeat server anti-cheat. For every block
it breaks it enforces all of the following:

1. **It really looks at the block.** The player's actual rotation is turned toward the target and
   sent to the server (the normal movement/rotation packet) before mining begins.
2. **Vanilla reach.** Targets are limited to the player's own
   `getBlockInteractionRange()` (≈ 4.5 blocks in survival, 5 in creative). Nothing beyond reach is mined.
3. **Line of sight only.** A vanilla raycast from the player's eyes must actually hit the target
   block. If a wall or any block is in the way, the target is skipped — **no mining through walls**.
4. **Vanilla mining time.** Breaking is driven by Minecraft's own
   `ClientPlayerInteractionManager.updateBlockBreakingProgress`, so tool, enchantments, block
   hardness, being in water / off the ground, etc. all apply. **No instant breaking in survival.**
5. **Correct packet flow.** The vanilla `START_DESTROY_BLOCK` → progress → finish/abort packets and
   the hand swing are all produced by the vanilla code path. One block is engaged per tick and the
   vanilla break cooldown is respected.
6. **Unbreakable / out-of-range blocks are skipped** (bedrock, barriers, protected blocks, etc.).
7. **Works in both survival and creative.** Item drops are left to the player, exactly like vanilla.
8. **Natural ordering** — nearest, in-reach, visible blocks first.

### What this mod will **never** do
Break without looking · break through walls · exceed vanilla reach · instantly break in survival ·
spoof rotation/position packets · or skip any of the fairness checks "for performance".

If you need those things, this is not the mod for you — that is by design.

---

## Destroy modes

Configurable in the settings GUI (default: **Extras**):

| Mode | Meaning |
|------|---------|
| **Extras** (default) | The true inverse of Printer: break only the blocks the schematic does **not** want there. This is Litematica's *EXTRA* + *WRONG_BLOCK* + *WRONG_STATE* set (i.e. the world block is non-air and differs from the schematic block). Running Printer afterwards can then finish the build. |
| **All** | Break **every** breakable block inside the placement's sub-regions. For demolition / clearing an area defined by a schematic. |

Only blocks inside **enabled** Litematica placement sub-regions (whose schematic chunks are loaded)
are ever considered, so the mod never touches unrelated terrain.

---

## Requirements

| | |
|---|---|
| Minecraft | **1.21.11** (Fabric) |
| Mod loader | Fabric Loader ≥ 0.16 |
| Dependencies | [Fabric API](https://modrinth.com/mod/fabric-api), [MaLiLib](https://modrinth.com/mod/malilib) **0.27.x**, [Litematica](https://modrinth.com/mod/litematica) **0.26.x** |
| Optional | [Mod Menu](https://modrinth.com/mod/modmenu) (adds a config button) |

> This build targets Minecraft **1.21.11**. To target a different Minecraft version you must also
> switch to the matching Litematica / MaLiLib / Fabric API / Yarn versions — see `gradle.properties`.
> (MaLiLib and Litematica bundle their `conditional-mixin` dependency, so you do not need to install
> it separately.)

---

## Installation

1. Install Fabric Loader for Minecraft 1.21.11.
2. Put these in your `mods/` folder:
   - Fabric API
   - MaLiLib (1.21.11)
   - Litematica (1.21.11)
   - **Litematica Deprinter** (`litematica-deprinter-fabric-1.21.11-<version>.jar` from `build/libs/`)
   - *(optional)* Mod Menu
3. Launch the game.

---

## Usage

1. Load a schematic and create a placement in Litematica as usual.
2. Open the Deprinter settings — either via **Mod Menu**, or with the default hotkey **`D` then `C`**.
3. Pick a **Destroy Mode** (Extras / All) and adjust range, speed, tool auto-switch, etc.
4. **Bind the *Toggle Deprinter* hotkey** (unbound by default so it never clashes with Printer), or
   flip *Deprinter Enabled* in the GUI.
5. Stand near the placement. While enabled, the mod aims at and mines the targeted blocks one at a
   time, fairly. The block currently being mined is outlined (toggleable).

### Settings

| Setting | Default | Description |
|---|---|---|
| Deprinter Enabled | off | Master on/off toggle. |
| Destroy Mode | Extras | Extras (Printer inverse) or All (demolition). |
| Mining Attempts / Second | 10 | How often a **new** block may be engaged. Per-block mining time is always the vanilla value; this mostly matters in creative. |
| Scan Range | 4.5 | How far to look for targets. Always clamped to your vanilla reach. |
| Send Real Rotation | on | Aim the real view at the target and send it. Keep **on** — this is what makes the mod fair. |
| Auto Switch Tool | on | Before mining each block, switch to the **correct tool for its vanilla tool class**, using your **hotbar only**. Never touches the rest of the inventory; if no matching tool is in the hotbar, mines by hand/unsuitable tool at normal speed. |
| Tool Priority Order | on | **ON:** break blocks grouped by tool priority — pickaxe → shears → axe → shovel → hoe → hand — nearest/visible first within each group. **OFF:** break nearest/visible first, switching tool per block. |
| Third Person On Toggle | on | When you press the toggle hotkey, switch the camera to third person while the deprinter is on, and restore the previous view when it is turned off. |
| Render Target Box | on | Outline the block being mined. |
| Debug Logging | off | Log deprinter actions. |

### Hotkeys
- **Toggle Deprinter** — unbound by default (bind it to avoid clashing with Printer).
- **Open Config GUI** — `D, C` by default.

You can (re)bind these keys from **Mod Menu → Litematica Deprinter → Hotkeys tab**, or via the
in-game config GUI's **Hotkeys** tab. Pressing the toggle key turns the deprinter on/off and, when
*Third Person On Toggle* is enabled, flips the camera to third person while it runs.

Config and hotkeys live under their own `litematica_deprinter` namespace, so running **Printer and
Deprinter together** causes no key or setting conflicts.

### Breaking order & tools

*Auto Switch Tool* and *Tool Priority Order* only change **which block is mined next** and **which
hotbar slot is held** — every fairness rule (look, reach, line-of-sight, vanilla mining time, packet
flow) is unchanged.

- Each block is classified into a tool group by vanilla mechanics — `mineable/pickaxe`,
  `mineable/axe`, `mineable/shovel`, `mineable/hoe`, and *shears-effective* blocks (leaves, wool,
  cobweb, vines, glow lichen, …). A block matching several tools is assigned to the **highest-priority**
  one (e.g. leaves = shears + hoe → **shears**). Blocks matching none are the **hand** group.
- **Tool priority (fixed):** pickaxe → shears → axe → shovel → hoe → hand.
- **Tool Priority Order ON:** all in-reach pickaxe blocks are cleared first, then shears, and so on.
  Moving so that a higher-priority block re-enters reach makes it the next target again (no leftovers).
- **Tool Priority Order OFF:** classic nearest-first, still switching to each block's correct tool.
- Tool switching is **hotbar-only**. If the right tool is not in your hotbar, the block is mined by
  hand or with an unsuitable tool at the normal (never instant, in survival) speed.
- Gravity blocks (sand, gravel, concrete powder, …) are treated as **not part of the schematic**, so
  no falling-block handling or top-down ordering is applied.

---

## Building from source

Java 21 is required.

```bash
# 1. Fetch the Litematica + MaLiLib jars this mod builds against (into libs/)
./download-deps.sh

# 2. Build
./gradlew build
```

The finished mod jar is written to `build/libs/`.

> **Why local jars?** The exact Litematica / MaLiLib versions targeted here are not published to a
> public Maven repository, so `download-deps.sh` fetches them from Modrinth's CDN into `libs/`, and
> Fabric Loom remaps them for the dev environment. The jars are not committed to the repo.

To run the mod in a dev client: `./gradlew runClient`.

---

## How it works (implementation notes)

- **No Mixins.** All hooks go through MaLiLib's public event system
  (`IClientTickHandler`, `IKeybindProvider`, `IRenderer`, `IConfigHandler`), so there is no bytecode
  patching and nothing to break across minor Litematica updates.
- **Target selection** (`TargetFinder`) walks the enabled placement sub-region boxes near the player
  and compares `ClientWorld` block states against `WorldSchematic` block states — the same primitive
  Litematica's `SchematicVerifier` uses to classify EXTRA / WRONG_BLOCK / WRONG_STATE. Only loaded
  schematic chunks are read, so a not-yet-loaded schematic chunk can never be mistaken for "air".
- **Mining** (`DeprinterHandler`) keeps a single current target, aims at it, raycasts to enforce
  reach + line of sight, and then defers entirely to vanilla
  `updateBlockBreakingProgress` for timing, cooldown, packets and creative-vs-survival behavior.

---

## Licensing & attribution

This project is licensed under the **GNU Lesser General Public License v3.0 or later (LGPL-3.0-or-later)** —
see [`LICENSE`](LICENSE).

- **Litematica** (© masa) — LGPL-3.0. This mod depends on and interoperates with Litematica's public
  API, and its comparison approach is informed by Litematica's `SchematicVerifier`.
  Source: <https://github.com/maruohon/litematica>
- **MaLiLib** (© masa) — LGPL-3.0. Used for config, GUI, hotkey and event infrastructure.
  Source: <https://github.com/maruohon/malilib>
- **Litematica Printer** (© Aleksi Lassila and contributors) — this mod is the conceptual inverse of
  Printer. No Printer source code is copied into this project; it is referenced only as prior art for
  how to hook Litematica fairly. See <https://github.com/aleksilassila/litematica-printer> for its
  own license.

Litematica and MaLiLib are **not** bundled with or redistributed by this project; users install them
separately. Choosing LGPL-3.0 keeps this mod license-compatible with the Litematica/MaLiLib API it
builds on. All third-party marks belong to their respective owners.
