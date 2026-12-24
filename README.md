# Industrial Legacy

A faithful recreation of IndustrialCraft 2 as it played in Tekkit Classic (IC2 1.97), with all-new
textures, for Fabric, Forge and NeoForge from 1.19.2 to 26.2 in one universal jar.

Industrial Legacy brings back the EU power, machines, ores and alloys of Tekkit Classic for the
versions where IC2 is missing. It follows IC2 1.97's numbers closely: cable loss, packet sizes,
machine speeds, generator output, upgrade formulas and the scrap box table all match the original.

It is an independent project. All code and textures were made from scratch for this mod, and it
shares no code or art with IC2, IC2 Classic or IC2: Nostalgia.

> Industrial Legacy is a work in progress. See [`TODO.txt`](TODO.txt) for what is done and what is
> still to come.

## Features

- **Energy net:** LV, MV, HV and EV packets, Classic cable loss and insulation, cable shocks,
  overvoltage explosions and cable meltdowns.
- **Cables:** tin, copper, gold, HV, glass fibre, plus EU-Detector and EU-Splitter cables.
- **Storage and transformers:** BatCell, MFE and MFS Unit with Classic redstone modes, and LV, MV and
  HV transformers.
- **Generators:** generator, geothermal generator, water mill, solar panel and wind mill, plus the
  Compact Solars arrays.
- **Machines:** iron furnace, electric furnace, macerator, compressor, extractor, recycler, canning
  machine, miner, pump, electrolyzer, magnetizer and induction furnace.
- **Upgrades:** overclocker, transformer and energy storage upgrades with IC2's formulas.
- **Tools:** mining and diamond drills, chainsaw, electric hoe, treetap and wrench, mining laser,
  OD and OV scanners, EU-Reader, bronze tools and armor.
- **World:** tin and uranium ore, rubber trees with resin holes, and the full rubber wood set.
- **Building:** reinforced stone, glass and door, scaffolds, iron fences, rubber sheets and
  luminators.

The [wiki](https://github.com/pablo67340/Industrial-Legacy/wiki) covers each system in detail.

## Versions

One universal jar covers every supported version and loader. Drop it in the `mods` folder and it
picks the right build for the game it is running in.

| Minecraft | Loaders |
| --- | --- |
| 1.7.10 | Forge |
| 1.12.2 | Forge |
| 1.16.5 | Forge, Fabric |
| 1.19.2 | Forge |
| 1.20.1 | Forge, Fabric |
| 1.20.6, 1.21.1, 1.21.11, 26.1.2, 26.2 | NeoForge, Forge, Fabric |

## Loading IC2: Nostalgia worlds

Blocks and items keep the registry names IC2: Nostalgia used. On NeoForge, every `ic2:<name>` in a
saved world is redirected to `industriallegacy:<name>`, so worlds that lost IC2: Nostalgia keep
their blocks and items once the matching content exists here.

- Back up the world before the first load.
- The redirect is skipped while a mod with the id `ic2` is installed.
- Turn it off with `migration.aliasIc2Ids = false` in `config/industriallegacy-common.toml`.

IC2 Experimental content that Classic never had is swapped for the closest Classic item or block.
For example, lead becomes tin, steel becomes refined iron and lead ore becomes stone. Anything with
no equivalent yet is removed by the game when the world loads.

## Config

`config/industriallegacy-common.toml` uses the same sections and keys as IC2's config, so old
settings carry over by name. Options marked `(planned)` belong to features that are not in yet.

## Building from source

Requirements: JDK 21 to run Gradle, and Python 3 with Pillow for the resource scripts. Gradle
downloads the other JDKs each target needs (8, 17, 21 and 25) on its own. The 1.12.2 and 1.16.5
ports run Gradle on JDK 17 and `universal/` looks for JDK 21; point `org.gradle.java.home` and
`org.gradle.java.installations.paths` in their `gradle.properties` at your own installs.

1. `gradlew build collectJar` builds every modern version and loader (Stonecutter, `versions/`).
2. `gradlew build` inside each of `ports/1.7.10`, `ports/1.12.2`, `ports/1.16.5` and
   `ports/1.16.5-fabric` builds the legacy ports.
3. `gradlew -p universal build` packs all of them into the one release jar.

Scripts:

- `python scripts/gen_resources.py` regenerates the models, blockstates, loot tables, recipes,
  tags, language file and textures for every version, including the ports.
- `python scripts/gen_todo.py` rebuilds `TODO.txt` from the Tekkit Classic list in
  `scripts/classic_content.txt` and ticks what already exists.

Shared logic that has no Minecraft dependency lives in `common/` and must stay Java 8 compatible,
since the 1.7.10 and 1.12.2 ports use it too.

## License

GPL-3.0. See [`LICENSE`](LICENSE).
