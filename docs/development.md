# Development guide

## Building

You need JDK 25 and Maven 3.9+.

```bash
mvn package
```

The jar is written to `target/QuarryCraft2-<version>.jar`. CI runs the same command on every pull request and on every push to `main`.

## Releasing

Every run of the build workflow uploads the jar as the `QuarryCraft2-jar` artifact, for testing a pull request or `main`.

To publish a release:

1. In a pull request, set the version in `pom.xml` and rename the `## Unreleased` heading in `CHANGELOG.md` to `## <version> - <date>` (add a new `## Unreleased` above it when the next change comes).
2. After it is merged, tag that commit on `main` and push the tag:

   ```bash
   git tag v0.1.0
   git push origin v0.1.0
   ```

The release workflow checks that the tag matches the `pom.xml` version, takes the release notes from that changelog section (`scripts/release-notes.sh <version>` shows them), builds and tests, and creates the GitHub release with the jar attached. A version containing `-` (for example `0.2.0-rc1`) is marked as a pre-release.

## Code structure

`objects/Quarry.java` is the coordinator for one quarry. It keeps the quarry's state (owner, paused, the one-time alert flag, classic or ender mode), runs the tick loop, and has the methods the listeners and the save code call. The work itself is done by small classes in `src/com/randomlunacy/quarrycraft2/quarry/`, each of which can be tested on its own:

| Class | What it does |
|---|---|
| `QuarryLayout`, `QuarryBounds` | Reads the layout around the centre chest (diamond and redstone blocks, iron bar radii, the size cap) and holds the footprint rectangle. |
| `QuarryAccess`, `QuarryProtection` | Who may click, break or place pistons near a quarry; the WorldGuard and GriefPrevention checks. |
| `QuarryUpgrades` | Reads the four upgrade chests and works out mining delay, blocks per cycle, the energy discount, Silk Touch, Fortune, and so on. |
| `QuarryFuelStore` | Stored energy plus the fuel items in the centre chest. |
| `QuarryOutput`, `ChunkTickets` | The item queue, the storage chests next to the iron bars, item-frame filters, crafting into storage blocks, the shulker-box block filter, and keeping chunks loaded. |
| `QuarryPlatform` | The coloured glass platform under the quarry and its build and clear walks. |
| `MiningCursor` | Where the quarry is mining: x, then z, then down a layer. |
| `FluidSealer` | Seals water and lava with glass before a cell is cleared, and clears that glass for free later. |
| `QuarryMiner` | One mining step: find the next block, pay for it, store its drops, remove it. Returns `MINED`, `NO_SPACE`, `NO_FUEL` or `FINISHED`; `Quarry` applies the pausing and messages. |

The in-game guide book (`/qc2guide`) is generated from `docs/guide.md`, which Maven copies into the jar as `guide.md`. Edit the guide, not Java, to change the book. The `guide` package does the work:

| Class | What it does |
|---|---|
| `GuideMarkdown` | Reads the guide's markdown (title, `##` sections, lists, tables, bold, code) into sections of styled text. Text between `<!-- book:skip -->` and `<!-- /book:skip -->` is left out of the book. |
| `GuideLayout`, `FontWidths` | Wraps text to the 114 px line of a book page using Minecraft's default font widths. |
| `GuidePaginator` | Fits the lines onto 14-line pages, starts each section on a new page, and works out the page numbers for the contents. |
| `GuideBookRenderer` | Turns the pages into a neutral model of runs of text and icons: title page, clickable contents, back-to-contents links. |
| `BungeePages`, `AdventurePages`, `AdventureSupport` | Turn that model into book components. `BungeePages` works on any Spigot or Paper server and leaves icons out. `AdventurePages` is used when `AdventureSupport` finds Adventure (Paper) and adds inline item icons. |

`objects/GuideBook.java` builds the book once and gives it out, with the cooldown. A unit test checks the fuel table in the guide against `QuarryFuel`, so the two cannot drift apart.

Icons are written in the guide as an invisible HTML comment before the text, for example `<!--icon:item/coal-->Coal` or `<!--icon:block/gold_block-->`. Item sprites (`item/...`) come from the items atlas and block sprites (`block/...`) from the blocks atlas, and a sprite must exist as a flat texture: `block/chest` and `item/<block>` names show as the missing-texture square. The icon is drawn white because book text is black and would tint it to a silhouette.

