# Configuration

The file is `plugins/QuarryCraft2/config.yml`. It is created on first start. Run `/qc2reload` to apply changes.

| Key | Default | Description |
|---|---|---|
| `quarry-limit` | `5` | Maximum quarries per player |
| `max-quarry-width` | `50` | Maximum quarry width in blocks |
| `max-quarry-length` | `50` | Maximum quarry length in blocks |
| `welcome-message-enabled` | `true` | Show the plugin welcome message on join |
| `guide-book-cooldown` | `300000` | Milliseconds a player must wait between guide book requests |
| `worldguard-enabled` | `true` | Respect WorldGuard regions (only if WorldGuard is installed) |
| `griefprevention-enabled` | `true` | Respect GriefPrevention claims (only if GriefPrevention is installed) |

## Hidden options

These aren't in the default file but are read if present:

| Key | Default | Description |
|---|---|---|
| `debug` | `false` | Extra logging |
| `underwater-plants` | seagrass, tall seagrass, kelp, kelp plant, sea pickle | Material names the quarry treats as underwater plants. Unknown names are ignored with a warning. |

## Upgrading from 0.0.x

- `worldguard-enabled` was previously read as `wordlguard-enabled` (a typo), so the setting never took effect. It does now.
- `greifprevention-enabled` was renamed `griefprevention-enabled`. The old spelling is still read if the new key is missing.
