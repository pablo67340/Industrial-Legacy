"""Writes the mod's resources from one content table.

Data files are written in the newest layout (26.2); the build rewrites them for older
versions. Textures are placeholders drawn here from scratch, so they can be replaced by
hand-made art one file at a time.

    python scripts/gen_resources.py
"""
import json
import math
import random
from pathlib import Path

from PIL import Image

MOD = "industriallegacy"
ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src" / "main" / "resources"
ASSETS = RES / "assets" / MOD
DATA = RES / "data" / MOD

# Four tones per metal, light to dark.
PALETTES = {
    "tin": ["#eef3f6", "#c9d3da", "#a4b0b9", "#7d8992"],
    "uranium": ["#c8f27a", "#93d74a", "#5ea82c", "#3a6e1b"],
    "bronze": ["#f3c48a", "#d79a55", "#a96d32", "#734520"],
    "silver": ["#ffffff", "#e3e8f0", "#bcc5d3", "#8d98aa"],
    "refined_iron": ["#f4f6f8", "#cdd2d7", "#9ea5ac", "#646b72"],
    "mixed_metal": ["#d8d8d8", "#a7a7a7", "#7a7a7a", "#4f4f4f"],
}
ORES = [("tin", "Tin", False), ("uranium", "Uranium", True)]
# Raw ore item names where the default "Raw <metal>" is wrong.
RAW_NAMES = {"uranium": "Uranium Ore"}
# Ores that only the compressor refines, as in the original.
NO_SMELT = {"uranium"}
INGOTS = [("refined_iron_ingot", "Refined Iron", "refined_iron"), ("tin_ingot", "Tin Ingot", "tin"),
          ("bronze_ingot", "Bronze Ingot", "bronze"), ("silver_ingot", "Silver Ingot", "silver"),
          ("uranium_ingot", "Refined Uranium", "uranium"), ("mixed_metal_ingot", "Mixed Metal Ingot", "mixed_metal")]
STORAGE = [("tin", "Tin Block", False), ("bronze", "Bronze Block", False),
           ("silver", "Silver Block", True), ("uranium", "Uranium Block", True)]
NO_UNCRAFT = set()

# configured feature: (ore, vein size, discard chance on air exposure)
CONFIGURED = {
    "ore_tin": ("tin", 10, 0.0), "ore_tin_small": ("tin", 6, 0.0),
    "ore_uranium": ("uranium", 8, 0.4), "ore_uranium_buried": ("uranium", 8, 1.0), "ore_uranium_large": ("uranium", 12, 0.65),
}
# placed feature: (configured feature, ore for the config, count, extra placements, height)
PLACED = {
    "ore_tin_upper": ("ore_tin", "tin", 15, [], ("trapezoid", 72, 160)),
    "ore_tin_small": ("ore_tin_small", "tin", 54, [], ("trapezoid", -64, 80)),
    "ore_uranium": ("ore_uranium", "uranium", 6, [], ("trapezoid", -96, 72)),
    "ore_uranium_buried": ("ore_uranium_buried", "uranium", 7, [], ("trapezoid", -96, 72)),
    "ore_uranium_large": ("ore_uranium_large", "uranium", 1, [{"type": "minecraft:rarity_filter", "chance": 5}], ("trapezoid", -96, 72)),
}


def write_json(path: Path, data) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def rid(name: str) -> str:
    return name if ":" in name else f"{MOD}:{name}"


# ---------------------------------------------------------------- textures

def hex_rgb(h: str):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def shade(rgb, amount: int):
    return tuple(max(0, min(255, c + amount)) for c in rgb)


