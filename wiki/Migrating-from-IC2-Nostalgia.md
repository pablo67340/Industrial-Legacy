# Migrating from IC2: Nostalgia

Industrial Legacy keeps the registry names IC2: Nostalgia used for the same blocks and items, so a
world that used IC2: Nostalgia can be opened with Industrial Legacy instead.

## How it works

On NeoForge, every `ic2:<name>` saved in the world is redirected to `industriallegacy:<name>` when
the world loads. Blocks, items in chests and items in player inventories all carry over once the
matching content exists here.

IC2 Experimental content that Tekkit Classic never had is swapped for the closest Classic item or
block. For example:

- Lead becomes tin.
- Steel becomes refined iron.
- Lead ore becomes stone, or deepslate when it was deepslate lead ore.

Anything with no equivalent yet is removed by the game when the world loads. Check `TODO.txt` in
the repository before migrating a world that depends on content that is still planned.

## Before you start

1. **Back up the world.** Removed blocks and items cannot be brought back afterwards.
2. Remove IC2: Nostalgia. The redirect is skipped while any mod with the id `ic2` is installed, so
   the two never fight over the same names.
3. Install Industrial Legacy and load the world.

## Turning it off

Set `aliasIc2Ids = false` in the `[migration]` section of `config/industriallegacy-common.toml`.

## Limits

- The redirect only runs on NeoForge.
- Machines that do not exist here yet are removed along with their contents.
