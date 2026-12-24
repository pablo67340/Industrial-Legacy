# Energy Network

Power is measured in EU (energy units) and moves through cables in packets. The numbers here match
IC2 1.97.

## Tiers

| Tier | Name | Largest packet |
| --- | --- | --- |
| 1 | LV (low voltage) | 32 EU |
| 2 | MV (medium voltage) | 128 EU |
| 3 | HV (high voltage) | 512 EU |
| 4 | EV (extreme voltage) | 2048 EU |

A machine fed a packet above its tier explodes. Most basic machines are LV. Turn explosions off
with `misc.enableEnetExplosions` in the [Configuration](Configuration).

## Cables

Every cable loses a little energy for each block a packet travels. A cable carrying more than its
capacity melts, unless `misc.enableEnetCableMeltdown` is off.

| Cable | Capacity | Loss per block |
| --- | --- | --- |
| Ultra-Low-Current (tin) | 5 EU | 0.025 |
| Uninsulated copper | 32 EU | 0.3 |
| Copper (insulated) | 32 EU | 0.2 |
| Gold | 128 EU | 0.5 |
| Insulated gold | 128 EU | 0.45 |
| 2xIns. gold | 128 EU | 0.4 |
| HV (iron) | 2048 EU | 1.0 |
| Insulated HV | 2048 EU | 0.95 |
| 2xIns. HV | 2048 EU | 0.9 |
| 4xIns. HV | 2048 EU | 0.8 |
| Glass fibre | 512 EU | 0.025 |
| EU-Detector | 2048 EU | 0.5 |
| EU-Splitter | 2048 EU | 0.5 |

Losses are rounded down to whole EU by default (`misc.roundEnetLoss`).

### Shocks

Touching a cable hurts when its packets are larger than its insulation can hold:

| Cable | Safe up to |
| --- | --- |
| Ultra-Low-Current (tin) | 3 EU |
| Uninsulated copper or gold | 8 EU |
| Insulated copper or gold | 32 EU |
| 2xIns. gold | 128 EU |
| Uninsulated HV | always shocks while carrying power |
| Insulated HV | 128 EU |
| 2xIns. HV | 512 EU |
| 4xIns. HV, glass fibre, detector, splitter | never shocks |

### Insulation cutter

Right-click a cable with the insulation cutter and some rubber to add a layer of insulation.
Left-click to strip one off again.

### Detector and splitter cables

- **EU-Detector cable** gives off a full redstone signal while energy flows through it.
- **EU-Splitter cable** conducts normally and stops conducting while it receives a redstone signal.

A detector placed next to a splitter turns the splitter off, which stops the flow, which turns the
detector off again. The pair flickers on and off, just as it did in Tekkit Classic.

## Energy storage

| Block | Capacity | Output |
| --- | --- | --- |
| BatCell | 40,000 EU | 32 EU/t (LV) |
| MFE | 600,000 EU | 128 EU/t (MV) |
| MFS Unit | 10,000,000 EU | 512 EU/t (HV) |

The front face outputs and every other face accepts. Each block has a charge slot for items and
a discharge slot to empty batteries into it. When wrenched, it keeps 80% of its energy
(`balance.energyRetainedInStorageBlockDrops`).

Click the button in the GUI to cycle the redstone mode:

1. Emit nothing.
2. Emit redstone while full.
3. Emit redstone while partly full.
4. Emit redstone while nearly empty.
5. Stop outputting energy while powered by redstone.
6. Stop outputting energy while powered by redstone, unless full.

## Transformers

| Transformer | Steps between |
| --- | --- |
| LV-Transformer | 32 EU and 128 EU |
| MV-Transformer | 128 EU and 512 EU |
| HV-Transformer | 512 EU and 2048 EU |

By default a transformer steps down: the higher tier goes into the front, and packets of the lower
tier come out of the other five faces. With a redstone signal it steps up instead, taking the lower
tier in on the five faces and sending the higher tier out of the front.