def noise_base(rng: random.Random, base, spread: int, streaks: bool) -> Image.Image:
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        row = rng.randint(-spread // 3, spread // 3) if streaks else 0
        for x in range(16):
            img.putpixel((x, y), shade(base, rng.randint(-spread, spread) + row) + (255,))
    return img


def stone(rng):
    return noise_base(rng, (125, 125, 128), 14, False)


def deepslate(rng):
    return noise_base(rng, (77, 77, 84), 10, True)


def ore_texture(base: Image.Image, palette, rng: random.Random) -> Image.Image:
    img = base.copy()
    cols = [hex_rgb(c) for c in palette]
    centres = [(3, 3), (11, 4), (6, 9), (12, 12), (3, 13)]
    for cx, cy in centres:
        cx += rng.randint(-1, 1)
        cy += rng.randint(-1, 1)
        for dx, dy, tone in [(0, 0, 1), (1, 0, 0), (0, 1, 2), (1, 1, 3), (-1, 0, 2), (0, -1, 1)]:
            if rng.random() < 0.85:
                x, y = (cx + dx) % 16, (cy + dy) % 16
                img.putpixel((x, y), cols[tone] + (255,))
    return img


def metal_block(palette) -> Image.Image:
    c = [hex_rgb(p) for p in palette]
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            inner = x in (1, 14) or y in (1, 14)
            if edge:
                col = c[3] if (x == 15 or y == 15) else c[1]
            elif inner:
                col = c[0] if (x == 1 or y == 1) else c[2]
            else:
                col = c[1] if (x + y) % 7 else c[2]
            img.putpixel((x, y), col + (255,))
    for x, y in [(3, 3), (12, 3), (3, 12), (12, 12)]:
        img.putpixel((x, y), c[3] + (255,))
        img.putpixel((x - 1, y - 1), c[0] + (255,))
    return img


def raw_block(palette, rng) -> Image.Image:
    c = [hex_rgb(p) for p in palette]
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            n = rng.random()
            tone = 0 if n > 0.85 else 1 if n > 0.5 else 2 if n > 0.15 else 3
            img.putpixel((x, y), c[tone] + (255,))
    return img


INGOT_MASK = [
    "................",
    "................",
    "................",
    "................",
    "................",
    "......aaaaaa....",
    "....aabbbbbba...",
    "..aabbbbbbbbbc..",
    ".abbbbbbbbbbcc..",
    ".acbbbbbbbbccd..",
    ".accbbbbbbccdd..",
    "..dccccccccdd...",
    "...ddddddddd....",
    "................",
    "................",
    "................",
]

RAW_MASK = [
    "................",
    "................",
    "......aa........",
    "....aabba.......",
    "...abbbbbaa.....",
    "..abbbcbbbba....",
    "..abbccbbbbba...",
    ".abbbbbbccbbba..",
    ".abcbbbbbcbbbd..",
    ".abccbbbbbbbcd..",
    "..dbbbbcbbbcd...",
    "..dbbbccbbbdd...",
    "...ddbbbbddd....",
    ".....dddd.......",
    "................",
    "................",
]


def from_mask(mask, palette) -> Image.Image:
    c = [hex_rgb(p) for p in palette]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    tones = {"a": 0, "b": 1, "c": 2, "d": 3}
    for y, row in enumerate(mask):
        for x, ch in enumerate(row):
            if ch in tones:
                img.putpixel((x, y), c[tones[ch]] + (255,))
    return img


def mixed_ingot() -> Image.Image:
    bands = [PALETTES["refined_iron"], PALETTES["bronze"], PALETTES["tin"]]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    tones = {"a": 0, "b": 1, "c": 2, "d": 3}
    for y, row in enumerate(INGOT_MASK):
        band = bands[0] if y <= 7 else bands[1] if y <= 9 else bands[2]
        for x, ch in enumerate(row):
            if ch in tones:
                img.putpixel((x, y), hex_rgb(band[tones[ch]]) + (255,))
    return img


def save_png(img: Image.Image, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


# ---------------------------------------------------------------- data

def silk_or_raw(block: str, raw: str):
    return {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1.0,
            "bonus_rolls": 0.0,
            "entries": [{
                "type": "minecraft:alternatives",
                "children": [
                    {
                        "type": "minecraft:item",
                        "name": rid(block),
                        "conditions": [{
                            "condition": "minecraft:match_tool",
                            "predicate": {"predicates": {"minecraft:enchantments": [
                                {"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}},
                        }],
                    },
                    {
                        "type": "minecraft:item",
                        "name": rid(raw),
                        "functions": [
                            {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"},
                            {"function": "minecraft:explosion_decay"},
                        ],
                    },
                ],
            }],
        }],
    }


def drops_self(block: str):
    return {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1.0,
            "bonus_rolls": 0.0,
            "entries": [{"type": "minecraft:item", "name": rid(block)}],
            "conditions": [{"condition": "minecraft:survives_explosion"}],
        }],
    }


def cooking(kind: str, ingredient: str, result: str, xp: float, group: str):
    return {
        "type": f"minecraft:{kind}",
        "category": "misc",
        "group": group,
        "ingredient": ingredient,
        "result": {"id": result},
        "experience": xp,
        "cookingtime": 200 if kind == "smelting" else 100,
    }


def compress(tag: str, result: str):
    return {
        "type": "minecraft:crafting_shaped",
        "category": "building",
        "pattern": ["###", "###", "###"],
        "key": {"#": tag},
        "result": {"id": result, "count": 1},
    }


def uncompress(block: str, result: str):
    return {
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": [block],
        "result": {"id": result, "count": 9},
    }


def tag(path: str, values):
    write_json(RES / "data" / path, {"replace": False, "values": values})


def main() -> None:
    rng = random.Random(20271223)
    lang = {f"itemGroup.{MOD}": "Industrial Legacy"}
    blocks, items = [], []
    pickaxe, stone_tool, iron_tool = [], [], []

    for metal, name, iron in ORES:
        pal = PALETTES[metal]
        for block, base, label in [(f"{metal}_ore", stone(rng), f"{name} Ore"),
                                   (f"deepslate_{metal}_ore", deepslate(rng), f"Deepslate {name} Ore")]:
            save_png(ore_texture(base, pal, rng), ASSETS / "textures" / "block" / f"{block}.png")
            write_json(DATA / "loot_table" / "blocks" / f"{block}.json", silk_or_raw(block, f"raw_{metal}"))
            lang[f"block.{MOD}.{block}"] = label
            blocks.append(block)
        raw_block_name = f"raw_{metal}_block"
        save_png(raw_block(pal, rng), ASSETS / "textures" / "block" / f"{raw_block_name}.png")
        write_json(DATA / "loot_table" / "blocks" / f"{raw_block_name}.json", drops_self(raw_block_name))
        lang[f"block.{MOD}.{raw_block_name}"] = f"Raw {name} Block"
        blocks.append(raw_block_name)
        save_png(from_mask(RAW_MASK, pal), ASSETS / "textures" / "item" / f"raw_{metal}.png")
        lang[f"item.{MOD}.raw_{metal}"] = RAW_NAMES.get(metal, f"Raw {name}")
        items.append(f"raw_{metal}")
        for b in (f"{metal}_ore", f"deepslate_{metal}_ore", raw_block_name):
            (iron_tool if iron else stone_tool).append(rid(b))

    for metal, label, iron in STORAGE:
        block = f"{metal}_block"
        save_png(metal_block(PALETTES[metal]), ASSETS / "textures" / "block" / f"{block}.png")
        write_json(DATA / "loot_table" / "blocks" / f"{block}.json", drops_self(block))
        lang[f"block.{MOD}.{block}"] = label
        blocks.append(block)
        (iron_tool if iron else stone_tool).append(rid(block))

    for ingot, label, pal in INGOTS:
        img = mixed_ingot() if pal == "mixed_metal" else from_mask(INGOT_MASK, PALETTES[pal])
        save_png(img, ASSETS / "textures" / "item" / f"{ingot}.png")
        lang[f"item.{MOD}.{ingot}"] = label
        items.append(ingot)

    for block in blocks:
        write_json(ASSETS / "blockstates" / f"{block}.json", {"variants": {"": {"model": rid(f"block/{block}")}}})
        write_json(ASSETS / "models" / "block" / f"{block}.json",
                   {"parent": "minecraft:block/cube_all", "textures": {"all": rid(f"block/{block}")}})
        write_json(ASSETS / "models" / "item" / f"{block}.json", {"parent": rid(f"block/{block}")})
        write_json(ASSETS / "items" / f"{block}.json", {"model": {"type": "minecraft:model", "model": rid(f"block/{block}")}})
        pickaxe.append(rid(block))
    for item in items:
        write_json(ASSETS / "models" / "item" / f"{item}.json",
                   {"parent": "minecraft:item/generated", "textures": {"layer0": rid(f"item/{item}")}})
        write_json(ASSETS / "items" / f"{item}.json", {"model": {"type": "minecraft:model", "model": rid(f"item/{item}")}})

    write_json(ASSETS / "lang" / "en_us.json", lang)

    # Recipes: smelting and blasting for raw ore and ore blocks, plus storage block crafting.
    recipes = DATA / "recipe"
    for metal, _, _ in ORES:
        ingot = f"{metal}_ingot"
        for source in (f"raw_{metal}", f"{metal}_ore", f"deepslate_{metal}_ore"):
            for kind in ("smelting", "blasting"):
                if metal not in NO_SMELT:
                    write_json(recipes / f"{ingot}_from_{kind}_{source}.json", cooking(kind, rid(source), rid(ingot), 0.5, ingot))
        write_json(recipes / f"raw_{metal}_block.json", compress(f"#c:raw_materials/{metal}", rid(f"raw_{metal}_block")))
        write_json(recipes / f"raw_{metal}_from_raw_{metal}_block.json", uncompress(rid(f"raw_{metal}_block"), rid(f"raw_{metal}")))
    for metal, _, _ in STORAGE:
        write_json(recipes / f"{metal}_block.json", compress(f"#c:ingots/{metal}", rid(f"{metal}_block")))
        if metal not in NO_UNCRAFT:
            write_json(recipes / f"{metal}_ingot_from_{metal}_block.json", uncompress(rid(f"{metal}_block"), rid(f"{metal}_ingot")))
    write_json(recipes / "refined_iron_ingot.json", cooking("smelting", "minecraft:iron_ingot", rid("refined_iron_ingot"), 0.0, "refined_iron_ingot"))
    write_json(recipes / "refined_iron_ingot_from_machine.json", shapeless([rid("machine")], "refined_iron_ingot", 8))

    # Tags
    for kind in ("block", "item"):
        for metal, _, _ in ORES:
            tag(f"c/tags/{kind}/ores/{metal}.json", [rid(f"{metal}_ore"), rid(f"deepslate_{metal}_ore")])
            tag(f"c/tags/{kind}/storage_blocks/raw_{metal}.json", [rid(f"raw_{metal}_block")])
        tag(f"c/tags/{kind}/ores.json", [f"#c:ores/{m}" for m, _, _ in ORES])
        for metal, _, _ in STORAGE:
            tag(f"c/tags/{kind}/storage_blocks/{metal}.json", [rid(f"{metal}_block")])
        tag(f"c/tags/{kind}/storage_blocks.json",
            [f"#c:storage_blocks/{m}" for m, _, _ in STORAGE] + [f"#c:storage_blocks/raw_{m}" for m, _, _ in ORES])
    for metal, _, _ in ORES:
        tag(f"c/tags/item/raw_materials/{metal}.json", [rid(f"raw_{metal}")])
    tag("c/tags/item/raw_materials.json", [f"#c:raw_materials/{m}" for m, _, _ in ORES])
    ingot_tags = {"refined_iron": "refined_iron_ingot", "tin": "tin_ingot", "bronze": "bronze_ingot",
                  "silver": "silver_ingot", "uranium": "uranium_ingot"}
    for metal, ingot in ingot_tags.items():
        tag(f"c/tags/item/ingots/{metal}.json", [rid(ingot)])
    tag("c/tags/item/ingots.json", [f"#c:ingots/{m}" for m in ingot_tags])
    tag("minecraft/tags/block/mineable/pickaxe.json", pickaxe)
    tag("minecraft/tags/block/needs_stone_tool.json", stone_tool)
    tag("minecraft/tags/block/needs_iron_tool.json", iron_tool)

    # Worldgen
    for feature, (metal, size, discard) in CONFIGURED.items():
        write_json(DATA / "worldgen" / "configured_feature" / f"{feature}.json", {
            "type": "minecraft:ore",
            "config": {
                "discard_chance_on_air_exposure": discard,
                "size": size,
                "targets": [
                    {"target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:stone_ore_replaceables"},
                     "state": {"Name": rid(f"{metal}_ore")}},
                    {"target": {"predicate_type": "minecraft:tag_match", "tag": "minecraft:deepslate_ore_replaceables"},
                     "state": {"Name": rid(f"deepslate_{metal}_ore")}},
                ],
            },
        })
    for placed, (feature, metal, count, extra, (shape, low, high)) in PLACED.items():
        write_json(DATA / "worldgen" / "placed_feature" / f"{placed}.json", {
            "feature": rid(feature),
            "placement": [
                {"type": rid("config_count"), "ore": metal, "count": count},
                {"type": "minecraft:in_square"},
                *extra,
                {"type": "minecraft:height_range", "height": {
                    "type": f"minecraft:{shape}",
                    "min_inclusive": {"absolute": low},
                    "max_inclusive": {"absolute": high},
                }},
                {"type": "minecraft:biome"},
            ],
        })
    write_json(DATA / "neoforge" / "biome_modifier" / "ores.json", {
        "type": "neoforge:add_features",
        "biomes": "#minecraft:is_overworld",
        "features": [rid(p) for p in PLACED],
        "step": "underground_ores",
    })
    energy(lang, rng)
    wood_resources(lang, rng)
    processing_resources(lang, rng)
    machines2_resources(lang, rng)
    bronze_gear(lang)
    building_resources(lang)
    write_json(ASSETS / "lang" / "en_us.json", lang)
    print(f"{len(blocks)} blocks, {len(items) + len(blocks)} items, {len(list(recipes.glob('*.json')))} recipes")
    legacy(lang)


# ---------------------------------------------------------------- energy

PALETTES.update({
    "copper": ["#f6b48a", "#e0814f", "#b55a2e", "#7d3a1c"],
    "iron": ["#f2f2f2", "#d0d0d0", "#a8a8a8", "#6e6e6e"],
    "gold": ["#fff7a8", "#f5d33a", "#d4a017", "#8a6510"],
    "casing": ["#dde1e4", "#b7bdc2", "#8f969c", "#5f656a"],
    "advanced": ["#9aa3ad", "#737c87", "#545c66", "#343a42"],
    "wood": ["#c9a26b", "#a8824f", "#86643a", "#5e4526"],
    "rubber": ["#4a4a4a", "#333333", "#262626", "#171717"],
    "glass_fibre": ["#ffffff", "#e6f4f7", "#c3dfe6", "#94bcc6"],
})
CABLE_KINDS = [("copper", 1, 0.25, "Copper"), ("tin", 0, 0.25, "Tin"), ("gold", 2, 0.1875, "Gold"),
               ("iron", 3, 0.375, "Iron"), ("glass_fibre", 0, 0.25, "Glass Fibre"),
               ("detector", 0, 0.5, "EU-Detector"), ("splitter", 0, 0.5, "EU-Splitter")]
INSULATION = ["", "insulated_", "double_insulated_", "triple_insulated_"]
INSULATION_NAME = ["", "Insulated ", "Double Insulated ", "Triple Insulated "]
# name, label, horizontal, base palette, accent, drops itself without a wrench
MACHINES = [
    ("generator", "Generator", True, "casing", "#ff9b2f"),
    ("geo_generator", "Geothermal Generator", True, "casing", "#ff6a00"),
    ("water_generator", "Water Mill", True, "casing", "#2f6fd6"),
    ("solar_generator", "Solar Panel", True, "casing", "#3b6fd6"),
    ("wind_generator", "Wind Mill", True, "casing", "#e8e8e8"),
    ("lv_solar_array", "Low Voltage Solar Array", True, "casing", "#e0814f"),
    ("mv_solar_array", "Medium Voltage Solar Array", True, "casing", "#f5d33a"),
    ("hv_solar_array", "High Voltage Solar Array", True, "advanced", "#e8e8e8"),
    ("batbox", "BatCell", False, "wood", "#d6402f"),
    ("mfe", "MFE", False, "casing", "#36c6e0"),
    ("mfsu", "MFS Unit", False, "advanced", "#3b5bdb"),
    ("lv_transformer", "LV Transformer", False, "wood", "#e0814f"),
    ("mv_transformer", "MV Transformer", False, "casing", "#f5d33a"),
    ("hv_transformer", "HV Transformer", False, "advanced", "#e8e8e8"),
    ("pump", "Pump", True, "casing", "#2f6fd6"),
    ("electrolyzer", "Electrolyzer", True, "casing", "#6a5cf0"),
    ("canner", "Canning Machine", True, "casing", "#e0902a"),
    ("miner", "Miner", True, "casing", "#8f969c"),
    ("magnetizer", "Magnetizer", True, "casing", "#c0392b"),
]
PLAIN_ITEMS = {
    "resin": "Sticky Resin", "rubber": "Rubber", "circuit": "Electronic Circuit", "advanced_circuit": "Advanced Circuit",
    "single_use_battery": "Single-Use Battery", "re_battery": "RE-Battery", "energy_crystal": "Energy Crystal",
    "lapotron_crystal": "Lapotron Crystal", "cutter": "Insulation Cutter", "wrench": "Wrench",
    "electric_treetap": "Electric Treetap", "electric_wrench": "Electric Wrench", "meter": "EU-Reader",
    "drill": "Mining Drill", "diamond_drill": "Diamond Drill", "chainsaw": "Chainsaw", "electric_hoe": "Electric Hoe",
    "scanner": "OD Scanner", "advanced_scanner": "OV Scanner", "mining_laser": "Mining Laser",
    "empty_cell": "Empty Cell", "water_cell": "Water Cell", "lava_cell": "Lava Cell", "coolant_cell": "Coolant Cell",
    "electrolyzed_water_cell": "Electrolyzed Water Cell",
    "coal_cell": "H. Coal Cell", "bio_cell": "Bio Cell", "coalfuel_cell": "Coalfuel Cell",
    "biofuel_cell": "Biofuel Cell", "hydration_cell": "Hydration Cell",
    "plant_ball": "Plantball", "compressed_plants": "Compressed Plants", "coal_fuel_dust": "Hydrated Coal Dust",
    "compressed_hydrated_coal": "H. Coal", "empty_fuel_can": "Empty Fuel Can", "filled_fuel_can": "Filled Fuel Can",
    "tin_can": "Tin Can", "filled_tin_can": "Filled Tin Can",
}


def rgba(h: str):
    return hex_rgb(h) + (255,)


def fill(img: Image.Image, x0: int, y0: int, x1: int, y1: int, col) -> None:
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            img.putpixel((x, y), col)


def frame(img: Image.Image, x0: int, y0: int, x1: int, y1: int, light, dark) -> None:
    fill(img, x0, y0, x1, y0, light)
    fill(img, x0, y0, x0, y1, light)
    fill(img, x0, y1, x1, y1, dark)
    fill(img, x1, y0, x1, y1, dark)


def wood_block() -> Image.Image:
    c = [rgba(p) for p in PALETTES["wood"]]
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            seam = y % 4 == 3 or (x == (5 if (y // 4) % 2 else 11))
            img.putpixel((x, y), c[3] if seam else c[1] if (x * 3 + y) % 5 else c[2])
    frame(img, 0, 0, 15, 15, c[0], c[3])
    return img


def machine_base(pal: str) -> Image.Image:
    return wood_block() if pal == "wood" else metal_block(PALETTES[pal])


def socket(img: Image.Image, accent: str, size: int = 6) -> Image.Image:
    img = img.copy()
    lo, hi = 8 - size // 2, 7 + size // 2
    fill(img, lo, lo, hi, hi, rgba("#2b2b2b"))
    frame(img, lo - 1, lo - 1, hi + 1, hi + 1, rgba("#1a1a1a"), rgba("#cfcfcf"))
    fill(img, 7, 7, 8, 8, rgba(accent))
    return img


def input_dots(img: Image.Image) -> Image.Image:
    img = img.copy()
    for x, y in [(5, 5), (10, 5), (5, 10), (10, 10)]:
        fill(img, x, y, x + 1, y + 1, rgba("#2b2b2b"))
    return img


def generator_front(base: Image.Image, active: bool, t: int = 0) -> Image.Image:
    """Firebox: cold ash when idle, flickering flames when burning."""
    img = base.copy()
    fill(img, 4, 8, 11, 13, rgba("#1c1c1c"))
    frame(img, 3, 7, 12, 14, rgba("#3a3a3a"), rgba("#d0d0d0"))
    if active:
        rng = random.Random(t)
        for x in range(4, 12):
            h = rng.randint(2, 5)
            for y in range(14 - h, 14):
                top = y - (14 - h)
                img.putpixel((x, y), rgba("#ff7b1c" if top == 0 else "#ffb52e" if top == 1 else "#ffe9a0"))
    else:
        for x in range(4, 12):
            img.putpixel((x, 13), rgba("#4a4643" if x % 3 else "#5e2a14"))
    for x in range(4, 12, 2):
        img.putpixel((x, 4), rgba("#3a3a3a"))
    return img


LAVA_HOT = ["#fff3a0", "#ffb52e", "#ff6a00", "#c43a00"]
LAVA_COOL = ["#8a3414", "#64230c", "#451708", "#2e0e05"]


GEO_FRAMES = 40
GEO_RAMP = [(0.30, "#2e0e05"), (0.38, "#5a1d0a"), (0.47, "#9a2c08"), (0.56, "#d8480a"), (0.65, "#ff7a1a"),
            (0.75, "#ffb52e"), (0.86, "#ffe066"), (9.0, "#fff6c8")]
GEO_CRUST = [(0.40, "#1f0a04"), (0.55, "#2e0e05"), (0.70, "#451708"), (0.86, "#64230c"), (9.0, "#8a3414")]
# Bubbles: column, frame they start rising from the bottom.
GEO_BUBBLES = [(5, 0), (9, 13), (7, 27), (11, 34)]


def wrap_noise(grid, x: float, y: float) -> float:
    """Smoothed value noise that wraps on the grid, so scrolling it a whole period loops."""
    h, w = len(grid), len(grid[0])
    x0, y0 = math.floor(x), math.floor(y)
    fx, fy = x - x0, y - y0
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)

    def g(i, j):
        return grid[j % h][i % w]
    top = g(x0, y0) * (1 - fx) + g(x0 + 1, y0) * fx
    bottom = g(x0, y0 + 1) * (1 - fx) + g(x0 + 1, y0 + 1) * fx
    return top * (1 - fy) + bottom * fy


def ramp(ramp_table, v: float):
    return rgba(next(c for limit, c in ramp_table if v < limit))


def geo_front(base: Image.Image, active: bool, t: int = 0) -> Image.Image:
    """A 10x10 lava window. Running: lava rises and swirls, crust forms and melts, bubbles pop.
    Idle: a still, cooled crust with faint cracks. Loops after GEO_FRAMES frames."""
    rng = random.Random("geo_generator")
    big = [[rng.random() for _ in range(3)] for _ in range(3)]
    mid = [[rng.random() for _ in range(5)] for _ in range(5)]
    img = base.copy()
    frame(img, 2, 2, 13, 13, rgba("#3a3a3a"), rgba("#d0d0d0"))
    phase = t / GEO_FRAMES
    scroll = 10 * phase if active else 0.0
    for y in range(3, 13):
        swirl = 0.9 * math.sin(2 * math.pi * ((y - 3) / 10 + phase)) if active else 0.0
        for x in range(3, 13):
            sx, sy = x - 3 + swirl, y - 3 + scroll
            v = 0.7 * wrap_noise(big, sx * 0.3, sy * 0.3) + 0.3 * wrap_noise(mid, sx / 2, sy / 2)
            # Cracks glow where the noise crosses its middle; the plates between them are crust.
            crack = max(0.0, 1 - abs(2 * v - 1) * 2.2)
            depth = (y - 3) / 9
            if active:
                heat = 0.24 + 0.62 * crack + 0.24 * depth * depth + 0.04 * math.sin(2 * math.pi * phase)
                img.putpixel((x, y), ramp(GEO_RAMP, heat))
            else:
                img.putpixel((x, y), ramp(GEO_CRUST, 0.3 + 0.6 * crack))
    if active:
        for bx, start in GEO_BUBBLES:
            age = (t - start) % GEO_FRAMES
            if age < 16:
                by = 12 - age // 2
                img.putpixel((bx, by), rgba("#fff6c8"))
                if by < 12:
                    img.putpixel((bx, by + 1), rgba("#ffe066"))
            elif age < 18:
                for px, py in ((bx, 4), (bx - 1, 4), (bx + 1, 4), (bx, 3)):
                    img.putpixel((px, py), rgba("#fff6c8" if age == 16 else "#ffb52e"))
    return img


def water_wheel(base: Image.Image, angle: float, t: int = 0, running: bool = False) -> Image.Image:
    """A wooden paddle wheel dipping into water, which ripples and foams while it turns."""
    img = base.copy()
    wood = [rgba(p) for p in PALETTES["wood"]]
    water = CELL_FLUIDS["water"]
    for y in range(11, 15):
        for x in range(1, 15):
            ripple = (x + y + t) % 3 == 0
            foam = running and y == 11 and (x + t) % 3 == 0
            img.putpixel((x, y), rgba("#d8ecff" if foam else water[3] if y == 14 else water[1] if ripple else water[2]))
    # Bubbles like the water cell's: rising while it turns, resting when still.
    for bx, start in ((3, 0), (12, 3), (7, 1)):
        by = 14 - ((t + start) % 6) // 2 if running else 13 - start % 2
        img.putpixel((bx, by), rgba(water[0]))
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            r = math.hypot(dx, dy)
            d = (math.atan2(dy, dx) - angle) % (math.pi / 4)
            near = min(d, math.pi / 4 - d) < 0.2
            if r < 1.6:
                img.putpixel((x, y), wood[3])
            elif 5.0 <= r < 6.0:
                img.putpixel((x, y), wood[2])
            elif r < 5.0 and near:
                img.putpixel((x, y), wood[1])
            elif 6.0 <= r < 7.6 and near:
                img.putpixel((x, y), wood[0])
    return img


def wind_rotor(base: Image.Image, angle: float) -> Image.Image:
    """Four swept blades round a hub."""
    img = base.copy()
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            r = math.hypot(dx, dy)
            rel = (math.atan2(dy, dx) - angle - r * 0.12) % (math.pi / 2)
            if r < 1.6:
                img.putpixel((x, y), rgba("#8f969c"))
            elif r < 7.4 and rel < 0.55:
                img.putpixel((x, y), rgba("#f2f4f5" if rel < 0.3 else "#b9c0c6"))
            elif r < 7.4:
                img.putpixel((x, y), rgba("#2b2f33"))
    return img


def pump_front(base: Image.Image, active: bool, t: int = 0) -> Image.Image:
    """A glass riser with a pressure dial. Running: water streams up it in bands with bubbles."""
    img = base.copy()
    water = [rgba(c) for c in CELL_FLUIDS["water"]]
    frame(img, 5, 1, 10, 14, rgba("#3a3a3a"), rgba("#d0d0d0"))
    for y in range(2, 14):
        for x in range(6, 10):
            if active:
                band = (y + t) % 4 == 0
                img.putpixel((x, y), water[1] if band else water[2] if x < 8 else water[3])
            else:
                img.putpixel((x, y), water[2] if y >= 12 else rgba("#1f2a33" if x > 6 else "#3c4b57"))
        img.putpixel((6, y), (255, 255, 255, 255) if active and y % 3 == 0 else img.getpixel((6, y)))
    if active:
        for bx, start in ((7, 0), (8, 3)):
            img.putpixel((bx, 13 - (t * 2 + start * 2) % 12), water[0])
    fill(img, 11, 3, 14, 6, rgba("#e8e8e8"))
    frame(img, 11, 3, 14, 6, rgba("#5f656a"), rgba("#2b2f33"))
    needle = (13, 4) if active and t % 2 else (12, 4) if active else (12, 5)
    img.putpixel(needle, rgba("#c0281c"))
    for y in (9, 11):
        fill(img, 11, y, 14, y, rgba("#2b2b2b"))
    return img


def pump_bottom(base: Image.Image) -> Image.Image:
    """The intake: a grated opening."""
    img = base.copy()
    fill(img, 3, 3, 12, 12, rgba("#1c1c1c"))
    frame(img, 2, 2, 13, 13, rgba("#3a3a3a"), rgba("#d0d0d0"))
    for y in range(4, 12, 2):
        fill(img, 3, y, 12, y, rgba("#6e757d"))
    for x in (5, 10):
        fill(img, x, 3, x, 12, rgba("#8f969c"))
    return img


ELECTRO_WATER = ["#b9dcff", "#6fa8f2", "#3f7fe0", "#25529e"]


def electrolyzer_front(base: Image.Image, active: bool, t: int = 0) -> Image.Image:
    """A tank with a copper anode and a steel cathode. Running: gas streams off both and sparks at the top."""
    img = base.copy()
    water = [rgba(c) for c in ELECTRO_WATER]
    frame(img, 2, 2, 13, 13, rgba("#3a3a3a"), rgba("#d0d0d0"))
    fill(img, 3, 3, 12, 4, rgba("#22303a"))
    for y in range(5, 13):
        for x in range(3, 13):
            ripple = y == 5 and (x + t) % 4 == 0
            img.putpixel((x, y), water[0] if ripple else water[3] if y == 12 else water[2] if (x + y) % 5 else water[1])
    for x, cap, rod in ((5, "#d6402f", "#d9834f"), (10, "#2f6fd6", "#a3acb4")):
        fill(img, x - 1, 1, x + 1, 2, rgba(cap))
        fill(img, x, 3, x, 10, rgba(rod))
        if active:
            for k in range(3):
                by = 10 - (t + k * 3) % 8
                if by >= 5:
                    img.putpixel((x + (1 if k % 2 else -1), by), rgba("#eef8ff"))
    if active and t % 4 in (1, 2):
        for x in range(6, 10):
            img.putpixel((x, 3 + (x + t) % 2), rgba("#fff6a0"))
    return img


def mining_pipe_texture(end: bool) -> Image.Image:
    """The 4px-wide pipe: shaded steel with a joint every half block, or the hollow end."""
    img = blank()
    steel = [rgba(c) for c in CELL_STEEL]
    if end:
        fill(img, 6, 6, 9, 9, steel[2])
        fill(img, 7, 7, 8, 8, rgba("#1c1c1c"))
        return img
    for y in range(16):
        for i, x in enumerate(range(6, 10)):
            img.putpixel((x, y), steel[(1, 0, 2, 3)[i] + (1 if y % 8 in (0, 7) else 0)])
    return img


def mining_pipe_tip_texture() -> Image.Image:
    """The drill head: a collar on rows 0-1, a fluted bit on rows 2-4, the collar's ends at 5-10 x 8-13
    and the bit's point at 11-14 x 8-11."""
    img = blank()
    steel = [rgba(c) for c in CELL_STEEL]
    for i, x in enumerate(range(5, 11)):
        img.putpixel((x, 0), steel[(1, 0, 1, 2, 3, 3)[i]])
        img.putpixel((x, 1), steel[(2, 1, 2, 3, 4, 4)[i]])
    for y in range(2, 5):
        for x in range(6, 10):
            img.putpixel((x, y), steel[4] if (x + y) % 3 == 0 else steel[(1, 0, 2, 3)[x - 6]])
    fill(img, 5, 8, 10, 13, steel[2])
    frame(img, 5, 8, 10, 13, steel[1], steel[3])
    fill(img, 7, 10, 8, 11, rgba("#1c1c1c"))
    fill(img, 11, 8, 14, 11, steel[3])
    fill(img, 12, 9, 13, 10, steel[4])
    return img


def mining_pipe_models() -> None:
    tex = {"side": rid("block/mining_pipe"), "end": rid("block/mining_pipe_end"), "particle": rid("block/mining_pipe")}
    side = {"texture": "#side", "uv": [6, 0, 10, 16]}
    end = {"texture": "#end", "uv": [6, 6, 10, 10]}
    write_json(ASSETS / "models" / "block" / "mining_pipe.json", {"parent": "minecraft:block/block", "textures": tex, "elements": [{
        "from": [6, 0, 6], "to": [10, 16, 10], "faces": {
            "north": side, "south": side, "east": side, "west": side,
            "up": {**end, "cullface": "up"}, "down": {**end, "cullface": "down"}}}]})
    tip_tex = {**tex, "tip": rid("block/mining_pipe_tip")}
    short = {"texture": "#side", "uv": [6, 0, 10, 11]}
    collar = {"texture": "#tip", "uv": [5, 0, 11, 2]}
    collar_end = {"texture": "#tip", "uv": [5, 8, 11, 14]}
    bit = {"texture": "#tip", "uv": [6, 2, 10, 5]}
    write_json(ASSETS / "models" / "block" / "mining_pipe_tip.json", {"parent": "minecraft:block/block", "textures": tip_tex, "elements": [
        {"from": [6, 5, 6], "to": [10, 16, 10], "faces": {
            "north": short, "south": short, "east": short, "west": short, "up": {**end, "cullface": "up"}}},
        {"from": [5, 3, 5], "to": [11, 5, 11], "faces": {
            "north": collar, "south": collar, "east": collar, "west": collar, "up": collar_end, "down": collar_end}},
        {"from": [6, 0, 6], "to": [10, 3, 10], "faces": {
            "north": bit, "south": bit, "east": bit, "west": bit,
            "down": {"texture": "#tip", "uv": [11, 8, 15, 12], "cullface": "down"}}}]})
    write_json(ASSETS / "blockstates" / "mining_pipe.json", {"variants": {
        "tip=false": {"model": rid("block/mining_pipe")}, "tip=true": {"model": rid("block/mining_pipe_tip")}}})
    write_json(ASSETS / "models" / "item" / "mining_pipe.json", {"parent": rid("block/mining_pipe")})
    write_json(ASSETS / "items" / "mining_pipe.json", {"model": {"type": "minecraft:model", "model": rid("item/mining_pipe")}})


CELL_STEEL = ["#f4f7f9", "#cfd6dc", "#a3acb4", "#737c84", "#4a5258"]
# Light falls from the left: the tone index for each of the cylinder's eight columns.
CELL_SHADE = [3, 1, 0, 1, 2, 2, 3, 4]
CELL_FLUIDS = {
    "water": ["#9cc4ff", "#5d97ef", "#2f6fd6", "#1d4a9c"],
    "lava": LAVA_HOT,
    "coolant": ["#d6fbff", "#8eeaf2", "#3fc6d0", "#21848c"],
    "electrolyzed": ["#f4f0ff", "#a99cff", "#6a5cf0", "#3b2fa6"],
    "hydrated_coal": ["#8fb8e0", "#2c3238", "#1a1e22", "#0e1114"],
    "bio": ["#c6e88a", "#86c24a", "#4f8a2a", "#2f5a1a"],
    "coalfuel": ["#d0a860", "#8a6430", "#4e3719", "#2a1d0c"],
    "biofuel": ["#fff3a6", "#ead24a", "#bb9a1a", "#76600e"],
    "hydration": ["#ffffff", "#cdeeff", "#8ccdf0", "#4f9cc8"],
}
PLANT = ["#c8ec7a", "#8fcf4a", "#5fa332", "#3d7423", "#244a16"]
FUEL_RED = ["#ff8a7a", "#e0402f", "#b02a1e", "#7a1a12", "#4a0e0a"]
SLATE = ["#7d8a96", "#4a5560", "#2e353d", "#1d2228", "#101418"]
ELECTRO_FRAMES = 6


def item_cell(fluid=None, t: int = 0) -> Image.Image:
    """A pneumatic tube carrier: domed steel ends with a clear band holding ``fluid``."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    steel = [rgba(c) for c in CELL_STEEL]
    pal = [rgba(c) for c in CELL_FLUIDS[fluid]] if fluid else None
    for x in range(5, 11):
        img.putpixel((x, 1), steel[1 if x < 8 else 2])
        img.putpixel((x, 14), steel[3 if x < 8 else 4])
    for i, x in enumerate(range(4, 12)):
        tone = CELL_SHADE[i]
        for y in (2, 3, 12, 13):
            img.putpixel((x, y), steel[tone])
        img.putpixel((x, 4), steel[min(4, tone + 1)])
        img.putpixel((x, 11), steel[min(4, tone + 1)])
        for y in range(5, 11):
            if pal is None:
                img.putpixel((x, y), (200, 228, 240, 60 + 22 * tone))
                continue
            col = pal[max(0, min(3, tone - 1))]
            if fluid == "lava":
                v = (x * 7 + (y + t) * 5) % 11
                col = pal[0] if v == 0 else pal[3] if v == 5 else col
            elif fluid == "electrolyzed":
                if (x, y) in ((7, 10 - t % ELECTRO_FRAMES), (9, 10 - (t + 3) % ELECTRO_FRAMES)):
                    col = pal[0]
                elif (x, y) == (8, 6) and t % 3 == 0:
                    col = (255, 255, 255, 255)
            elif (x, y) in ((6, 9), (8, 6)):
                col = pal[0]
            img.putpixel((x, y), col)
    for y in range(5, 11):
        img.putpixel((5, y), (255, 255, 255, 170 if pal else 200))
    img.putpixel((6, 2), steel[0])
    outline = rgba("#23272b")
    shape = [(x, y) for y in range(16) for x in range(16) if img.getpixel((x, y))[3] > 0]
    for x, y in shape:
        for nx, ny in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)):
            if 0 <= nx < 16 and 0 <= ny < 16 and img.getpixel((nx, ny))[3] == 0:
                img.putpixel((nx, ny), outline)
    return img


def outlined(img: Image.Image) -> Image.Image:
    """The cells' dark outline round everything drawn."""
    out = img.copy()
    edge = rgba("#23272b")
    for y in range(16):
        for x in range(16):
            if img.getpixel((x, y))[3] == 0:
                continue
            for nx, ny in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)):
                if 0 <= nx < 16 and 0 <= ny < 16 and img.getpixel((nx, ny))[3] == 0:
                    out.putpixel((nx, ny), edge)
    return out


def lit_tone(dx: float, dy: float, r: float, radius: float) -> float:
    """0 (lit) to 1 (shadow) for a ball lit from the top left."""
    v = 0.5 + (-dx - dy) / (radius * 2.6) + (1 - r / radius) * 0.3
    return 1 - max(0.0, min(1.0, v))


def plant_ball() -> Image.Image:
    """Leaves and grass balled up tight, with a leaf tip sticking out."""
    rng = random.Random("plant_ball")
    img = blank()
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 8.5
            r = math.hypot(dx, dy)
            if r < 5.7:
                tone = min(4, int(lit_tone(dx, dy, r, 5.7) * 4.99))
                if rng.random() < 0.22:
                    tone = max(0, min(4, tone + rng.choice((-1, 1))))
                img.putpixel((x, y), rgba(PLANT[tone]))
    for x, y, tone in ((9, 2, 2), (10, 1, 1), (10, 2, 1), (11, 1, 0), (8, 3, 3)):
        img.putpixel((x, y), rgba(PLANT[tone]))
    return outlined(img)


def compressed_plants() -> Image.Image:
    """A pressed puck of plant matter with the press's grooves."""
    rng = random.Random("compressed_plants")
    img = blank()
    for y in range(4, 13):
        for x in range(3, 13):
            if x in (3, 12) and y in (4, 12):
                continue
            tone = 1 if y == 4 or x == 3 else 3 if y == 12 or x == 12 else 2
            if y in (7, 10) and 3 < x < 12:
                tone = 4
            elif y in (8, 11) and 3 < x < 12:
                tone = 1
            elif rng.random() < 0.15:
                tone = max(0, tone - 1)
            img.putpixel((x, y), rgba(PLANT[tone]))
    return outlined(img)


def hydrated_coal_dust(rng: random.Random) -> Image.Image:
    img = item_dust(SLATE[1:], rng)
    for x, y in ((7, 8), (9, 10), (5, 12), (10, 12)):
        img.putpixel((x, y), rgba("#6fa8f2"))
    return img


def hydrated_coal() -> Image.Image:
    """A wet, pressed lump of coal with a blue sheen where the water catches the light."""
    rng = random.Random("hydrated_coal")
    img = blank()
    for y in range(16):
        for x in range(16):
            dx, dy = (x - 7.5) / 5.8, (y - 8.3) / 4.9
            wobble = 0.12 * math.sin(x * 1.7 + y * 0.9)
            if dx * dx + dy * dy + wobble < 1:
                tone = min(4, 1 + int(lit_tone(x - 7.5, y - 8.3, math.hypot(x - 7.5, y - 8.3), 5.8) * 3.99))
                if rng.random() < 0.15:
                    tone = min(4, tone + 1)
                img.putpixel((x, y), rgba(SLATE[tone]))
    for x, y in ((5, 6), (6, 5), (9, 7), (6, 10)):
        img.putpixel((x, y), rgba("#9cc4ff"))
    return outlined(img)


def fuel_can_item(filled: bool) -> Image.Image:
    """A jerrycan: bare steel when empty, red when filled."""
    img = blank()
    pal = [rgba(c) for c in (FUEL_RED if filled else CELL_STEEL)]
    steel = [rgba(c) for c in CELL_STEEL]
    shade = [3, 1, 0, 1, 1, 2, 2, 3, 3, 4]
    for i, x in enumerate(range(3, 13)):
        for y in range(5, 15):
            if x in (3, 12) and y in (5, 14):
                continue
            img.putpixel((x, y), pal[shade[i]])
    for i in range(6):
        for x, y in ((5 + i, 7 + i), (10 - i, 7 + i)):
            img.putpixel((x, y), pal[min(4, shade[x - 3] + 1)])
    fill(img, 3, 3, 7, 3, pal[2])
    img.putpixel((3, 4), pal[2])
    img.putpixel((7, 4), pal[3])
    fill(img, 9, 2, 11, 4, steel[2])
    fill(img, 9, 2, 11, 2, steel[1])
    img.putpixel((11, 4), steel[3])
    return outlined(img)


def tin_can_item(filled: bool) -> Image.Image:
    """An open tin, or a sealed one with a paper label."""
    img = blank()
    steel = [rgba(c) for c in CELL_STEEL]
    label = [rgba(c) for c in ("#fff6ea", "#f2e2c8", "#d6402f", "#a82a1e", "#741c14")]
    for i, x in enumerate(range(4, 12)):
        tone = CELL_SHADE[i]
        for y in range(5, 14):
            col = steel[tone]
            if y in (6, 12):
                col = steel[min(4, tone + 1)]
            if filled and 7 <= y <= 11:
                col = label[2 + min(2, max(0, tone - 1))] if y in (7, 11) else label[min(1, tone // 2)]
            img.putpixel((x, y), col)
    fill(img, 5, 4, 10, 4, steel[1])
    fill(img, 5, 14, 10, 14, steel[4])
    if filled:
        img.putpixel((9, 4), steel[3])
        fill(img, 6, 9, 9, 9, label[2])
    else:
        fill(img, 6, 4, 9, 4, rgba("#2b2f33"))
        fill(img, 5, 5, 10, 5, steel[0])
    return outlined(img)


def canner_front(base: Image.Image, active: bool, t: int = 0) -> Image.Image:
    """A nozzle over a tin on a belt. Running: the belt moves and the nozzle pours."""
    img = base.copy()
    steel = [rgba(c) for c in CELL_STEEL]
    fill(img, 3, 3, 12, 12, rgba("#1c1c1c"))
    frame(img, 2, 2, 13, 13, rgba("#3a3a3a"), rgba("#d0d0d0"))
    fill(img, 5, 3, 10, 3, steel[2])
    fill(img, 7, 4, 8, 5, steel[3])
    for x in range(3, 13):
        stripe = (x - (t if active else 0)) % 3 == 0
        img.putpixel((x, 11), rgba("#6e757d" if stripe else "#3a3f45"))
        img.putpixel((x, 12), rgba("#2b2f33"))
    for i, x in enumerate(range(6, 10)):
        tone = (2, 0, 1, 3)[i]
        for y in range(8, 11):
            img.putpixel((x, y), steel[tone])
        img.putpixel((x, 9), rgba(("#d6402f", "#ff8a7a", "#e0402f", "#a82a1e")[i]))
    if active:
        amber = rgba("#ffb52e" if t % 2 else "#e0902a")
        fill(img, 7, 6, 8, 6 + (t % 2), amber)
        img.putpixel((7 + t % 2, 8), rgba("#ffd36a"))
    return img


def canner_top(base: Image.Image) -> Image.Image:
    img = base.copy()
    fill(img, 5, 5, 10, 10, rgba("#2b2b2b"))
    frame(img, 4, 4, 11, 11, rgba("#1a1a1a"), rgba("#cfcfcf"))
    fill(img, 7, 7, 8, 8, rgba("#5f656a"))
    return img


# Columns of the miner's bit for each row below the chuck.
MINER_BIT = {6: (5, 10), 7: (5, 10), 8: (5, 10), 9: (6, 9), 10: (6, 9), 11: (7, 8), 12: (7, 8)}


def miner_front(base: Image.Image, active: bool, t: int = 0) -> Image.Image:
    """A window onto a spiral drill bit under its chuck. Running: the flutes turn and chips fly."""
    img = base.copy()
    steel = [rgba(c) for c in CELL_STEEL]
    fill(img, 3, 2, 12, 13, rgba("#1c1c1c"))
    frame(img, 2, 1, 13, 14, rgba("#3a3a3a"), rgba("#d0d0d0"))
    fill(img, 5, 2, 10, 4, steel[2])
    fill(img, 5, 2, 10, 2, steel[1])
    fill(img, 6, 5, 9, 5, steel[3])
    for y, (x0, x1) in MINER_BIT.items():
        for x in range(x0, x1 + 1):
            flute = (x + y + (t if active else 0)) % 3 == 0
            tone = 4 if flute else 1 if x < 7 else 2 if x < 9 else 3
            img.putpixel((x, y), steel[tone])
    img.putpixel((7, 12), steel[3])
    img.putpixel((8, 12), steel[4])
    if active:
        for i, (x, y) in enumerate(((4, 12), (11, 11), (5, 13), (10, 13))):
            if (i + t) % 2 == 0:
                img.putpixel((x, y), rgba("#8a7a66"))
    return img


def miner_bottom(base: Image.Image) -> Image.Image:
    """Where the pipe leaves: a ringed opening."""
    img = base.copy()
    steel = [rgba(c) for c in CELL_STEEL]
    fill(img, 4, 4, 11, 11, rgba("#1c1c1c"))
    frame(img, 3, 3, 12, 12, rgba("#3a3a3a"), rgba("#d0d0d0"))
    fill(img, 6, 6, 9, 9, steel[2])
    frame(img, 6, 6, 9, 9, steel[1], steel[3])
    fill(img, 7, 7, 8, 8, rgba("#1c1c1c"))
    return img


def magnetizer_side(base: Image.Image) -> Image.Image:
    """A copper coil wound on an iron core, seen through a window in the casing."""
    img = base.copy()
    cu = [rgba(c) for c in PALETTES["copper"]]
    fill(img, 3, 2, 12, 13, rgba("#1c1c1c"))
    frame(img, 2, 1, 13, 14, rgba("#3a3a3a"), rgba("#d0d0d0"))
    for y in range(2, 14):
        fill(img, 4, y, 11, y, cu[1] if y % 2 else cu[2])
        img.putpixel((4, y), cu[3])
        img.putpixel((11, y), cu[3])
        img.putpixel((6, y), cu[0])
    return img


def magnetizer_top(base: Image.Image) -> Image.Image:
    """The iron core's end, where the fence column meets the machine."""
    img = base.copy()
    iron = [rgba(c) for c in PALETTES["iron"]]
    fill(img, 5, 5, 10, 10, rgba("#1c1c1c"))
    frame(img, 4, 4, 11, 11, rgba("#3a3a3a"), rgba("#d0d0d0"))
    fill(img, 6, 6, 9, 9, iron[2])
    frame(img, 6, 6, 9, 9, iron[0], iron[3])
    fill(img, 7, 7, 8, 8, rgba("#c0392b"))
    return img


def iron_fence_texture() -> Image.Image:
    """Brushed refined iron for the fence's post and rails."""
    c = [shade(hex_rgb(p), -40) for p in PALETTES["iron"]]
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            col = c[2] if (x * 5 + y * 3) % 7 == 0 else c[1]
            if x in (6, 9):
                col = c[2] if x == 9 else c[0]
            img.putpixel((x, y), col + (255,))
    return img


def glow_front_model(front: str, side: str, top: str, bottom: str, box) -> dict:
    """A cube whose front has a full-bright plate over ``box`` (x0, y0, x1, y1 in model space)."""
    model = cube_model(front, side, top, bottom)
    model["parent"] = "minecraft:block/block"
    faces = {d: {"texture": f"#{d}", "cullface": d} for d in ("north", "south", "east", "west", "up", "down")}
    x0, y0, x1, y1 = box
    plate = {"from": [x0, y0, -0.02], "to": [x1, y1, 0], "shade": False,
             "faces": {"north": {"uv": [16 - x1, 16 - y1, 16 - x0, 16 - y0], "texture": "#north", "cullface": "north"}},
             "neoforge_data": {"block_light": 15, "sky_light": 15}}
    model["elements"] = [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": faces}, plate]
    return model


def solar_top() -> Image.Image:
    img = Image.new("RGBA", (16, 16), rgba("#1d2d5c"))
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                img.putpixel((x, y), rgba("#9aa3ad"))
            elif x in (5, 10) or y in (5, 10):
                img.putpixel((x, y), rgba("#c9d3da"))
            elif (x + y) % 5 == 0:
                img.putpixel((x, y), rgba("#2f4a8f"))
    return img


def solar_array_top(cells: int, trim: str) -> Image.Image:
    """Compact Solars top: more, smaller cells for each tier, framed in the tier colour."""
    lines = {round(i * 15 / cells) for i in range(1, cells)}
    img = Image.new("RGBA", (16, 16), rgba("#1d2d5c"))
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                img.putpixel((x, y), rgba(trim))
            elif x in lines or y in lines:
                img.putpixel((x, y), rgba("#c9d3da"))
            elif (x + y) % 4 == 0:
                img.putpixel((x, y), rgba("#2f4a8f"))
    return img


def solar_array_side(base: Image.Image, trim: str) -> Image.Image:
    img = base.copy()
    fill(img, 1, 2, 14, 3, rgba(trim))
    return img


def glass_shell() -> Image.Image:
    """See-through glass with bright edges where the 4 px cable faces sample it (pixels 6 to 9)."""
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if y == 6 or x == 6:
                col = (255, 255, 255, 150)
            elif y == 9 or x == 9:
                col = (170, 215, 228, 130)
            elif (x + y) % 5 == 0:
                col = (235, 250, 255, 110)
            else:
                col = (205, 238, 248, 75)
            img.putpixel((x, y), col)
    return img


def glass_fibre_idle() -> Image.Image:
    """The fibre with no energy in it: dark, like a discharged line."""
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), rgba("#3a4855" if (x + y) % 4 == 0 else "#26313a"))
    return img


def glass_fibre_lit(rng: random.Random, count: int = 6):
    """The live fibre: a white-hot core that flickers every tick."""
    frames = []
    for _ in range(count):
        img = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                v = rng.randint(-45, 10)
                img.putpixel((x, y), (min(255, 215 + v), min(255, 248 + v), 255, 255))
        frames.append(img)
    return frames


ARC_SCALE = 4
# The arcs' box inside the 4 px glass, in pixels, leaving a clear gap to the glass.
GLASS_ARC_BAND = (6.75, 9.25)


ARC_AXES = {"x": ("west", "east"), "y": ("down", "up"), "z": ("north", "south")}
ARC_DIRECTIONS = {d: (axis, i == 1) for axis, pair in ARC_AXES.items() for i, d in enumerate(pair)}
ARC_FACE_AXIS = {d: axis for d, (axis, _) in ARC_DIRECTIONS.items()}
ARC_LANES = 6
ARC_LANE_ROWS = round((GLASS_ARC_BAND[1] - GLASS_ARC_BAND[0]) * ARC_SCALE)
ARC_LANE_TOP = 2


def arc_lane_uv(lane: int):
    """The 16-unit span of ``lane`` across the arcs texture."""
    top = (ARC_LANE_TOP + lane * ARC_LANE_ROWS) / ARC_SCALE
    return top, top + ARC_LANE_ROWS / ARC_SCALE


def glass_arcs(rng: random.Random, count: int = 20):
    """Lightning along the fibre at 4x detail, new bolts every tick, in ARC_LANES separate lanes.

    Columns are the block's length. Each frame pins every bolt in every lane to one shared point at
    both block edges, so whichever lane the next block shows, its bolts join up with no seam.
    """
    size = 16 * ARC_SCALE
    hi = ARC_LANE_ROWS - 1
    spread = hi / 2

    def bolt(core, start, end, amp):
        """Midpoint displacement from start to end along x, clamped to the lane."""
        offs = {start[0]: start[1], end[0]: end[1]}

        def split(a, b, amp):
            if b - a < 2:
                return
            m = (a + b) // 2
            offs[m] = (offs[a] + offs[b]) / 2 + rng.uniform(-amp, amp)
            split(a, m, amp * 0.6)
            split(m, b, amp * 0.6)

        split(start[0], end[0], amp)
        xs = sorted(offs)
        for x0, x1 in zip(xs, xs[1:]):
            y0, y1 = (min(hi, max(0, offs[x])) for x in (x0, x1))
            for y in range(round(min(y0, y1)), round(max(y0, y1)) + 1):
                core.add((x0, y))
            core.add((x1, round(y1)))
        return [(x, min(hi, max(0, offs[x]))) for x in xs]

    frames = []
    for _ in range(count):
        pin = spread + rng.uniform(-spread * 0.6, spread * 0.6)
        hue = rng.random()
        glow_col = tuple(round(c1 + (c2 - c1) * hue) for c1, c2 in zip((90, 190, 255), (175, 120, 255)))
        flicker = rng.uniform(0.55, 1.0)
        img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        for lane in range(ARC_LANES):
            core = set()
            for _ in range(rng.choice([1, 1, 2, 2, 3])):
                path = bolt(core, (0, pin), (size - 1, pin), spread * 1.1)
                for _ in range(rng.randint(0, 3)):
                    x, y = rng.choice(path[2:-2] or path)
                    x = round(x)
                    length = rng.randint(4, 12)
                    if x + length < size - 4:
                        bolt(core, (x, y), (x + length, y + rng.uniform(-spread, spread)), spread * 0.8)
            glow = [[0.0] * size for _ in range(ARC_LANE_ROWS)]
            for x, y in core:
                for dy in range(-3, 4):
                    for dx in range(-3, 4):
                        gx, gy = x + dx, y + dy
                        if 0 <= gx < size and 0 <= gy < ARC_LANE_ROWS:
                            glow[gy][gx] += flicker * 0.45 / (1 + dx * dx + dy * dy)
            top = ARC_LANE_TOP + lane * ARC_LANE_ROWS
            for y in range(ARC_LANE_ROWS):
                for x in range(size):
                    if (x, y) in core:
                        img.putpixel((x, top + y), (255, 255, 255, 255))
                    elif glow[y][x] > 0.04:
                        img.putpixel((x, top + y), glow_col + (min(220, round(glow[y][x] * 255)),))
        frames.append(img)
    return frames


def cable_texture(material: str, insulation: int, rng: random.Random):
    """Returns the length texture and the end texture showing the conductor."""
    if insulation == 0:
        c = [rgba(p) for p in PALETTES[material]]
        img = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                img.putpixel((x, y), c[1] if (x + y) % 4 else c[2])
        return img, img
    c = [rgba(p) for p in PALETTES["rubber"]]
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), c[1] if rng.random() > 0.2 else c[2])
    for i in range(insulation):
        band = 2 + i * 4
        fill(img, band, 0, band, 15, c[0])
    end = img.copy()
    fill(end, 7, 7, 8, 8, rgba(PALETTES[material][1]))
    return img, end


SIGNAL_CABLES = {
    # stripe, lamp off, lamp on, lamp highlight
    "detector": ("#b02020", "#4a1414", "#ff3b3b", "#ffb4b4"),
    "splitter": ("#d4a017", "#1f3d1f", "#45d045", "#c8ffc8"),
}


def signal_cable_texture(material: str, on: bool):
    """Thick rubber with a coloured stripe near each end and a status lamp in the middle."""
    stripe, off_col, on_col, glint = SIGNAL_CABLES[material]
    c = [rgba(p) for p in PALETTES["rubber"]]
    rng = random.Random(material)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), c[1] if rng.random() > 0.2 else c[2])
    fill(img, 1, 0, 2, 15, rgba(stripe))
    fill(img, 13, 0, 14, 15, rgba(stripe))
    frame(img, 5, 5, 10, 10, c[3], c[0])
    fill(img, 6, 6, 9, 9, rgba(on_col if on else off_col))
    if on:
        img.putpixel((6, 6), rgba(glint))
    end = img.copy()
    fill(end, 6, 6, 9, 9, c[2])
    fill(end, 7, 7, 8, 8, rgba(PALETTES["iron"][1]))
    return img, end


