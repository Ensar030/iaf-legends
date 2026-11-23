"""Generates the Dreadlands dimension data (dimension, dimension type, noise settings, biomes, placed features).

Usage: python -I tools/gen_dreadlands.py <vanilla noise_overworld.json> <resources dir>

The noise router (terrain shape) is taken from vanilla's overworld; blocks, fluids and surface rules are replaced so the
Dreadlands become a frozen waste of Dread Stone with ice seas.
"""
import copy
import json
import sys
from pathlib import Path

NS = "iaf_legends"

BIOMES = {
    # name: (surface top, surface under, sky, fog, extra features per step, spawner weights)
    "dread_wastes": dict(top="minecraft:snow_block", under="minecraft:packed_ice", sky=0x0E1424, fog=0x1B2638,
                         features={}, monsters={"dread_thrall": 50, "dread_ghoul": 30, "dread_knight": 8, "dread_lich": 3}),
    "dreadwood_forest": dict(top="minecraft:podzol", under="minecraft:dirt", sky=0x0C1220, fog=0x141C2A,
                             features={9: [f"{NS}:dreadwood_trees", f"{NS}:dreadwood_trees_large"]},
                             monsters={"dread_beast": 40, "dread_ghoul": 30, "dread_thrall": 20, "dread_lich": 4}),
    "black_glacier": dict(top="minecraft:snow_block", under="minecraft:blue_ice", sky=0x101A2C, fog=0x22324A,
                          features={4: ["minecraft:ice_spike", "minecraft:ice_patch"]},
                          monsters={"dread_scuttler": 40, "dread_thrall": 30, "dread_knight": 6}),
    "ossuary_fields": dict(top="minecraft:coarse_dirt", under="minecraft:bone_block", sky=0x0E1220, fog=0x1E2230,
                           features={}, monsters={"dread_ghoul": 40, "dread_thrall": 40, "dread_beast": 15, "dread_lich": 6}),
}

GROUP = {"dread_thrall": (2, 4), "dread_ghoul": (1, 3), "dread_beast": (1, 2), "dread_scuttler": (1, 2),
         "dread_knight": (1, 2), "dread_lich": (1, 1)}

# multi-noise points: (temperature, humidity, continentalness, erosion, weirdness, depth, offset)
CLIMATE = {
    # non-overlapping cells: erosion splits the eroded mountains (glacier) from the rest, humidity splits the rest
    "black_glacier": dict(temperature=[-1, 1], humidity=[-1, 1], continentalness=[-1, 1], erosion=[-1, -0.35], weirdness=[-1, 1]),
    "dreadwood_forest": dict(temperature=[-1, 1], humidity=[0.1, 1], continentalness=[-1, 1], erosion=[-0.35, 1], weirdness=[-1, 1]),
    "ossuary_fields": dict(temperature=[-1, 1], humidity=[-1, -0.25], continentalness=[-1, 1], erosion=[-0.35, 1], weirdness=[-1, 1]),
    "dread_wastes": dict(temperature=[-1, 1], humidity=[-0.25, 0.1], continentalness=[-1, 1], erosion=[-0.35, 1], weirdness=[-1, 1]),
}


def write(base: Path, rel: str, data):
    path = base / "data" / NS / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def block(name):
    return {"type": "minecraft:block", "result_state": {"Name": name}}


def noise_settings(vanilla):
    n = copy.deepcopy(vanilla)
    n["default_block"] = {"Name": "iceandfire:dread_stone"}
    # seas and lakes are frozen solid
    n["default_fluid"] = {"Name": "minecraft:ice"}
    n["aquifers_enabled"] = False
    n["ore_veins_enabled"] = False
    n["sea_level"] = 40  # lower than the overworld: former ocean basins become dry, frozen valleys
    per_biome_floor = []
    per_biome_under = []
    for name, b in BIOMES.items():
        cond = {"type": "minecraft:biome", "biome_is": [f"{NS}:{name}"]}
        per_biome_floor.append({"type": "minecraft:condition", "if_true": cond, "then_run": block(b["top"])})
        per_biome_under.append({"type": "minecraft:condition", "if_true": cond, "then_run": block(b["under"])})
    floor = {"type": "minecraft:stone_depth", "offset": 0, "add_surface_depth": False, "secondary_depth_range": 0, "surface_type": "floor"}
    under = {"type": "minecraft:stone_depth", "offset": 0, "add_surface_depth": True, "secondary_depth_range": 0, "surface_type": "floor"}
    above_water = {"type": "minecraft:water", "offset": -1, "surface_depth_multiplier": 0, "add_stone_depth": False}
    n["surface_rule"] = {
        "type": "minecraft:sequence",
        "sequence": [
            vanilla["surface_rule"]["sequence"][0],  # bedrock floor
            {"type": "minecraft:condition", "if_true": {"type": "minecraft:above_preliminary_surface"},
             "then_run": {"type": "minecraft:sequence", "sequence": [
                 {"type": "minecraft:condition", "if_true": floor,
                  "then_run": {"type": "minecraft:condition", "if_true": above_water,
                               "then_run": {"type": "minecraft:sequence", "sequence": per_biome_floor}}},
                 {"type": "minecraft:condition", "if_true": under,
                  "then_run": {"type": "minecraft:sequence", "sequence": per_biome_under}},
             ]}},
            vanilla["surface_rule"]["sequence"][2],  # deepslate below y 0..8
        ],
    }
    return n


