# Configuration

The file is `plugins/QuarryCraft2/config.yml`. It is created on first start. Run `/qc2reload` to apply changes.

| Key | Default | Description |
|---|---|---|
| `quarry-limit` | `5` | Maximum quarries per player |
| `max-quarry-width` | `50` | Together with the length, sets the maximum quarry area (width × length) |
| `max-quarry-length` | `50` | See above |
| `welcome-message-enabled` | `true` | Show the plugin welcome message on join |
| `guide-book-cooldown` | `300000` | Milliseconds a player must wait between guide book requests |
| `worldguard-enabled` | `true` | Respect WorldGuard regions (only if WorldGuard is installed) |
| `griefprevention-enabled` | `true` | Respect GriefPrevention claims (only if GriefPrevention is installed) |

## Quarry size

The area limit is `max-quarry-width × max-quarry-length` (2,500 with the defaults). A layout over the limit is shrunk to a square around the centre chest, and the owner is told the size. Quarries are always an odd number of blocks wide (the centre chest plus the same radius on each side), so with the defaults the largest quarry is **49 × 49**.

## Pistons and GriefPrevention

QuarryCraft2 blocks pistons within 15 blocks of a quarry. GriefPrevention has its own piston rule: by default (`PistonMovement: CLAIMS_ONLY`) pistons only work inside claims, so they will not extend in unclaimed land. This is configurable in GriefPrevention; see its [piston movement setting](https://docs.griefprevention.com/configuration/#piston-movement).

## Hidden options

These aren't in the default file but are read if present:

| Key | Default | Description |
|---|---|---|
| `debug` | `false` | Extra logging |
| `guide-icons` | `true` | Set to `false` to give the plain text guide book (no item icons) even on Paper. Spigot servers always get the plain book. |
| `underwater-plants` | seagrass, tall seagrass, kelp, kelp plant, sea pickle | Material names the quarry treats as underwater plants. Unknown names are ignored with a warning. |

## Upgrading from 0.0.x

- `worldguard-enabled` was previously read as `wordlguard-enabled` (a typo), so the setting never took effect. It does now.
- `greifprevention-enabled` was renamed `griefprevention-enabled`. The old spelling is still read if the new key is missing.