# ------------------------------------------------ item art

def item_plate(pal) -> Image.Image:
    c = [rgba(p) for p in pal]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    fill(img, 2, 3, 13, 12, c[1])
    frame(img, 2, 3, 13, 12, c[0], c[3])
    fill(img, 4, 5, 6, 5, c[0])
    return img


def item_circuit(board: str, chip: str) -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    fill(img, 1, 3, 14, 12, rgba(board))
    frame(img, 1, 3, 14, 12, shade(hex_rgb(board), 40) + (255,), shade(hex_rgb(board), -50) + (255,))
    fill(img, 6, 6, 9, 9, rgba(chip))
    for x in (3, 4, 11, 12):
        fill(img, x, 5, x, 10, rgba("#d4a017"))
    return img


def item_blob(pal, rng: random.Random) -> Image.Image:
    c = [rgba(p) for p in pal]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2) / 30 + ((y - 8.5) ** 2) / 22
            if d < 1:
                img.putpixel((x, y), c[0] if d < 0.2 and x < 8 else c[1] if d < 0.6 else c[2])
    return img


def item_dust(pal, rng: random.Random) -> Image.Image:
    c = [rgba(p) for p in pal]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(6, 14):
        half = (y - 5) + 1
        for x in range(8 - half, 8 + half):
            if 0 <= x < 16 and rng.random() < 0.9:
                img.putpixel((x, y), c[rng.randint(0, 3)])
    return img


def item_battery(body: str, light: str, small: bool = False) -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    x0, x1, y0 = (5, 10, 5) if small else (4, 11, 3)
    fill(img, x0, y0, x1, 14, rgba(body))
    frame(img, x0, y0, x1, 14, shade(hex_rgb(body), 50) + (255,), shade(hex_rgb(body), -60) + (255,))
    fill(img, 7, y0 - 2, 8, y0 - 1, rgba("#c9d3da"))
    fill(img, x0 + 2, y0 + 3, x1 - 2, y0 + 4, rgba(light))
    return img


def item_crystal(pal) -> Image.Image:
    c = [rgba(p) for p in pal]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(2, 15):
        half = 6 - abs(y - 8)
        for x in range(8 - half, 8 + half):
            img.putpixel((x, y), c[0] if x < 7 and y < 8 else c[1] if x < 9 else c[2])
    return img


def item_tool(kind: str) -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    metal = rgba("#d0d0d0")
    if kind == "cutter":
        for i in range(6):
            img.putpixel((3 + i, 3 + i), metal)
            img.putpixel((12 - i, 3 + i), metal)
        fill(img, 2, 10, 5, 13, rgba("#d6402f"))
        fill(img, 10, 10, 13, 13, rgba("#d6402f"))
    else:
        bronze = rgba(PALETTES["bronze"][1])
        for i in range(10):
            img.putpixel((3 + i, 12 - i), bronze)
            img.putpixel((4 + i, 12 - i), bronze)
        fill(img, 11, 1, 14, 4, bronze)
        fill(img, 12, 2, 13, 2, (0, 0, 0, 0))
        fill(img, 1, 12, 4, 14, bronze)
    return img


STEEL = ["#eef1f3", "#c4cad0", "#8f979e", "#5a6168"]
GRIP = ["#4a4f55", "#2b2e32"]
LED = "#3ad65b"


def diag_tool(paint) -> Image.Image:
    """A tool lying from the bottom left up to the top right. paint(u, v) returns a colour or
    None: u runs 0 to 15 from the handle end, v across it, negative on the lit upper side."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            col = paint((x - y + 15) / 2, (x + y - 15) / 2)
            if col is not None:
                img.putpixel((x, y), rgba(col))
    return outlined(img)


def lit(v: float, pal, wide: float) -> str:
    """The light, middle or dark tone of pal across a part |v| <= wide."""
    return pal[0] if v < -wide / 2 else pal[2] if v > wide / 2 else pal[1]


def drill_item(diamond: bool) -> Image.Image:
    casing = ["#f2c94c", "#d9a521", "#a87b12"]
    bit = ["#e2fcff", "#5fd3e6"] if diamond else [STEEL[0], STEEL[2]]

    def paint(u, v):
        a = abs(v)
        if 1.5 <= u < 5 and a <= 0.5:
            return GRIP[0] if int(u * 2) % 2 == 0 else GRIP[1]
        if 4 <= u < 5.5 and 1 <= v <= 1.5:
            return "#c0392b"
        if 5 <= u < 10 and a <= 1.5:
            if 6 <= u < 8.5 and v == 0 and int(u * 2) % 2 == 0:
                return "#5a4208"
            return lit(v, casing, 1.5)
        if 10 <= u < 11 and a <= 1:
            return STEEL[3]
        if 11 <= u <= 14.5 and a <= (14.5 - u) / 3.5 + 0.01:
            return bit[0] if (u + v) % 2 < 1 else bit[1]
        return None
    return diag_tool(paint)


def mining_laser_item() -> Image.Image:
    """A grey laser rifle: grip under the stock, an energy crystal window and a red emitter."""
    casing = ["#a3acb4", "#737c84", "#4a5258"]

    def paint(u, v):
        a = abs(v)
        if 3.5 <= u < 5.5 and 1.5 <= v <= 3.5:
            return GRIP[0] if u < 4.5 else GRIP[1]
        if 1.5 <= u < 10 and a <= 1.5:
            if 4.5 <= u < 8 and v == -0.5:
                return "#c9f6ff" if u < 5.5 else "#36c6e0"
            if 4.5 <= u < 8 and v == 0:
                return "#1e7f91"
            return lit(v, casing, 1.5)
        if 10 <= u < 12 and a <= 0.5:
            return STEEL[1] if v < 0 else STEEL[2]
        if 12 <= u <= 13.5 and a <= 1:
            return "#ff8a7a" if u >= 13 and a <= 0.5 else "#d6402f" if v <= 0 else "#a82a1e"
        return None
    return diag_tool(paint)


def chainsaw_item() -> Image.Image:
    body = ["#f07a3c", "#d9531e", "#a33a12"]

    def paint(u, v):
        a = abs(v)
        if 2 <= u < 5 and -3 <= v <= -2.5:
            return GRIP[1]
        if 2 <= u < 2.5 and -2.5 < v < -2 or 4.5 <= u < 5 and -2.5 < v < -2:
            return GRIP[1]
        if 1.5 <= u < 6 and a <= 2:
            if u >= 5 and v == 0:
                return STEEL[3]
            return lit(v, body, 2)
        if 6 <= u <= 14 and a <= 0.5 and not (u > 13.5 and a > 0):
            return STEEL[1] if v <= 0 else STEEL[2]
        if 6 <= u <= 13.5 and a == 1:
            return STEEL[3] if int(u) % 2 == 0 else GRIP[1]
        return None
    return diag_tool(paint)


def electric_hoe_item() -> Image.Image:
    def paint(u, v):
        x, y = u + v, 15 - u + v
        if 7 <= x <= 13 and 2 <= y <= 3:
            return STEEL[0] if y == 2 else STEEL[2]
        if 1.5 <= u < 4.5 and -0.5 <= v <= 0:
            return GRIP[0] if v < 0 else GRIP[1]
        if 5 <= u < 8 and abs(v) <= 1:
            return LED if (u, v) == (7, -1) else "#4a5158" if v <= 0 else "#33393f"
        if 4.5 <= u < 12.5 and -0.5 <= v <= 0:
            return STEEL[1] if v < 0 else STEEL[2]
        return None
    return diag_tool(paint)


def electric_treetap_item() -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    c = [rgba(p) for p in STEEL]
    fill(img, 2, 5, 9, 9, c[1])
    frame(img, 2, 5, 9, 9, c[0], c[3])
    fill(img, 10, 6, 14, 8, c[2])
    fill(img, 13, 9, 14, 10, c[3])
    fill(img, 4, 10, 5, 13, rgba(GRIP[1]))
    fill(img, 3, 6, 5, 8, rgba("#4a5158"))
    img.putpixel((4, 7), rgba(LED))
    return img


def electric_wrench_item() -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    metal, head = rgba(STEEL[1]), rgba(STEEL[2])
    for i in range(10):
        img.putpixel((3 + i, 12 - i), metal)
        img.putpixel((4 + i, 12 - i), head)
    fill(img, 11, 1, 14, 4, metal)
    fill(img, 12, 2, 13, 2, (0, 0, 0, 0))
    fill(img, 1, 12, 4, 14, rgba(GRIP[1]))
    fill(img, 5, 7, 8, 10, rgba("#4a5158"))
    frame(img, 5, 7, 8, 10, rgba("#6b747c"), rgba("#2b2e32"))
    img.putpixel((6, 8), rgba(LED))
    return img


def meter_item() -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    fill(img, 4, 1, 11, 11, rgba("#d9a521"))
    frame(img, 4, 1, 11, 11, rgba("#f2c94c"), rgba("#a87b12"))
    fill(img, 5, 2, 10, 5, rgba("#16301c"))
    for x, y in ((6, 3), (6, 4), (8, 3), (9, 3), (9, 4), (8, 4)):
        img.putpixel((x, y), rgba(LED))
    fill(img, 7, 7, 8, 8, rgba(STEEL[2]))
    img.putpixel((7, 7), rgba(STEEL[0]))
    fill(img, 5, 12, 5, 13, rgba("#d6402f"))
    fill(img, 10, 12, 10, 13, rgba("#202326"))
    img.putpixel((5, 14), rgba(STEEL[1]))
    img.putpixel((10, 14), rgba(STEEL[1]))
    return img


def scanner_item(advanced: bool) -> Image.Image:
    """A handheld radar: OD in steel with a green screen, OV in blue with a gold antenna and blue screen."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    body = ["#5b7fe8", "#3b5bdb", "#26388f"] if advanced else ["#c4cad0", "#8f979e", "#5a6168"]
    screen = ["#0e1a3a", "#2f6fd6", "#9cc4ff"] if advanced else ["#0f2a16", "#2f8a45", LED]
    tip = "#f2c94c" if advanced else "#d6402f"
    fill(img, 11, 1, 11, 4, rgba("#d9a521" if advanced else STEEL[2]))
    img.putpixel((11, 0), rgba(tip))
    fill(img, 3, 4, 12, 14, rgba(body[1]))
    frame(img, 3, 4, 12, 14, rgba(body[0]), rgba(body[2]))
    fill(img, 4, 5, 11, 10, rgba(screen[0]))
    for x in range(4, 12):
        for y in range(5, 11):
            d = math.hypot(x - 7.5, y - 7.5)
            if 2.0 <= d < 2.9:
                img.putpixel((x, y), rgba(screen[1]))
    img.putpixel((7, 7), rgba(screen[1]))
    img.putpixel((8, 8), rgba(screen[1]))
    for x, y in ((9, 6), (5, 9)) if advanced else ((9, 6),):
        img.putpixel((x, y), rgba(screen[2]))
    for x in (5, 7, 9):
        img.putpixel((x, 12), rgba(GRIP[1]))
    img.putpixel((10, 12), rgba(tip))
    return img


# ------------------------------------------------ GUI art

GUI_BG, GUI_LIGHT, GUI_DARK, GUI_EDGE = (198, 198, 198, 255), (255, 255, 255, 255), (85, 85, 85, 255), (0, 0, 0, 255)


def gui_panel(w: int, h: int) -> Image.Image:
    img = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    fill(img, 1, 1, w - 2, h - 2, GUI_BG)
    fill(img, 2, 0, w - 3, 0, GUI_EDGE)
    fill(img, 2, h - 1, w - 3, h - 1, GUI_EDGE)
    fill(img, 0, 2, 0, h - 3, GUI_EDGE)
    fill(img, w - 1, 2, w - 1, h - 3, GUI_EDGE)
    fill(img, 1, 1, w - 4, 2, GUI_LIGHT)
    fill(img, 1, 1, 2, h - 4, GUI_LIGHT)
    fill(img, 3, h - 3, w - 2, h - 2, GUI_DARK)
    fill(img, w - 3, 3, w - 2, h - 2, GUI_DARK)
    return img


def gui_slot(img: Image.Image, x: int, y: int) -> None:
    fill(img, x, y, x + 17, y + 17, (139, 139, 139, 255))
    frame(img, x, y, x + 17, y + 17, (55, 55, 55, 255), GUI_LIGHT)


def gui_inventory(img: Image.Image, top: int) -> None:
    for row in range(3):
        for col in range(9):
            gui_slot(img, 7 + col * 18, top - 1 + row * 18)
    for col in range(9):
        gui_slot(img, 7 + col * 18, top + 57)


def gui_bar_empty(img: Image.Image, x: int, y: int) -> None:
    fill(img, x - 1, y - 1, x + 24, y + 9, (55, 55, 55, 255))
    fill(img, x, y, x + 23, y + 8, (20, 20, 24, 255))


def gui_bar_full(img: Image.Image, x: int, y: int) -> None:
    for i in range(24):
        col = (40 + i * 4, 120 + i * 5, 230, 255)
        fill(img, x + i, y, x + i, y + 8, col)
    fill(img, x, y, x + 23, y, (200, 240, 255, 255))


def gui_button(img: Image.Image, x: int, y: int, w: int, h: int) -> None:
    fill(img, x, y, x + w - 1, y + h - 1, GUI_EDGE)
    fill(img, x + 1, y + 1, x + w - 2, y + h - 2, (111, 111, 111, 255))
    frame(img, x + 1, y + 1, x + w - 2, y + h - 2, (170, 170, 170, 255), (60, 60, 60, 255))


