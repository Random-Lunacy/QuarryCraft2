# Player guide

<!-- book:skip -->
Everything below is also in the in-game guide (`/qc2guide`), which is built from this file.
<!-- /book:skip -->

## Building a quarry

1. Place a **chest**. This is the centre chest.
2. Place a **diamond block** against each of the chest's four sides.
3. Place a **redstone block** in each of the four corners (so you have a 3×3 square).
4. Run **iron bars** outwards from the diamond blocks. They mark the mining area. You only need to run them from two sides.
5. Place **storage chests** next to or on top of the iron bars, inside the marked area. They must touch the bars. Mined items go here.
6. Put **fuel** in the centre chest.
7. **Sneak-left-click** the centre chest. The quarry is created and starts mining.

You need the `quarrycraft2.build` permission, and you are limited to `quarry-limit` quarries (default 5) whose area is at most `max-quarry-width` × `max-quarry-length` blocks. Quarries are always an odd number of blocks wide, so with the defaults (50 × 50) the largest quarry is 49 × 49. An oversized layout is not refused: it is shrunk around the centre chest and you are told the size you got. If WorldGuard or GriefPrevention is installed, the whole area must be somewhere you can build.

## Fuel

| Fuel | Energy |
|---|---|
| Charcoal | 25 |
| Coal | 50 |
| Redstone | 100 |
| Blaze powder | 200 |
| Blaze rod | 400 |
| Coal block | 450 |
| Redstone block | 900 |
| Ender pearl | 900 |
| Nether star | 20 000 |

## Upgrades

Place an **upgrade chest** on top of one of the four redstone blocks (one block above the corner), then put these items in it:

| Upgrade | Items | Maximum | Effect |
|---|---|---|---|
| Mining delay | Emerald blocks | 76 | Shorter wait between mining cycles |
| Blocks per cycle | Diamond blocks | 36 | More blocks mined each cycle |
| Efficiency | Gold blocks | 100 | Less energy used |
| Ender mining | Ender pearls | 4 | Switches the quarry to ender mode (see below). Take the pearls out to go back to classic mode |
| Silk Touch | Enchanted book with Silk Touch | 1 | Blocks drop as themselves. Silk Touch wins over Fortune |
| Fortune | Enchanted book with Fortune | Highest level counts | More drops from ores |
| Storage blocks | Crafting table | 1 | Nine of the same item in a storage chest are crafted into the block |
| Ender dirt-fill | Nether star | 1 | In ender mode, mined blocks are replaced with dirt so you don't leave holes |

## Block filter

Place a **shulker box** on top of one of the four redstone blocks and fill it with the blocks you want to void. The quarry still mines them and uses energy on them, but they won't fill your storage chests.

## Controls

| Action | Result |
|---|---|
| Sneak-left-click the centre chest | Create the quarry |
| Sneak-right-click the centre chest, empty hand | View progress |
| Left-click a diamond block, empty hand | Pause or resume |
| Sneak-left-click a diamond block | Reset the mining level to the top |

**Classic mode** mines everything. **Ender mode** skips stone, grass and dirt, so it is much faster, but uses 50× the energy. A quarry is in ender mode while its upgrade chests hold 4 ender pearls; removing them puts it back in classic mode, and either change restarts the sweep from the top.

## Paused quarries

A quarry that runs out of fuel or storage space pauses itself and tells you. Adding fuel or emptying a chest does not restart it: left-click a diamond block, empty hand, to resume.

## Platform colours

The glass platform under the centre chest shows what the quarry is doing.

| Colour | Meaning |
|---|---|
| Green cross, black border, cyan floor | Classic mode, running |
| Red cross | Paused |
| Purple cross, white border, black floor | Ender mode, running |
| Magenta cross | Ender mode, paused |
