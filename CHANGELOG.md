# Changelog

## 0.1.0

### Changed
- Releases are published from version tags, with the jar attached, and every build run uploads the jar. The GitHub Packages publishing workflow is gone.
- The README and development guide now say that the plugin is server-side only and works with a vanilla Minecraft client.
- On Paper the in-game guide also shows item icons beside the fuels, upgrades and build blocks; on Spigot it shows the same text without them. The guide marks an icon with `<!--icon:item/coal-->`, which is invisible on GitHub. The hidden option `guide-icons: false` gives the plain book on Paper too (#75).
- The in-game guide (`/qc2guide`) is now generated from `docs/guide.md`, so it covers the whole plugin: fuels, every upgrade (including Silk Touch, Fortune and the crafting table), the block filter, pausing and the platform colours. It has a clickable contents page, section headings and links back to the contents. Before, it stopped after the fuel page and had a placeholder author line (#75).
- Ender mining is now an upgrade instead of a toggle: a quarry mines in ender mode while its upgrade chests hold 4 ender pearls, and in classic mode otherwise. Sneak-left-clicking the centre chest of an existing quarry no longer switches mode (#26).
- Now targets Minecraft 26.x (Spigot API 26.3) and Java 25. Minecraft 1.18 and older are no longer supported.
- Commands are registered as `/qc2reload` and `/qc2guide`. The generic `/reload` name clashed with the server's built-in command. `/guide` and `/qc2r` remain as aliases.
- `quarrycraft2.*` now grants every QuarryCraft2 permission.
- `plugin.yml` takes its version from `pom.xml`.
- WorldGuard and GriefPrevention are declared as soft dependencies.
- CI builds with JDK 25 and the PR build trigger is fixed (`branches:` rather than `branch:`).

### Fixed
- Waterlogged slabs, stairs, fences and other solid blocks next to a cell the quarry clears are now drained, keeping the block. Before, their water was ignored and could create new water sources in cleared cells, leaving stray glass in the pit (#105).
- Quarries are now saved per world in the plugin's data folder (`plugins/QuarryCraft2/quarries/<world>.txt`) instead of inside each world folder, and saved by writing a temporary file and moving it into place. Before, quarries in the nether, the End and other worlds were not saved on Paper 26.1+, where those worlds no longer have their own top-level folders. Quarries saved by earlier builds in the world folders are not migrated (#117, #73).
- A quarry's unused fuel energy is now saved and restored, and quarries are saved every five minutes as well as on shutdown, so a crash no longer loses the energy or a stale paused state. Lines saved without the energy column still load (#2, #73).
- The glass a quarry places to hold back water and lava inside its footprint is now saved with it. Before, a restart forgot it, so the quarry mined its own glass as ordinary glass: it charged fuel for it (50 times as much in ender mode) and dropped it with Silk Touch.
- Quarries in a world that loads after startup (for example a Multiverse world) are now loaded when the world loads, and saved and stopped when it unloads. A world's file is only saved once its quarries have been read, so a late-loading world can no longer have its saved quarries overwritten with an empty file (#117).
- The welcome message told players to type `/quarrycraft2 guide`, which is not a command; it now says `/qc2guide`.
- WorldGuard and GriefPrevention are now checked when the quarry owner is offline, including when quarries load at server start. Before, an offline owner skipped both checks. The WorldGuard check asks once about the whole quarry box instead of testing every block, so it is much cheaper, and it covers the world's full height below the quarry instead of a fixed 20 to 100 (#77).
- Quarry owners are now stored by UUID instead of player name, so a renamed player keeps their quarries. `quarries.txt` lines written by earlier builds (which hold a name) are skipped with a warning when loaded; there is no migration (#74).
- Resetting the mining cursor (sneak left-click on the diamond block) now lets the owner hear again when the quarry finishes, runs out of fuel or runs out of space. Before, those messages stayed silent until the quarry was paused and resumed (#102).
- A quarry now reads its upgrades before its first mining cycle. Before, the first block mined after the quarry started (when it was created, and after every server restart) was mined without Silk Touch, Fortune, the gold discount or the diamond upgrade, because the upgrades were read at the end of the tick (#104).
- Switching a quarry to ender mode after classic mode had sealed water no longer charges 50 times the fuel for the glass it left behind, or drops that glass with Silk Touch. Ender mode now clears the quarry's own sealing glass for free, as classic mode does (#89).
- A quarry now keeps only the chunks that hold one of its storage chests loaded, and gives them back when the quarry is removed. Before, it loaded every chunk it looked in, even where there was no chest, and never let them go until the server restarted (#96).
- White and yellow shulker boxes now work as block filters. They were the only two of the 17 that were not recognised (#96).
- The quarry size limit now counts the real area. It was applied to (width - 2) x (length - 2), so with the default 50 x 50 limit a 51 x 51 quarry was allowed; the limit is now 49 x 49, as the message and the docs say. Existing quarries are not changed (#90).
- The crafting-table upgrade (crafting storage blocks) no longer duplicates items. When fewer than 9 items arrived on top of a stack in the chest and the total was more than 9, the arriving items were stored again after the block was crafted (#95).
- Classic-mode quarries no longer stall on water that refills cleared blocks (#29), and no longer charge fuel for the glass they place while sealing it.
- Pistons were blocked everywhere except inside the zone shared by all quarries (so, with several quarries, everywhere). They are now blocked only within 15 blocks of a quarry.
- `/qc2reload` reloaded Bukkit's default config instead of the plugin's own settings, so edits to `config.yml` only took effect after a server restart. It now reloads them.
- The oversized-quarry message said the quarry was restricted to the configured size (50x50 by default) when the real size is always odd (49x49). It now reports the actual size, and the docs explain the limit.
- `worldguard-enabled` in `config.yml` was never read because of a typo in the code (`wordlguard-enabled`).
- `greifprevention-enabled` renamed to `griefprevention-enabled` (old key still honoured).
- Unknown material names in `underwater-plants` no longer add `null` entries.
- Updated for renamed API constants (`SHORT_GRASS`, `FORTUNE`, `EntityType.ITEM`).

### Removed
- Unused HikariCP and SLF4J shading, and the duplicate `jar-with-dependencies` build. A build now produces a single jar.