def gui_flame(img: Image.Image, x: int, y: int, lit: bool) -> None:
    for yy in range(14):
        half = min(6, yy // 2 + 1) if yy < 12 else 6 - (yy - 11)
        for xx in range(7 - half, 7 + half):
            if lit:
                col = (255, 220, 80, 255) if abs(xx - 7) < half - 2 else (255, 120, 20, 255)
            else:
                col = (139, 139, 139, 255) if abs(xx - 7) < half - 1 else (100, 100, 100, 255)
            img.putpixel((x + xx, y + yy), col)


def gui_sun(img: Image.Image, x: int, y: int, lit: bool) -> None:
    core, ray = ((255, 225, 60, 255), (255, 170, 30, 255)) if lit else ((150, 150, 150, 255), (120, 120, 120, 255))
    for yy in range(14):
        for xx in range(14):
            d = ((xx - 6.5) ** 2 + (yy - 6.5) ** 2) ** 0.5
            if d < 3.6:
                img.putpixel((x + xx, y + yy), core)
            elif d < 6.8 and (xx in (6, 7) or yy in (6, 7) or abs(xx - yy) < 1 or abs(xx + yy - 13) < 1):
                img.putpixel((x + xx, y + yy), ray)


GAUGE_IDLE = ((139, 139, 139, 255), (100, 100, 100, 255))


def gui_drop(img: Image.Image, x: int, y: int, body, light) -> None:
    for yy in range(14):
        for xx in range(14):
            dx = xx - 6.5
            if math.hypot(dx, yy - 8.5) <= 5.3 or (yy < 8.5 and abs(dx) <= yy * 0.62):
                img.putpixel((x + xx, y + yy), light if dx < -1.5 and 6 <= yy <= 10 else body)


def gui_rotor(img: Image.Image, x: int, y: int, body, light) -> None:
    for yy in range(14):
        for xx in range(14):
            dx, dy = xx - 6.5, yy - 6.5
            r = math.hypot(dx, dy)
            rel = (math.atan2(dy, dx) - r * 0.15) % (math.pi / 2)
            if r < 1.8 or (r < 7.0 and rel < 0.6):
                img.putpixel((x + xx, y + yy), light if r < 1.8 or rel < 0.3 else body)


def gui_mode_icon(img: Image.Image, x: int, y: int, mode: int) -> None:
    red, dark = (200, 30, 30, 255), (60, 60, 60, 255)
    if mode == 0:
        fill(img, x + 5, y + 5, x + 10, y + 10, (120, 120, 120, 255))
        return
    if mode in (5, 6):
        for yy in range(16):
            for xx in range(16):
                if ((xx - 7.5) ** 2 + (yy - 7.5) ** 2) ** 0.5 < 6.5:
                    img.putpixel((x + xx, y + yy), red)
        fill(img, x + 4, y + 7, x + 11, y + 8, GUI_LIGHT)
        if mode == 6:
            fill(img, x + 12, y + 1, x + 15, y + 4, (60, 200, 255, 255))
        return
    level = {1: 10, 2: 6, 3: 3, 4: 0}[mode]
    fill(img, x + 4, y + 2, x + 11, y + 14, dark)
    fill(img, x + 6, y + 0, x + 9, y + 1, dark)
    if level:
        fill(img, x + 5, y + 14 - level, x + 10, y + 13, red)


def gui_wrench(img: Image.Image, x: int, y: int) -> None:
    tool = item_tool("wrench")
    img.alpha_composite(tool, (x, y))


def gui_textures() -> None:
    out = ASSETS / "textures" / "gui"
    storage = gui_panel(176, 196)
    for x, y in [(56, 17), (56, 53)] + [(8 + c * 18, 84) for c in range(4)]:
        gui_slot(storage, x - 1, y - 1)
    gui_inventory(storage, 114)
    gui_bar_empty(storage, 79, 38)
    gui_button(storage, 176, 0, 20, 20)
    gui_bar_full(storage, 176, 20)
    for mode in range(7):
        gui_mode_icon(storage, 16 * mode, 200, mode)
    save_png(storage, out / "storage.png")

    transformer = gui_panel(176, 219)
    gui_inventory(transformer, 137)
    gui_button(transformer, 0, 219, 144, 20)
    gui_wrench(transformer, 176, 0)
    save_png(transformer, out / "transformer.png")

    generator = gui_panel(176, 166)
    gui_slot(generator, 56, 16)
    gui_slot(generator, 56, 52)
    gui_inventory(generator, 84)
    gui_flame(generator, 57, 36, False)
    gui_flame(generator, 176, 0, True)
    gui_bar_empty(generator, 100, 39)
    gui_bar_full(generator, 176, 20)
    save_png(generator, out / "generator.png")

    solar = gui_panel(176, 166)
    gui_slot(solar, 80, 26)
    gui_inventory(solar, 84)
    gui_sun(solar, 81, 45, False)
    gui_sun(solar, 176, 0, True)
    save_png(solar, out / "solar.png")

    geo = gui_panel(176, 166)
    gui_slot(geo, 65, 16)
    gui_slot(geo, 65, 52)
    gui_inventory(geo, 84)
    gui_drop(geo, 66, 36, *GAUGE_IDLE)
    gui_drop(geo, 176, 0, rgba(LAVA_HOT[2]), rgba(LAVA_HOT[0]))
    gui_bar_empty(geo, 89, 39)
    gui_bar_full(geo, 176, 20)
    save_png(geo, out / "geothermal.png")

    water = gui_panel(176, 166)
    gui_slot(water, 79, 16)
    gui_slot(water, 79, 52)
    gui_inventory(water, 84)
    gui_drop(water, 80, 36, *GAUGE_IDLE)
    gui_drop(water, 176, 0, rgba("#2f6fd6"), rgba("#9cc4ff"))
    save_png(water, out / "water_mill.png")

    wind = gui_panel(176, 166)
    gui_slot(wind, 79, 25)
    gui_inventory(wind, 84)
    gui_rotor(wind, 80, 45, *GAUGE_IDLE)
    gui_rotor(wind, 176, 0, rgba("#7fd0ff"), rgba("#e6f6ff"))
    gui_rotor(wind, 176, 14, rgba("#e0401c"), rgba("#ffb52e"))
    save_png(wind, out / "wind_mill.png")

    pump = gui_panel(176, 166)
    gui_slot(pump, 61, 16)
    gui_slot(pump, 61, 52)
    gui_inventory(pump, 84)
    gui_bolt(pump, 62, 36, False)
    gui_bolt(pump, 176, 0, True)
    fill(pump, 98, 19, 111, 23, rgba("#8f969c"))
    frame(pump, 98, 19, 111, 23, rgba("#c9d3da"), rgba("#4a5258"))
    fill(pump, 99, 25, 110, 65, (55, 55, 55, 255))
    frame(pump, 98, 24, 111, 66, (55, 55, 55, 255), GUI_LIGHT)
    water = [rgba(c) for c in CELL_FLUIDS["water"]]
    for yy in range(41):
        for xx in range(12):
            col = water[0] if xx in (1, 2) else water[3] if xx == 11 else water[1] if (yy // 3) % 3 == 0 else water[2]
            pump.putpixel((176 + xx, 14 + yy), col)
    save_png(pump, out / "pump.png")

    electro = gui_panel(176, 166)
    gui_slot(electro, 52, 34)
    gui_slot(electro, 111, 34)
    gui_inventory(electro, 84)
    gui_charge_track(electro, 79, 34, None, False)
    gui_charge_track(electro, 176, 0, CELL_FLUIDS["electrolyzed"], False)
    gui_charge_track(electro, 176, 16, ["#fff3a0", "#ffd35a", "#e0a020", "#9a6a10"], True)
    save_png(electro, out / "electrolyzer.png")

    canner = gui_panel(176, 166)
    for sx, sy in ((69, 17), (30, 45), (119, 35), (69, 53)):
        gui_slot(canner, sx - 1, sy - 1)
    gui_inventory(canner, 84)
    gui_bolt(canner, 31, 27, False)
    gui_bolt(canner, 176, 0, True)
    gui_canner_arrow(canner, 74, 36, False)
    gui_canner_arrow(canner, 176, 14, True)
    save_png(canner, out / "canner.png")

    miner = gui_panel(176, 166)
    for sx, sy in ((81, 59), (117, 22), (81, 22), (45, 22)):
        gui_slot(miner, sx - 1, sy - 1)
    gui_inventory(miner, 84)
    gui_bolt(miner, 81, 41, False)
    gui_bolt(miner, 176, 0, True)
    save_png(miner, out / "miner.png")


def gui_canner_arrow(img: Image.Image, x: int, y: int, full: bool) -> None:
    """The canner's 34x13 progress arrow."""
    on = (255, 255, 255, 255) if full else (139, 139, 139, 255)
    fill(img, x, y + 4, x + 25, y + 8, on)
    for i in range(7):
        fill(img, x + 26 + i, y + i, x + 26 + i, y + 12 - i, on)


def gui_charge_track(img: Image.Image, x: int, y: int, pal, left: bool) -> None:
    """A 24x16 charge bar with chevrons showing which way the energy is flowing."""
    if pal is None:
        fill(img, x, y + 4, x + 23, y + 11, (55, 55, 55, 255))
        frame(img, x, y + 4, x + 23, y + 11, (55, 55, 55, 255), GUI_LIGHT)
        return
    c = [rgba(p) for p in pal]
    fill(img, x + 1, y + 5, x + 22, y + 10, c[2])
    fill(img, x + 1, y + 5, x + 22, y + 5, c[1])
    fill(img, x + 1, y + 10, x + 22, y + 10, c[3])
    for start in range(3, 22, 6):
        for i in range(3):
            px = x + start + (2 - i if left else i)
            img.putpixel((px, y + 6 + i), c[0])
            img.putpixel((px, y + 9 - i), c[0])


# ------------------------------------------------ models and data

def facing_variants(model: str, horizontal: bool, active_model: str):
    rot = {"north": {}, "east": {"y": 90}, "south": {"y": 180}, "west": {"y": 270}, "up": {"x": 270}, "down": {"x": 90}}
    variants = {}
    for facing, r in rot.items():
        # Horizontal blocks never face up or down, but the states still exist.
        if horizontal and facing in ("up", "down"):
            r = {}
        for active in ("false", "true"):
            m = active_model if active == "true" else model
            variants[f"active={active},facing={facing}"] = {"model": rid(f"block/{m}"), **r}
    return {"variants": variants}


def cube_model(north: str, side: str, top: str, bottom: str):
    return {"parent": "minecraft:block/cube", "textures": {
        "particle": rid(f"block/{side}"), "north": rid(f"block/{north}"), "south": rid(f"block/{side}"),
        "east": rid(f"block/{side}"), "west": rid(f"block/{side}"), "up": rid(f"block/{top}"), "down": rid(f"block/{bottom}")}}


def cable_models(name: str, thickness: float, active: bool = False) -> None:
    """With ``active``, the blockstate swaps to the ``{name}_on`` textures while active is true."""
    lo = round((0.5 - thickness / 2) * 16, 4)
    hi = round((0.5 + thickness / 2) * 16, 4)
    tex = {"cable": rid(f"block/{name}"), "end": rid(f"block/{name}_end"), "particle": rid(f"block/{name}")}

    def face(uv, texture="#cable"):
        return {"texture": texture, "uv": uv}

    square = [lo, lo, hi, hi]
    states = [("", None)] if not active else [("", "false"), ("_on", "true")]
    for suffix, _ in states:
        t = {"cable": rid(f"block/{name}{suffix}"), "end": rid(f"block/{name}{suffix}_end"), "particle": rid(f"block/{name}{suffix}")}
        for model, texture in ((f"{name}{suffix}_core_face", "#cable"), (f"{name}{suffix}_core_end", "#end")):
            write_json(ASSETS / "models" / "block" / f"{model}.json", {"textures": t, "elements": [{
                "from": [lo, lo, lo], "to": [hi, hi, hi], "faces": {"north": face(square, texture)}}]})
        write_json(ASSETS / "models" / "block" / f"{name}{suffix}_side.json", {"textures": t, "elements": [{
            "from": [lo, lo, 0], "to": [hi, hi, lo],
            "faces": {"north": face(square, "#end"), "east": face([0, lo, lo, hi]), "west": face([0, lo, lo, hi]),
                      "up": face([lo, 0, hi, lo]), "down": face([lo, 0, hi, lo])}}]})
    write_json(ASSETS / "models" / "item" / f"{name}.json", {
        "parent": "minecraft:block/block", "textures": tex, "elements": [{
            "from": [0, lo, lo], "to": [16, hi, hi],
            "faces": {"north": face([0, lo, 16, hi]), "south": face([0, lo, 16, hi]), "up": face([0, lo, 16, hi]),
                      "down": face([0, lo, 16, hi]), "east": face(square, "#end"), "west": face(square, "#end")}}]})
    write_json(ASSETS / "items" / f"{name}.json", {"model": {"type": "minecraft:model", "model": rid(f"item/{name}")}})
    # The conductor only shows at the open end of a run, where nothing joins from the four sides around a face.
    axis = {"north": 0, "south": 0, "east": 1, "west": 1, "up": 2, "down": 2}
    parts = []
    for suffix, state in states:
        extra = {} if state is None else {"active": state}
        for direction, r in CABLE_ROTATIONS:
            across = [d for d in axis if axis[d] != axis[direction]]
            parts.append({"when": {direction: "false", **{d: "false" for d in across}, **extra},
                          "apply": {"model": rid(f"block/{name}{suffix}_core_end"), **r}})
            parts.append({"when": {"OR": [{direction: "false", d: "true", **extra} for d in across]},
                          "apply": {"model": rid(f"block/{name}{suffix}_core_face"), **r}})
            parts.append({"when": {direction: "true", **extra}, "apply": {"model": rid(f"block/{name}{suffix}_side"), **r}})
    write_json(ASSETS / "blockstates" / f"{name}.json", {"multipart": parts})


CABLE_ROTATIONS = [("north", {}), ("east", {"y": 90}), ("south", {"y": 180}), ("west", {"y": 270}),
                   ("up", {"x": 270}), ("down", {"x": 90})]


def glass_fibre_models(name: str, thickness: float) -> None:
    """A glass shell around a fibre: dark while idle, a live core with arcs while it carries energy.

    The build keeps neoforge_data (full brightness) for NeoForge, renames it for Forge and drops it for Fabric.
    """
    lo = round((0.5 - thickness / 2) * 16, 4)
    hi = round((0.5 + thickness / 2) * 16, 4)
    alo, ahi = GLASS_ARC_BAND
    flo, fhi = lo + 1.5, hi - 1.5
    tex = {"glass": rid(f"block/{name}"), "fibre": rid(f"block/{name}_fibre"), "lit": rid(f"block/{name}_fibre_lit"),
           "arcs": rid(f"block/{name}_arcs"), "arcs_v": rid(f"block/{name}_arcs_v"), "particle": rid(f"block/{name}")}
    glow = {"shade": False, "neoforge_data": {"block_light": 15, "sky_light": 15}}

    def model(path: str, elements) -> None:
        write_json(ASSETS / "models" / f"{path}.json", {"render_type": "minecraft:translucent", "textures": tex, "elements": elements})

    def end_face(a, b, texture, lit):
        """The face of the middle cube looking north."""
        return {"from": [a, a, a], "to": [b, b, b], **(glow if lit else {}),
                "faces": {"north": {"texture": texture, "uv": [a, a, b, b]}}}

    def arm(a, b, texture, lit):
        """From the block edge to the middle cube, open at both ends so runs show no seams."""
        along, across = [0, a, a, b], [a, 0, b, a]
        return {"from": [a, a, 0], "to": [b, b, a], **(glow if lit else {}), "faces": {
            "east": {"texture": texture, "uv": along}, "west": {"texture": texture, "uv": along},
            "up": {"texture": texture, "uv": across}, "down": {"texture": texture, "uv": across}}}

    def rod(a, b, texture, lit):
        length = [0, a, 16, b]
        return {"from": [0, a, a], "to": [16, b, b], **(glow if lit else {}), "faces": {
            "north": {"texture": texture, "uv": length}, "south": {"texture": texture, "uv": length},
            "up": {"texture": texture, "uv": length}, "down": {"texture": texture, "uv": length},
            "east": {"texture": texture, "uv": [a, a, b, b]}, "west": {"texture": texture, "uv": [a, a, b, b]}}}

    model(f"block/{name}_core_face", [end_face(lo, hi, "#glass", False)])
    model(f"block/{name}_side", [arm(lo, hi, "#glass", False)])
    model(f"block/{name}_fibre_face", [end_face(flo, fhi, "#fibre", False)])
    model(f"block/{name}_fibre_side", [arm(flo, fhi, "#fibre", False)])
    model(f"block/{name}_charged_face", [end_face(flo, fhi, "#lit", True)])
    model(f"block/{name}_charged_side", [arm(flo, fhi, "#lit", True)])

    def arc_face(face, axis, a0, a1, lane):
        """UVs put texture column = world position along the cable, so the pinned edge columns sit on
        the block boundary whichever way the face is turned."""
        v0, v1 = arc_lane_uv(lane)
        lead = a1 if face in ("north", "east") else a0
        trail = a0 if lead == a1 else a1
        if axis == "y" or (axis == "z" and face in ("up", "down")):
            if face == "up":
                return {"texture": "#arcs_v", "uv": [v0, a0, v1, a1]}
            return {"texture": "#arcs_v", "uv": [v0, a1, v1, a0]}
        return {"texture": "#arcs", "uv": [lead, v0, trail, v1]}

    def arc_piece(axis, a0, a1, variant):
        """Split where the glass is split, so each arc face sorts behind the glass face over it and
        that glass never writes depth in front of arcs drawn after it."""
        cuts = [a0] + [c for c in (lo, hi) if a0 < c < a1] + [a1]
        elements = []
        for s0, s1 in zip(cuts, cuts[1:]):
            box = {"x": ([s0, alo, alo], [s1, ahi, ahi]), "y": ([alo, s0, alo], [ahi, s1, ahi]), "z": ([alo, alo, s0], [ahi, ahi, s1])}[axis]
            faces = {f: arc_face(f, axis, s0, s1, (variant + i) % ARC_LANES)
                     for i, f in enumerate(("north", "east", "south", "west", "up", "down")) if ARC_FACE_AXIS[f] != axis}
            elements.append({"from": box[0], "to": box[1], **glow, "faces": faces})
        return elements

    def arc_cap(direction, variant):
        v0, v1 = arc_lane_uv(variant)
        return {"from": [alo] * 3, "to": [ahi] * 3, **glow, "faces": {direction: {"texture": "#arcs", "uv": [alo, v0, ahi, v1]}}}

    def variants(piece):
        return [{"model": rid(f"block/{name}_arcs_{piece}_{k}")} for k in range(ARC_LANES)]

    for k in range(ARC_LANES):
        for axis in ARC_AXES:
            model(f"block/{name}_arcs_through_{axis}_{k}", arc_piece(axis, 0, 16, k))
        for direction, (axis, positive) in ARC_DIRECTIONS.items():
            model(f"block/{name}_arcs_arm_{direction}_{k}", arc_piece(axis, ahi, 16, k) if positive else arc_piece(axis, 0, alo, k))
            model(f"block/{name}_arcs_cap_{direction}_{k}", [arc_cap(direction, k)])

    write_json(ASSETS / "models" / "item" / f"{name}.json", {
        "parent": "minecraft:block/block", "render_type": "minecraft:translucent", "textures": tex,
        # Items draw in this order without sorting, so the glass goes last to sit over the arcs.
        "elements": [rod(flo, fhi, "#lit", True), *arc_piece("x", 0, 16, 0), rod(lo, hi, "#glass", False)]})
    write_json(ASSETS / "items" / f"{name}.json", {"model": {"type": "minecraft:model", "model": rid(f"item/{name}")}})
    parts = []
    for direction, r in CABLE_ROTATIONS:
        for joined, piece in (("false", "face"), ("true", "side")):
            parts.append({"when": {direction: joined, "active": "false"}, "apply": {"model": rid(f"block/{name}_fibre_{piece}"), **r}})
            parts.append({"when": {direction: joined, "active": "true"}, "apply": {"model": rid(f"block/{name}_charged_{piece}"), **r}})
            parts.append({"when": {direction: joined}, "apply": {"model": rid(f"block/{name}_{'core_face' if piece == 'face' else 'side'}"), **r}})
    # Arcs: one piece straight through on each axis joined at both ends, arms for the rest, and caps on
    # the middle faces that nothing runs across. Each block picks one of ARC_LANES lane layouts.
    for axis, (neg, pos) in ARC_AXES.items():
        parts.append({"when": {neg: "true", pos: "true", "active": "true"}, "apply": variants(f"through_{axis}")})
    for direction, (axis, positive) in ARC_DIRECTIONS.items():
        neg, pos = ARC_AXES[axis]
        parts.append({"when": {direction: "true", (neg if positive else pos): "false", "active": "true"},
                      "apply": variants(f"arm_{direction}")})
        across = [ARC_AXES[a] for a in ARC_AXES if a != axis]
        parts.append({"when": {"OR": [{direction: "false", a: "false", b: "false", "active": "true"}
                                      for a in across[0] for b in across[1]]},
                      "apply": variants(f"cap_{direction}")})
    write_json(ASSETS / "blockstates" / f"{name}.json", {"multipart": parts})


def shaped(pattern, key, result: str, count: int = 1, category: str = "misc"):
    return {"type": "minecraft:crafting_shaped", "category": category, "pattern": pattern,
            "key": key, "result": {"id": rid(result), "count": count}}


def shapeless(ingredients, result: str, count: int = 1, category: str = "misc"):
    return {"type": "minecraft:crafting_shapeless", "category": category, "ingredients": ingredients,
            "result": {"id": rid(result), "count": count}}


def energy_recipes() -> None:
    out = DATA / "recipe"
    r = rid
    rubber, refined = r("rubber"), "#c:ingots/refined_iron"
    copper_cable, gold_cable2, iron_cable3 = r("insulated_copper_cable"), r("double_insulated_gold_cable"), r("triple_insulated_iron_cable")
    diamonds = ["minecraft:diamond", r("industrial_diamond")]
    recipes = {
        "batbox": shaped(["PCP", "BBB", "PPP"], {"P": "#minecraft:planks", "C": copper_cable, "B": r("re_battery")}, "batbox"),
        "mfe": shaped(["cCc", "CMC", "cCc"], {"c": gold_cable2, "C": r("energy_crystal"), "M": r("machine")}, "mfe"),
        "mfsu": shaped(["LCL", "LML", "LAL"], {"L": r("lapotron_crystal"), "C": r("advanced_circuit"), "M": r("mfe"), "A": r("advanced_machine")}, "mfsu"),
        "lv_transformer": shaped(["PCP", "ccc", "PCP"], {"P": "#minecraft:planks", "C": copper_cable, "c": "#c:ingots/copper"}, "lv_transformer"),
        "mv_transformer": shaped(["C", "M", "C"], {"C": gold_cable2, "M": r("machine")}, "mv_transformer"),
        "hv_transformer": shaped([" c ", "CED", " c "], {"c": iron_cable3, "C": r("circuit"), "E": r("mv_transformer"), "D": r("energy_crystal")}, "hv_transformer"),
        "generator": shaped(["B", "M", "F"], {"B": r("re_battery"), "M": r("machine"), "F": "minecraft:furnace"}, "generator"),
        "generator_from_iron_furnace": shaped([" B ", "III", " F "], {"B": r("re_battery"), "I": refined, "F": r("iron_furnace")}, "generator"),
        "geo_generator": shaped(["gCg", "gCg", "IGI"], {"g": "minecraft:glass", "C": r("empty_cell"), "I": refined, "G": r("generator")}, "geo_generator"),
        "water_generator": shaped(["SPS", "PGP", "SPS"], {"S": "minecraft:stick", "P": "#minecraft:planks", "G": r("generator")}, "water_generator", 2),
        "wind_generator": shaped(["I I", " G ", "I I"], {"I": "minecraft:iron_ingot", "G": r("generator")}, "wind_generator"),
        "empty_cell": shaped([" T ", "T T", " T "], {"T": "#c:ingots/tin"}, "empty_cell", 16),
        "water_cell": shapeless([r("empty_cell"), "minecraft:water_bucket"], "water_cell"),
        "lava_cell": shapeless([r("empty_cell"), "minecraft:lava_bucket"], "lava_cell"),
        "pump": shaped(["cCc", "cMc", "PTP"], {"c": r("empty_cell"), "C": r("circuit"), "M": r("machine"), "P": r("mining_pipe"),
                                               "T": r("treetap")}, "pump"),
        "electrolyzer": shaped(["c c", "cCc", "EME"], {"c": copper_cable, "C": r("circuit"), "E": r("empty_cell"), "M": r("machine")},
                               "electrolyzer"),
        "mining_pipe": shaped(["I I", "I I", "ITI"], {"I": refined, "T": r("treetap")}, "mining_pipe", 8),
        "miner": shaped(["CMC", " P ", " P "], {"C": r("circuit"), "M": r("machine"), "P": r("mining_pipe")}, "miner"),
        "iron_fence": shaped(["III", "III"], {"I": refined}, "iron_fence", 12),
        "magnetizer": shaped(["RFR", "RMR", "RFR"], {"R": "minecraft:redstone", "F": r("iron_fence"), "M": r("machine")}, "magnetizer"),
        "induction_furnace": shaped(["CCC", "CFC", "CMC"], {"C": "#c:ingots/copper", "F": r("electric_furnace"), "M": r("advanced_machine")},
                                    "induction_furnace"),
        "scanner": shaped([" G ", "CBC", "ccc"], {"G": "minecraft:glowstone_dust", "C": r("circuit"), "B": r("re_battery"), "c": copper_cable},
                          "scanner", category="equipment"),
        "advanced_scanner": shaped([" G ", "GCG", "cSc"], {"G": "minecraft:glowstone_dust", "C": r("advanced_circuit"), "S": r("scanner"),
                                                         "c": gold_cable2}, "advanced_scanner", category="equipment"),
        "mining_laser": shaped(["Rcc", "AAC", " AA"], {"R": "minecraft:redstone", "c": r("energy_crystal"), "A": r("alloy"),
                                                       "C": r("advanced_circuit")}, "mining_laser", category="equipment"),
        "canner": shaped(["TCT", "TMT", "TTT"], {"T": "#c:ingots/tin", "C": r("circuit"), "M": r("machine")}, "canner"),
        "plant_ball": shaped(["PPP", "P P", "PPP"], {"P": ["minecraft:wheat", "minecraft:sugar_cane", "minecraft:wheat_seeds"]}, "plant_ball"),
        "plant_ball_from_leaves": shaped(["PPP", "P P", "PPP"], {"P": "#minecraft:leaves"}, "plant_ball"),
        "plant_ball_from_grass": shaped(["PPP", "P P", "PPP"], {"P": f"#{MOD}:plant_ball_grass"}, "plant_ball"),
        "plant_ball_from_saplings": shaped(["PPP", "P P", "PPP"], {"P": "#minecraft:saplings"}, "plant_ball", 2),
        "coal_fuel_dust": shaped(["CCC", "CWC", "CCC"], {"C": "#c:dusts/coal", "W": "minecraft:water_bucket"}, "coal_fuel_dust", 8),
        "coal_fuel_dust_from_cell": shaped(["CCC", "CWC", "CCC"], {"C": "#c:dusts/coal", "W": r("water_cell")}, "coal_fuel_dust", 8),
        "coal_fuel_dust_single": shapeless(["#c:dusts/coal", "minecraft:water_bucket"], "coal_fuel_dust"),
        "coal_fuel_dust_single_from_cell": shapeless(["#c:dusts/coal", r("water_cell")], "coal_fuel_dust"),
        "coal_cell": shapeless([r("empty_cell"), r("compressed_hydrated_coal")], "coal_cell"),
        "bio_cell": shapeless([r("empty_cell"), r("compressed_plants")], "bio_cell"),
        "empty_fuel_can": shaped([" TT", "T T", "TTT"], {"T": "#c:ingots/tin"}, "empty_fuel_can"),
        "tin_can": shaped(["T T", "TTT"], {"T": "#c:ingots/tin"}, "tin_can", 4),
        "coal_dust_from_coal_fuel_dust": cooking("smelting", r("coal_fuel_dust"), r("coal_dust"), 0.0, "coal_dust"),
        "obsidian_from_cells": shapeless([r("water_cell"), r("water_cell"), r("lava_cell"), r("lava_cell")], "minecraft:obsidian"),
        "solar_generator": shaped(["CgC", "gCg", "cGc"], {"C": "#c:dusts/coal", "g": "minecraft:glass", "c": r("circuit"), "G": r("generator")}, "solar_generator"),
        # Compact Solars: each array is eight of the tier below around that tier's transformer.
        "lv_solar_array": shaped(["SSS", "SXS", "SSS"], {"S": r("solar_generator"), "X": r("lv_transformer")}, "lv_solar_array"),
        "mv_solar_array": shaped(["SSS", "SXS", "SSS"], {"S": r("lv_solar_array"), "X": r("mv_transformer")}, "mv_solar_array"),
        "hv_solar_array": shaped(["SSS", "SXS", "SSS"], {"S": r("mv_solar_array"), "X": r("hv_transformer")}, "hv_solar_array"),
        "re_battery": shaped([" C ", "TRT", "TRT"], {"C": copper_cable, "T": "#c:ingots/tin", "R": "minecraft:redstone"}, "re_battery"),
        "single_use_battery": shaped(["C", "R", "D"], {"C": copper_cable, "R": "minecraft:redstone", "D": "#c:dusts/coal"}, "single_use_battery", 5),
        "single_use_battery_flipped": shaped(["C", "D", "R"], {"C": copper_cable, "R": "minecraft:redstone", "D": "#c:dusts/coal"}, "single_use_battery", 5),
        "energy_crystal": shaped(["RRR", "RDR", "RRR"], {"R": "minecraft:redstone", "D": diamonds}, "energy_crystal"),
        "lapotron_crystal": shaped(["LCL", "LDL", "LCL"], {"L": "minecraft:lapis_lazuli", "C": r("circuit"), "D": r("energy_crystal")}, "lapotron_crystal"),
        "circuit": shaped(["CCC", "RIR", "CCC"], {"C": copper_cable, "R": "minecraft:redstone", "I": refined}, "circuit"),
        "circuit_vertical": shaped(["CRC", "CIC", "CRC"], {"C": copper_cable, "R": "minecraft:redstone", "I": refined}, "circuit"),
        "advanced_circuit": shaped(["RGR", "LCL", "RGR"], {"R": "minecraft:redstone", "G": "minecraft:glowstone_dust", "L": "minecraft:lapis_lazuli", "C": r("circuit")}, "advanced_circuit"),
        "advanced_circuit_vertical": shaped(["RLR", "GCG", "RLR"], {"R": "minecraft:redstone", "G": "minecraft:glowstone_dust", "L": "minecraft:lapis_lazuli", "C": r("circuit")}, "advanced_circuit"),
        "mixed_metal_ingot": shaped(["III", "BBB", "TTT"], {"I": refined, "B": "#c:ingots/bronze", "T": "#c:ingots/tin"}, "mixed_metal_ingot", 2),
        "machine": shaped(["III", "I I", "III"], {"I": refined}, "machine", category="building"),
        "cutter": shaped(["A A", " A ", "I I"], {"A": refined, "I": "minecraft:iron_ingot"}, "cutter", category="equipment"),
        "wrench": shaped(["B B", "BBB", " B "], {"B": "#c:ingots/bronze"}, "wrench", category="equipment"),
        "drill": shaped([" I ", "ICI", "IBI"], {"I": refined, "C": r("circuit"), "B": r("re_battery")}, "drill", category="equipment"),
        "diamond_drill": shaped([" D ", "DdD"], {"D": diamonds, "d": r("drill")}, "diamond_drill", category="equipment"),
        "chainsaw": shaped([" II", "ICI", "BI "], {"I": refined, "C": r("circuit"), "B": r("re_battery")}, "chainsaw", category="equipment"),
        "electric_hoe": shaped(["II ", " C ", " B "], {"I": refined, "C": r("circuit"), "B": r("re_battery")}, "electric_hoe", category="equipment"),
        "electric_treetap": shaped(["  W", " C ", "B  "], {"W": r("treetap"), "C": r("circuit"), "B": r("re_battery")}, "electric_treetap",
                                   category="equipment"),
        "electric_wrench": shaped(["  W", " C ", "B  "], {"W": r("wrench"), "C": r("circuit"), "B": r("re_battery")}, "electric_wrench",
                                  category="equipment"),
        "meter": shaped([" G ", "cCc", "c c"], {"G": "minecraft:glowstone_dust", "c": copper_cable, "C": r("circuit")}, "meter",
                        category="equipment"),
        "copper_cable": shaped(["CCC"], {"C": "#c:ingots/copper"}, "copper_cable", 6),
        "insulated_copper_cable_from_ingots": shaped(["RRR", "CCC", "RRR"], {"C": "#c:ingots/copper", "R": rubber}, "insulated_copper_cable", 6),
        "insulated_copper_cable_from_ingots_vertical": shaped(["RCR", "RCR", "RCR"], {"C": "#c:ingots/copper", "R": rubber}, "insulated_copper_cable", 6),
        "gold_cable": shaped(["GGG"], {"G": "minecraft:gold_ingot"}, "gold_cable", 12),
        "insulated_gold_cable_from_ingot": shaped([" R ", "RGR", " R "], {"G": "minecraft:gold_ingot", "R": rubber}, "insulated_gold_cable", 4),
        "iron_cable": shaped(["III"], {"I": refined}, "iron_cable", 12),
        "insulated_iron_cable_from_ingot": shaped([" R ", "RIR", " R "], {"I": refined, "R": rubber}, "insulated_iron_cable", 4),
        "tin_cable": shaped(["TTT"], {"T": "#c:ingots/tin"}, "tin_cable", 9),
        "glass_fibre_cable": shaped(["GGG", "RDR", "GGG"], {"G": "minecraft:glass", "R": "minecraft:redstone", "D": diamonds}, "glass_fibre_cable", 4),
        "glass_fibre_cable_from_silver": shaped(["GGG", "SDS", "GGG"], {"G": "minecraft:glass", "S": "#c:ingots/silver", "D": diamonds}, "glass_fibre_cable", 6),
        "detector_cable": shaped([" C ", "RIR", " R "], {"C": r("circuit"), "R": "minecraft:redstone", "I": iron_cable3}, "detector_cable"),
        "splitter_cable": shaped([" R ", "ILI", " R "], {"R": "minecraft:redstone", "I": iron_cable3, "L": "minecraft:lever"}, "splitter_cable"),
    }
    for material, max_ins, _, _ in CABLE_KINDS:
        for target in range(1, max_ins + 1):
            for source in range(target):
                name = INSULATION[target] + material + "_cable"
                key = name if source == target - 1 else f"{name}_from_{INSULATION[source] or 'bare_'}{material}_cable"
                recipes[key] = shapeless([r(INSULATION[source] + material + "_cable")] + [rubber] * (target - source), name)
    recipes["rubber_from_smelting_resin"] = cooking("smelting", r("resin"), r("rubber"), 0.3, "rubber")
    for name, recipe in recipes.items():
        write_json(out / f"{name}.json", recipe)


def energy(lang: dict, rng: random.Random) -> None:
    blocks_dir, items_dir = ASSETS / "textures" / "block", ASSETS / "textures" / "item"
    pickaxe = []

    for name, label, hardness_pal in (("machine", "Machine Casing", "casing"), ("advanced_machine", "Advanced Machine Casing", "advanced")):
        img = metal_block(PALETTES[hardness_pal])
        if name == "advanced_machine":
            img = socket(img, "#3b5bdb", 2)
        save_png(img, blocks_dir / f"{name}.png")
        write_json(ASSETS / "blockstates" / f"{name}.json", {"variants": {"": {"model": rid(f"block/{name}")}}})
        write_json(ASSETS / "models" / "block" / f"{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": rid(f"block/{name}")}})
        write_json(ASSETS / "items" / f"{name}.json", {"model": {"type": "minecraft:model", "model": rid(f"block/{name}")}})
        write_json(ASSETS / "models" / "item" / f"{name}.json", {"parent": rid(f"block/{name}")})
        write_json(DATA / "loot_table" / "blocks" / f"{name}.json", drops_self(name))
        lang[f"block.{MOD}.{name}"] = label
        pickaxe.append(rid(name))

    for material, max_ins, thickness, label in CABLE_KINDS:
        for ins in range(max_ins + 1):
            name = INSULATION[ins] + material + "_cable"
            if material == "glass_fibre":
                glass_rng = random.Random(name)
                save_png(glass_shell(), blocks_dir / f"{name}.png")
                save_png(glass_fibre_idle(), blocks_dir / f"{name}_fibre.png")
                save_animated(glass_fibre_lit(glass_rng), 1, blocks_dir / f"{name}_fibre_lit.png")
                arcs = glass_arcs(glass_rng)
                save_animated(arcs, 1, blocks_dir / f"{name}_arcs.png")
                save_animated([a.transpose(Image.Transpose.TRANSPOSE) for a in arcs], 1, blocks_dir / f"{name}_arcs_v.png")
                glass_fibre_models(name, thickness)
            elif material in SIGNAL_CABLES:
                for suffix, on in (("", False), ("_on", True)):
                    length, end = signal_cable_texture(material, on)
                    save_png(length, blocks_dir / f"{name}{suffix}.png")
                    save_png(end, blocks_dir / f"{name}{suffix}_end.png")
                cable_models(name, thickness, active=True)
            else:
                length, end = cable_texture(material, ins, rng)
                save_png(length, blocks_dir / f"{name}.png")
                save_png(end, blocks_dir / f"{name}_end.png")
                cable_models(name, thickness + 0.125 * ins)
            write_json(DATA / "loot_table" / "blocks" / f"{name}.json", drops_self(name))
            lang[f"block.{MOD}.{name}"] = f"{INSULATION_NAME[ins]}{label} Cable"

    for name, label, horizontal, pal, accent in MACHINES:
        base = machine_base(pal)
        side, front, top = f"{name}_side", f"{name}_front", f"{name}_top"
        if name == "generator":
            save_png(base, blocks_dir / f"{side}.png")
            save_png(generator_front(base, False), blocks_dir / f"{front}.png")
            save_animated([generator_front(base, True, t) for t in range(8)], 2, blocks_dir / f"{front}_active.png")
            save_png(input_dots(base), blocks_dir / f"{top}.png")
            write_json(ASSETS / "models" / "block" / f"{name}.json", cube_model(front, side, top, side))
            write_json(ASSETS / "models" / "block" / f"{name}_active.json",
                       glow_front_model(f"{front}_active", side, top, side, (4, 2, 12, 8)))
            active = f"{name}_active"
        elif name == "geo_generator":
            save_png(base, blocks_dir / f"{side}.png")
            save_png(input_dots(base), blocks_dir / f"{top}.png")
            save_png(geo_front(base, False), blocks_dir / f"{front}.png")
            save_animated([geo_front(base, True, t) for t in range(GEO_FRAMES)], 2, blocks_dir / f"{front}_active.png", interpolate=True)
            write_json(ASSETS / "models" / "block" / f"{name}.json", cube_model(front, side, top, side))
            write_json(ASSETS / "models" / "block" / f"{name}_active.json",
                       glow_front_model(f"{front}_active", side, top, side, (3, 3, 13, 13)))
            active = f"{name}_active"
        elif name == "water_generator":
            save_png(input_dots(base), blocks_dir / f"{top}.png")
            save_png(water_wheel(base, 0.0), blocks_dir / f"{side}.png")
            save_animated([water_wheel(base, i * math.pi / 24, i, True) for i in range(6)], 2, blocks_dir / f"{side}_active.png")
            write_json(ASSETS / "models" / "block" / f"{name}.json", cube_model(side, side, top, top))
            write_json(ASSETS / "models" / "block" / f"{name}_active.json", cube_model(f"{side}_active", f"{side}_active", top, top))
            active = f"{name}_active"
        elif name == "wind_generator":
            save_png(input_dots(base), blocks_dir / f"{side}.png")
            save_png(base, blocks_dir / f"{top}.png")
            save_png(wind_rotor(base, 0.0), blocks_dir / f"{front}.png")
            save_animated([wind_rotor(base, i * math.pi / 16) for i in range(8)], 1, blocks_dir / f"{front}_active.png")
            write_json(ASSETS / "models" / "block" / f"{name}.json", cube_model(front, side, top, top))
            write_json(ASSETS / "models" / "block" / f"{name}_active.json", cube_model(f"{front}_active", side, top, top))
            active = f"{name}_active"
        elif name == "pump":
            bottom = f"{name}_bottom"
            save_png(input_dots(base), blocks_dir / f"{side}.png")
            save_png(base, blocks_dir / f"{top}.png")
            save_png(pump_bottom(base), blocks_dir / f"{bottom}.png")
            save_png(pump_front(base, False), blocks_dir / f"{front}.png")
            save_animated([pump_front(base, True, t) for t in range(4)], 3, blocks_dir / f"{front}_active.png")
            write_json(ASSETS / "models" / "block" / f"{name}.json", cube_model(front, side, top, bottom))
            write_json(ASSETS / "models" / "block" / f"{name}_active.json", cube_model(f"{front}_active", side, top, bottom))
            active = f"{name}_active"
        elif name == "electrolyzer":
            save_png(input_dots(base), blocks_dir / f"{side}.png")
            save_png(base, blocks_dir / f"{top}.png")
            save_png(electrolyzer_front(base, False), blocks_dir / f"{front}.png")
            save_animated([electrolyzer_front(base, True, t) for t in range(8)], 2, blocks_dir / f"{front}_active.png")
            write_json(ASSETS / "models" / "block" / f"{name}.json", cube_model(front, side, top, top))
            write_json(ASSETS / "models" / "block" / f"{name}_active.json", cube_model(f"{front}_active", side, top, top))
            active = f"{name}_active"
        elif name == "miner":
            bottom = f"{name}_bottom"
            save_png(input_dots(base), blocks_dir / f"{side}.png")
            save_png(canner_top(base), blocks_dir / f"{top}.png")
            save_png(miner_bottom(base), blocks_dir / f"{bottom}.png")
            save_png(miner_front(base, False), blocks_dir / f"{front}.png")
            save_animated([miner_front(base, True, t) for t in range(3)], 2, blocks_dir / f"{front}_active.png")
            write_json(ASSETS / "models" / "block" / f"{name}.json", cube_model(front, side, top, bottom))
            write_json(ASSETS / "models" / "block" / f"{name}_active.json", cube_model(f"{front}_active", side, top, bottom))
            active = f"{name}_active"
        elif name == "magnetizer":
            save_png(magnetizer_side(base), blocks_dir / f"{side}.png")
            save_png(magnetizer_top(base), blocks_dir / f"{top}.png")
            write_json(ASSETS / "models" / "block" / f"{name}.json", cube_model(side, side, top, top))
            active = name
        elif name == "canner":
            bottom = f"{name}_bottom"
            save_png(input_dots(base), blocks_dir / f"{side}.png")
            save_png(canner_top(base), blocks_dir / f"{top}.png")
            save_png(base, blocks_dir / f"{bottom}.png")
            save_png(canner_front(base, False), blocks_dir / f"{front}.png")
            save_animated([canner_front(base, True, t) for t in range(6)], 2, blocks_dir / f"{front}_active.png")
            write_json(ASSETS / "models" / "block" / f"{name}.json", cube_model(front, side, top, bottom))
            write_json(ASSETS / "models" / "block" / f"{name}_active.json", cube_model(f"{front}_active", side, top, bottom))
            active = f"{name}_active"
        elif name == "solar_generator":
            save_png(base, blocks_dir / f"{side}.png")
            save_png(solar_top(), blocks_dir / f"{top}.png")
            write_json(ASSETS / "models" / "block" / f"{name}.json", cube_model(side, side, top, side))
            active = name
        elif name.endswith("_solar_array"):
            save_png(solar_array_side(base, accent), blocks_dir / f"{side}.png")
            save_png(solar_array_top({"lv": 2, "mv": 3, "hv": 4}[name[:2]], accent), blocks_dir / f"{top}.png")
            write_json(ASSETS / "models" / "block" / f"{name}.json", cube_model(side, side, top, side))
            active = name
        else:
            save_png(input_dots(base), blocks_dir / f"{side}.png")
            save_png(socket(base, accent), blocks_dir / f"{front}.png")
            write_json(ASSETS / "models" / "block" / f"{name}.json", cube_model(front, side, side, side))
            active = name
        write_json(ASSETS / "blockstates" / f"{name}.json", facing_variants(name, horizontal, active))
        write_json(ASSETS / "items" / f"{name}.json", {"model": {"type": "minecraft:model", "model": rid(f"block/{name}")}})
        write_json(ASSETS / "models" / "item" / f"{name}.json", {"parent": rid(f"block/{name}")})
        lang[f"block.{MOD}.{name}"] = label
        pickaxe.append(rid(name))

    art = {}
    drawings = {
        "resin": item_blob(["#ffe08a", "#f0b429", "#c27c0e", "#8a5a0a"], rng),
        "rubber": item_blob(PALETTES["rubber"], rng),
        "circuit": item_circuit("#2f8f3a", "#1a1a1a"),
        "advanced_circuit": item_circuit("#2f4a8f", "#b3261e"),
        "single_use_battery": item_battery("#7d8992", "#f5d33a", small=True),
        "re_battery": item_battery("#5f656a", "#3ad65b"),
        "energy_crystal": item_crystal(["#c9f6ff", "#36c6e0", "#1e7f91", "#0d4a55"]),
        "lapotron_crystal": item_crystal(["#a9b8ff", "#3b5bdb", "#26388f", "#141e4f"]),
        "cutter": item_tool("cutter"),
        "wrench": item_tool("wrench"),
        "electric_treetap": electric_treetap_item(),
        "electric_wrench": electric_wrench_item(),
        "meter": meter_item(),
        "drill": drill_item(False),
        "diamond_drill": drill_item(True),
        "chainsaw": chainsaw_item(),
        "electric_hoe": electric_hoe_item(),
        "scanner": scanner_item(False),
        "advanced_scanner": scanner_item(True),
        "mining_laser": mining_laser_item(),
        "empty_cell": item_cell(),
        "water_cell": item_cell("water"),
        "lava_cell": item_cell("lava"),
        "coolant_cell": item_cell("coolant"),
        "electrolyzed_water_cell": item_cell("electrolyzed"),
        "coal_cell": item_cell("hydrated_coal"),
        "bio_cell": item_cell("bio"),
        "coalfuel_cell": item_cell("coalfuel"),
        "biofuel_cell": item_cell("biofuel"),
        "hydration_cell": item_cell("hydration"),
        "plant_ball": plant_ball(),
        "compressed_plants": compressed_plants(),
        "coal_fuel_dust": hydrated_coal_dust(random.Random("coal_fuel_dust")),
        "compressed_hydrated_coal": hydrated_coal(),
        "empty_fuel_can": fuel_can_item(False),
        "filled_fuel_can": fuel_can_item(True),
        "tin_can": tin_can_item(False),
        "filled_tin_can": tin_can_item(True),
    }
    for name, img in drawings.items():
        art[name] = (img, PLAIN_ITEMS[name])
    for name, (img, label) in art.items():
        save_png(img, items_dir / f"{name}.png")
        handheld = ("cutter", "wrench", "electric_treetap", "electric_wrench", "drill", "diamond_drill", "chainsaw", "electric_hoe", "mining_laser")
        model = "minecraft:item/handheld" if name in handheld else "minecraft:item/generated"
        write_json(ASSETS / "models" / "item" / f"{name}.json", {"parent": model, "textures": {"layer0": rid(f"item/{name}")}})
        write_json(ASSETS / "items" / f"{name}.json", {"model": {"type": "minecraft:model", "model": rid(f"item/{name}")}})
        lang[f"item.{MOD}.{name}"] = label
    save_animated([item_cell("lava", t) for t in range(11)], 3, items_dir / "lava_cell.png")
    save_animated([item_cell("electrolyzed", t) for t in range(ELECTRO_FRAMES)], 3, items_dir / "electrolyzed_water_cell.png")

    save_png(mining_pipe_texture(False), blocks_dir / "mining_pipe.png")
    save_png(mining_pipe_texture(True), blocks_dir / "mining_pipe_end.png")
    save_png(mining_pipe_tip_texture(), blocks_dir / "mining_pipe_tip.png")
    mining_pipe_models()
    write_json(DATA / "loot_table" / "blocks" / "mining_pipe.json", drops_self("mining_pipe"))
    lang[f"block.{MOD}.mining_pipe"] = "Mining Pipe"
    pickaxe.append(rid("mining_pipe"))

    save_png(iron_fence_texture(), blocks_dir / "iron_fence.png")
    fence_tex = {"texture": rid("block/iron_fence")}
    for part in ("post", "side", "inventory"):
        write_json(ASSETS / "models" / "block" / f"iron_fence_{part}.json",
                   {"parent": f"minecraft:block/fence_{part}", "textures": fence_tex})
    fence_parts = [{"apply": v("iron_fence_post")}]
    for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        fence_parts.append({"when": {d: "true"}, "apply": v("iron_fence_side", y=y, uvlock=True)})
    blockstate("iron_fence", {"multipart": fence_parts})
    item_def("iron_fence", rid("block/iron_fence_inventory"))
    write_json(DATA / "loot_table" / "blocks" / "iron_fence.json", drops_self("iron_fence"))
    lang[f"block.{MOD}.iron_fence"] = "Iron Fence"
    pickaxe.append(rid("iron_fence"))

    gui_textures()
    lang.update({
        "gui.industriallegacy.induction.heat": "Heat:",
        "gui.industriallegacy.storage.armor": "Armor",
        "gui.industriallegacy.storage.level": "Charge:",
        "gui.industriallegacy.storage.output": "Out: %s EU/t",
        "gui.industriallegacy.storage.redstone0": "Redstone: no effect",
        "gui.industriallegacy.storage.redstone1": "Redstone: emit when full",
        "gui.industriallegacy.storage.redstone2": "Redstone: emit when partly charged",
        "gui.industriallegacy.storage.redstone3": "Redstone: emit when empty",
        "gui.industriallegacy.storage.redstone4": "Redstone signal stops output",
        "gui.industriallegacy.storage.redstone5": "Redstone signal stops output unless full",
        "gui.industriallegacy.transformer.output": "Output:",
        "gui.industriallegacy.transformer.input": "Input:",
        "gui.industriallegacy.transformer.mode0": "Redstone signal steps up",
        "gui.industriallegacy.transformer.mode1": "Always step down",
        "gui.industriallegacy.transformer.mode2": "Always step up",
        "gui.industriallegacy.eu_per_tick": "%s EU/t",
        "gui.industriallegacy.geothermal.lava": "Lava: %s / %s mB",
        "gui.industriallegacy.pump.progress": "Pumping: %s%%",
        "gui.industriallegacy.canner.progress": "Canning: %s%%",
        "tooltip.industriallegacy.fuel_can": "Fuel: %s",
        "chat.industriallegacy.meter.start": "Starting new measurement",
        "chat.industriallegacy.meter.power": "Measured power: %s EU/t (avg. over %s ticks)",
        "chat.industriallegacy.scanner.density": "SCAN RESULT: Ore density in this area is %s",
        "chat.industriallegacy.scanner.value": "SCAN RESULT: Ore value in this area is %s",
        "chat.industriallegacy.laser.mode": "Laser Mode: %s",
        "chat.industriallegacy.laser.steep": "Mining laser aiming angle too steep",
        "item.industriallegacy.mining_laser.mode": "Mode: %s",
        "item.industriallegacy.mining_laser.mode.mining": "Mining",
        "item.industriallegacy.mining_laser.mode.low_focus": "Low-Focus",
        "item.industriallegacy.mining_laser.mode.long_range": "Long-Range",
        "item.industriallegacy.mining_laser.mode.horizontal": "Horizontal",
        "item.industriallegacy.mining_laser.mode.super_heat": "Super-Heat",
        "item.industriallegacy.mining_laser.mode.scatter": "Scatter",
        "item.industriallegacy.mining_laser.mode.explosive": "Explosive",
        "key.categories.industriallegacy": "Industrial Legacy",
        "key.category.industriallegacy.keys": "Industrial Legacy",
        "key.industriallegacy.alt": "Alt Key",
        "key.industriallegacy.boost": "Boost Key",
        "key.industriallegacy.mode_switch": "Mode Switch Key",
        "gui.industriallegacy.electrolyzer.mode0": "Idle: %s / %s EU held",
        "gui.industriallegacy.electrolyzer.mode1": "Storing in cells: %s / %s EU",
        "gui.industriallegacy.electrolyzer.mode2": "Releasing to storage: %s EU left",
        f"death.attack.{MOD}.electricity": "%1$s was electrocuted",
        f"death.attack.{MOD}.electricity.player": "%1$s was electrocuted while fighting %2$s",
    })
    write_json(DATA / "damage_type" / "electricity.json",
               {"exhaustion": 0.0, "message_id": f"{MOD}.electricity", "scaling": "when_caused_by_living_non_player", "effects": "hurt"})

    tag(f"{MOD}/tags/item/plant_ball_grass.json", [{"id": "minecraft:short_grass", "required": False},
                                                     {"id": "minecraft:grass", "required": False}])
    energy_recipes()
    existing = json.loads((RES / "data" / "minecraft" / "tags" / "block" / "mineable" / "pickaxe.json").read_text(encoding="utf-8"))["values"]
    tag("minecraft/tags/block/mineable/pickaxe.json", existing + pickaxe)


