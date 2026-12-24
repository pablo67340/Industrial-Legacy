# Machines

Machines run on LV (32 EU packets) unless upgraded, and each one has a discharge slot that takes
batteries or redstone. Pick machines up with a wrench; mining one with a pickaxe may only return a
machine casing (see `balance.ignoreWrenchRequirement` in the [Configuration](Configuration)).

## Processing machines

| Machine | Power | Time per item |
| --- | --- | --- |
| Iron Furnace | furnace fuel | 160 ticks |
| Electric Furnace | 3 EU/t | 130 ticks |
| Macerator | 2 EU/t | 400 ticks |
| Compressor | 2 EU/t | 400 ticks |
| Extractor | 2 EU/t | 400 ticks |
| Recycler | 1 EU/t | 45 ticks |

A machine that runs out of energy keeps its progress. Removing the input clears it.

- **Macerator:** ores and raw ores become two dusts. It also grinds ingots back to dust, cobblestone
  to sand, gravel to flint, bones to bone meal and plantballs to dirt.
- **Compressor:** uranium into refined uranium, mixed metal ingots into advanced alloy, carbon mesh
  into carbon plates, coal chunks into diamonds, plantballs into compressed plants, and more.
- **Extractor:** resin into three rubber, rubber wood and saplings into rubber, and fills water cells
  into coolant, coolant into hydration cells, bio cells into biofuel and H. coal cells into coalfuel.
- **Recycler:** turns almost anything into scrap, with Tekkit Classic's odds. Items on the
  `balance.recyclerBlacklist` give nothing. Scrap boxes open into a random item from IC2 1.97's
  scrap box table.

## Induction Furnace

Smelts two stacks side by side. Heat rises by one point a tick while it has work or a redstone
signal, up to 10,000, and higher heat smelts faster. Each working tick costs 15 EU. Without work or
energy the heat falls by 4 a tick. A redstone signal keeps it warm between batches.

## Canning Machine

- **Food:** with tin cans in the bottom slot it cans food from the top slot, one can for every two
  hunger points, 50 ticks a can.
- **Fuel:** with an empty fuel can it takes one fuel item every 100 ticks. Coalfuel and biofuel
  cells add fuel; redstone, glowstone and gunpowder then boost what is already in by 20, 30 and 40%.

Food and fuel go in through the top, cans through the bottom, and batteries through the sides.

## Miner, Pump and Mining Pipe

- **Miner:** lays mining pipe straight down and mines what is in the way. With an OD or OV scanner
  installed it first mines valuable ore around the pipe tip. Without a drill it pulls the pipe back
  up, filling the shaft with any block placed in its pipe slot.
- **Pump:** spends 1 EU a tick for 200 ticks, then lifts the water or lava source below into an empty
  cell or bucket. Lava goes to a touching geothermal generator first. Filled containers go into a
  touching chest. A miner next to a pump hands it any liquid it reaches.

## Electrolyzer

Placed against a BatCell, MFE or MFS Unit, it banks the extra power in cells. When the storage is
over 70% full it spends 20,000 EU to split a water cell into an electrolyzed water cell. Under 30%
it turns an electrolyzed cell back into 14,000, 16,000 or 18,000 EU depending on the storage tier.

## Magnetizer

Charges the iron fence poles directly above and below it, up to 20 blocks each way, for 1 EU per
charge. A charged pole lifts a player wearing metal boots, using one charge a tick. Sneak on a pole
to slide down slowly. Only a lone column of fences counts as a pole.

## Upgrades

Standard machines (electric furnace, macerator, compressor, extractor, recycler) take upgrades.

| Upgrade | Effect |
| --- | --- |
| Overclocker | Each one takes 70% of the time and uses 160% of the power. |
| Transformer | Each one raises the accepted tier by one. |
| Energy Storage | Each one adds 10,000 EU of internal buffer. |

## Coming later

The mass fabricator, terraformer, teleporter, tesla coil, Crop-Matron, personal safe and Trade-O-Mat
are planned.
