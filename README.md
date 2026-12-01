# QuarryCraft2

[![Maven Build](https://github.com/Random-Lunacy/QuarryCraft2/actions/workflows/maven-build.yml/badge.svg)](https://github.com/Random-Lunacy/QuarryCraft2/actions/workflows/maven-build.yml)

A Spigot/Paper plugin that lets players build **fuel-driven, upgradeable quarries**. Lay out a chest, four diamond blocks and some iron bars, fuel it, and it digs out the marked area for you and drops the loot into storage chests.

Based on the original [QuarryCraft](https://github.com/WarrenHood/QuarryCraft-Minecraft---Spigot-1.14-Plugin-) plugin. See [Acknowledgements](#acknowledgements).

## Features

- Build a quarry from ordinary blocks, with no commands needed. Sneak-left-click the centre chest to start it.
- Fuel it with coal, charcoal, redstone, blaze powder and more (see the [player guide](docs/guide.md#fuel)).
- Upgrade mining speed, blocks per cycle and efficiency by placing blocks in an upgrade chest.
- Filter unwanted blocks with a shulker box.
- Two mining modes: classic (mines everything) and ender (skips stone, grass and dirt, but uses far more energy), unlocked by putting 4 ender pearls in an upgrade chest.
- Optional [WorldGuard](https://enginehub.org/worldguard) and [GriefPrevention](https://github.com/GriefPrevention/GriefPrevention) support so quarries can't dig into protected land.
- In-game guide book via `/qc2guide`. It is designed for Paper, where it also shows item icons; on Spigot it shows the same text without them.

## Requirements

| | |
|---|---|
| Server | Spigot or Paper for Minecraft **26.1 or newer** (built against the 26.3 API) |
| Java | **25** (what current Minecraft servers require) |
| Players | Nothing to install. The plugin is **server-side only**, so an ordinary vanilla Minecraft client works: no mods and no resource pack. |
| Optional | WorldGuard, GriefPrevention |

> Older Minecraft versions (1.18 and earlier) are no longer supported. Several API names the plugin relied on were removed (`Material.GRASS`, `Enchantment.LOOT_BONUS_BLOCKS` and others).
> This release has been tested on a live Paper 26.3 server with a vanilla client, but not on Spigot, so please test on a copy of your world first.
>
> The guide book's item icons are drawn from the client's own textures, so they need a client recent enough to show them; an older client just shows the text.

## Installation

1. Download the jar from the [Releases](https://github.com/Random-Lunacy/QuarryCraft2/releases) page, or [build it yourself](#building).
2. Drop it into your server's `plugins/` folder and restart.
3. Edit `plugins/QuarryCraft2/config.yml` if you want to (see [configuration](docs/configuration.md)) and run `/qc2reload`.

## Commands and permissions

| Command | Aliases | Permission | Default | Description |
|---|---|---|---|---|
| `/qc2guide` | `/guide` | `quarrycraft2.guide` | everyone | Gives you the guide book |
| `/qc2reload` | `/qc2r` | `quarrycraft2.reload` | op | Reloads `config.yml` |

| Permission | Default | Description |
|---|---|---|
| `quarrycraft2.build` | op | Create quarries |
| `quarrycraft2.use` | everyone | Interact with your own quarries |
| `quarrycraft2.useall` | op | Interact with anyone's quarries |
| `quarrycraft2.*` | op | All of the above |

By default only ops can **build** quarries. Grant `quarrycraft2.build` to the groups that should have them.

## Documentation

- [Player guide](docs/guide.md): building, fuelling and upgrading a quarry
- [Configuration reference](docs/configuration.md)
- [Development guide](docs/development.md): building, and testing on a local Paper server
- [Changelog](CHANGELOG.md)

## Building

You need JDK 25 and Maven 3.9+.

```bash
git clone https://github.com/Random-Lunacy/QuarryCraft2.git
cd QuarryCraft2
mvn package
```

The plugin jar is written to `target/QuarryCraft2-<version>.jar`.

The project sources live in `src/` (not the Maven default `src/main/java`); only `plugin.yml` and `config.yml` are under `src/main/resources`. The repository is set up for VS Code, which will prompt you to install the Java extensions.

## Known limitations

- Quarry data is stored per world under `<world>/QuarryCraft2/` as a plain text file, with the owner saved by **name** rather than UUID.
- There are no automated tests yet.

## Acknowledgements

QuarryCraft2 is a port and continuation of **QuarryCraft** by [WarrenHood](https://github.com/WarrenHood) ([source](https://github.com/WarrenHood/QuarryCraft-Minecraft---Spigot-1.14-Plugin-), [SpigotMC](https://www.spigotmc.org/resources/quarrycraft.72765/)). The quarry design, mining and fuel mechanics, and the original guide book text come from that plugin. Thank you to its author.

Further development by Mike Garlick and Mitch Eatough.

The original project does not currently state a license, so this repository has none either.

## Contributing

Issues and pull requests are welcome. Dependabot keeps Maven and GitHub Actions dependencies current.