# ---------------------------------------------------------------- rubber trees, processing and machines

PALETTES.update({
    "bark": ["#6b5a44", "#54463a", "#3f342b", "#2a221c"],
    "rubber_wood": ["#e3c99a", "#cfb07c", "#b39260", "#8a6e45"],
    "leaf": ["#7fb24a", "#5e9135", "#467327", "#2f521a"],
    "coal": ["#5a5a5a", "#3c3c3c", "#272727", "#141414"],
    "diamond": ["#d9fffb", "#8ef0e4", "#4fc7bb", "#2a8a80"],
    "lapis": ["#7c9cf0", "#3d63d6", "#2645a3", "#152a6b"],
    "obsidian": ["#6a4f8f", "#3e2b5c", "#26193b", "#120b1f"],
    "sulfur": ["#fff6a0", "#f0dc4a", "#c9b222", "#8f7c10"],
    "clay": ["#c6ccd8", "#a4abba", "#868d9c", "#666c79"],
    "netherrack": ["#b05454", "#8a3434", "#682424", "#451515"],
    "stone": ["#a8a8a8", "#8a8a8a", "#6e6e6e", "#505050"],
    "carbon": ["#4a4f57", "#30343a", "#202327", "#111315"],
})
DUST_NAMES = {"coal": "Coal", "copper": "Copper", "gold": "Gold", "iron": "Iron", "tin": "Tin",
              "silver": "Silver", "bronze": "Bronze", "clay": "Clay"}
DUSTS = ["coal", "copper", "gold", "iron", "tin", "silver", "bronze", "clay"]
DUST_INGOT = {"copper": "minecraft:copper_ingot", "gold": "minecraft:gold_ingot", "iron": "minecraft:iron_ingot",
              "tin": rid("tin_ingot"), "silver": rid("silver_ingot"), "bronze": rid("bronze_ingot")}
# name, label, base palette, front drawing
PROCESSORS = [
    ("iron_furnace", "Iron Furnace", "iron", "furnace"),
    ("electric_furnace", "Electric Furnace", "casing", "electric"),
    ("macerator", "Macerator", "casing", "grinder"),
    ("compressor", "Compressor", "casing", "press"),
    ("extractor", "Extractor", "casing", "extract"),
    ("recycler", "Recycler", "casing", "recycler"),
    ("induction_furnace", "Induction Furnace", "advanced", "induction"),
]
WOOD_SET = ["rubber_planks", "rubber_stairs", "rubber_slab", "rubber_fence", "rubber_fence_gate", "rubber_door",
            "rubber_trapdoor", "rubber_pressure_plate", "rubber_button"]
WOOD_LABELS = {
    "rubber_log": "Rubber Log", "rubber_wood": "Rubber Wood", "stripped_rubber_log": "Stripped Rubber Log",
    "stripped_rubber_wood": "Stripped Rubber Wood", "rubber_leaves": "Rubber Tree Leaves", "rubber_sapling": "Rubber Tree Sapling",
    "rubber_planks": "Rubber Planks", "rubber_stairs": "Rubber Stairs", "rubber_slab": "Rubber Slab", "rubber_fence": "Rubber Fence",
    "rubber_fence_gate": "Rubber Fence Gate", "rubber_door": "Rubber Door", "rubber_trapdoor": "Rubber Trapdoor",
    "rubber_pressure_plate": "Rubber Pressure Plate", "rubber_button": "Rubber Button",
}
RESIN_STATES = ["plain"] + [f"{w}_{d}" for w in ("dry", "wet") for d in ("north", "south", "west", "east")]
HOLE_ROTATION = {"north": 0, "east": 90, "south": 180, "west": 270}


# ------------------------------------------------ wood art

def bark(rng: random.Random) -> Image.Image:
    c = [rgba(p) for p in PALETTES["bark"]]
    img = Image.new("RGBA", (16, 16))
    cols = [rng.randint(1, 2) for _ in range(16)]
    for x in range(16):
        for y in range(16):
            tone = cols[x] if rng.random() > 0.15 else 3
            if x % 5 == 0 and rng.random() < 0.6:
                tone = 3
            img.putpixel((x, y), c[tone])
    for _ in range(5):
        x, y = rng.randint(1, 14), rng.randint(1, 14)
        img.putpixel((x, y), c[0])
    return img


def log_top(outer: str) -> Image.Image:
    rings = [rgba(p) for p in PALETTES["rubber_wood"]]
    edge = rgba(PALETTES[outer][2])
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            d = max(abs(x - 7.5), abs(y - 7.5))
            if d > 6.5:
                col = edge
            else:
                col = rings[int(d) % 3]
            img.putpixel((x, y), col)
    return img


def resin_hole(side: Image.Image, wet: bool) -> Image.Image:
    img = side.copy()
    fill(img, 6, 6, 9, 10, rgba("#1e1712"))
    frame(img, 5, 5, 10, 11, rgba("#2a221c"), rgba("#7a6650"))
    if wet:
        fill(img, 6, 8, 9, 10, rgba("#e09a1c"))
        fill(img, 7, 11, 8, 12, rgba("#f0b429"))
        img.putpixel((7, 13), rgba("#c27c0e"))
    return img


def planks() -> Image.Image:
    c = [rgba(p) for p in PALETTES["rubber_wood"]]
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            seam = y % 4 == 3 or x == (3 if (y // 4) % 2 else 11)
            img.putpixel((x, y), c[3] if seam else c[1] if (x * 5 + y) % 7 else c[2])
    return img


def leaves(rng: random.Random) -> Image.Image:
    c = [rgba(p) for p in PALETTES["leaf"]]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            n = rng.random()
            if n < 0.16:
                continue
            img.putpixel((x, y), c[0] if n > 0.9 else c[1] if n > 0.55 else c[2] if n > 0.3 else c[3])
    return img


def sapling() -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    stem = rgba(PALETTES["bark"][1])
    fill(img, 7, 9, 8, 15, stem)
    c = [rgba(p) for p in PALETTES["leaf"]]
    for y in range(1, 11):
        half = 4 - abs(y - 5) // 2
        for x in range(8 - half, 8 + half):
            img.putpixel((x, y), c[1] if (x + y) % 3 else c[2])
    fill(img, 7, 0, 8, 1, c[0])
    return img


def door_half(top: bool) -> Image.Image:
    img = planks()
    c = [rgba(p) for p in PALETTES["rubber_wood"]]
    frame(img, 0, 0, 15, 15, c[0], c[3])
    if top:
        fill(img, 3, 3, 6, 7, (0, 0, 0, 0))
        fill(img, 9, 3, 12, 7, (0, 0, 0, 0))
    else:
        fill(img, 12, 1, 13, 2, rgba("#4f4f4f"))
    return img


def trapdoor() -> Image.Image:
    img = planks()
    c = [rgba(p) for p in PALETTES["rubber_wood"]]
    frame(img, 0, 0, 15, 15, c[0], c[3])
    for x0 in (3, 9):
        fill(img, x0, 3, x0 + 3, 5, (0, 0, 0, 0))
        fill(img, x0, 10, x0 + 3, 12, (0, 0, 0, 0))
    return img


def door_item() -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    c = [rgba(p) for p in PALETTES["rubber_wood"]]
    fill(img, 4, 0, 11, 15, c[1])
    frame(img, 4, 0, 11, 15, c[0], c[3])
    fill(img, 6, 2, 9, 5, (0, 0, 0, 0))
    fill(img, 9, 8, 9, 9, rgba("#4f4f4f"))
    return img


# ------------------------------------------------ building blocks

SCAFFOLD_WOOD = ["#c9a46a", "#a9834c", "#8a6637", "#5e4424"]
CLEAR = (0, 0, 0, 0)


def reinforced_stone() -> Image.Image:
    """Smooth dark stone with an alloy mesh pressed into it."""
    c = [rgba(p) for p in ["#9a9ea4", "#7d8187", "#686c72", "#4b4e53"]]
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), c[1] if (x * 3 + y * 7) % 5 else c[2])
    for i in (0, 5, 10, 15):
        fill(img, i, 0, i, 15, c[3])
        fill(img, 0, i, 15, i, c[3])
    for i in (1, 6, 11):
        fill(img, i, 1, i, 15, c[0])
        fill(img, 1, i, 15, i, c[0])
    return img