`paper-api` is a compile dependency (`provided`) only so `AdventurePages` can use Adventure's sprite components. Everything else must stay on the Spigot API, and nothing outside `AdventurePages` may refer to Adventure, so the plugin still loads on a Spigot server (where the book is text only).

Most of these take plain values (coordinates, booleans, suppliers) so the tests do not need a server. Where MockBukkit lacks something, the class takes it as an injectable function: `Block.isPassable()` (in `FluidSealer` and `QuarryMiner`), chunk tickets (`ChunkTickets`) and the storage-block recipe lookup (`QuarryOutput`). The production constructors use the real thing; the package-private ones are for tests. MockBukkit also returns no block drops, so what a mined block drops is only checked on a live server.

## Unit tests

Tests are in `test/` and use JUnit 5 with [MockBukkit](https://github.com/MockBukkit/MockBukkit), which provides a mock server. `mvn package` runs them, so CI does too; run just the tests with:

```bash
mvn test
```

Two things in `pom.xml` look odd but are needed. MockBukkit needs the Paper API on the test classpath, so `paper-api` is a test dependency listed *before* `spigot-api`, so that Paper's classes win. Its version must match the build named in MockBukkit's jar manifest (`Paper-Version`), not the server build you run locally. The shipped jar is unaffected. MockBukkit does not simulate fluid flow, so water behaviour still needs a live server.

## Testing on a local server

`scripts/dev-server.sh` builds the plugin, copies the jar into `run/plugins/` and starts a Paper server in `run/`. The `run/` folder is gitignored. The plugin is server-side only, so join with an ordinary vanilla Minecraft client; there is nothing to install on the client.

### One-time setup

1. Download a Paper build for the Minecraft version you want to test from <https://papermc.io/downloads/paper> into `run/`, so the file is named like `run/paper-26.3-265.jar`. The script uses the highest-numbered `run/paper-*.jar`.
2. Start it once so it generates `run/eula.txt`:
   ```bash
   scripts/dev-server.sh
   ```
3. Read the [Minecraft EULA](https://aka.ms/MinecraftEULA) and, if you agree, set `eula=true` in `run/eula.txt`.
4. Optionally add the plugins you want to test against to `run/plugins/`. For the protection checks that means WorldEdit, WorldGuard and GriefPrevention. Use versions marked as supporting your Minecraft version, and verify the download hashes.

### Everyday use

```bash
scripts/dev-server.sh              # build, install and start
scripts/dev-server.sh --no-build   # restart without rebuilding
```

Type `stop` in the console for a clean shutdown. QuarryCraft2 saves quarry data when it is disabled, so a clean stop is the way to test persistence.

Server settings worth knowing about: `white-list=true` and `online-mode=true` are the defaults, so add yourself with `whitelist add <name>` and `op <name>` from the console.

### Connecting from Windows when the server runs in WSL2

`localhost` from Windows only reaches WSL over IPv6 (`::1`), and the Minecraft client resolves it to IPv4 (`127.0.0.1`), so "Can't connect to server" is the usual symptom. Either:

- connect to the WSL address (`hostname -I` inside WSL), which can change after a WSL restart, or
- set `networkingMode=mirrored` under `[wsl2]` in `C:\Users\<you>\.wslconfig` and run `wsl --shutdown`.

## Testing protection (WorldGuard / GriefPrevention)

Test as a **non-op**. Ops bypass WorldGuard regions, so the check passes for them whatever the region says.

`quarrycraft2.build` defaults to op, and a plain Paper server has no per-player permissions. For testing, build a throwaway jar with that permission's default set to `true` in `plugin.yml` (do not commit that change), install it, and `deop` yourself. Use `adjustbonusclaimblocks <name> 500` from the console for GriefPrevention: a 9×9 quarry plus its border is larger than the default 100 claim blocks.

An admin claim (`/adminclaims`) is a convenient "someone else's land" for a single player to test refusal against.

## Reading the logs

Exceptions inside the plugin's repeating task do not show up in game; they appear in `run/logs/latest.log` as `Task #n for QuarryCraft2 ... generated an exception`. Check the log after every test session, not just the chat messages.
