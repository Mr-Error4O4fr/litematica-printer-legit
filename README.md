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
| 26.4 and 26.4.1 (one jar) | [`legit-26.4.x`](https://github.com/Mr-Error4O4fr/litematica-printer-legit/tree/legit-26.4.x) | [v3.5.0-legit-26.4.x](https://github.com/Mr-Error4O4fr/litematica-printer-legit/releases/tag/v3.5.0-legit-26.4.x) |
| 26.3 | [`main`](https://github.com/Mr-Error4O4fr/litematica-printer-legit/tree/main) | [v3.5.0-legit-26.3](https://github.com/Mr-Error4O4fr/litematica-printer-legit/releases/tag/v3.5.0-legit-26.3) |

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
| `printingRange` | 4.5 | Maximum distance from the eye to the clicked point (up to 10, never more than your own interaction range) |
| `hotbarOnly` | off | Never swap items from the inventory |
| `excludeBlocks` | empty | Block ids that are never placed or changed, e.g. `minecraft:glass` |
| `showSkipReason` | on | The action bar says why blocks in reach are waiting |
| `interactBlocks` | on | Allow clicking existing blocks (repeater delay, note blocks, candles, ...) |

Items are swapped into the hotbar only into Litematica's `pickBlockableSlots` (default 1-5). Food stays there, and
tools and other damageable items too unless you turn off `pickBlockAvoidDamageable`.

## For server admins: switching the printer off

If the server's scoreboard has a team named `no_litematica_printer`, this fork stays off and tells the player once:

```
/team add no_litematica_printer
```

The team can stay empty. `/team remove no_litematica_printer` allows the printer again. The mod only reads the team
list that Minecraft sends to every player anyway; it sends nothing. This is a convention of this fork, not a standard,
and no protection: other mods, older versions or a modified build ignore it. Use your anticheat and rules for that.

## Performance

Light. Timed around the printer's own tick (not Litematica or its rendering), in 20 automated test runs of version
3.5.0 on a desktop PC against local Purpur 26.4 and 26.4.1 servers with GrimAC, partly three tests at once. A tick
lasts 50 ms.

| Situation | Median per tick | 95 % of ticks below | Worst single tick |
|---|---|---|---|
| Nothing left to place | 0.04 to 0.1 ms | 0.7 ms | 16 ms |
| Building | 0.01 to 0.85 ms | 2.4 ms | 14 ms |

In a few earlier test runs on 26.4 and 26.4.1, single ticks took between 0.2 and 1.2 seconds. The cause has not been
investigated.

## Privacy and safety

The mod talks only to the Minecraft server you are playing on. It makes no web requests, has no telemetry and reads or
writes no files of its own (settings are stored in Litematica's config).

## Tested with

Tested against [GrimAC](https://github.com/GrimAnticheat/Grim) 2.3.75 on local Purpur 26.4 and 26.4.1 test servers
without alerts or setbacks. Other anticheats and other server setups are **not** tested, neither are two-block-high
kelp, sugar cane and the material list when the server refuses a click.

## Known limitations

- Liquids and lily pads are not placed, rails are sometimes incomplete.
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

With JDK 25: `./gradlew build`. The jar is written to `build/libs/`.

## Deutsch

Inoffizieller Fork von **MrError4O4**, größtenteils mit Hilfe von **Claude Code** (KI von Anthropic) entstanden.
Original: Litematica Printer von **aleksilassila**, 26.x-Port von **sakura-ryoko**, Litematica von **maruohon**.

Der Mod setzt die Blöcke eines Schematics wie ein Spieler: Kopf drehen, mit dem Fadenkreuz treffen, klicken. Er
verbindet sich nur mit dem Minecraft-Server, auf dem du spielst (keine Telemetrie, keine Webanfragen). Auf vielen
Servern ist automatisches Bauen verboten, auch wenn das Anticheat nichts meldet. Benutzung auf eigene Gefahr.

## License

[GNU AGPL-3.0](LICENSE.md), like the original. If you pass on a modified version, you have to publish its source too.
