# HytaleHQ Economy

A full-stack economy plugin for Hytale servers: dual currency, a player-driven auction house, an admin shop, a premium store, kits, nametags, daily and playtime rewards, achievements, statistics tracking, auto-messenger broadcasts, and a stack of HyUI-powered GUIs that tie it all together.

> **Heads-up:** This plugin was written against an early-access build of the Hytale server. The Hytale modding API has continued to evolve, so the source will most likely need adjustments to compile and run against current server builds. It is published here as a showcase of the work — not as a drop-in plugin.

> **Dependency:** Requires [HyUI](https://www.curseforge.com/hytale/mods/hyui) for every GUI surface (auction house, shop, store, rewards, kits, nametags). [LuckPerms](https://luckperms.net/) is optional but powers rank detection and chat prefixes when present.

## Features

- **Dual currency** — a primary currency (Coins) for player-to-player economy and a premium currency (Gems) for store purchases.
- **Auction house** — player-listed items, browse / "my listings" / bought-items collection, configurable per-rank slot limits and fees, automatic expiration of stale listings.
- **Admin shop** — server-run buy/sell with multi-category browsing, per-item analytics, and a full admin-side management GUI.
- **Premium store** — purchasable LuckPerms-backed ranks, lootcrate keys, and a cosmetics slot, all paid in Gems and wired up to console commands on purchase.
- **Kits** — claim rules, cooldowns, claim history, and a HyUI preview screen that shows what's inside before a player commits.
- **Nametags** — custom prefixes that players unlock via achievements or buy with Gems, combined with their rank prefix through LuckPerms meta nodes.
- **Per-world economy** — coin balances and auction listings are scoped per world, while gems / playtime / ranks / nametags / achievements / stats live server-wide.
- **Ranks** — 11 configurable economy ranks, each with its own auction slot limits, fees, and chat prefix.
- **Rewards hub** — daily-login rewards on a 30-day cycle, playtime milestone rewards, and a stat-based achievement system, all surfaced through a single rewards GUI.
- **Statistics** — tracks blocks broken / placed, items crafted, equipment worn, and feeds the achievement system.
- **Auto-messenger** — periodic broadcast announcements with configurable intervals, rotation, and templating.
- **Passive gem rewards** — online players accrue gems at a configurable interval.
- **Auto-save & backup** — periodic background saves plus a backup rotation system.
- **Schema migrations** — every JSON file is versioned, with a registry-driven migration runner so old data is upgraded forward safely on load.

## Commands

### Players

| Command | Description |
|---------|-------------|
| `/bal [player]` | Check your balance or another player's |
| `/baltop [page]` | View the balance leaderboard (per-world) |
| `/pay <player> <amount>` | Send coins to another player |
| `/ah`, `/ah list`, `/ah my`, `/ah browse`, `/ah collect` | Auction house interface |
| `/shop`, `/shop sell` | Open the admin shop / sell interface |
| `/sellall` | Sell every sellable item in your inventory at once |
| `/store` | Open the premium store (ranks / lootcrates / cosmetics) |
| `/gems [player\|top]` | View your gems, another player's, or the leaderboard |
| `/playtime [player\|claim]` | View tracked playtime and claim milestones |
| `/rewards` | Rewards hub (daily / playtime / achievements) |
| `/nametags` | Browse and equip nametags |
| `/kit`, `/kitmenu` | Claim a kit / open the kits GUI |

### Admin

| Command | Description |
|---------|-------------|
| `/eco <set\|add\|remove\|reset> <player> <amount>` | Adjust a player's balance |
| `/eco setrank <player> <rank>` | Set a player's economy rank |
| `/eco reload` | Reload every config file from disk |
| `/shop admin` | Admin shop management panel |
| `/gems <set\|add\|remove> <player> <amount>` | Adjust a player's gems |
| `/kitadmin` | Kits administration |
| `/automessenger` | Manage auto-messenger broadcasts |

## How it works

### Per-world vs global data

The economy is split deliberately. **Coin balances and auction listings live per world** under `worlds/{worldId}/`, so each world is its own marketplace. **Gems, playtime, ranks, nametags, achievements, statistics, kits, store data, and rewards** are server-wide. The per-world managers are looked up via `EconomyPlugin.getPlayerManager(worldId)` / `getAuctionManager(worldId)`; the global managers are singletons.

### Storage layout

```
HytaleHQ_Economy/
├── config.json                   # Main config
├── achievements.json             # Achievement definitions
├── dailyrewards.json             # 30-day daily reward cycle
├── playtimerewards.json          # Playtime milestone definitions
├── shop.json                     # Admin shop items + categories
├── ranks.json                    # Player rank assignments
├── nametags.json                 # Nametag definitions
├── store_ranks.json              # Purchasable store ranks
├── lootcrates.json               # Lootcrate keys
├── cosmetics.json                # Cosmetics
├── kits.json                     # Kits config
├── worlds/{worldId}/
│   ├── players/{username}.json   # Per-world player coin balance
│   └── auctions.json             # Per-world auction listings
├── global_players/{username}.json  # Gems, playtime, active nametag
├── achievements/{username}.json   # Achievement progress
├── daily_rewards/{username}.json  # Daily reward state
├── stats/{username}.json          # Per-player statistics
├── kits_claims/{username}.json    # Kit claim history
└── backups/                       # Periodic snapshots
```

All caches use `ConcurrentHashMap`, file I/O is synchronized, and the statistics pipeline routes events through a `BlockingQueue` to a background thread to avoid blocking gameplay threads.

### Schema migrations

Every persisted file carries a `schemaVersion`. The `migration/` package defines a `SchemaMigration` interface, a registry that wires from-version → to-version chains, and a service that runs **global migrations** at startup (config, achievements) and **lazy migrations** on first access of per-player files. Unversioned files are treated as `0.0.0` and stepped forward to the current target.

### HyUI GUI patterns

Every GUI page is built as a HYUIML template inside the page class and rendered via `PageBuilder.pageForPlayer(playerRef)`. Event listeners are wired by element ID and call `new NextPage().open(...)` directly — without closing the current page, because closing breaks event listeners on the page that follows. The Economy plugin's UI surface is large: auction house, admin shop, premium store, rewards hub, kits, and nametags all share the same page-navigation conventions.

### LuckPerms integration

`PermissionManager` resolves a player's economy rank by walking the configured rank priority order and checking LuckPerms permissions. `PrefixHelper` composes the rank prefix and the player's active nametag prefix and sets a LuckPerms meta prefix node (weight 1000) so chat plugins pick it up uniformly. LuckPerms is `compileOnly` — if it's missing at runtime, the plugin falls back to the default rank cleanly.

## Building

```bash
./gradlew build
```

The compiled JAR lands in `build/libs/`.

## Status

Published as a personal portfolio snapshot. Not under active maintenance.
