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

A client-side Fabric mod for Minecraft 26.4 and 26.4.1 that places the blocks of a Litematica schematic for you, the way a player
would (thats the "Legit" Part): it turns your head onto each block and clicks it through the normal crosshair. 

> [!WARNING]
> Many servers forbid automatic building, **even if their anticheat reports nothing**. Use it only where it is allowed.
> There is no guarantee against kicks or bans. You use it at your own risk.

## Versions

| Minecraft | Branch | Download |
|---|---|---|
| 26.4 and 26.4.1 (one jar) | [`legit-26.4.x`](https://github.com/Mr-Error4O4fr/litematica-printer-legit/tree/legit-26.4.x) | [v3.4.1-legit-26.4.x](https://github.com/Mr-Error4O4fr/litematica-printer-legit/releases/tag/v3.4.1-legit-26.4.x) |
| 26.3 | [`main`](https://github.com/Mr-Error4O4fr/litematica-printer-legit/tree/main) | [v3.4.1-legit](https://github.com/Mr-Error4O4fr/litematica-printer-legit/releases/tag/v3.4.1-legit) |

## Demo

The printer builds a small temple around the player, seen in third person (F5): the head turns to every block, the
camera stays still. Recorded on a local Purpur 26.3 server running GrimAC.

### Turbo OFF (default)

![Printing with turbo off](media/demo-turbo-off.gif)

### Turbo ON

![Printing with turbo on](media/demo-turbo-on.gif)

## What is different from the original

Modified in December 2026. Compared to the original printer:

- **Places like a player.** Smooth turning on the mouse sensitivity grid, only faces the crosshair really hits, real
  sneaking, no air placement, a small reach margin, at most one block per tick, vanilla packet order.
- **Silent rotation.** Only your head turns (what the server and others see), your camera stays with your mouse.
- **Turbo.** Up to 20 blocks per second. The key is in Minecraft's own controls menu (unbound by default).
- **Works while walking**, and can fetch items from your inventory into the hotbar.
- **Fixes:** double slabs are built, the daylight detector is no longer toggled by accident, levers, repeaters, comparators, doors,
  trapdoors and fence gates that face the wrong way are no longer clicked over and over.
- **Signs** are only filled with the schematic's text while printing is active.
- **Removed:** the unused update checker.

## Installation

1. Install [Fabric](https://fabricmc.net/use/installer/) for Minecraft 26.4 or 26.4.1 (needs Java 25).
2. Put these into your `mods/` folder:
   - MaLiLib 0.31.x (0.31.1 or newer) and Litematica 0.30.x (0.30.1 or newer)
   - the jar from this repository's [Releases](https://github.com/Mr-Error4O4fr/litematica-printer-legit/releases)
3. Do **not** install the original Litematica Printer next to it.

## Usage

Load a schematic with Litematica, then press `CAPS_LOCK` to toggle printing or hold `V`. The keys are under Litematica's
*Hotkeys* tab (`M + C`).

## Settings

At the bottom of Litematica's *Generic* tab (`M + C`).

| Option | Default | What it does |
|---|---|---|
| `legitMode` | on | Place like a player. Off = fast mode without the human limits (anticheats may reject it) |
| `turbo` | off | One block per tick. Spectators can tell this is not a human |
| `silentRotation` | on | Only the head turns, the camera stays with the mouse |
| `rotate` | on | Off: never turn, only place where your own crosshair points |
| `placeDelayTicks` | 3 | Minimum ticks between two clicks |
| `printingRange` | 4.5 | Maximum distance from the eye to the clicked point |
| `hotbarOnly` | off | Never swap items from the inventory |
| `interactBlocks` | on | Allow clicking existing blocks (repeater delay, note blocks, candles, ...) |

## Performance

Light. Timed around the printer's own tick (not Litematica or its rendering), in 16 automated test runs of version
3.4.1 on a desktop PC against local Purpur 26.4 and 26.4.1 servers with GrimAC, partly two tests at once. A tick lasts 50 ms.

| Situation | Median per tick | 95 % of ticks below | Worst single tick |
|---|---|---|---|
| Nothing left to place | 0.05 to 0.09 ms | 0.3 ms | 3 ms |
| Building | 0.02 to 1.1 ms | 2.2 ms | 18 ms |

In a few earlier test runs on 26.4 and 26.4.1, single ticks took between 0.2 and 1.2 seconds. The cause has not been
investigated.

## Privacy and safety

The mod talks only to the Minecraft server you are playing on. It makes no web requests, has no telemetry and reads or
writes no files of its own (settings are stored in Litematica's config).

## Tested with

Tested against [GrimAC](https://github.com/GrimAnticheat/Grim) 2.3.75 on local Purpur 26.4 and 26.4.1 test servers
without alerts or setbacks. Other anticheats and other server setups are **not** tested.

## Known limitations

- Liquids are not placed, rails are sometimes incomplete.
- While sprint-jumping past a wall, not every block is placed.
- Now and then Grim rejects blocks placed against one the printer set just before (`AirLiquidPlace`, seen on 26.3).
  The printer places them again.
- With turbo, Paper and Purpur servers now and then drop a single click without any message, most likely when the
  server or the connection stutters and several clicks arrive at once. The printer places the block again. Only if the
  very last clicks of a build are dropped, ghost blocks can remain.
- Shortly after you start, the server may still use your previous view direction for a block, so a furnace, observer or
  lever can end up facing the wrong way. The cause is unknown; check the first blocks.
- Some schematic states can only be reached from another standpoint; walk around your build.

## Building

With JDK 25: `./gradlew build`. The jar is written to `build/libs/`.

## Deutsch

Inoffizieller Fork von **MrError4O4**, größtenteils mit Hilfe von **Claude Code** (KI von Anthropic) entstanden.
Original: Litematica Printer von **aleksilassila**, 26.x-Port von **sakura-ryoko**, Litematica von **maruohon**.

Der Mod setzt die Blöcke eines Schematics wie ein Spieler: Kopf drehen, mit dem Fadenkreuz treffen, klicken. Er
verbindet sich nur mit dem Minecraft-Server, auf dem du spielst (keine Telemetrie, keine Webanfragen). Auf vielen
Servern ist automatisches Bauen verboten, auch wenn das Anticheat nichts meldet. Benutzung auf eigene Gefahr.

## License

[GNU AGPL-3.0](LICENSE.md), like the original. If you pass on a modified version, you have to publish its source too.
