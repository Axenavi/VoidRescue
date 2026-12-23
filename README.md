<img src="assets/icon.png" width="128" alt="">

# VoidRescue

[![Build](https://github.com/Axenavi/VoidRescue/actions/workflows/build.yml/badge.svg)](https://github.com/Axenavi/VoidRescue/actions/workflows/build.yml)

A Paper plugin that saves players who fall into the void. They drop back in from the sky and take some damage when they land, so falling is a scare instead of a lost inventory.

## How it works

When the void starts to hurt a player, they are moved above the build limit over the last solid block they stood on, and fall from there.

- Landing costs 5 hearts before armor. By default it never kills.
- In the Nether, players return straight to that block instead, because falling from the sky would leave them on the roof.
- If a player falls into the void three times without landing, the void works as normal.

## Requirements

- Paper 1.21.4 or newer (tested on 1.21.4, 26.3 and 26.4.1)
- Java 21 for Paper 1.21, or Java 25 for Paper 26

## Install

1. Download the `VoidRescue` jar from the [latest release](https://github.com/Axenavi/VoidRescue/releases/latest).
2. Copy it into your server's `plugins` folder.
3. Restart the server.

To build and test it yourself, run `mvn package`. The jar is created in `target`.

## Configuration

Edit `plugins/VoidRescue/config.yml`, then run `/voidrescue reload`:

| Setting | Default | What it does |
| --- | --- | --- |
| `drop-at` | `last-ground` | `last-ground` drops players above the last solid block they stood on. `same-spot` drops them straight above where they fell. |
| `drop-height` | `20` | Blocks above the build limit where the fall starts. |
| `landing-damage` | `10.0` | Damage on landing, before armor. 2 is one heart. |
| `landing-can-kill` | `false` | If `false`, landing always leaves at least half a heart. |
| `max-rescues-without-landing` | `3` | Rescues in a row before the void wins. |
| `disabled-worlds` | none | Worlds where the void works as normal. |
| `check-for-updates` | `true` | Looks for a newer version when the server starts. |

## Permission

`voidrescue.use` lets a player be rescued. Everyone has it by default.

## Command

| Command | Permission | Default | What it does |
| --- | --- | --- | --- |
| `/voidrescue reload` | `voidrescue.reload` | Operators | Applies changes to `config.yml` without a restart. If the file has a mistake, the old settings stay. |

## Update notices

On startup, the plugin looks at this repository's latest release page. If there is a newer version, it says so in the console and to players with `voidrescue.update` (operators by default). It never downloads anything.

## Statistics

This plugin uses [bStats](https://bstats.org/plugin/bukkit/VoidRescue/36209) to count anonymously how many servers run it. To turn that off for all your plugins, set `enabled` to `false` in `plugins/bStats/config.yml`.

## License

[MIT](LICENSE)