def reinforced_glass() -> Image.Image:
    """Clear glass held in an alloy frame with a cross wire."""
    frame_col, hi, lo = rgba("#8d9399"), rgba("#c3c8cc"), rgba("#5b6066")
    img = Image.new("RGBA", (16, 16), CLEAR)
    frame(img, 0, 0, 15, 15, hi, lo)
    frame(img, 1, 1, 14, 14, frame_col, frame_col)
    for i in range(2, 14):
        img.putpixel((i, i), frame_col)
        img.putpixel((15 - i, i), frame_col)
    for x, y in ((3, 4), (4, 3), (11, 3), (12, 4)):
        img.putpixel((x, y), (255, 255, 255, 140))
    return img


def reinforced_door_half(top: bool) -> Image.Image:
    img = reinforced_stone()
    frame(img, 0, 0, 15, 15, rgba("#b3b7bc"), rgba("#3c3f43"))
    if top:
        fill(img, 4, 3, 11, 9, CLEAR)
        frame(img, 3, 2, 12, 10, rgba("#3c3f43"), rgba("#b3b7bc"))
    else:
        fill(img, 2, 1, 3, 3, rgba("#d9a521"))
    return img


def reinforced_door_item() -> Image.Image:
    img = Image.new("RGBA", (16, 16), CLEAR)
    fill(img, 4, 0, 11, 15, rgba("#7d8187"))
    frame(img, 4, 0, 11, 15, rgba("#b3b7bc"), rgba("#3c3f43"))
    fill(img, 6, 2, 9, 5, CLEAR)
    fill(img, 5, 9, 5, 10, rgba("#d9a521"))
    return img


def scaffold_side(pal, reinforced: bool) -> Image.Image:
    """An open frame with a diagonal brace; reinforced ones gain an upright down the middle."""
    c = [rgba(p) for p in pal]
    img = Image.new("RGBA", (16, 16), CLEAR)
    fill(img, 0, 0, 1, 15, c[1])
    fill(img, 14, 0, 15, 15, c[2])
    fill(img, 0, 0, 15, 1, c[0])
    fill(img, 0, 14, 15, 15, c[2])
    for i in range(2, 14):
        img.putpixel((i, 15 - i), c[1])
        img.putpixel((i, 16 - i), c[3])
    if reinforced:
        fill(img, 7, 2, 8, 13, c[1])
        fill(img, 8, 2, 8, 13, c[3])
    return img


def scaffold_top(pal) -> Image.Image:
    """Boards to stand on, with gaps between them."""
    c = [rgba(p) for p in pal]
    img = Image.new("RGBA", (16, 16), CLEAR)
    for x0 in (0, 5, 11):
        fill(img, x0, 0, x0 + 4, 15, c[1])
        fill(img, x0, 0, x0, 15, c[0])
        fill(img, x0 + 4, 0, x0 + 4, 15, c[3])
    frame(img, 0, 0, 15, 15, c[0], c[3])
    return img


def rubber_sheet(side: bool) -> Image.Image:
    c = [rgba(p) for p in PALETTES["rubber"]]
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), c[1] if (x * 7 + y * 3) % 6 else c[2])
    if not side:
        for x, y in ((3, 3), (11, 4), (6, 9), (12, 12), (2, 12)):
            img.putpixel((x, y), c[0])
        frame(img, 0, 0, 15, 15, c[2], c[3])
    return img


def luminator_panel(lit: bool) -> Image.Image:
    """A frosted panel: pale grey when dark, near white when lit."""
    rim = rgba("#9aa0a6")
    body = ["#fffbe8", "#fff3c4"] if lit else ["#c9ccd0", "#b8bcc1"]
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), rgba(body[(x + y) % 3 == 0]))
    frame(img, 0, 0, 15, 15, rim, rim)
    return img


def luminator_item() -> Image.Image:
    img = Image.new("RGBA", (16, 16), CLEAR)
    fill(img, 2, 5, 13, 10, rgba("#fff3c4"))
    frame(img, 2, 5, 13, 10, rgba("#c3c8cc"), rgba("#6c7177"))
    fill(img, 4, 7, 11, 8, rgba("#fffbe8"))
    return img


LUMINATOR_BOXES = {
    # facing: (small fitting, full panel), in pixels, as in IC2 1.97
    "down": ([4, 13, 4, 12, 16, 12], [0, 15, 0, 16, 16, 16]),
    "up": ([0, 0, 0, 16, 1, 16], [0, 0, 0, 16, 1, 16]),
    "north": ([6, 3, 14, 10, 13, 16], [0, 0, 15, 16, 16, 16]),
    "south": ([6, 3, 0, 10, 13, 2], [0, 0, 0, 16, 16, 1]),
    "west": ([14, 3, 6, 16, 13, 10], [15, 0, 0, 16, 16, 16]),
    "east": ([0, 3, 6, 2, 13, 10], [0, 0, 0, 1, 16, 16]),
}


def box_element(b, texture: str) -> dict:
    return {"from": b[:3], "to": b[3:], "faces": {f: {"texture": texture} for f in ("north", "south", "east", "west", "up", "down")}}


def building_resources(lang: dict) -> None:
    blocks_dir, items_dir = ASSETS / "textures" / "block", ASSETS / "textures" / "item"
    loot = DATA / "loot_table" / "blocks"
    b = lambda name: rid(f"block/{name}")
    pickaxe, iron_tool, axe = [], [], []
    labels = {"reinforced_stone": "Reinforced Stone", "reinforced_glass": "Reinforced Glass", "reinforced_door": "Reinforced Door",
              "scaffold": "Scaffold", "iron_scaffold": "Iron Scaffold", "rubber_sheet": "Rubber Sheet", "luminator": "Luminator"}
    for name, label in labels.items():
        lang[f"block.{MOD}.{name}"] = label

    for name, img, cutout in (("reinforced_stone", reinforced_stone(), False), ("reinforced_glass", reinforced_glass(), True)):
        save_png(img, blocks_dir / f"{name}.png")
        model(name, {"parent": "minecraft:block/cube_all", "textures": {"all": b(name)}, **({"render_type": "minecraft:cutout"} if cutout else {})})
        blockstate(name, {"variants": {"": v(name)}})
        item_def(name, b(name))
        write_json(loot / f"{name}.json", drops_self(name))
    pickaxe.append(rid("reinforced_stone"))
    iron_tool.append(rid("reinforced_stone"))

    save_png(reinforced_door_half(True), blocks_dir / "reinforced_door_top.png")
    save_png(reinforced_door_half(False), blocks_dir / "reinforced_door_bottom.png")
    save_png(reinforced_door_item(), items_dir / "reinforced_door.png")
    for half in ("bottom", "top"):
        for hinge in ("", "_hinge"):
            model(f"reinforced_door_{half}{hinge}", {"parent": rid(f"block/template_door_{half}{hinge}"), "render_type": "minecraft:cutout",
                                                     "textures": {"bottom": b("reinforced_door_bottom"), "top": b("reinforced_door_top")}})
    doors = {}
    for facing, y in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
        for half, part in (("lower", "bottom"), ("upper", "top")):
            for powered in ("false", "true"):
                doors[f"facing={facing},half={half},hinge=left,open=false,powered={powered}"] = v(f"reinforced_door_{part}", y=y)
                doors[f"facing={facing},half={half},hinge=left,open=true,powered={powered}"] = v(f"reinforced_door_{part}_hinge", y=y + 90)
                doors[f"facing={facing},half={half},hinge=right,open=false,powered={powered}"] = v(f"reinforced_door_{part}_hinge", y=y)
                doors[f"facing={facing},half={half},hinge=right,open=true,powered={powered}"] = v(f"reinforced_door_{part}", y=y + 270)
    blockstate("reinforced_door", {"variants": doors})
    flat_item("reinforced_door", rid("item/reinforced_door"))
    door = drops_self("reinforced_door")
    door["pools"][0]["conditions"].append({"condition": "minecraft:block_state_property", "block": rid("reinforced_door"), "properties": {"half": "lower"}})
    write_json(loot / "reinforced_door.json", door)
    pickaxe.append(rid("reinforced_door"))
    iron_tool.append(rid("reinforced_door"))

    for name, pal, reinforced, extra, count in (("scaffold", SCAFFOLD_WOOD, 5, "minecraft:stick", 2),
                                                ("iron_scaffold", ["#%02x%02x%02x" % shade(hex_rgb(p), -40) for p in PALETTES["iron"]], 12,
                                                 rid("iron_fence"), 1)):
        save_png(scaffold_side(pal, False), blocks_dir / f"{name}_side.png")
        save_png(scaffold_side(pal, True), blocks_dir / f"{name}_reinforced_side.png")
        save_png(scaffold_top(pal), blocks_dir / f"{name}_top.png")
        for suffix, side in (("", f"{name}_side"), ("_reinforced", f"{name}_reinforced_side")):
            model(f"{name}{suffix}", {"parent": "minecraft:block/cube_bottom_top", "render_type": "minecraft:cutout",
                                      "textures": {"side": b(side), "top": b(f"{name}_top"), "bottom": b(f"{name}_top")}})
        blockstate(name, {"variants": {f"strength={s}": v(name + ("_reinforced" if s == reinforced else "")) for s in range(13)}})
        item_def(name, b(name))
        table = drops_self(name)
        table["pools"].append({"rolls": 1.0, "bonus_rolls": 0.0,
                               "entries": [{"type": "minecraft:item", "name": extra,
                                            "functions": [{"function": "minecraft:set_count", "count": float(count), "add": False}]}],
                               "conditions": [{"condition": "minecraft:block_state_property", "block": rid(name),
                                               "properties": {"strength": str(reinforced)}},
                                              {"condition": "minecraft:survives_explosion"}]})
        write_json(loot / f"{name}.json", table)
    axe.append(rid("scaffold"))
    pickaxe.append(rid("iron_scaffold"))

    save_png(rubber_sheet(False), blocks_dir / "rubber_sheet.png")
    save_png(rubber_sheet(True), blocks_dir / "rubber_sheet_side.png")
    sheet_faces = {f: {"texture": "#side", "uv": [0, 12, 16, 16]} for f in ("north", "south", "east", "west")}
    sheet_faces.update({"up": {"texture": "#top"}, "down": {"texture": "#top", "cullface": "down"}})
    model("rubber_sheet", {"parent": "minecraft:block/block", "textures": {"top": b("rubber_sheet"), "side": b("rubber_sheet_side"),
                                                                           "particle": b("rubber_sheet")},
                           "elements": [{"from": [0, 0, 0], "to": [16, 4, 16], "faces": sheet_faces}]})
    blockstate("rubber_sheet", {"variants": {"": v("rubber_sheet")}})
    item_def("rubber_sheet", b("rubber_sheet"))
    write_json(loot / "rubber_sheet.json", drops_self("rubber_sheet"))

    save_png(luminator_panel(False), blocks_dir / "luminator.png")
    save_png(luminator_panel(True), blocks_dir / "luminator_on.png")
    save_png(luminator_item(), items_dir / "luminator.png")
    states = {}
    for facing, shapes in LUMINATOR_BOXES.items():
        for full, shape in (("false", shapes[0]), ("true", shapes[1])):
            for active, tex in (("false", "luminator"), ("true", "luminator_on")):
                name = f"luminator_{facing}_{'full' if full == 'true' else 'small'}{'_on' if active == 'true' else ''}"
                model(name, {"parent": "minecraft:block/block", "textures": {"lamp": b(tex), "particle": b(tex)},
                             "elements": [box_element(shape, "#lamp")]})
                states[f"active={active},facing={facing},full={full}"] = v(name)
    blockstate("luminator", {"variants": states})
    flat_item("luminator", rid("item/luminator"))
    write_json(loot / "luminator.json", {"type": "minecraft:block", "pools": []})

    tags = RES / "data" / "minecraft" / "tags" / "block"
    for path, values in (("mineable/pickaxe", pickaxe), ("needs_iron_tool", iron_tool), ("mineable/axe", axe)):
        existing = json.loads((tags / f"{path}.json").read_text(encoding="utf-8"))["values"]
        tag(f"minecraft/tags/block/{path}.json", existing + [x for x in values if x not in existing])

    out = DATA / "recipe"
    r = rid
    glass, refined = "minecraft:glass", "#c:ingots/refined_iron"
    recipes = {
        "reinforced_stone": shaped(["SSS", "SAS", "SSS"], {"S": "minecraft:stone", "A": r("alloy")}, "reinforced_stone", 8),
        "reinforced_glass": shaped(["GAG", "GGG", "GAG"], {"G": glass, "A": r("alloy")}, "reinforced_glass", 7),
        "reinforced_glass_sideways": shaped(["GGG", "AGA", "GGG"], {"G": glass, "A": r("alloy")}, "reinforced_glass", 7),
        "reinforced_door": shaped(["SS", "SS", "SS"], {"S": r("reinforced_stone")}, "reinforced_door"),
        "rubber_sheet": shaped(["RRR", "RRR"], {"R": r("rubber")}, "rubber_sheet", 3),
        "scaffold": shaped(["PPP", " s ", "s s"], {"P": "#minecraft:planks", "s": "minecraft:stick"}, "scaffold", 16),
        "iron_scaffold": shaped(["PPP", " s ", "s s"], {"P": refined, "s": r("iron_fence")}, "iron_scaffold", 16),
        "luminator": shaped(["ICI", "GTG", "GGG"], {"I": refined, "C": r("insulated_copper_cable"), "G": glass, "T": r("tin_cable")},
                            "luminator", 8),
    }
    for name, recipe in recipes.items():
        write_json(out / f"{name}.json", recipe)


def treetap_item() -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    c = [rgba(p) for p in PALETTES["rubber_wood"]]
    fill(img, 2, 5, 9, 9, c[1])
    frame(img, 2, 5, 9, 9, c[0], c[3])
    fill(img, 10, 6, 14, 8, c[2])
    fill(img, 13, 9, 14, 10, c[3])
    fill(img, 4, 10, 5, 13, c[3])
    return img


# ------------------------------------------------ processing item art

def small_dust(pal, rng: random.Random) -> Image.Image:
    c = [rgba(p) for p in pal]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(9, 14):
        half = (y - 8) + 1
        for x in range(8 - half, 8 + half):
            if rng.random() < 0.85:
                img.putpixel((x, y), c[rng.randint(0, 3)])
    return img


