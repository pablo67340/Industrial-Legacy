# Configuration

The config file is `config/industriallegacy-common.toml`. It is shared by the server and every
client, and uses the same sections and key names as IC2 1.97's `IC2.cfg`, so old settings carry
over by name.

Options marked **(planned)** belong to features that are not in the mod yet. They are kept so the
file layout stays the same when those features arrive.

## [worldgen]

| Key | Default | Meaning |
| --- | --- | --- |
| `tinOre` | `true` | Generate tin ore. |
| `uraniumOre` | `true` | Generate uranium ore. |
| `oreDensityFactor` | `1.0` | Multiplies how many ore veins generate per chunk. 0 turns them all off. |
| `rubberTree` | `true` | Generate rubber trees. |
| `treeDensityFactor` | `1.0` | Multiplies how many rubber trees generate. 0 turns them off. |

## [protection]

| Key | Default | Meaning |
| --- | --- | --- |
| `wrenchLogging` | `true` | Log which player removed a machine with a wrench. |
| `nukeExplosionPower` | `35.0` | (planned) Nuke explosion power. TNT is 4. |
| `reactorExplosionPowerLimit` | `45.0` | (planned) Largest nuclear reactor explosion. |

## [balance]

| Key | Default | Meaning |
| --- | --- | --- |
| `minerLapotron` | `false` | The miner can draw from energy and lapotron crystals. |
| `teleporterUseInventoryWeight` | `true` | (planned) Teleporting costs more with a heavier inventory. |
| `energyRetainedInStorageBlockDrops` | `0.8` | Share of energy kept when a storage block is wrenched, 0 to 1. |
| `recyclerBlacklist` | glass panes, sticks, snowballs, scaffolds | Items or `#tags` the recycler never turns into scrap. |
| `recyclerWhitelist` | empty | If set, only these items or `#tags` give scrap and the blacklist is ignored. |
| `ignoreWrenchRequirement` | `false` | Machines can be picked up with a pickaxe instead of a wrench. |
| `valuableOres` | `#c:ores 1` | Extra blocks or `#tags` the miner and scanners count as ore, as `"block value"`. |

### [balance.energy]

EU multipliers for each generator type, all `1.0` by default: `generator`, `geothermal`, `water`,
`solar`, `wind` and `nuclear`. For the water mill, only the water blocks around it are scaled;
buckets and cells stay at 2 EU/t.

## [recipes]

All (planned): `craftingBucket`, `craftingCoin`, `craftingGlowstoneDust`, `craftingGunpowder`,
`craftingIndustrialTnt`, `craftingNuke` and `craftingRail`. These will turn the matching optional
IC2 recipes on or off.

## [misc]

| Key | Default | Meaning |
| --- | --- | --- |
| `allowBurningScrap` | `true` | Scrap and scrap boxes burn in furnaces and generators. |
| `electricBlockRedstoneWhenFull` | `false` | (planned) Storage blocks emit redstone while full. |
| `quantumSpeedOnSprint` | `false` | (planned) Quantum leggings boost speed while sprinting. |
| `roundEnetLoss` | `true` | Round energy net losses down to whole EU. |
| `enableEnetExplosions` | `true` | Machines explode when fed a higher voltage than they accept. |
| `enableEnetCableMeltdown` | `true` | Cables melt when carrying more than they are rated for. |

## [migration]

| Key | Default | Meaning |
| --- | --- | --- |
| `aliasIc2Ids` | `true` | Load `ic2:` blocks and items as their Industrial Legacy equivalents. NeoForge only. See [Migrating from IC2: Nostalgia](Migrating-from-IC2-Nostalgia). |
