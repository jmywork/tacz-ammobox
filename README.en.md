# TACZ Ammo Box

Ammo packaging for **Timeless and Classics Zero (TACZ)**: pack loose ammo into boxes and crates, then fill TACZ ammo boxes automatically.

- Minecraft 1.20.1 / Forge 47.3.19
- TACZ 1.2.0 or 1.2.0-hotfix
- Create 6.0.x optional
- GPL-3.0-only
- Author jmywork
- Version `0.5.0`

中文: [README.md](README.md)

Capacity API and data-driven config: [docs/api.md](docs/api.md).
Satellite guns (easter egg): [docs/satellite.md](docs/satellite.md).

## Install

1. Install Forge 1.20.1.
2. Install TACZ 1.2.0 or 1.2.0-hotfix.
3. Put `taczammobox-1.20.1-0.5.0.jar` into `mods/`.
4. Create is optional; install it only if you want deployer support.

## Quick start

- **Box**: right-click to unpack one stack; press `V` to fill a matching TACZ ammo box. Holding loose ammo and pressing `V` fills the box directly; any remainder stays in your hand.
- Loose ammo keeps pulling matching stacks from your inventory, Sophisticated Backpacks and Curios: it fills as much as possible and **never wastes**. Boxes/crates also aggregate matching packages: with waste **on** the last package may be partially wasted; with waste **off** filling stops before a package that does not fit.
- With an inventory/container open, hover loose ammo, a box or a crate and press `V` to fill from that slot. When the held stack runs out, the same item is pulled from your inventory, Sophisticated Backpacks or Curios. Disable this with `autoRefill` in `settings.json` if another refill mod conflicts.
- **Crate**: right-click to place; 9 boxes ↔ 1 crate.
- **Box pile**: sneak-right-click a block to place; the pile turns to face you (labels toward you). Right-click a pile to take one box (to hand when empty, stack when holding the same box, otherwise into inventory); sneak-right-click a matching pile to add. Up to 12 boxes per pile; breaking drops all.
- **Pack**: press `H` (rebindable) or run `/taczammobox pack` to turn full loose-ammo stacks in inventory, Curios and the open container (including Sophisticated Backpacks and chests) into new boxes. Partial stacks stay where they are.
- **Ammo belt**: keep it in your inventory/Curios; the main-hand gun is fed from compressed boxes/crates whenever its magazine is below full, without starting a reload. Normal behavior resumes when the belt is empty or the gun overheats. Craftable since 0.4.0.
- **Auto-fire extended magazines**: for bolt-action guns. Standard I / II / III hold 10 / 20 / 30 rounds at 200 / 400 / 600 RPM. Craft them in the TACZ gun smith table: sniper extended mag III + 4 netherite ingots + 4 nether stars → standard I; standard I + 4 netherite ingots + 4 nether stars → standard II; standard II + 8 netherite blocks → standard III. The gun switches to full auto and skips the bolt action while one is installed.
- **Ammo Assembler**: recipe-driven; the GUI reads TACZ gun smith table recipes into Ammo / Recipe / Output columns, with six configurable faces and redstone control.
- **Satellite rack** (easter egg): mounts up to 10 TACZ guns in a fan behind the player; each gun picks its own target, press `X` to mark a focus target.
- **Service satellite rack**: craftable from 4 netherite blocks, a beacon, an ammo chain, 2 dragon breath and a dragon head; keeps its own per-ammo-type feed buffer.
- **Easter eggs**: the ammo belt, the easter auto-fire magazine III (infinite ammo, 1200 RPM, gun's own capacity plus the level III extended-mag effect, no recoil) and the satellite rack are easter eggs; their tooltip says so and they have **no recipes**.
- **Target priority**: `boxPriority` in `settings.json` controls the order of `main_hand / inventory / curios / open_container`.
- **Doctor / recipe reload**: `/taczammobox doctor` checks config and generated assets; `/taczammobox reloadrecipes` reloads data packs and third-party recipe injection.
- **Ammo Packer**: loose ammo → box, 9 boxes → crate, or unpack. Its GUI has a filter slot; insert loose ammo/a box/a crate to process only that ammo type.
- **The filter is a ghost/marker slot**: left-click with an item to set it, right-click or empty-hand click to clear; the item is not consumed, cannot be taken out, and is not dropped when the machine is broken.
- **Ammo Loader**: fills TACZ ammo boxes from boxes, crates or loose ammo. Its GUI has a filter slot for the same ammo-type filter.
- `/taczammobox waste true|false` controls whether partially fitting packages are wasted.
- `V` can be rebound in Controls → TACZ Ammo Box → Fill Ammo Box.

## Machines

**Ammo Packer**: iron ingots, iron block, 2 redstone blocks, crafting table, hopper.

- Two slots: input ammo/boxes/crates, output result.
- GUI switches between Pack and Unpack.
- Six independent faces: input, output or disabled. Default: bottom output, others input.
- Redstone control and auto I/O.
- Comparator: 0 idle, 1–14 progress, 15 output ready.

**Ammo Loader**: iron ingots, anvil, redstone block, 2 chests, ammo packer.

- Three slots: ammo box in, source, ammo box out.
- The box moves to the output only when it is full.
- Same per-face configuration, redstone and auto I/O.
- Comparator: 0 idle, 1–14 progress, 15 output ready.

**Ammo Assembler**: 4 iron ingots, 4 copper ingots, piston.

- Three columns: ammo / recipe / output; recipes come from the TACZ gun smith table and start only when every material is present.
- Six configurable faces, redstone control, auto I/O, optional recipe lock.
- Comparator: 0 idle, 1–14 progress, 15 output ready.

## Optional overlays

With **Jade** or **WTHIT** installed, look at a machine or a third-party crate to see:

- Ammo Packer: mode, redstone state, progress
- Ammo Loader: redstone state, progress
- Third-party crate: ammo type

Both are optional; the mod works without them.

## Compatibility

- **Sophisticated Backpacks**: `V` also searches ammo boxes inside backpacks
- **DCSharp**: reads its custom iron/gold/diamond box stack counts automatically
- **JEI**: optional Packer/Loader/Assembler processing categories and an auto-fire magazine category
- **Curios**: ammo boxes in equipped curio slots are searched too
- Without these mods, only the normal player inventory is searched

## Config

`config/taczammobox/settings.json`:

```json
{
  "waste": true,
  "packerTicks": 5,
  "loaderTicks": 5
}
```

- `waste`: `true` = consume a partially fitting package and discard the remainder; `false` = require the whole package to fit.
- `packerTicks` / `loaderTicks`: ticks per operation, **20 ticks = 1 second**, default `5`.
- Run `/taczammobox reload` on the server after editing (it also syncs clients), or restart.
- If a custom box has the wrong capacity, hold it and run `/taczammobox capacity held <capacity>`; no JSON editing needed.

See [docs/config.md](docs/config.md).

## Third-party gun packs

1. Install the same pack on server and clients.
2. Start the server and run `/taczammobox scan`.
3. Restart the server.
4. Put the server's `ammo_boxes.json` into each client instance at `config/taczammobox/`; only use `overrides/config/taczammobox/` when building a modpack (it is copied into the client `config` on install).
5. Restart clients.

Client and server must use the same config, or items will be missing. See [docs/third-party-gun-packs.md](docs/third-party-gun-packs.md).

## Commands

| Command | Permission | Description |
|---|---|---|
| `/taczammobox help` | any | Show common commands and config path |
| `/taczammobox pack` | any | Pack full loose-ammo stacks into new boxes |
| `/taczammobox packtoggle [true\|false]` | any / 2 | Show or set one-key packing |
| `/taczammobox dump` | 2 | Export loaded ammo types to `detected_ammo.json` |
| `/taczammobox scan` | 2 | Add missing ammo only; never removes existing entries; restart required |
| `/taczammobox clean` | 2 | Remove invalid ammo entries directly |
| `/taczammobox cleanup [radius]` | 2 | Remove orphan boxes in players/containers/drops; default 64 |
| `/taczammobox reload` | 2 | Reload `settings.json` / `features.json` / `autofire.json` and sync to clients |
| `/taczammobox doctor` | any | Self-check config, generated assets and optional mod compatibility |
| `/taczammobox reloadrecipes` | 2 | Reload data packs and third-party recipe injection |
| `/taczammobox priority` | any | Show the fill search priority |
| `/taczammobox autorefill` | any | Show the auto-refill toggle |
| `/taczammobox autorefill <true\|false>` | 2 | Set the auto-refill toggle |
| `/taczammobox capacity held <capacity>` | 2 | Override the held box's capacity (with ammo) |
| `/taczammobox capacity heldlevel <capacity>` | 2 | Override the held box's current level (all ammo) |
| `/taczammobox capacity heldmult <multiplier>` | 2 | Set the held box's current-level capacity multiplier |
| `/taczammobox waste` | any | Show the waste setting |
| `/taczammobox waste <true\|false>` | 2 | Change the waste setting |

See [docs/commands.md](docs/commands.md).

## Server setup

On login the server compares both ammo lists; a mismatch disconnects with a missing/extra count message.

Actual paths:

- Server: `<server root>/config/taczammobox/ammo_boxes.json`
- Client: `<client instance>/config/taczammobox/ammo_boxes.json`
  - CurseForge/Prism instances use the instance's `config`, **not `overrides`**
  - Singleplayer: `.minecraft/config/taczammobox/`
- `overrides/config/taczammobox/` is only the **modpack project** staging folder; it is copied into the client `config` on install.

Put the validated `ammo_boxes.json` and `settings.json` at the paths above on both sides.

See [docs/server-setup.en.md](docs/server-setup.en.md).

## Feedback

Include `logs/latest.log`, TACZ/Create/gun pack versions and reproduction steps.
