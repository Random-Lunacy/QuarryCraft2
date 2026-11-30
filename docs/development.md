# Development guide

## Building

You need JDK 25 and Maven 3.9+.

```bash
mvn package
```

The jar is written to `target/QuarryCraft2-<version>.jar`. CI runs the same command on every pull request and on every push to `main`.

## Unit tests

Tests are in `test/` and use JUnit 5 with [MockBukkit](https://github.com/MockBukkit/MockBukkit), which provides a mock server. `mvn package` runs them, so CI does too; run just the tests with:

```bash
mvn test
```

Two things in `pom.xml` look odd but are needed. MockBukkit needs the Paper API on the test classpath, so `paper-api` is a test dependency listed *before* `spigot-api`, so that Paper's classes win. Its version must match the build named in MockBukkit's jar manifest (`Paper-Version`), not the server build you run locally. The shipped jar is unaffected. MockBukkit does not simulate fluid flow, so water behaviour still needs a live server.

## Testing on a local server

`scripts/dev-server.sh` builds the plugin, copies the jar into `run/plugins/` and starts a Paper server in `run/`. The `run/` folder is gitignored.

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