def carbon_fibre() -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    c = [rgba(p) for p in PALETTES["carbon"]]
    for i, x in enumerate(range(3, 13, 2)):
        for y in range(2, 14):
            img.putpixel((x + (y // 4 + i) % 2, y), c[(y + i) % 3])
    return img


def carbon_mesh() -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    c = [rgba(p) for p in PALETTES["carbon"]]
    for y in range(2, 14):
        for x in range(2, 14):
            if x % 3 == 0 or y % 3 == 0:
                img.putpixel((x, y), c[0] if (x + y) % 2 else c[1])
    return img


def carbon_plate() -> Image.Image:
    img = item_plate(PALETTES["carbon"])
    c = [rgba(p) for p in PALETTES["carbon"]]
    for y in range(5, 11):
        for x in range(4, 12):
            if (x // 2 + y // 2) % 2:
                img.putpixel((x, y), c[2])
    return img


def alloy() -> Image.Image:
    img = item_plate(PALETTES["refined_iron"])
    fill(img, 3, 6, 12, 7, rgba(PALETTES["bronze"][1]))
    fill(img, 3, 9, 12, 9, rgba(PALETTES["tin"][1]))
    return img


def coal_ball(dark: bool) -> Image.Image:
    c = [rgba(p) for p in PALETTES["coal"]]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d < 6:
                img.putpixel((x, y), c[1] if d < 3 and x < 8 else c[2] if (x + y) % 3 else c[3])
    if dark:
        for y in range(16):
            for x in range(16):
                if 5 <= ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5 < 6:
                    img.putpixel((x, y), rgba("#6e6e6e"))
    return img


def coal_chunk() -> Image.Image:
    c = [rgba(p) for p in PALETTES["coal"]]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    fill(img, 3, 3, 12, 12, c[2])
    frame(img, 3, 3, 12, 12, c[0], c[3])
    for x, y in [(5, 5), (9, 6), (6, 9), (10, 10)]:
        fill(img, x, y, x + 1, y + 1, c[1])
    return img


# ------------------------------------------------ machine fronts

def light(img: Image.Image, active: bool) -> None:
    fill(img, 12, 2, 13, 3, rgba("#5dff6a" if active else "#2b3a2c"))


def processor_front(base: Image.Image, kind: str, active: bool) -> Image.Image:
    img = base.copy()
    dark, rim = rgba("#1c1c1c"), rgba("#d0d0d0")
    if kind in ("furnace", "electric"):
        fill(img, 4, 7, 11, 13, dark)
        frame(img, 3, 6, 12, 14, rgba("#3a3a3a"), rim)
        if active:
            hot = ["#ffd34d", "#ff7b1c"] if kind == "furnace" else ["#ff8a80", "#d63031"]
            for x in range(4, 12):
                h = 2 + (x * 5) % 3
                for y in range(14 - h, 14):
                    img.putpixel((x, y), rgba(hot[0] if y > 14 - h + 1 else hot[1]))
        if kind == "electric":
            fill(img, 4, 3, 11, 4, rgba("#b55a2e"))
    elif kind == "grinder":
        return shredder_front(base, 0, active)
    elif kind == "press":
        return press_front(base, 0, active)
    elif kind == "recycler":
        return recycler_front(base, 0, active)
    elif kind == "induction":
        cu = [rgba(c) for c in PALETTES["copper"]]
        fill(img, 4, 5, 11, 13, dark)
        frame(img, 3, 4, 12, 14, rgba("#3a3a3a"), rim)
        for y in (6, 9, 12):
            fill(img, 4, y, 11, y, cu[0] if active else cu[2])
        if active:
            for y, col in ((7, "#ff7b1c"), (8, "#ffd34d"), (10, "#ff7b1c"), (11, "#ffd34d")):
                fill(img, 4, y, 11, y, rgba(col))
    else:
        fill(img, 4, 4, 11, 8, dark)
        frame(img, 3, 3, 12, 9, rgba("#3a3a3a"), rim)
        fill(img, 7, 9, 8, 11, rgba("#5f656a"))
        if active:
            fill(img, 7, 12, 8, 13, rgba("#f0b429"))
    light(img, active)
    return img


STEEL = ["#2b3035", "#5f666c", "#8f969c", "#c3c9ce", "#eef2f4"]


def hazard(img: Image.Image, x0: int, x1: int, y: int, shift: int = 0) -> None:
    for x in range(x0, x1 + 1):
        img.putpixel((x, y), rgba("#f0b429" if ((x + y + shift) // 2) % 2 else "#1a1a1a"))


def shredder_front(base: Image.Image, step: int, active: bool) -> Image.Image:
    """Two counter-rotating toothed rollers that mesh in the middle."""
    img = base.copy()
    s = [rgba(p) for p in STEEL]
    fill(img, 2, 4, 13, 13, rgba("#141414"))
    frame(img, 1, 3, 14, 14, rgba("#3a3a3a"), rgba("#d0d0d0"))
    hazard(img, 2, 13, 4)
    hazard(img, 2, 13, 13)
    tooth, tip = (s[3], s[4]) if active else (s[2], s[3])

    def roller(y0: int, shift: int) -> None:
        for x in range(2, 14):
            rib = (x + shift) % 4 == 0
            img.putpixel((x, y0), s[2] if rib else s[3])
            img.putpixel((x, y0 + 1), s[0] if rib else s[1])
        for x in (2, 13):
            img.putpixel((x, y0), s[0])
            img.putpixel((x, y0 + 1), s[3])

    roller(5, step)
    roller(11, -step)
    for x in range(2, 14):
        phase = (x - 2 + step) % 4
        if phase < 3:
            img.putpixel((x, 7), tooth)
        if phase != 1:
            img.putpixel((x, 10), tooth)
        if phase == 1:
            img.putpixel((x, 8), tooth)
            img.putpixel((x, 9), tip)
        if phase == 3:
            img.putpixel((x, 8), tip)
            img.putpixel((x, 9), tooth)
    light(img, active)
    return img


def press_front(base: Image.Image, ext: int, active: bool) -> Image.Image:
    """Hydraulic press: cylinder, chrome rod and ram squeezing a block on a striped bed."""
    img = base.copy()
    s = [rgba(p) for p in STEEL]
    copper, copper_hi = rgba("#b87333"), rgba("#e0975a")
    fill(img, 2, 4, 13, 13, rgba("#141414"))
    frame(img, 1, 3, 14, 14, rgba("#3a3a3a"), rgba("#d0d0d0"))
    fill(img, 4, 4, 11, 4, s[3])
    fill(img, 4, 5, 11, 5, s[1])
    for x in (5, 10):
        img.putpixel((x, 4), s[4])
    for x in (2, 13):
        fill(img, x, 5, x, 11, copper)
        img.putpixel((x, 7), copper_hi)
    fill(img, 3, 5, 3, 5, copper)
    fill(img, 12, 5, 12, 5, copper)
    top = 7 + ext
    fill(img, 7, 6, 7, top - 1, s[4])
    fill(img, 8, 6, 8, top - 1, s[2])
    fill(img, 4, top, 11, top, s[3])
    fill(img, 4, top + 1, 11, top + 1, s[1])
    ore, ore_hi = rgba("#8a6d4a"), rgba("#b08d5e")
    if ext < 2:
        fill(img, 5, 10, 10, 11, ore)
        fill(img, 5, 10, 10, 10, ore_hi)
    else:
        fill(img, 4, 11, 11, 11, ore_hi)
        for x in (3, 12):
            img.putpixel((x, 11), s[2])
    fill(img, 3, 12, 12, 12, s[2])
    hazard(img, 2, 13, 13)
    light(img, active)
    return img


def recycler_front(base: Image.Image, step: int, active: bool) -> Image.Image:
    """Intake funnel dropping junk onto a chopper bar above a scrap bin."""
    img = base.copy()
    s = [rgba(p) for p in STEEL]
    fill(img, 2, 4, 13, 13, rgba("#141414"))
    frame(img, 1, 3, 14, 14, rgba("#3a3a3a"), rgba("#d0d0d0"))
    for i, y in enumerate(range(4, 9)):
        img.putpixel((2 + i, y), s[3])
        img.putpixel((13 - i, y), s[1])
    if active:
        junk = [rgba("#8a6d4a"), rgba("#a8a8a8"), rgba("#b55a2e")]
        for k, x in enumerate((7, 8, 7)):
            y = 4 + (step + k * 2 + k) % 5
            img.putpixel((x, y), junk[k])
    for x in range(2, 14):
        img.putpixel((x, 9), s[4] if (x + step) % 2 else s[1])
    scrap = [rgba(c) for c in ("#8a6d4a", "#6e757d", "#a8a8a8", "#b55a2e")]
    for x in range(3, 13):
        for y in (11, 12):
            if (x * 7 + y * 3) % 5:
                img.putpixel((x, y), scrap[(x + y * 2) % 4])
    for x in range(2, 14):
        img.putpixel((x, 13), rgba("#3fbf4f" if ((x + step) // 2) % 2 else "#1a1a1a"))
    light(img, active)
    return img


ANIMATED_FRONTS = {
    "grinder": (lambda base, i: shredder_front(base, i, True), [0, 1, 2, 3], 2),
    "press": (lambda base, i: press_front(base, i, True), [0, 0, 1, 2, 2, 1], 3),
    "recycler": (lambda base, i: recycler_front(base, i, True), [0, 1, 2, 3], 3),
}


def save_animated(frames, frametime: int, path: Path, interpolate: bool = False) -> None:
    w, h = frames[0].size
    strip = Image.new("RGBA", (w, h * len(frames)))
    for i, img in enumerate(frames):
        strip.paste(img, (0, h * i))
    save_png(strip, path)
    animation = {"frametime": frametime, "interpolate": True} if interpolate else {"frametime": frametime}
    write_json(path.with_name(path.name + ".mcmeta"), {"animation": animation})


# ------------------------------------------------ GUI art

def gui_big_slot(img: Image.Image, x: int, y: int) -> None:
    fill(img, x, y, x + 25, y + 25, (139, 139, 139, 255))
    frame(img, x, y, x + 25, y + 25, (55, 55, 55, 255), GUI_LIGHT)


def gui_bolt(img: Image.Image, x: int, y: int, lit: bool) -> None:
    col = (255, 220, 60, 255) if lit else (120, 120, 120, 255)
    shape = ["......####", ".....####.", "....####..", "...####...", "..#######.", ".#######..", "....###...",
             "...###....", "..###.....", "..##......", ".##.......", ".#........", "##........", "#........."]
    for yy, row in enumerate(shape):
        for xx, ch in enumerate(row):
            if ch == "#":
                img.putpixel((x + 2 + xx, y + yy), col)


def gui_progress(img: Image.Image, x: int, y: int, kind: int, full: bool) -> None:
    on = (255, 255, 255, 255) if full else (139, 139, 139, 255)
    edge = (85, 85, 85, 255)
    if kind == 0:
        fill(img, x, y + 6, x + 15, y + 10, on)
        for i in range(8):
            fill(img, x + 16 + i, y + 1 + i, x + 16 + i, y + 15 - i, on)
        return
    if kind == 1:
        for xx in range(24):
            h = 3 + (xx % 6 if xx % 12 < 6 else 5 - xx % 6)
            fill(img, x + xx, y + 8 - h // 2, x + xx, y + 8 + h // 2, on if xx % 3 else edge)
        return
    if kind == 4:
        for xx in range(24):
            h = 12 - 2 * (xx // 4)
            if xx % 4 != 3:
                fill(img, x + xx, y + 8 - h // 2, x + xx, y + 8 + h // 2, on)
        return
    if kind == 2:
        fill(img, x, y + 2, x + 23, y + 5, on)
        fill(img, x, y + 11, x + 23, y + 14, on)
        for xx in range(2, 24, 6):
            fill(img, x + xx, y + 6, x + xx + 1, y + 10, on)
        return
    for xx in range(24):
        h = 2 + abs((xx % 8) - 4)
        fill(img, x + xx, y + 8 - h, x + xx, y + 8 + h // 2, on)


def gui_xp_button(img: Image.Image, x: int, y: int) -> None:
    gui_button(img, x, y, 20, 20)
    for yy in range(20):
        for xx in range(20):
            if ((xx - 9.5) ** 2 + (yy - 9.5) ** 2) ** 0.5 < 4.5:
                img.putpixel((x + xx, y + yy), (130, 230, 60, 255) if xx < 10 and yy < 10 else (80, 180, 30, 255))


def gui_arrow(img: Image.Image, x: int, y: int, full: bool) -> None:
    gui_progress(img, x, y, 0, full)


def gui_upgrade_slots(img: Image.Image) -> None:
    for i in range(4):
        gui_slot(img, 151, 7 + 18 * i)


def processing_guis() -> None:
    out = ASSETS / "textures" / "gui"
    machine = gui_panel(176, 166)
    gui_slot(machine, 55, 16)
    gui_slot(machine, 55, 52)
    gui_big_slot(machine, 111, 30)
    gui_inventory(machine, 84)
    gui_upgrade_slots(machine)
    gui_bolt(machine, 56, 36, False)
    gui_bolt(machine, 176, 0, True)
    for kind in range(5):
        gui_progress(machine, 176, 14 + 17 * kind, kind, False)
        gui_progress(machine, 200, 14 + 17 * kind, kind, True)
    gui_xp_button(machine, 224, 0)
    save_png(machine, out / "machine.png")

    furnace = gui_panel(176, 166)
    gui_slot(furnace, 55, 16)
    gui_slot(furnace, 55, 52)
    gui_big_slot(furnace, 111, 30)
    gui_inventory(furnace, 84)
    gui_flame(furnace, 56, 36, False)
    gui_flame(furnace, 176, 0, True)
    gui_arrow(furnace, 80, 35, False)
    gui_arrow(furnace, 176, 14, True)
    gui_xp_button(furnace, 176, 31)
    save_png(furnace, out / "iron_furnace.png")

    induction = gui_panel(176, 166)
    for sx, sy in ((47, 17), (63, 17), (56, 53), (113, 35), (131, 35)):
        gui_slot(induction, sx - 1, sy - 1)
    gui_inventory(induction, 84)
    gui_bolt(induction, 56, 36, False)
    gui_bolt(induction, 176, 0, True)
    gui_arrow(induction, 80, 35, False)
    gui_arrow(induction, 176, 14, True)
    save_png(induction, out / "induction.png")


# ------------------------------------------------ wood models and blockstates

def model(name: str, data) -> None:
    write_json(ASSETS / "models" / "block" / f"{name}.json", data)


def blockstate(name: str, data) -> None:
    write_json(ASSETS / "blockstates" / f"{name}.json", data)


def item_def(name: str, model_ref: str, item_model=None) -> None:
    write_json(ASSETS / "items" / f"{name}.json", {"model": {"type": "minecraft:model", "model": model_ref}})
    write_json(ASSETS / "models" / "item" / f"{name}.json", item_model or {"parent": model_ref})


def flat_item(name: str, texture: str) -> None:
    write_json(ASSETS / "models" / "item" / f"{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": texture}})
    write_json(ASSETS / "items" / f"{name}.json", {"model": {"type": "minecraft:model", "model": rid(f"item/{name}")}})


def v(model_name: str, x: int = 0, y: int = 0, uvlock: bool = False):
    out = {"model": rid(f"block/{model_name}")}
    if x:
        out["x"] = x
    if y % 360:
        out["y"] = y % 360
    if uvlock:
        out["uvlock"] = True
    return out


def axis_variants(column: str, horizontal: str):
    return {"axis=y": v(column), "axis=z": v(horizontal, x=90), "axis=x": v(horizontal, x=90, y=90)}


def door_templates() -> None:
    """Self-contained door shapes, since the vanilla door templates were renamed in 1.19.3."""
    for half, tex, cap in (("bottom", "#bottom", "down"), ("top", "#top", "up")):
        for hinge in ("", "_hinge"):
            west, east = ([0, 0, 16, 16], [16, 0, 0, 16]) if not hinge else ([16, 0, 0, 16], [0, 0, 16, 16])
            model(f"template_door_{half}{hinge}", {"ambientocclusion": False, "textures": {"particle": tex}, "elements": [{
                "from": [0, 0, 0], "to": [3, 16, 16],
                "faces": {
                    cap: {"uv": [13, 0, 16, 16], "texture": tex, "cullface": cap},
                    "north": {"uv": [3, 0, 0, 16], "texture": tex, "cullface": "north"},
                    "south": {"uv": [0, 0, 3, 16], "texture": tex, "cullface": "south"},
                    "west": {"uv": west, "texture": tex, "cullface": "west"},
                    "east": {"uv": east, "texture": tex},
                }}]})


def wood_resources(lang: dict, rng: random.Random) -> None:
    blocks_dir, items_dir = ASSETS / "textures" / "block", ASSETS / "textures" / "item"
    side = bark(rng)
    save_png(side, blocks_dir / "rubber_log.png")
    save_png(log_top("bark"), blocks_dir / "rubber_log_top.png")
    save_png(resin_hole(side, False), blocks_dir / "rubber_log_dry.png")
    save_png(resin_hole(side, True), blocks_dir / "rubber_log_wet.png")
    stripped = planks()
    for y in range(16):
        for x in range(16):
            if x % 4 == 0:
                stripped.putpixel((x, y), rgba(PALETTES["rubber_wood"][2]))
    save_png(stripped, blocks_dir / "stripped_rubber_log.png")
    save_png(log_top("rubber_wood"), blocks_dir / "stripped_rubber_log_top.png")
    save_png(planks(), blocks_dir / "rubber_planks.png")
    save_png(leaves(rng), blocks_dir / "rubber_leaves.png")
    save_png(sapling(), blocks_dir / "rubber_sapling.png")
    save_png(door_half(True), blocks_dir / "rubber_door_top.png")
    save_png(door_half(False), blocks_dir / "rubber_door_bottom.png")
    save_png(trapdoor(), blocks_dir / "rubber_trapdoor.png")
    save_png(door_item(), items_dir / "rubber_door.png")

    b = lambda name: rid(f"block/{name}")
    # Logs: the resin hole states ignore the axis, like the original's.
    model("rubber_log", {"parent": "minecraft:block/cube_column", "textures": {"end": b("rubber_log_top"), "side": b("rubber_log")}})
    model("rubber_log_horizontal", {"parent": "minecraft:block/cube_column_horizontal", "textures": {"end": b("rubber_log_top"), "side": b("rubber_log")}})
    for wet in ("dry", "wet"):
        model(f"rubber_log_{wet}", {"parent": "minecraft:block/cube", "textures": {
            "particle": b("rubber_log"), "north": b(f"rubber_log_{wet}"), "south": b("rubber_log"), "east": b("rubber_log"),
            "west": b("rubber_log"), "up": b("rubber_log_top"), "down": b("rubber_log_top")}})
    plain = axis_variants("rubber_log", "rubber_log_horizontal")
    variants = {}
    for axis in ("x", "y", "z"):
        for state in RESIN_STATES:
            if state == "plain":
                variants[f"axis={axis},state=plain"] = plain[f"axis={axis}"]
            else:
                wet, facing = state.split("_")
                variants[f"axis={axis},state={state}"] = v(f"rubber_log_{wet}", y=HOLE_ROTATION[facing])
    blockstate("rubber_log", {"variants": variants})
    item_def("rubber_log", b("rubber_log"))

    model("stripped_rubber_log", {"parent": "minecraft:block/cube_column", "textures": {"end": b("stripped_rubber_log_top"), "side": b("stripped_rubber_log")}})
    model("stripped_rubber_log_horizontal", {"parent": "minecraft:block/cube_column_horizontal", "textures": {"end": b("stripped_rubber_log_top"), "side": b("stripped_rubber_log")}})
    blockstate("stripped_rubber_log", {"variants": axis_variants("stripped_rubber_log", "stripped_rubber_log_horizontal")})
    item_def("stripped_rubber_log", b("stripped_rubber_log"))
    for wood, tex in (("rubber_wood", "rubber_log"), ("stripped_rubber_wood", "stripped_rubber_log")):
        model(wood, {"parent": "minecraft:block/cube_column", "textures": {"end": b(tex), "side": b(tex)}})
        blockstate(wood, {"variants": axis_variants(wood, wood)})
        item_def(wood, b(wood))

    model("rubber_leaves", {"parent": "minecraft:block/cube_all", "render_type": "minecraft:cutout", "textures": {"all": b("rubber_leaves")}})
    blockstate("rubber_leaves", {"variants": {"": v("rubber_leaves")}})
    item_def("rubber_leaves", b("rubber_leaves"))
    model("rubber_sapling", {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": b("rubber_sapling")}})
    blockstate("rubber_sapling", {"variants": {"": v("rubber_sapling")}})
    flat_item("rubber_sapling", b("rubber_sapling"))

    p = b("rubber_planks")
    model("rubber_planks", {"parent": "minecraft:block/cube_all", "textures": {"all": p}})
    blockstate("rubber_planks", {"variants": {"": v("rubber_planks")}})
    item_def("rubber_planks", p)

    tex3 = {"bottom": p, "top": p, "side": p}
    model("rubber_stairs", {"parent": "minecraft:block/stairs", "textures": tex3})
    model("rubber_stairs_inner", {"parent": "minecraft:block/inner_stairs", "textures": tex3})
    model("rubber_stairs_outer", {"parent": "minecraft:block/outer_stairs", "textures": tex3})
    stairs = {}
    base = {"east": 0, "south": 90, "west": 180, "north": 270}
    for facing, y in base.items():
        for half in ("bottom", "top"):
            for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                m = "rubber_stairs" if shape == "straight" else f"rubber_stairs_{shape.split('_')[0]}"
                rot = y
                if shape.endswith("left") and half == "bottom":
                    rot = y - 90
                elif shape.endswith("right") and half == "top":
                    rot = y + 90
                x = 180 if half == "top" else 0
                stairs[f"facing={facing},half={half},shape={shape}"] = v(m, x=x, y=rot, uvlock=bool(x or rot % 360))
    blockstate("rubber_stairs", {"variants": stairs})
    item_def("rubber_stairs", b("rubber_stairs"))

    model("rubber_slab", {"parent": "minecraft:block/slab", "textures": tex3})
    model("rubber_slab_top", {"parent": "minecraft:block/slab_top", "textures": tex3})
    blockstate("rubber_slab", {"variants": {"type=bottom": v("rubber_slab"), "type=top": v("rubber_slab_top"), "type=double": v("rubber_planks")}})
    item_def("rubber_slab", b("rubber_slab"))

    model("rubber_fence_post", {"parent": "minecraft:block/fence_post", "textures": {"texture": p}})
    model("rubber_fence_side", {"parent": "minecraft:block/fence_side", "textures": {"texture": p}})
    model("rubber_fence_inventory", {"parent": "minecraft:block/fence_inventory", "textures": {"texture": p}})
    parts = [{"apply": v("rubber_fence_post")}]
    for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        parts.append({"when": {d: "true"}, "apply": v("rubber_fence_side", y=y, uvlock=True)})
    blockstate("rubber_fence", {"multipart": parts})
    item_def("rubber_fence", b("rubber_fence_inventory"))

    gates = {}
    for suffix, parent in (("", "template_fence_gate"), ("_open", "template_fence_gate_open"),
                           ("_wall", "template_fence_gate_wall"), ("_wall_open", "template_fence_gate_wall_open")):
        model(f"rubber_fence_gate{suffix}", {"parent": f"minecraft:block/{parent}", "textures": {"texture": p}})
    for facing, y in (("south", 0), ("west", 90), ("north", 180), ("east", 270)):
        for wall in ("false", "true"):
            for open_ in ("false", "true"):
                suffix = ("_wall" if wall == "true" else "") + ("_open" if open_ == "true" else "")
                gates[f"facing={facing},in_wall={wall},open={open_}"] = v(f"rubber_fence_gate{suffix}", y=y, uvlock=True)
    blockstate("rubber_fence_gate", {"variants": gates})
    item_def("rubber_fence_gate", b("rubber_fence_gate"))

    door_templates()
    for half in ("bottom", "top"):
        for hinge in ("", "_hinge"):
            model(f"rubber_door_{half}{hinge}", {"parent": rid(f"block/template_door_{half}{hinge}"), "render_type": "minecraft:cutout",
                                                  "textures": {"bottom": b("rubber_door_bottom"), "top": b("rubber_door_top")}})
    doors = {}
    for facing, y in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
        for half, name in (("lower", "bottom"), ("upper", "top")):
            doors[f"facing={facing},half={half},hinge=left,open=false"] = v(f"rubber_door_{name}", y=y)
            doors[f"facing={facing},half={half},hinge=left,open=true"] = v(f"rubber_door_{name}_hinge", y=y + 90)
            doors[f"facing={facing},half={half},hinge=right,open=false"] = v(f"rubber_door_{name}_hinge", y=y)
            doors[f"facing={facing},half={half},hinge=right,open=true"] = v(f"rubber_door_{name}", y=y + 270)
    door_states = {}
    for key, value in doors.items():
        for powered in ("false", "true"):
            door_states[f"{key},powered={powered}"] = value
    blockstate("rubber_door", {"variants": door_states})
    flat_item("rubber_door", rid("item/rubber_door"))

    for part in ("bottom", "top", "open"):
        model(f"rubber_trapdoor_{part}", {"parent": f"minecraft:block/template_orientable_trapdoor_{part}",
                                           "render_type": "minecraft:cutout", "textures": {"texture": b("rubber_trapdoor")}})
    traps = {}
    for facing, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for half in ("bottom", "top"):
            for open_ in ("false", "true"):
                if open_ == "true":
                    value = v("rubber_trapdoor_open", x=180, y=y + 180) if half == "top" else v("rubber_trapdoor_open", y=y)
                else:
                    value = v(f"rubber_trapdoor_{half}", y=y)
                for powered in ("false", "true"):
                    for water in ("false", "true"):
                        traps[f"facing={facing},half={half},open={open_},powered={powered},waterlogged={water}"] = value
    blockstate("rubber_trapdoor", {"variants": traps})
    item_def("rubber_trapdoor", b("rubber_trapdoor_bottom"))

    model("rubber_pressure_plate", {"parent": "minecraft:block/pressure_plate_up", "textures": {"texture": p}})
    model("rubber_pressure_plate_down", {"parent": "minecraft:block/pressure_plate_down", "textures": {"texture": p}})
    blockstate("rubber_pressure_plate", {"variants": {"powered=false": v("rubber_pressure_plate"), "powered=true": v("rubber_pressure_plate_down")}})
    item_def("rubber_pressure_plate", b("rubber_pressure_plate"))

    model("rubber_button", {"parent": "minecraft:block/button", "textures": {"texture": p}})
    model("rubber_button_pressed", {"parent": "minecraft:block/button_pressed", "textures": {"texture": p}})
    model("rubber_button_inventory", {"parent": "minecraft:block/button_inventory", "textures": {"texture": p}})
    buttons = {}
    for face, x in (("floor", 0), ("wall", 90), ("ceiling", 180)):
        for facing, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            for powered in ("false", "true"):
                rot = y + 180 if face == "ceiling" else y
                buttons[f"face={face},facing={facing},powered={powered}"] = v(
                    "rubber_button_pressed" if powered == "true" else "rubber_button", x=x, y=rot, uvlock=face == "wall")
    blockstate("rubber_button", {"variants": buttons})
    item_def("rubber_button", b("rubber_button_inventory"))

    for name, label in WOOD_LABELS.items():
        lang[f"block.{MOD}.{name}"] = label

    # Loot
    loot = DATA / "loot_table" / "blocks"
    for name in ("rubber_wood", "stripped_rubber_log", "stripped_rubber_wood", "rubber_sapling", "rubber_planks", "rubber_stairs",
                 "rubber_fence", "rubber_fence_gate", "rubber_trapdoor", "rubber_pressure_plate", "rubber_button"):
        write_json(loot / f"{name}.json", drops_self(name))
    log_loot = drops_self("rubber_log")
    log_loot["pools"].append({
        "rolls": 1.0, "bonus_rolls": 0.0,
        "entries": [{"type": "minecraft:item", "name": rid("resin")}],
        "conditions": [
            {"condition": "minecraft:inverted", "term": {"condition": "minecraft:block_state_property", "block": rid("rubber_log"),
                                                         "properties": {"state": "plain"}}},
            {"condition": "minecraft:table_bonus", "enchantment": "minecraft:fortune", "chances": [0.16666667, 0.18, 0.21, 0.25]},
        ],
    })
    write_json(loot / "rubber_log.json", log_loot)
    write_json(loot / "rubber_slab.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1.0, "bonus_rolls": 0.0,
        "entries": [{"type": "minecraft:item", "name": rid("rubber_slab"), "functions": [
            {"function": "minecraft:set_count", "count": 2.0, "add": False,
             "conditions": [{"condition": "minecraft:block_state_property", "block": rid("rubber_slab"), "properties": {"type": "double"}}]},
            {"function": "minecraft:explosion_decay"}]}]}]})
    door = drops_self("rubber_door")
    door["pools"][0]["conditions"].append({"condition": "minecraft:block_state_property", "block": rid("rubber_door"), "properties": {"half": "lower"}})
    write_json(loot / "rubber_door.json", door)
    silk = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [
        {"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
    shears = {"condition": "minecraft:match_tool", "predicate": {"items": ["minecraft:shears"]}}
    write_json(loot / "rubber_leaves.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1.0, "bonus_rolls": 0.0,
        "entries": [{"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "name": rid("rubber_leaves"), "conditions": [shears]},
            {"type": "minecraft:item", "name": rid("rubber_leaves"), "conditions": [silk]},
            {"type": "minecraft:item", "name": rid("rubber_sapling"), "conditions": [
                {"condition": "minecraft:survives_explosion"},
                {"condition": "minecraft:table_bonus", "enchantment": "minecraft:fortune",
                 "chances": [0.02857143, 0.032258064, 0.037037037, 0.05263158, 0.1]}]},
        ]}]}]})

    # Tags
    logs = [rid(n) for n in ("rubber_log", "rubber_wood", "stripped_rubber_log", "stripped_rubber_wood")]
    wood_tags = {
        "logs_that_burn": [f"#{MOD}:rubber_logs"], "leaves": [rid("rubber_leaves")], "saplings": [rid("rubber_sapling")],
        "planks": [rid("rubber_planks")], "wooden_stairs": [rid("rubber_stairs")], "wooden_slabs": [rid("rubber_slab")],
        "wooden_fences": [rid("rubber_fence")], "fence_gates": [rid("rubber_fence_gate")], "wooden_doors": [rid("rubber_door")],
        "wooden_trapdoors": [rid("rubber_trapdoor")], "wooden_buttons": [rid("rubber_button")],
        "wooden_pressure_plates": [rid("rubber_pressure_plate")],
    }
    for kind in ("block", "item"):
        tag(f"{MOD}/tags/{kind}/rubber_logs.json", logs)
        for name, values in wood_tags.items():
            tag(f"minecraft/tags/{kind}/{name}.json", values)
    axe = logs + [rid(n) for n in WOOD_SET]
    tag("minecraft/tags/block/mineable/axe.json", axe)
    tag("minecraft/tags/block/mineable/hoe.json", [rid("rubber_leaves")])

    # Recipes
    out = DATA / "recipe"
    pl = rid("rubber_planks")
    recipes = {
        "rubber_planks": shapeless([f"#{MOD}:rubber_logs"], "rubber_planks", 4, "building"),
        "rubber_wood": shaped(["LL", "LL"], {"L": rid("rubber_log")}, "rubber_wood", 3, "building"),
        "stripped_rubber_wood": shaped(["LL", "LL"], {"L": rid("stripped_rubber_log")}, "stripped_rubber_wood", 3, "building"),
        "rubber_slab": shaped(["PPP"], {"P": pl}, "rubber_slab", 6, "building"),
        "rubber_stairs": shaped(["P  ", "PP ", "PPP"], {"P": pl}, "rubber_stairs", 4, "building"),
        "rubber_fence": shaped(["PSP", "PSP"], {"P": pl, "S": "minecraft:stick"}, "rubber_fence", 3),
        "rubber_fence_gate": shaped(["SPS", "SPS"], {"P": pl, "S": "minecraft:stick"}, "rubber_fence_gate", 1, "redstone"),
        "rubber_pressure_plate": shaped(["PP"], {"P": pl}, "rubber_pressure_plate", 1, "redstone"),
        "rubber_button": shapeless([pl], "rubber_button", 1, "redstone"),
        "rubber_door": shaped(["PP", "PP", "PP"], {"P": pl}, "rubber_door", 3, "redstone"),
        "rubber_trapdoor": shaped(["PPP", "PPP"], {"P": pl}, "rubber_trapdoor", 2, "redstone"),
        "treetap": shaped([" P ", "PPP", "P  "], {"P": "#minecraft:planks"}, "treetap", 1, "equipment"),
    }
    for name, recipe in recipes.items():
        write_json(out / f"{name}.json", recipe)

    # Worldgen
    trunk = [{"data": {"Name": rid("rubber_log")}, "weight": 16}] + [
        {"data": {"Name": rid("rubber_log"), "Properties": {"state": f"wet_{d}"}}, "weight": 1} for d in ("north", "east", "south", "west")]
    write_json(DATA / "worldgen" / "configured_feature" / "rubber_tree.json", {"type": "minecraft:tree", "config": {
        "decorators": [],
        "dirt_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:dirt"}},
        "foliage_placer": {"type": "minecraft:blob_foliage_placer", "radius": 2, "offset": 0, "height": 3},
        "foliage_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": rid("rubber_leaves")}},
        "force_dirt": False,
        "ignore_vines": True,
        "minimum_size": {"type": "minecraft:two_layers_feature_size", "limit": 1, "lower_size": 0, "upper_size": 1},
        "trunk_placer": {"type": "minecraft:straight_trunk_placer", "base_height": 4, "height_rand_a": 4, "height_rand_b": 0},
        "trunk_provider": {"type": "minecraft:weighted_state_provider", "entries": trunk},
    }})
    survive = {"type": "minecraft:block_predicate_filter", "predicate": {
        "type": "minecraft:would_survive", "state": {"Name": rid("rubber_sapling"), "Properties": {"stage": "0"}}}}
    for biome, count, rarity, depth in (("forest", 1, 2, 0), ("jungle", 1, 2, 0), ("swamp", 2, 4, 2)):
        write_json(DATA / "worldgen" / "placed_feature" / f"trees_rubber_{biome}.json", {"feature": rid("rubber_tree"), "placement": [
            {"type": rid("config_count"), "ore": "rubber_tree", "count": count},
            {"type": "minecraft:in_square"},
            {"type": "minecraft:rarity_filter", "chance": rarity},
            {"type": "minecraft:surface_water_depth_filter", "max_water_depth": depth},
            {"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR"},
            {"type": "minecraft:biome"},
            survive,
        ]})
    for biome, biomes in (("forest", "#minecraft:is_forest"), ("jungle", "#minecraft:is_jungle"),
                          ("swamp", ["minecraft:swamp", "minecraft:mangrove_swamp"])):
        write_json(DATA / "neoforge" / "biome_modifier" / f"rubber_trees_{biome}.json", {
            "type": "neoforge:add_features", "biomes": biomes, "features": rid(f"trees_rubber_{biome}"), "step": "vegetal_decoration"})


def processing_resources(lang: dict, rng: random.Random) -> None:
    items_dir, blocks_dir = ASSETS / "textures" / "item", ASSETS / "textures" / "block"
    art = {}
    for d in DUSTS:
        art[f"{d}_dust"] = (item_dust(PALETTES[d], rng), f"{DUST_NAMES[d]} Dust")
    art.update({
        "small_iron_dust": (small_dust(PALETTES["iron"], rng), "Small Pile of Iron Dust"),
        "carbon_fibre": (carbon_fibre(), "Raw Carbon Fibre"),
        "carbon_mesh": (carbon_mesh(), "Raw Carbon Mesh"),
        "carbon_plate": (carbon_plate(), "Carbon Plate"),
        "alloy": (alloy(), "Advanced Alloy"),
        "coal_ball": (coal_ball(False), "Coal Ball"),
        "coal_block": (coal_ball(True), "Compressed Coal Ball"),
        "coal_chunk": (coal_chunk(), "Coal Chunk"),
        "industrial_diamond": (item_crystal(["#ffffff", "#d6dbe0", "#a9b0b8", "#6e757d"]), "Industrial Diamond"),
        "treetap": (treetap_item(), "Treetap"),
    })
    for name, (img, label) in art.items():
        save_png(img, items_dir / f"{name}.png")
        parent = "minecraft:item/handheld" if name == "treetap" else "minecraft:item/generated"
        write_json(ASSETS / "models" / "item" / f"{name}.json", {"parent": parent, "textures": {"layer0": rid(f"item/{name}")}})
        write_json(ASSETS / "items" / f"{name}.json", {"model": {"type": "minecraft:model", "model": rid(f"item/{name}")}})
        lang[f"item.{MOD}.{name}"] = label

    pickaxe = []
    for name, label, pal, kind in PROCESSORS:
        base = metal_block(PALETTES[pal])
        side, top = f"{name}_side", f"{name}_top"
        save_png(input_dots(base), blocks_dir / f"{side}.png")
        save_png(base, blocks_dir / f"{top}.png")
        save_png(processor_front(base, kind, False), blocks_dir / f"{name}_front.png")
        if kind in ANIMATED_FRONTS:
            draw, steps, frametime = ANIMATED_FRONTS[kind]
            save_animated([draw(base, i) for i in steps], frametime, blocks_dir / f"{name}_front_active.png")
        else:
            save_png(processor_front(base, kind, True), blocks_dir / f"{name}_front_active.png")
        write_json(ASSETS / "models" / "block" / f"{name}.json", cube_model(f"{name}_front", side, top, top))
        write_json(ASSETS / "models" / "block" / f"{name}_active.json", cube_model(f"{name}_front_active", side, top, top))
        write_json(ASSETS / "blockstates" / f"{name}.json", facing_variants(name, True, f"{name}_active"))
        item_def(name, rid(f"block/{name}"))
        lang[f"block.{MOD}.{name}"] = label
        pickaxe.append(rid(name))
    processing_guis()
    lang["gui.industriallegacy.collect_experience"] = "Collect experience"

    # Tags
    for d in DUSTS:
        tag(f"c/tags/item/dusts/{d}.json", [rid(f"{d}_dust")])
    tag("c/tags/item/dusts.json", [f"#c:dusts/{d}" for d in DUSTS])
    tag("c/tags/item/plates/carbon.json", [rid("carbon_plate")])
    tag("c/tags/item/plates.json", ["#c:plates/carbon"])
    existing = json.loads((RES / "data" / "minecraft" / "tags" / "block" / "mineable" / "pickaxe.json").read_text(encoding="utf-8"))["values"]
    tag("minecraft/tags/block/mineable/pickaxe.json", existing + pickaxe)

    # Crafting and smelting
    out = DATA / "recipe"
    r = rid
    recipes = {
        "macerator": shaped(["FFF", "SMS", " C "], {"F": "minecraft:flint", "S": "minecraft:cobblestone", "M": r("machine"), "C": r("circuit")}, "macerator"),
        "compressor": shaped(["S S", "SMS", "SCS"], {"S": "minecraft:stone", "M": r("machine"), "C": r("circuit")}, "compressor"),
        "extractor": shaped(["TMT", "TCT"], {"T": r("treetap"), "M": r("machine"), "C": r("circuit")}, "extractor"),
        "electric_furnace": shaped([" C ", "RFR"], {"C": r("circuit"), "R": "minecraft:redstone", "F": r("iron_furnace")}, "electric_furnace"),
        "iron_furnace": shaped(["III", "I I", "III"], {"I": "minecraft:iron_ingot"}, "iron_furnace"),
        "iron_furnace_from_furnace": shaped([" I ", "I I", "IFI"], {"I": "minecraft:iron_ingot", "F": "minecraft:furnace"}, "iron_furnace"),
        "carbon_fibre": shaped(["CC", "CC"], {"C": "#c:dusts/coal"}, "carbon_fibre"),
        "carbon_mesh": shapeless([r("carbon_fibre"), r("carbon_fibre")], "carbon_mesh"),
        "coal_ball": shaped(["CCC", "CFC", "CCC"], {"C": "#c:dusts/coal", "F": "minecraft:flint"}, "coal_ball"),
        "coal_chunk": shaped(["###", "#O#", "###"], {"#": r("coal_block"), "O": "minecraft:obsidian"}, "coal_chunk"),
        "coal_chunk_from_iron_block": shaped(["###", "#O#", "###"], {"#": r("coal_block"), "O": "minecraft:iron_block"}, "coal_chunk"),
        "coal_chunk_from_bricks": shaped(["###", "#O#", "###"], {"#": r("coal_block"), "O": "minecraft:bricks"}, "coal_chunk"),
        "bronze_dust_from_mixing": shapeless(["#c:dusts/tin", "#c:dusts/copper", "#c:dusts/copper", "#c:dusts/copper"], "bronze_dust", 2),
        "small_iron_dust": shaped(["CTC", "TCT", "CTC"], {"C": "#c:dusts/copper", "T": "#c:dusts/tin"}, "small_iron_dust"),
        "small_iron_dust_2": shaped(["TCT", "CTC", "TCT"], {"C": "#c:dusts/copper", "T": "#c:dusts/tin"}, "small_iron_dust"),
        "iron_dust": shapeless([r("small_iron_dust"), r("small_iron_dust")], "iron_dust"),
        "jungle_log_from_rubber_log": cooking("smelting", r("rubber_log"), "minecraft:jungle_log", 0.1, "jungle_log"),
    }
    for name, recipe in recipes.items():
        write_json(out / f"{name}.json", recipe)
    for d, ingot in DUST_INGOT.items():
        write_json(out / f"{ingot.split(':')[1]}_from_{d}_dust.json", cooking("smelting", r(f"{d}_dust"), ingot, 0.0, ingot.split(":")[1]))

    machine_table()


# ------------------------------------------------ machines II

UPGRADES = [("overclocker", "Overclocker Upgrade"), ("transformer", "Transformer Upgrade"),
            ("energy_storage", "Energy Storage Upgrade")]


def blank() -> Image.Image:
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def scrap_item() -> Image.Image:
    """A heap of bent offcuts: steel, rusty iron and copper."""
    img = blank()
    cols = [rgba(c) for c in ("#d0d0d0", "#8f969c", "#5f656a", "#b55a2e", "#7d3a1c", "#e0814f")]
    rows = ["......4.....", "....0.43.1..", "...01223.11.", "..1122343221", ".512234532211", "11223445322110",
            "1222334432221", "..2233322..."]
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                img.putpixel((1 + x, 5 + y), cols[int(ch)])
    return img


def scrap_box_item() -> Image.Image:
    img = scrap_item().crop((1, 6, 15, 12))
    out = blank()
    out.alpha_composite(img, (1, 0))
    card, card_hi, card_lo = rgba("#c9a26b"), rgba("#e3c99a"), rgba("#86643a")
    fill(out, 2, 6, 13, 14, card)
    frame(out, 2, 6, 13, 14, card_hi, card_lo)
    fill(out, 1, 5, 4, 6, card_hi)
    fill(out, 11, 5, 14, 6, card_hi)
    fill(out, 7, 7, 8, 14, rgba("#d6c08a"))
    return out


def tool_box_item() -> Image.Image:
    img = blank()
    c = [rgba(p) for p in PALETTES["bronze"]]
    fill(img, 5, 2, 10, 2, c[3])
    fill(img, 5, 2, 5, 4, c[3])
    fill(img, 10, 2, 10, 4, c[3])
    fill(img, 2, 5, 13, 13, c[1])
    frame(img, 2, 5, 13, 13, c[0], c[3])
    fill(img, 2, 7, 13, 7, c[3])
    fill(img, 7, 6, 8, 8, rgba("#5f656a"))
    return img


def upgrade_item(kind: str) -> Image.Image:
    img = blank()
    fill(img, 2, 2, 13, 12, rgba("#3a3f45"))
    frame(img, 2, 2, 13, 12, rgba("#8f969c"), rgba("#1e2226"))
    for x in range(4, 13, 2):
        fill(img, x, 13, x, 14, rgba("#d4a017"))
    if kind == "overclocker":
        for i in range(4):
            for ox in (4, 8):
                img.putpixel((ox + i, 4 + i), rgba("#7fe0ff"))
                img.putpixel((ox + i, 10 - i), rgba("#7fe0ff"))
        img.putpixel((7, 7), rgba("#ffffff"))
        img.putpixel((11, 7), rgba("#ffffff"))
    elif kind == "transformer":
        fill(img, 7, 4, 8, 10, rgba("#a8a8a8"))
        for y in range(4, 11):
            fill(img, 5, y, 6, y, rgba("#e0814f" if y % 2 else "#b55a2e"))
            fill(img, 9, y, 10, y, rgba("#e0814f" if y % 2 else "#b55a2e"))
    elif kind == "energy_storage":
        fill(img, 7, 3, 8, 3, rgba("#c9d3da"))
        fill(img, 5, 4, 10, 10, rgba("#2b2b2b"))
        frame(img, 5, 4, 10, 10, rgba("#8f969c"), rgba("#5f656a"))
        fill(img, 6, 7, 9, 9, rgba("#5dff6a"))
    return img


def machines2_resources(lang: dict, rng: random.Random) -> None:
    items_dir = ASSETS / "textures" / "item"
    art = {
        "scrap": (scrap_item(), "Scrap"),
        "scrap_box": (scrap_box_item(), "Scrap Box"),
        "tool_box": (tool_box_item(), "Tool Box"),
    }
    for kind, label in UPGRADES:
        art[f"{kind}_upgrade"] = (upgrade_item(kind), label)
    for name, (img, label) in art.items():
        save_png(img, items_dir / f"{name}.png")
        write_json(ASSETS / "models" / "item" / f"{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": rid(f"item/{name}")}})
        write_json(ASSETS / "items" / f"{name}.json", {"model": {"type": "minecraft:model", "model": rid(f"item/{name}")}})
        lang[f"item.{MOD}.{name}"] = label

    t = f"tooltip.{MOD}"
    lang.update({
        f"{t}.upgrade.overclocker.time": "Decrease process time to %1$s%%",
        f"{t}.upgrade.overclocker.power": "Increase power to %1$s%%",
        f"{t}.upgrade.transformer": "Increase energy input tier by %1$s",
        f"{t}.upgrade.storage": "Increase energy storage by %1$s EU",
    })

    tag("c/tags/item/chests/wooden.json", ["minecraft:chest", "minecraft:trapped_chest"])
    out = DATA / "recipe"
    r = rid
    recipes = {
        "recycler": shaped([" G ", "DMD", "IDI"], {"G": "minecraft:glowstone_dust", "D": "minecraft:dirt", "M": r("compressor"),
                                                  "I": "#c:ingots/refined_iron"}, "recycler"),
        "tool_box": shaped(["ICI", "III"], {"C": "#c:chests/wooden", "I": "#c:ingots/refined_iron"}, "tool_box"),
        "scrap_box": shaped(["SSS", "SSS", "SSS"], {"S": r("scrap")}, "scrap_box"),
        "energy_storage_upgrade": shaped(["www", "WBW", "wEw"], {"w": "#minecraft:planks", "W": r("insulated_copper_cable"),
                                                                "B": r("re_battery"), "E": r("circuit")}, "energy_storage_upgrade"),
        "overclocker_upgrade": shaped(["CCC", "WEW"], {"C": r("coolant_cell"), "W": r("insulated_copper_cable"), "E": r("circuit")},
                                      "overclocker_upgrade"),
        "transformer_upgrade": shaped(["GGG", "WTW", "GEG"], {"G": "minecraft:glass", "W": r("double_insulated_gold_cable"),
                                                             "T": r("mv_transformer"), "E": r("circuit")}, "transformer_upgrade"),
    }
    for name, recipe in recipes.items():
        write_json(out / f"{name}.json", recipe)


def machine_id(text: str) -> str:
    text = text.strip()
    if text == "#c:gems/diamond":
        return "minecraft:diamond"
    return text.replace("ic2:", f"{MOD}:")


def counted(text: str):
    text = text.strip()
    head, sep, count = text.rpartition("x")
    if sep and count.isdigit() and head:
        return machine_id(head), int(count)
    return machine_id(text), 1


def machine_table() -> None:
    """Writes the table MachineRecipes reads, from scripts/machine_recipes.txt."""
    table = {m: [] for m in ("macerator", "compressor", "extractor")}
    for line in (ROOT / "scripts" / "machine_recipes.txt").read_text(encoding="utf-8").splitlines():
        if not line.strip() or line.startswith("#"):
            continue
        head, recipe = line.split(" : ", 1)
        machine, _ = head.split()
        source, result = recipe.split(" -> ")
        item, count = counted(source)
        entry = {"in": item, "out": list(counted(result))}
        if count > 1:
            entry["count"] = count
        table[machine].append(entry)
    write_json(RES / MOD / "machine_recipes.json", table)
    print(", ".join(f"{len(v)} {k}" for k, v in table.items()) + " machine recipes")


# ---------------------------------------------------------------- legacy ports
# Before 1.17 there is no deepslate or raw ore: ores drop themselves and smelt into ingots.

LEGACY_BLOCKS = [f"{m}_ore" for m, _, _ in ORES] + [f"{m}_block" for m, _, _ in STORAGE]
LEGACY_ITEMS = [i for i, _, _ in INGOTS]
ORE_DICT = {"refined_iron_ingot": "ingotRefinedIron", "tin_ingot": "ingotTin", "bronze_ingot": "ingotBronze",
            "silver_ingot": "ingotSilver", "uranium_ingot": "ingotUranium"}


def copy_textures(dest: Path, block_dir: str, item_dir: str) -> None:
    import shutil
    for b in LEGACY_BLOCKS:
        (dest / block_dir).mkdir(parents=True, exist_ok=True)
        shutil.copyfile(ASSETS / "textures" / "block" / f"{b}.png", dest / block_dir / f"{b}.png")
    for i in LEGACY_ITEMS:
        (dest / item_dir).mkdir(parents=True, exist_ok=True)
        shutil.copyfile(ASSETS / "textures" / "item" / f"{i}.png", dest / item_dir / f"{i}.png")


def legacy_lang(lang: dict, prefix_block: str, prefix_item: str, suffix: str) -> list:
    lines = [f"itemGroup.{MOD}=Industrial Legacy"]
    for b in LEGACY_BLOCKS:
        lines.append(f"{prefix_block}.{MOD}.{b}{suffix}={lang[f'block.{MOD}.{b}']}")
    for i in LEGACY_ITEMS:
        lines.append(f"{prefix_item}.{MOD}.{i}{suffix}={lang[f'item.{MOD}.{i}']}")
    return lines


def port_116(lang: dict, port: str, fabric: bool) -> None:
    res = ROOT / "ports" / port / "src" / "main" / "resources"
    assets, data = res / "assets" / MOD, res / "data" / MOD
    copy_textures(assets / "textures", "block", "item")
    write_json(assets / "lang" / "en_us.json",
               {k: v for k, v in lang.items() if k.split(".")[-1] in LEGACY_BLOCKS + LEGACY_ITEMS or k.startswith("itemGroup")})
    for b in LEGACY_BLOCKS:
        write_json(assets / "blockstates" / f"{b}.json", {"variants": {"": {"model": rid(f"block/{b}")}}})
        write_json(assets / "models" / "block" / f"{b}.json",
                   {"parent": "minecraft:block/cube_all", "textures": {"all": rid(f"block/{b}")}})
        write_json(assets / "models" / "item" / f"{b}.json", {"parent": rid(f"block/{b}")})
        write_json(data / "loot_tables" / "blocks" / f"{b}.json", drops_self(b))
    for i in LEGACY_ITEMS:
        write_json(assets / "models" / "item" / f"{i}.json",
                   {"parent": "minecraft:item/generated", "textures": {"layer0": rid(f"item/{i}")}})

    def ingot_tag(metal):
        return f"c:{metal}_ingots" if fabric else f"forge:ingots/{metal}"

    for metal, _, _ in ORES:
        for kind, time in (("smelting", 200), ("blasting", 100)):
            write_json(data / "recipes" / f"{metal}_ingot_from_{kind}_{metal}_ore.json", {
                "type": f"minecraft:{kind}", "group": f"{metal}_ingot",
                "ingredient": {"item": rid(f"{metal}_ore")}, "result": rid(f"{metal}_ingot"),
                "experience": 0.5, "cookingtime": time})
    write_json(data / "recipes" / "refined_iron_ingot.json", {
        "type": "minecraft:smelting", "group": "refined_iron_ingot", "ingredient": {"item": "minecraft:iron_ingot"},
        "result": rid("refined_iron_ingot"), "experience": 0.0, "cookingtime": 200})
    for metal, _, _ in STORAGE:
        write_json(data / "recipes" / f"{metal}_block.json", {
            "type": "minecraft:crafting_shaped", "pattern": ["###", "###", "###"],
            "key": {"#": {"tag": ingot_tag(metal)}}, "result": {"item": rid(f"{metal}_block")}})
        if metal not in NO_UNCRAFT:
            write_json(data / "recipes" / f"{metal}_ingot_from_{metal}_block.json", {
                "type": "minecraft:crafting_shapeless", "ingredients": [{"item": rid(f"{metal}_block")}],
                "result": {"item": rid(f"{metal}_ingot"), "count": 9}})

    ns = "c" if fabric else "forge"
    tags = res / "data" / ns / "tags"
    for kind in ("blocks", "items"):
        for metal, _, _ in ORES:
            name = f"{metal}_ores" if fabric else f"ores/{metal}"
            tag_file(tags / kind / f"{name}.json", [rid(f"{metal}_ore")])
        for metal, _, _ in STORAGE:
            name = f"{metal}_blocks" if fabric else f"storage_blocks/{metal}"
            tag_file(tags / kind / f"{name}.json", [rid(f"{metal}_block")])
    for ingot, metal in ((i, i[:-6]) for i in ORE_DICT):
        tag_file(tags / "items" / (f"{metal}_ingots.json" if fabric else f"ingots/{metal}.json"), [rid(ingot)])
    write_json(res / "pack.mcmeta", {"pack": {"description": "${mod_id} resources" if not fabric else f"{MOD} resources",
                                              "pack_format": 6}})


def tag_file(path: Path, values) -> None:
    write_json(path, {"replace": False, "values": values})


def port_1122(lang: dict) -> None:
    res = ROOT / "ports" / "1.12.2" / "src" / "main" / "resources"
    assets = res / "assets" / MOD
    copy_textures(assets / "textures", "blocks", "items")
    (assets / "lang").mkdir(parents=True, exist_ok=True)
    (assets / "lang" / "en_us.lang").write_text("\n".join(legacy_lang(lang, "tile", "item", ".name")) + "\n", encoding="utf-8")
    for b in LEGACY_BLOCKS:
        write_json(assets / "blockstates" / f"{b}.json", {"variants": {"normal": {"model": f"{MOD}:{b}"}, "inventory": {"model": f"{MOD}:{b}"}}})
        write_json(assets / "models" / "block" / f"{b}.json", {"parent": "block/cube_all", "textures": {"all": f"{MOD}:blocks/{b}"}})
        write_json(assets / "models" / "item" / f"{b}.json", {"parent": f"{MOD}:block/{b}"})
    for i in LEGACY_ITEMS:
        write_json(assets / "models" / "item" / f"{i}.json", {"parent": "item/generated", "textures": {"layer0": f"{MOD}:items/{i}"}})
    for metal, _, _ in STORAGE:
        write_json(assets / "recipes" / f"{metal}_block.json", {
            "type": "forge:ore_shaped", "pattern": ["###", "###", "###"],
            "key": {"#": {"type": "forge:ore_dict", "ore": ORE_DICT[f"{metal}_ingot"]}},
            "result": {"item": f"{MOD}:{metal}_block"}})
        if metal not in NO_UNCRAFT:
            write_json(assets / "recipes" / f"{metal}_ingot_from_{metal}_block.json", {
                "type": "minecraft:crafting_shapeless", "ingredients": [{"item": f"{MOD}:{metal}_block"}],
                "result": {"item": f"{MOD}:{metal}_ingot", "count": 9}})


def port_1710(lang: dict) -> None:
    res = ROOT / "ports" / "1.7.10" / "src" / "main" / "resources"
    assets = res / "assets" / MOD
    copy_textures(assets / "textures", "blocks", "items")
    (assets / "lang").mkdir(parents=True, exist_ok=True)
    (assets / "lang" / "en_US.lang").write_text("\n".join(legacy_lang(lang, "tile", "item", ".name")) + "\n", encoding="utf-8")


def legacy(lang: dict) -> None:
    port_116(lang, "1.16.5", fabric=False)
    port_116(lang, "1.16.5-fabric", fabric=True)
    port_1122(lang)
    port_1710(lang)
    print("legacy ports written")


# ---------------------------------------------------------------- bronze tools and armor

WOOD_HANDLE = ["#9a6a3a", "#6e4a26", "#4a3018"]


def bronze_tool(kind: str) -> Image.Image:
    b = PALETTES["bronze"]

    def handle(u, v, end):
        if 1.5 <= u < end and -0.5 <= v <= 0:
            return WOOD_HANDLE[0] if v < 0 else WOOD_HANDLE[1]
        return None

    def paint(u, v):
        x, y = u + v, 15 - u + v
        if kind == "sword":
            if 3.5 <= u < 4.5 and abs(v) <= 2:
                return b[2] if v > 0 else b[1]
            if 4.5 <= u <= 14 and abs(v) <= 0.5 and not (u > 13.5 and v != 0):
                return b[0] if v < 0 else b[1] if v == 0 else b[2]
            if 1.5 <= u < 2 and abs(v) <= 0.5:
                return b[2]
            return handle(u, v, 3.5)
        if kind == "pickaxe":
            r = math.hypot(x + 0.5 - 1.5, y + 0.5 - 14.5)
            if abs(r - 11.4) <= 1.35 - 0.19 * abs(v) and abs(v) <= 5.5:
                return b[0] if r > 11.8 else b[1] if r > 10.8 else b[2]
            return handle(u, v, 11)
        if kind == "axe":
            lo, hi = (9.0, 13.0) if v <= -3.5 else (9.5, 12.5)
            if -5 <= v <= -1 and lo <= u <= hi:
                return b[0] if v <= -4 else b[1] if v <= -2 else b[2]
            return handle(u, v, 13)
        if kind == "shovel":
            w = 1.5 if u < 13 else 1.0 if u < 14 else 0.0
            if 9 <= u <= 14 and abs(v) <= w:
                return b[0] if v < 0 else b[1] if v == 0 else b[2]
            return handle(u, v, 9)
        if 7 <= x <= 12 and 2 <= y <= 3:
            return b[0] if y == 2 else b[2]
        return handle(u, v, 12.5)
    return diag_tool(paint)


ARMOR_ICONS = {
    "helmet": ["", "", "", "....dddddddd....", "...dabbbbbbcd...", "..dabbbbbbbbcd..", "..dabbbbbbbbcd..",
               "..dabddddddbcd..", "..dacd....dbcd..", "..dbd......dcd..", "..dd........dd.."],
    "chestplate": ["", "..ddd......ddd..", ".dabbd....dbbcd.", ".dabbbddddbbbcd.", ".dabbbbbbbbbbcd.", ".ddabbbbbbbbcdd.",
                   "...dabbbbbbcd...", "...dabbbbbbcd...", "...dabbccbbcd...", "...dabbbbbbcd...", "...dabbbbbbcd...",
                   "...dabbbbbbcd...", "...dddddddddd..."],
    "leggings": ["", "", "...dddddddddd...", "...dabbbbbbcd...", "...dcccccccdd...", "...dabbddabcd...", "...dabd..dabd...",
                 "...dabd..dabd...", "...dabd..dabd...", "...dabd..dabd...", "...dabd..dabd...", "...dabd..dabd...",
                 "...dddd..dddd..."],
    "boots": ["", "", "", "", "", "", "...dddd..dddd...", "...dabd..dabd...", "...dabd..dabd...", "..dabbd..dabbd..",
              ".dabbbd..dabbbd.", ".dcccdd..dcccdd.", ".dddddd..dddddd."],
}


def bronze_armor_icon(piece: str) -> Image.Image:
    b = PALETTES["bronze"]
    cols = {"a": rgba(b[0]), "b": rgba(b[1]), "c": rgba(b[2]), "d": rgba(b[3])}
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(ARMOR_ICONS[piece]):
        for x, ch in enumerate(row):
            if ch in cols:
                img.putpixel((x, y), cols[ch])
    return img


def uv_box(img: Image.Image, u: int, v: int, w: int, h: int, d: int, paint) -> None:
    """Paints a model cuboid's six faces where the texture puts them; paint(face, x, y, fw, fh)
    returns a colour or None for each pixel of a face."""
    faces = {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
             "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + d + w + d, v + d, w, h)}
    for face, (fx, fy, fw, fh) in faces.items():
        for y in range(fh):
            for x in range(fw):
                col = paint(face, x, y, fw, fh)
                if col is not None:
                    img.putpixel((fx + x, fy + y), col)


def bronze_plate(rng: random.Random):
    """Bronze plating: a darker rim on each face, light along its top and a little hammering."""
    b = [hex_rgb(c) for c in PALETTES["bronze"]]

    def tone(face, x, y, fw, fh):
        if x == 0 or y == 0 or x == fw - 1 or y == fh - 1:
            base = b[2] if y == fh - 1 or x == fw - 1 else b[1]
        else:
            base = b[0] if y == 1 and face != "bottom" else b[1]
        return shade(base, rng.randint(-8, 8)) + (255,)
    return tone


def bronze_armor_layers() -> tuple:
    rng = random.Random("bronze_armor")
    tone = bronze_plate(rng)
    outer = Image.new("RGBA", (64, 32), (0, 0, 0, 0))

    def helmet(face, x, y, fw, fh):
        if face == "front" and 3 <= y and 1 <= x <= 6 and not (x in (3, 4) and y <= 5):
            return None
        if face == "bottom":
            return None
        return tone(face, x, y, fw, fh)
    uv_box(outer, 0, 0, 8, 8, 8, helmet)
    uv_box(outer, 16, 16, 8, 12, 4, lambda f, x, y, fw, fh: None if f in ("top", "bottom") else tone(f, x, y, fw, fh))
    uv_box(outer, 40, 16, 4, 12, 4, lambda f, x, y, fw, fh: tone(f, x, y, fw, fh) if f == "top" or (f != "bottom" and y < 5) else None)
    uv_box(outer, 0, 16, 4, 12, 4, lambda f, x, y, fw, fh: tone(f, x, y, fw, fh) if f == "bottom" or (f != "top" and y >= 8) else None)

    inner = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    uv_box(inner, 16, 16, 8, 12, 4, lambda f, x, y, fw, fh: tone(f, x, y, fw, fh) if f not in ("top", "bottom") and y >= 8 else None)
    uv_box(inner, 0, 16, 4, 12, 4, lambda f, x, y, fw, fh: tone(f, x, y, fw, fh) if f != "bottom" and y < 9 else None)
    return outer, inner


def bronze_gear(lang: dict) -> None:
    items_dir = ASSETS / "textures" / "item"
    tools = {"pickaxe": "Bronze Pickaxe", "axe": "Bronze Axe", "sword": "Bronze Sword", "shovel": "Bronze Shovel", "hoe": "Bronze Hoe"}
    armor = {"helmet": "Bronze Helmet", "chestplate": "Bronze Chestplate", "leggings": "Bronze Leggings", "boots": "Bronze Boots"}
    for kind, label in list(tools.items()) + list(armor.items()):
        name = f"bronze_{kind}"
        img = bronze_tool(kind) if kind in tools else bronze_armor_icon(kind)
        save_png(img, items_dir / f"{name}.png")
        parent = "minecraft:item/handheld" if kind in tools else "minecraft:item/generated"
        write_json(ASSETS / "models" / "item" / f"{name}.json", {"parent": parent, "textures": {"layer0": rid(f"item/{name}")}})
        write_json(ASSETS / "items" / f"{name}.json", {"model": {"type": "minecraft:model", "model": rid(f"item/{name}")}})
        lang[f"item.{MOD}.{name}"] = label

    outer, inner = bronze_armor_layers()
    save_png(outer, ASSETS / "textures" / "models" / "armor" / "bronze_layer_1.png")
    save_png(inner, ASSETS / "textures" / "models" / "armor" / "bronze_layer_2.png")
    save_png(outer, ASSETS / "textures" / "entity" / "equipment" / "humanoid" / "bronze.png")
    save_png(inner, ASSETS / "textures" / "entity" / "equipment" / "humanoid_leggings" / "bronze.png")
    write_json(ASSETS / "equipment" / "bronze.json", {"layers": {
        "humanoid": [{"texture": rid("bronze")}], "humanoid_leggings": [{"texture": rid("bronze")}]}})

    out = DATA / "recipe"
    bronze, stick = "#c:ingots/bronze", "minecraft:stick"
    patterns = {
        "pickaxe": ["BBB", " S ", " S "], "axe": ["BB", "SB", "S "], "sword": ["B", "B", "S"], "shovel": ["B", "S", "S"],
        "hoe": ["BB", "S ", "S "], "helmet": ["BBB", "B B"], "chestplate": ["B B", "BBB", "BBB"],
        "leggings": ["BBB", "B B", "B B"], "boots": ["B B", "B B"],
    }
    for kind, pattern in patterns.items():
        key = {"B": bronze, "S": stick} if kind in tools else {"B": bronze}
        write_json(out / f"bronze_{kind}.json", shaped(pattern, {k: v for k, v in key.items() if any(k in row for row in pattern)},
                                                       f"bronze_{kind}", category="equipment"))

    for kind, tag_name in (("pickaxe", "pickaxes"), ("axe", "axes"), ("sword", "swords"), ("shovel", "shovels"), ("hoe", "hoes")):
        tag(f"minecraft/tags/item/{tag_name}.json", [rid(f"bronze_{kind}")])
    for kind, tag_name in (("helmet", "head_armor"), ("chestplate", "chest_armor"), ("leggings", "leg_armor"), ("boots", "foot_armor")):
        tag(f"minecraft/tags/item/{tag_name}.json", [rid(f"bronze_{kind}")])
    tag("minecraft/tags/item/trimmable_armor.json", [rid(f"bronze_{k}") for k in armor])


if __name__ == "__main__":
    main()