def biome(name, b):
    features = [[] for _ in range(11)]
    for step, feats in b["features"].items():
        features[step].extend(feats)
    features[10].append("minecraft:freeze_top_layer")
    return {
        "has_precipitation": True,
        "temperature": -0.7,
        "downfall": 0.4,
        "effects": {
            "sky_color": b["sky"],
            "fog_color": b["fog"],
            "water_color": 0x2B3F5C,
            "water_fog_color": 0x0A1220,
            "grass_color": 0x3C4A55,
            "foliage_color": 0x2E3A44,
            "particle": {"options": {"type": "minecraft:white_ash"}, "probability": 0.012},
            "mood_sound": {"sound": "minecraft:ambient.cave", "tick_delay": 6000, "block_search_extent": 8, "offset": 2.0},
            "ambient_sound": "minecraft:ambient.soul_sand_valley.loop",
        },
        "carvers": {},
        "creature_spawn_probability": 0.0,
        "spawners": {
            "monster": [
                {"type": f"iceandfire:{mob}", "weight": w, "minCount": GROUP[mob][0], "maxCount": GROUP[mob][1]}
                for mob, w in b["monsters"].items()
            ],
            "creature": [], "ambient": [], "axolotls": [], "misc": [],
            "underground_water_creature": [], "water_ambient": [], "water_creature": [],
        },
        "spawn_costs": {},
        "features": features,
    }


def tree_feature(configured, count, extra_chance):
    return {
        "feature": configured,
        "placement": [
            {"type": "minecraft:count", "count": {"type": "minecraft:weighted_list", "distribution": [
                {"weight": 9, "data": count}, {"weight": 1, "data": count + extra_chance}]}},
            {"type": "minecraft:in_square"},
            {"type": "minecraft:surface_water_depth_filter", "max_water_depth": 0},
            {"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR"},
            {"type": "minecraft:block_predicate_filter", "predicate": {
                "type": "minecraft:matching_blocks", "offset": [0, -1, 0],
                "blocks": ["minecraft:podzol", "minecraft:dirt", "minecraft:coarse_dirt", "minecraft:snow_block"]}},
            {"type": "minecraft:biome"},
        ],
    }


def main(vanilla_noise: Path, resources: Path):
    vanilla = json.loads(vanilla_noise.read_text(encoding="utf-8"))
    write(resources, "worldgen/noise_settings/dreadlands.json", noise_settings(vanilla))
    for name, b in BIOMES.items():
        write(resources, f"worldgen/biome/{name}.json", biome(name, b))
    write(resources, "worldgen/placed_feature/dreadwood_trees.json", tree_feature("iceandfire:dreadwood", 5, 3))
    write(resources, "worldgen/placed_feature/dreadwood_trees_large.json", tree_feature("iceandfire:dreadwood_large", 0, 1))

    dim_type = {
        "ultrawarm": False, "natural": False, "coordinate_scale": 1.0, "has_skylight": True, "has_ceiling": False,
        "ambient_light": 0.0, "fixed_time": 18000, "piglin_safe": False, "bed_works": True, "respawn_anchor_works": False,
        "has_raids": False, "logical_height": 384, "min_y": -64, "height": 384,
        "infiniburn": "#minecraft:infiniburn_overworld", "effects": "minecraft:overworld",
        "monster_spawn_light_level": {"type": "minecraft:uniform", "min_inclusive": 0, "max_inclusive": 7},
        "monster_spawn_block_light_limit": 0,
    }
    write(resources, "dimension_type/dreadlands.json", dim_type)

    def param(rng):
        return rng
    write(resources, "dimension/dreadlands.json", {
        "type": f"{NS}:dreadlands",
        "generator": {
            "type": "minecraft:noise",
            "settings": f"{NS}:dreadlands",
            "biome_source": {
                "type": "minecraft:multi_noise",
                "biomes": [
                    {"biome": f"{NS}:{name}", "parameters": {**{k: param(v) for k, v in c.items()}, "depth": 0, "offset": 0}}
                    for name, c in CLIMATE.items()
                ],
            },
        },
    })


if __name__ == "__main__":
    main(Path(sys.argv[1]), Path(sys.argv[2]))
