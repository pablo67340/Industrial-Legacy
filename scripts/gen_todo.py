"""Rebuilds TODO.txt from scripts/classic_content.txt, ticking what this repo already has.

    python scripts/gen_todo.py
"""
import collections
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
RES = REPO / "src/main/resources"
ours = {p.stem for p in (RES / "assets/industriallegacy/blockstates").glob("*.json")}
ours |= {p.stem for p in (RES / "assets/industriallegacy/models/item").glob("*.json")}

content = collections.OrderedDict()
for line in (REPO / "scripts/classic_content.txt").read_text(encoding="utf-8").splitlines():
    if line.strip() and not line.startswith("#"):
        group, name, label = (part.strip() for part in line.split("|"))
        content.setdefault(group, []).append((name, label))

out = []
w = out.append
w("Industrial Legacy TODO")
w("")
w("Every feature of IndustrialCraft 2 1.97, the version in Tekkit Classic, that needs an equivalent here.")
w("Names on the left are our registry names, which follow IC2: Nostalgia where it has the item so that")
w("ic2:<name> worlds migrate by alias. Display names may change (BatBox -> BatCell, MFSU -> MFS Unit).")
w("Art is always original. Rebuild with: python scripts/gen_todo.py")
w("")
w("[x] done   [ ] to do")
w("")
w("=" * 78)
w("SYSTEMS")
w("=" * 78)
systems = [
    ("x", "EU energy net: LV 32 / MV 128 / HV 512 / EV 2048 packets, Classic cable loss, overvoltage explosions"),
    ("x", "Cables: copper, tin, gold, HV (iron), glass fibre, Classic insulation levels and capacities"),
    ("x", "Insulation cutter: right-click adds insulation with rubber, left-click strips it"),
    ("x", "Detector and splitter cables"),
    ("x", "Cable shocks on uninsulated cables"),
    ("x", "Energy storage: BatCell (batbox), MFE, MFS Unit (mfsu), Classic redstone modes"),
    ("x", "Transformers LV/MV/HV with redstone step-up toggle"),
    ("x", "Item charging and discharging slots, tool charge bars"),
    ("x", "Machine discharge slot: redstone and single-use batteries, Classic overfill rules"),
    ("x", "Upgrades: overclocker, transformer, energy storage with Classic caps and formulas"),
    ("x", "Overclocker recipe from coolant cells"),
    ("x", "Wrench rotation and dismantling (config wrenchLogging)"),
    (" ", "Wrench loss chance when dismantling, as in Classic"),
    ("x", "Rubber trees: worldgen, resin holes, treetap, rubber wood set"),
    (" ", "Rubber trees: electric treetap, rubberTreeBlacklist"),
    ("x", "Iron furnace, electric furnace, macerator, compressor, extractor with Classic speeds and recipes"),
    ("x", "Recycler, scrap and the Classic scrap box table"),
    (" ", "Tool box storage GUI (ingredient only for now)"),
    ("x", "Generators: generator, geothermal, water mill, solar panel, wind mill with Classic output"),
    (" ", "Nuclear reactor: chambers, uranium cells, coolant cells, heat dispersers, plating, explosions"),
    ("x", "Cells: empty (fills from water and lava sources), water, lava, coolant, electrolyzed water"),
    ("x", "Cells: hydration, H. coal, bio, coalfuel, biofuel"),
    ("x", "Canning machine: tin cans (food), fuel cans (coalfuel, biofuel, redstone, glowstone, gunpowder boosts)"),
    ("x", "Fuel chain: plantball, compressed plants, hydrated coal dust, H. coal"),
    (" ", "Jetpack refuelling and construction foam packs in the canning machine"),
    ("x", "Mining pipe (block and recipe)"),
    ("x", "Miner (pipe, scanner layer scans, pump hand-off, withdraw) with OD and OV scanners"),
    ("x", "Mining laser (7 modes; Mode Switch + right-click cycles them)"),
    ("x", "Pump (buckets, cells, chests, feeds geothermal generators) and electrolyzer"),
    ("x", "Magnetizer, induction furnace, iron fence poles"),
    (" ", "UU-matter: mass fabricator with scrap amplifier, UU-matter recipes"),
    (" ", "Terraformer and TFBP blueprints"),
    (" ", "Teleporter and frequency transmitter"),
    (" ", "Tesla coil, nuke, industrial TNT and dynamite (protection config)"),
    (" ", "Trade-O-Mat and personal safe (owner protection)"),
    ("x", "Reinforced stone, glass and door, scaffolds, rubber sheet, luminator"),
    (" ", "Construction foam and the CF sprayer"),
    (" ", "Painters and painted foam walls"),
    (" ", "Armor: bronze, composite, nano, quantum, rubber boots, jetpacks, batpack, lappack, CF pack, solar helmet, static boots"),
    ("x", "Electric tools: mining and diamond drills, chainsaw (shears, 10 damage), electric hoe, treetap and wrench, EU-Reader"),
    ("x", "Bronze tools (350 uses, speed 5) and bronze armor (iron stats)"),
    (" ", "Nano saber"),
    (" ", "Crops: crop sticks, cross breeding, stats, weeds, Cropnalyzer, Crop-Matron, Weed-EX, fertilizer, coffee and hops"),
    (" ", "Config-gated crafting: buckets and rails from tin and bronze, glowstone dust, gunpowder, coins, ITNT, nukes"),
    (" ", "JEI or REI recipe categories for every machine"),
    (" ", "Tekkit Classic addons to consider: Advanced Machines, Charging Bench, Compact Solars, Nuclear Control"),
]
for mark, s in systems:
    w(f"[{mark}] {s}")
w("")
w("=" * 78)
w("CONFIG (industriallegacy-common.toml mirrors IC2 1.97's keys)")
w("=" * 78)
w("[x] File and sections laid out like IC2.cfg")
w("[x] worldgen: tinOre, uraniumOre, oreDensityFactor, rubberTree, treeDensityFactor")
w("[x] misc: enableEnetExplosions, enableEnetCableMeltdown, roundEnetLoss, allowBurningScrap")
w("[x] balance: recyclerBlacklist, recyclerWhitelist, energyRetainedInStorageBlockDrops, ignoreWrenchRequirement")
w("[ ] keys marked planned in the file: wire each one as its feature lands")
w("")

total = done = 0
for group, entries in content.items():
    w("=" * 78)
    w(f"{group.upper()} ({len(entries)})")
    w("=" * 78)
    for name, label in entries:
        have = name.startswith("minecraft:") or name in ours
        total += 1
        done += have
        w(f"[{'x' if have else ' '}] {name:<34} {label}")
    w("")

(REPO / "TODO.txt").write_text("\n".join(out) + "\n", encoding="utf-8")
print(f"{done} of {total} Classic blocks and items done")
