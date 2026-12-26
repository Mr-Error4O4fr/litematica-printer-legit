# Litematica Printer Legit

> **This is an unofficial fork by [MrError4O4](https://github.com/Mr-Error4O4fr).**
> Most of the changes were written with the help of **Claude Code**, Anthropic's AI coding tool.
>
> - Original mod: [Litematica Printer](https://github.com/aleksilassila/litematica-printer) by **aleksilassila**
> - Base of this fork (Minecraft 26.x port): [sakura-ryoko/litematica-printer](https://github.com/sakura-ryoko/litematica-printer)
> - Litematica and MaLiLib: **maruohon** ([Litematica](https://github.com/maruohon/litematica)), 26.x versions by **sakura-ryoko**
>
> Please report problems with this fork [here](https://github.com/Mr-Error4O4fr/litematica-printer-legit/issues),
> **not** to the original authors.

A client-side Fabric mod for Minecraft 26.3 that places the blocks of a schematic for you, the way a player would
(thats the "Legit" Part): it turns your head onto each block and clicks it through the normal crosshair. Since 4.0 it
works with **[Litematica](https://github.com/sakura-ryoko/litematica)**, with
**[BuildPrint](https://modrinth.com/mod/buildprint)**, or with both.

> [!WARNING]
> Many servers forbid automatic building, **even if their anticheat reports nothing**. Use it only where it is allowed.
> There is no guarantee against kicks or bans. You use it at your own risk.

## Versions

| Minecraft | Branch | Download |
|---|---|---|
| 26.4 and 26.4.1 (one jar) | [`legit-26.4.x`](https://github.com/Mr-Error4O4fr/litematica-printer-legit/tree/legit-26.4.x) | [v3.5.0-legit-26.4.x](https://github.com/Mr-Error4O4fr/litematica-printer-legit/releases/tag/v3.5.0-legit-26.4.x) |
| 26.3 | [`main`](https://github.com/Mr-Error4O4fr/litematica-printer-legit/tree/main) | [v4.0.0-legit-26.3](https://github.com/Mr-Error4O4fr/litematica-printer-legit/releases/tag/v4.0.0-legit-26.3) |

4.0.0 (BuildPrint support, [waiting next to other mods](#next-to-other-mods)) is only out for Minecraft 26.3 so far.
The download for 26.4 is still 3.5.0: it needs Litematica and can crash with `Invalid selected slot` if another mod
moves the printer's item out of the hotbar while it aims (fixed in 4.0.0).

## Demo

The printer builds a small temple around the player, seen in third person (F5): the head turns to every block, the
camera stays still. Recorded on a local Purpur 26.3 server running GrimAC.

### Turbo OFF (default)

![Printing with turbo off](media/demo-turbo-off.gif)

### Turbo ON

![Printing with turbo on](media/demo-turbo-on.gif)

## What is different from the original

Modified in December 2026. Compared to the original printer:

- **Two schematic mods.** Prints Litematica's placements and BuildPrint's builds (see below).
- **Places like a player.** Smooth turning on the mouse sensitivity grid, only faces the crosshair really hits, real
  sneaking, no air placement, a small reach margin, at most one block per tick, vanilla packet order.
- **Silent rotation.** Only your head turns (what the server and others see), your camera stays with your mouse.
- **Turbo.** Up to 20 blocks per second.
- **Two keys** in Minecraft's own controls menu: `V` switches printing on and off, turbo is unbound.
- **Works while walking**, and can fetch items from your inventory into the hotbar.
- **More blocks:** connected walls, corner stairs, hanging signs, vines and lichen on several faces, eggs and petals,
  and blocks whose final state only comes later (crops, snowy grass, a locked hopper) are built.
- **Careful with your things:** never pours water or lava, never clicks endlessly on something a click can't change,
  swaps only into the hotbar slots Litematica allows, keeps food and (by default) tools.
- **Says why it waits:** a short line in the action bar, e.g. which item is missing. Blocks can be excluded.
- **Dirt paths:** places dirt if needed and flattens it with a shovel.
- **Concrete from powder:** next to or into water, where the powder hardens at once, concrete powder is used if you
  have no concrete. No powder is left behind.
- **Material list:** Litematica's material list counts down while printing. A block is taken off once the server has
  confirmed it. The idea is by **CNGM222**
  ([pull request #49](https://github.com/sakura-ryoko/litematica-printer/pull/49) of sakura-ryoko/litematica-printer).
- **Server off switch:** server admins can switch the printer off (see below).
- **Fixes:** double slabs are built, the daylight detector is no longer toggled by accident, levers, repeaters,
  comparators, doors, trapdoors and fence gates that face the wrong way are no longer clicked over and over.
- **Signs** are only filled with the schematic's text while printing is active.
- **Removed:** the unused update checker.

## Installation

1. Install [Fabric](https://fabricmc.net/use/installer/) for Minecraft 26.3 (needs Java 25).
2. Put these into your `mods/` folder:
   - the jar of this mod
   - a schematic mod, or both:
     - **Litematica:** MaLiLib 0.30.x (0.30.1 or newer) and Litematica 0.29.x
     - **BuildPrint:** [BuildPrint](https://modrinth.com/mod/buildprint) 0.5.0 or newer and
       [Fabric API](https://modrinth.com/mod/fabric-api). MaLiLib is not needed.
3. Do **not** install the original Litematica Printer next to it.

## Usage

Load a schematic with Litematica or BuildPrint, then press `V` to switch printing on and off.

The mod has two keys, both in Minecraft's own controls menu under *Litematica Printer* (with and without Litematica):

| Key | Default | What it does |
|---|---|---|
| Printer on/off | `V` | Switches printing on and off |
| Toggle turbo | not bound | Switches `turbo` on and off |

The settings are in Litematica's menu (`M + C`). Without Litematica, type `/printerlegit` or use Mod Menu.

### With BuildPrint

- The printer builds what BuildPrint shows: every loaded, visible build of your dimension, turned and mirrored as you
  placed it, only the layers of its layer view.
- It waits while BuildPrint's own printer, easy place, editor or excavator is on, says so in the action bar and goes on
  by itself afterwards. Easy break can stay on. BuildPrint has no API for the excavator, so this is read from
  `config/buildprint/config.json` and may stop working with a later BuildPrint version.
- A server that forbids printers through BuildPrint's rules (VoxelSprout Policy) keeps this printer off too.
- With Litematica installed as well, Litematica's block wins where both want one. `useLitematica` and `useBuildPrint`
  switch either one off.
- This mod uses only BuildPrint's public API for other mods and reads its config file. It contains no BuildPrint code.

### Next to other mods

- It waits while the camera is not at your player (free camera, e.g. Tweakeroo's) and says so in the action bar.
- With Tweakeroo it waits while one of these tweaks is on and names it in the action bar: Hold Use, Hold Attack,
  Periodic Use, Periodic Hold Use, Pick Before Place, Hand Restock, Swap Almost Broken Tools, and After Clicker if
  `accuratePlacementProtocol` is off. Each of them made wrong blocks, GrimAC alerts or a silent standstill in our
  tests.
- Litematica's `placementRestriction` can stay on: the printer's clicks pass, your own stay restricted.
- When another mod uses an item (auto eat), the printer does not turn your head in that tick.

## Settings

With Litematica at the bottom of Litematica's *Generic* tab (`M + C`), otherwise in the printer's own menu
(`/printerlegit`), saved in `config/litematica-printer.json`.

| Option | Default | What it does |
|---|---|---|
| `legitMode` | on | Place like a player. Off = fast mode without the human limits (anticheats may reject it) |
| `turbo` | off | One block per tick. Spectators can tell this is not a human |
| `silentRotation` | on | Only the head turns, the camera stays with the mouse |
| `rotate` | on | Off: never turn, only place where your own crosshair points |
| `placeDelayTicks` | 3 | Minimum ticks between two clicks |
| `printingRange` | 4.5 | Maximum distance from the eye to the clicked point (up to 10, never more than your own interaction range) |
| `hotbarOnly` | off | Never swap items from the inventory |
| `excludeBlocks` | empty | Block ids that are never placed or changed, e.g. `minecraft:glass` |
| `showSkipReason` | on | The action bar says why blocks in reach are waiting |
| `interactBlocks` | on | Allow clicking existing blocks (repeater delay, note blocks, candles, ...) |
| `useLitematica` / `useBuildPrint` | on | Only matter with both schematic mods installed |

Items are swapped into the hotbar only into the slots of `pickBlockableSlots` (default 1-5; Litematica's setting of
that name when Litematica is installed). Food stays there, and tools and other damageable items too unless you turn off
`pickBlockAvoidDamageable`.

## For server admins: switching the printer off

If the server's scoreboard has a team named `no_litematica_printer`, this fork stays off and tells the player once:

```
/team add no_litematica_printer
```

The team can stay empty. `/team remove no_litematica_printer` allows the printer again. The mod only reads the team
list that Minecraft sends to every player anyway; it sends nothing. This is a convention of this fork, not a standard,
and no protection: other mods, older versions or a modified build ignore it. Use your anticheat and rules for that.

## Performance

Light. Timed around the printer's own tick (not Litematica or its rendering), in 24 automated test runs of version
3.5.0 on a desktop PC against a local Purpur 26.3 server with GrimAC, partly three tests at once. A tick lasts 50 ms.

| Situation | Median per tick | 95 % of ticks below | Worst single tick |
|---|---|---|---|
| Nothing left to place | 0.04 to 0.15 ms | 1.8 ms | 27 ms |
| Building | 0.01 to 0.9 ms | 3.1 ms | 76 ms |

Version 4.0.0 with Litematica and with BuildPrint, 56 blocks around a standing player, each run alone on the machine:

| | Litematica | BuildPrint |
|---|---|---|
| Blocks per second, default / `turbo` | 6.5 / 20 | 6.5 / 20 |
| Median per tick while building, default / `turbo` | 0.06 / 1.4 ms | 0.13 / 1.7 ms |
| 95 % of building ticks below, default / `turbo` | 2.7 / 2.4 ms | 2.0 / 4.6 ms |
| Median per tick with nothing left, default / `turbo` | 0.07 / 0.07 ms | 0.12 / 0.14 ms |

## Privacy and safety

The mod talks only to the Minecraft server you are playing on. It makes no web requests and has no telemetry. The only
file of its own is `config/litematica-printer.json`, written when Litematica is not installed (with Litematica the
settings are stored in Litematica's config). With BuildPrint it reads `config/buildprint/config.json`, with Tweakeroo
it reads which tweaks are on. This says nothing about the schematic mods you use with it.

## Tested with

Version 4.0.0 against [GrimAC](https://github.com/GrimAnticheat/Grim) 2.3.75 on a local Purpur 26.3 test server:
with Litematica 0.29.1 and MaLiLib 0.30.2 alone, with BuildPrint 0.5.0 alone, and with both. Every block of the test
builds was right, without alerts or setbacks. Test runs started next to other game clients on the same PC sometimes
raised `Timer` alerts; repeated alone they were clean. With Litematica 0.29.2 and MaLiLib 0.30.3 the mixins apply and
the game starts. Auto Suite 1.1.0 next to the printer: eating, refilling and armor swaps while printing. Tweakeroo
0.30.2 (needs MaLiLib 0.30.3 and Litematica 0.29.2): the tweaks that touch clicks or items, each on its own.

**Not** tested: other anticheats and server setups, servers with BuildPrint's server rules (VoxelSprout Policy),
two-block-high kelp, sugar cane and the material list when the server refuses a click.

## Known limitations

- Liquids and lily pads are not placed, rails are sometimes incomplete.
- BuildPrint's *Excavator* raised GrimAC alerts by itself on our test server (printer off) and broke nothing there.
- BuildPrint: "Show only some materials" (`K`) is not followed, only the layer view. Containers, item frames and other
  entities of a build are not filled or placed. Printing right after you swap materials can use the old block for up to
  a second.
- A dirt path needs air above and a shovel. If the block above it is placed first, it stays plain dirt.
- The block you stand on is not flattened or tilled (Grim would flag the drop); step off it.
- Contents and states a click can't set stay empty or off: composter or honey level, a lit furnace, bites of a cake.
- Giant mushrooms with inner faces and grown chorus flowers stay incomplete. Coral blocks are placed even without
  water and die.
- While sprint-jumping past a wall, not every block is placed.
- With turbo, Paper and Purpur servers now and then drop a single click without any message, most likely when the
  server or the connection stutters and several clicks arrive at once. The printer places the block again. Only if the
  very last clicks of a build are dropped, ghost blocks can remain.
- Shortly after you start, the server may still use your previous view direction for a block, so a furnace, observer or
  lever can end up facing the wrong way. The cause is unknown; check the first blocks.
- Some schematic states can only be reached from another standpoint; walk around your build.

## Building

With JDK 25: `./gradlew build`. The jar is written to `build/libs/`. BuildPrint is not needed to build.

## Deutsch

Inoffizieller Fork von **MrError4O4**, größtenteils mit Hilfe von **Claude Code** (KI von Anthropic) entstanden.
Original: Litematica Printer von **aleksilassila**, 26.x-Port von **sakura-ryoko**, Litematica von **maruohon**.

Der Mod setzt die Blöcke eines Schematics wie ein Spieler: Kopf drehen, mit dem Fadenkreuz treffen, klicken. Er
läuft mit Litematica, mit BuildPrint (ab 4.0, auch ohne Litematica und MaLiLib) oder mit beiden. Er
verbindet sich nur mit dem Minecraft-Server, auf dem du spielst (keine Telemetrie, keine Webanfragen). Auf vielen
Servern ist automatisches Bauen verboten, auch wenn das Anticheat nichts meldet. Benutzung auf eigene Gefahr.

## License

[GNU AGPL-3.0](LICENSE.md), like the original. If you pass on a modified version, you have to publish its source too.
