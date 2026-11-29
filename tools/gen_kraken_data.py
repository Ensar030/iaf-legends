"""Data of the Kraken: loot tables, recipes and the banner pattern.

Usage: python -I tools/gen_kraken_data.py <src/main/resources/data/iaf_legends dir>
"""
import json
import sys
from pathlib import Path


def item(name, lo=None, hi=None, weight=1, chance=None, extra=None):
    entry = {"type": "minecraft:item", "name": name, "weight": weight, "functions": []}
    if lo is not None:
        entry["functions"].append({"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}})
    if extra:
        entry["functions"].extend(extra)
    return entry


def pool(entries, rolls=1, chance=None):
    p = {"rolls": rolls, "entries": entries}
    if chance is not None:
        p["conditions"] = [{"condition": "minecraft:random_chance", "chance": chance}]
    return p


def write(root: Path, rel: str, data):
    path = root / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def advancement(root, name, icon, frame, criteria, parent=None, background=None):
    display = {"icon": {"id": icon}, "title": {"translate": f"advancements.iaf_legends.kraken.{name}.title"},
               "description": {"translate": f"advancements.iaf_legends.kraken.{name}.description"},
               "frame": frame, "show_toast": True, "announce_to_chat": frame != "task", "hidden": False}
    if background:
        display["background"] = background
    data = {"display": display, "criteria": criteria, "requirements": [list(criteria.keys())]}
    if parent:
        data["parent"] = parent
    write(root, f"advancement/kraken/{name}.json", data)


def has(item_id):
    return {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": item_id}]}}


def main(root: Path):
    advancement(root, "root", "iaf_legends:abyssal_lure", "task",
                {"lure": has("iaf_legends:abyssal_lure"), "ink": has("iaf_legends:abyssal_ink")},
                background="minecraft:textures/block/prismarine_bricks.png")
    advancement(root, "severed", "iaf_legends:kraken_tentacle", "task", {"tentacle": has("iaf_legends:kraken_tentacle")}, "iaf_legends:kraken/root")
    advancement(root, "slain", "iaf_legends:kraken_beak", "challenge",
                {"kill": {"trigger": "minecraft:player_killed_entity", "conditions": {"entity": [{"condition": "minecraft:entity_properties", "entity": "this", "predicate": {"type": "iaf_legends:kraken"}}]}}},
                "iaf_legends:kraken/severed")
    advancement(root, "grasp", "iaf_legends:kraken_grasp", "challenge", {"grasp": has("iaf_legends:kraken_grasp")}, "iaf_legends:kraken/slain")
    write(root, "loot_table/entities/kraken.json", {"pools": [
        pool([item("iaf_legends:kraken_beak", 1, 2)]),
        pool([item("iaf_legends:kraken_tentacle", 2, 4)]),
        pool([item("iaf_legends:abyssal_ink", 3, 6)]),
        pool([item("minecraft:prismarine_crystals", 4, 8, weight=3), item("minecraft:prismarine_shard", 6, 12, weight=2)]),
        pool([item("minecraft:heart_of_the_sea", 1, 1)], chance=0.4),
        pool([item("iaf_legends:kraken_grasp")], chance=0.25),
    ]})
    write(root, "loot_table/chest/kraken_lair.json", {"type": "minecraft:chest", "pools": [
        pool([item("minecraft:prismarine_crystals", 3, 9, weight=4), item("minecraft:gold_ingot", 2, 8, weight=3),
              item("minecraft:iron_ingot", 3, 10, weight=3), item("minecraft:emerald", 1, 4, weight=2),
              item("minecraft:diamond", 1, 3, weight=1), item("minecraft:nautilus_shell", 1, 1, weight=1)], rolls={"type": "minecraft:uniform", "min": 4, "max": 7}),
        pool([item("iaf_legends:abyssal_lure", 1, 2)], chance=0.35),
        pool([item("iaf_legends:abyssal_ink", 1, 2), item("minecraft:glow_ink_sac", 2, 5)], chance=0.6),
        pool([item("minecraft:heart_of_the_sea", 1, 1)], chance=0.12),
    ]})
    write(root, "tags/worldgen/biome/has_structure/kraken_lair.json",
          {"values": ["minecraft:deep_cold_ocean", "minecraft:deep_frozen_ocean"]})
    write(root, "worldgen/structure/kraken_lair.json", {
        "type": "minecraft:jigsaw", "biomes": "#iaf_legends:has_structure/kraken_lair", "step": "surface_structures",
        "spawn_overrides": {}, "terrain_adaptation": "beard_thin", "start_pool": "iaf_legends:kraken_lair/start", "size": 1,
        "start_height": {"absolute": -2}, "project_start_to_heightmap": "OCEAN_FLOOR_WG", "max_distance_from_center": 40,
        "use_expansion_hack": False, "liquid_settings": "apply_waterlogging"})
    write(root, "worldgen/structure_set/kraken_lair.json", {
        "structures": [{"structure": "iaf_legends:kraken_lair", "weight": 1}],
        "placement": {"type": "minecraft:random_spread", "spacing": 48, "separation": 24, "salt": 90311457}})
    write(root, "worldgen/template_pool/kraken_lair/start.json", {"fallback": "minecraft:empty", "elements": [{
        "weight": 1, "element": {"element_type": "minecraft:single_pool_element", "location": "iaf_legends:kraken_lair",
                                  "processors": "minecraft:empty", "projection": "rigid"}}]})
    write(root, "banner_pattern/kraken.json", {"asset_id": "iaf_legends:kraken", "translation_key": "block.iaf_legends.banner.kraken"})
    write(root, "tags/banner_pattern/pattern_item/kraken.json", {"values": ["iaf_legends:kraken"]})
    write(root, "recipe/kraken_banner_pattern.json", {
        "type": "minecraft:crafting_shapeless", "category": "misc",
        "ingredients": [{"item": "minecraft:paper"}, {"item": "iaf_legends:kraken_beak"}],
        "result": {"id": "iaf_legends:kraken_banner_pattern", "count": 1}})
    # a lure from sea loot alone: the first Kraken never needs another one
    write(root, "recipe/abyssal_lure_from_sea_loot.json", {
        "type": "minecraft:crafting_shapeless", "category": "misc",
        "ingredients": [{"item": "minecraft:glow_ink_sac"}, {"item": "minecraft:ink_sac"}, {"item": "minecraft:prismarine_crystals"},
                        {"item": "minecraft:prismarine_crystals"}, {"item": "minecraft:iron_nugget"}],
        "result": {"id": "iaf_legends:abyssal_lure", "count": 1}})
    write(root, "recipe/abyssal_lure_from_ink.json", {
        "type": "minecraft:crafting_shapeless", "category": "misc",
        "ingredients": [{"item": "iaf_legends:abyssal_ink"}, {"item": "minecraft:prismarine_crystals"}, {"item": "minecraft:iron_nugget"}],
        "result": {"id": "iaf_legends:abyssal_lure", "count": 2}})


if __name__ == "__main__":
    main(Path(sys.argv[1]))
