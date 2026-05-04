# BagelRTP

BagelRTP is a multi-module random teleport system for Velocity networks. The backend plugins own the player-facing Bukkit inventory GUI and the actual world teleport; the Velocity plugin only coordinates proxy transfers and pending RTP state.

## Architecture

- `bagelrtp-common`: shared config model, YAML loading, plugin-message protocol, backend GUI/controller code, cooldown/warmup tracking, and safe-location helpers.
- `bagelrtp-velocity`: Velocity coordinator. It validates requested backend server names, checks proxy-side `bagelrtp.server.<server>` permissions, stores pending transfer tokens, moves the player, sends an arrival RTP message to the destination backend, answers GUI availability requests, and clears expired requests.
- `bagelrtp-paper`: Paper backend plugin. It registers `/rtp`, opens and handles the inventory GUI, performs local RTP with Paper async chunk loading, sends cross-server requests to Velocity, and completes RTP after a proxy arrival message.
- `bagelrtp-folia`: Folia backend plugin. It exposes the same gameplay as Paper, but world lookups run on the region scheduler and player operations run on the entity scheduler.

## Protocol Flow

1. Player runs `/rtp` on a Paper/Folia backend.
2. Backend opens `RANDOM TELEPORT`, then a category submenu when a category item is clicked.
3. If the clicked server is the local configured `server-id`, the backend runs safe RTP locally.
4. If the clicked server is remote, the backend sends `CROSS_SERVER_REQUEST` to Velocity on `bagelrtp:main`.
5. Velocity validates the target server and permission, creates a token, transfers the player, then sends `ARRIVAL_REQUEST` to the destination backend.
6. The destination backend finds a safe location and teleports the player, then sends `RTP_COMPLETE` to Velocity so the pending token is removed.

## Build

```bash
./gradlew build
```

Output jars:

- `bagelrtp-velocity/build/libs/bagelrtp-velocity-1.0.0.jar`
- `bagelrtp-paper/build/libs/bagelrtp-paper-1.0.0.jar`
- `bagelrtp-folia/build/libs/bagelrtp-folia-1.0.0.jar`

The project targets Java 21, Velocity `3.5.0-SNAPSHOT`, and Paper/Folia `1.21.11-R0.1-SNAPSHOT`. If you target Paper's newer post-1.21.11 version scheme, update the API coordinates and Java toolchain in the Gradle files.

## Install

1. Put the Velocity jar in the Velocity proxy `plugins/` folder.
2. Put exactly one backend jar on each backend:
   - Paper servers: use `BagelRTP-Paper`.
   - Folia servers: use `BagelRTP-Folia`.
3. Start the proxy and backend servers once to generate configs.
4. On every backend config, set `server-id` to the exact Velocity server name for that backend.
5. Keep matching `categories` and `servers` on each backend so the GUI is consistent network-wide.
6. Grant proxy-side and backend-side permissions, especially `bagelrtp.server.<server>` if `require-server-permission` is enabled.

Example configs are in:

- `examples/backend-config.yml`
- `examples/velocity-config.yml`

## Commands

- `/rtp`: open the main RTP GUI.
- `/rtp <server>`: RTP directly to a configured server.
- `/rtp reload`: reload backend config.
- `/rtp info`: show backend status and cooldown.
- Aliases: `/wild`, `/randomtp`.

## Permissions

- `bagelrtp.use`
- `bagelrtp.reload`
- `bagelrtp.info`
- `bagelrtp.bypass.cooldown`
- `bagelrtp.bypass.warmup`
- `bagelrtp.category.overworld`
- `bagelrtp.category.nether`
- `bagelrtp.category.end`
- `bagelrtp.server.<server>`

## GUI Notes

The GUI exists only in the Paper and Folia plugins. Velocity cannot open Bukkit inventories.

The main menu is a 27-slot chest menu by default. It fills unused slots with a configured filler item and shows category icons for Overworld, Nether, and End. Clicking a category opens a server submenu with status, server id, player count when available, permission state, pagination, Back, and Close controls. Optional confirmation is controlled by `gui.confirmation-enabled`.

Server availability comes from Velocity ping responses. If a backend cannot reach Velocity yet, status is shown as unknown rather than blocking the menu.

## Safe RTP Rules

Safe RTP uses the configured world, min/max radius, max attempts, world border setting, water setting, biome blacklist, and unsafe material list. Paper loads candidate chunks asynchronously before checking blocks. Folia schedules each candidate block lookup on the owning region.

## Test Checklist

- `/rtp` opens the `RANDOM TELEPORT` main GUI.
- Category icons appear for configured categories.
- Clicking Overworld/Nether/End opens the configured server submenu.
- Configured servers appear with server id, status, player count when available, and permission state.
- Local server selection runs safe RTP without proxy transfer.
- Remote server selection transfers through Velocity and RTPs after arrival.
- `/rtp <server>` bypasses the GUI and follows the same local/cross-server logic.
- Cooldown blocks repeated RTP unless `bagelrtp.bypass.cooldown` is granted.
- Warmup delays RTP and cancels on movement/damage when configured.
- Category and server permission filtering matches config.
- Offline/unavailable servers are hidden or disabled according to config.
- Folia backend uses entity/region/async schedulers without Bukkit main-thread assumptions.
