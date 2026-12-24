# Generators

Every generator outputs LV packets and has a slot that charges a battery or tool. Output can be
scaled per generator type in the [Configuration](Configuration) (`balance.energy`).

| Generator | Output | Notes |
| --- | --- | --- |
| Generator | 10 EU/t | Burns any furnace fuel for a quarter of its furnace burn time. Coal gives 4,000 EU. |
| Geothermal Generator | 20 EU/t | A lava bucket or lava cell lasts 1,000 ticks. The tank holds 24 of them. |
| Water Mill | up to 2 EU/t | See below. |
| Solar Panel | 1 EU/t | See below. |
| Wind Mill | varies | See below. |

## Water Mill

A water bucket or water cell in its fuel slot gives 2 EU/t for 500 ticks. Without one, it makes
0.01 EU/t for every water block in the 3x3x3 space around it, recounted every 128 ticks.

## Solar Panel

Makes 1 EU/t in full daylight with a clear view of the sky. Rain, dusk and partial cover reduce it,
and it makes nothing at night.

## Wind Mill

Output depends on height and open space. It is the wind strength multiplied by the height above
y 64, minus every block within 4 blocks of the mill, divided by 750. Rain adds a fifth and thunder
adds half. Above 5 EU/t there is a small chance each check that the mill shakes itself apart and
turns back into a Generator, as in Tekkit Classic.

## Compact Solars arrays

These come from the Compact Solars addon that shipped with Tekkit Classic. Each array outputs one
full packet every tick while it can see the sun, and nothing otherwise. Output nobody takes is lost.

| Array | Output |
| --- | --- |
| Low Voltage Solar Array | 8 EU/t (LV) |
| Medium Voltage Solar Array | 64 EU/t (MV) |
| High Voltage Solar Array | 512 EU/t (HV) |

## Coming later

The nuclear reactor and reactor chambers are planned.
