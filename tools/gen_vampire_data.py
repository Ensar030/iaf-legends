"""Data of the vampires: loot tables, recipes, structure, spawns, garlic, banner pattern, advancements.

Usage: python -I tools/gen_vampire_data.py <src/main/resources/data/iaf_legends dir>
"""
import json
import sys
from pathlib import Path


def item(name, lo=None, hi=None, weight=1):
    e = {"type": "minecraft:item", "name": name, "weight": weight, "functions": []}
    if lo is not None:
        e["functions"].append({"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}})
    return e


def pool(entries, rolls=1, chance=None):
    p = {"rolls": rolls, "entries": entries}
    if chance is not None:
        p["conditions"] = [{"condition": "minecraft:random_chance", "chance": chance}]
    return p


def write(root, rel, data):
    path = root / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def advancement(root, name, icon, frame, criteria, parent=None, background=None):
    display = {"icon": {"id": icon}, "title": {"translate": f"advancements.iaf_legends.vampire.{name}.title"},
               "description": {"translate": f"advancements.iaf_legends.vampire.{name}.description"},
               "frame": frame, "show_toast": True, "announce_to_chat": frame != "task", "hidden": False}
    if background:
        display["background"] = background
    data = {"display": display, "criteria": criteria, "requirements": [list(criteria.keys())]}
    if parent:
        data["parent"] = parent
    write(root, f"advancement/vampire/{name}.json", data)


def has(item_id):
    return {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": item_id}]}}


def kill(entity):
    return {"trigger": "minecraft:player_killed_entity", "conditions": {"entity": [
        {"condition": "minecraft:entity_properties", "entity": "this", "predicate": {"type": entity}}]}}


def main(root: Path):
    write(root, "loot_table/entities/cave_vampire.json", {"pools": [
        pool([item("iaf_legends:vampire_fang", 1, 1)], chance=0.4),
        pool([item("iaf_legends:vial_of_blood", 1, 1)], chance=0.12),
        pool([item("minecraft:bone", 0, 1)])]})
    write(root, "loot_table/entities/castle_vampire.json", {"pools": [
        pool([item("iaf_legends:vampire_fang", 1, 2)]),
        pool([item("iaf_legends:vial_of_blood", 1, 1)], chance=0.35),
        pool([item("minecraft:gold_nugget", 2, 7), item("minecraft:emerald", 1, 2)], chance=0.5)]})
    write(root, "loot_table/entities/vampire_lord.json", {"pools": [
        pool([item("iaf_legends:vampire_fang", 3, 5)]),
        pool([item("iaf_legends:vial_of_blood", 2, 4)]),
        pool([item("iaf_legends:sanguine_blade")], chance=0.4),
        pool([item("iaf_legends:vampire_cloak")], chance=0.4),
        pool([item("minecraft:gold_ingot", 4, 10), item("minecraft:diamond", 1, 3), item("minecraft:emerald", 3, 8)],
             rolls={"type": "minecraft:uniform", "min": 2, "max": 3})]})
    write(root, "loot_table/chest/vampire_castle.json", {"type": "minecraft:chest", "pools": [
        pool([item("minecraft:gold_ingot", 2, 7, 4), item("minecraft:emerald", 1, 4, 3), item("minecraft:red_candle", 1, 3, 3),
              item("minecraft:book", 1, 2, 3), item("minecraft:golden_apple", 1, 1, 1), item("minecraft:black_wool", 2, 6, 3),
              item("iaf_legends:garlic", 1, 2, 2)], rolls={"type": "minecraft:uniform", "min": 4, "max": 7}),
        pool([item("iaf_legends:vial_of_blood", 1, 2)], chance=0.5),
        pool([item("iaf_legends:vampire_fang", 1, 3)], chance=0.4),
        pool([item("minecraft:diamond", 1, 2)], chance=0.25)]})
    write(root, "loot_table/blocks/garlic.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "entries": [item("iaf_legends:garlic")], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    # recipes
    write(root, "recipe/vampire_banner_pattern.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
          "ingredients": [{"item": "minecraft:paper"}, {"item": "iaf_legends:vampire_fang"}],
          "result": {"id": "iaf_legends:vampire_banner_pattern", "count": 1}})
    write(root, "recipe/vampire_cloak.json", {"type": "minecraft:crafting_shaped", "category": "equipment",
          "pattern": ["F F", "BBB", "BBB"], "key": {"F": {"item": "iaf_legends:vampire_fang"}, "B": {"item": "minecraft:black_wool"}},
          "result": {"id": "iaf_legends:vampire_cloak", "count": 1}})
    # banner pattern
    write(root, "banner_pattern/vampire.json", {"asset_id": "iaf_legends:vampire", "translation_key": "block.iaf_legends.banner.vampire"})
    write(root, "tags/banner_pattern/pattern_item/vampire.json", {"values": ["iaf_legends:vampire"]})
    # structure
    write(root, "tags/worldgen/biome/has_structure/vampire_castle.json", {"values": [
        "minecraft:dark_forest", "minecraft:windswept_forest", "minecraft:windswept_hills"]})
    write(root, "worldgen/structure/vampire_castle.json", {
        "type": "minecraft:jigsaw", "biomes": "#iaf_legends:has_structure/vampire_castle", "step": "surface_structures",
        "spawn_overrides": {}, "terrain_adaptation": "beard_thin", "start_pool": "iaf_legends:vampire_castle/start", "size": 1,
        "start_height": {"absolute": -1}, "project_start_to_heightmap": "WORLD_SURFACE_WG", "max_distance_from_center": 40,
        "use_expansion_hack": False})
    write(root, "worldgen/structure_set/vampire_castle.json", {
        "structures": [{"structure": "iaf_legends:vampire_castle", "weight": 1}],
        "placement": {"type": "minecraft:random_spread", "spacing": 40, "separation": 20, "salt": 51873209}})
    write(root, "worldgen/template_pool/vampire_castle/start.json", {"fallback": "minecraft:empty", "elements": [{
        "weight": 1, "element": {"element_type": "minecraft:single_pool_element", "location": "iaf_legends:vampire_castle",
                                  "processors": "minecraft:empty", "projection": "rigid"}}]})
    # spawns and garlic
    write(root, "neoforge/biome_modifier/cave_vampire_spawns.json", {"type": "neoforge:add_spawns", "biomes": "#minecraft:is_overworld",
          "spawners": {"type": "iaf_legends:cave_vampire", "weight": 6, "minCount": 2, "maxCount": 3}})
    write(root, "neoforge/biome_modifier/garlic.json", {"type": "neoforge:add_features", "biomes": [
        "minecraft:plains", "minecraft:meadow", "minecraft:forest", "minecraft:flower_forest", "minecraft:sunflower_plains"],
        "features": "iaf_legends:garlic", "step": "vegetal_decoration"})
    write(root, "worldgen/configured_feature/garlic_patch.json", {"type": "minecraft:random_patch", "config": {
        "tries": 16, "xz_spread": 5, "y_spread": 2, "feature": {"feature": {"type": "minecraft:simple_block", "config": {
            "to_place": {"type": "minecraft:simple_state_provider", "state": {"Name": "iaf_legends:garlic"}}}},
            "placement": [{"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:all_of", "predicates": [
                {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
                {"type": "minecraft:matching_blocks", "offset": [0, -1, 0], "blocks": ["minecraft:grass_block", "minecraft:dirt", "minecraft:podzol"]}]}}]}}})
    write(root, "worldgen/placed_feature/garlic.json", {"feature": "iaf_legends:garlic_patch", "placement": [
        {"type": "minecraft:rarity_filter", "chance": 12}, {"type": "minecraft:in_square"},
        {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING"}, {"type": "minecraft:biome"}]})
    # advancements
    advancement(root, "root", "iaf_legends:vampire_fang", "task", {"fang": has("iaf_legends:vampire_fang"), "garlic": has("iaf_legends:garlic")},
                background="minecraft:textures/block/blackstone.png")
    advancement(root, "bloodlust", "iaf_legends:vial_of_blood", "task", {"vial": has("iaf_legends:vial_of_blood")}, "iaf_legends:vampire/root")
    advancement(root, "cloak", "iaf_legends:vampire_cloak", "goal", {"cloak": has("iaf_legends:vampire_cloak")}, "iaf_legends:vampire/bloodlust")
    advancement(root, "lord", "iaf_legends:sanguine_blade", "challenge", {"kill": kill("iaf_legends:vampire_lord")}, "iaf_legends:vampire/bloodlust")
    advancement(root, "sanguine_blade", "iaf_legends:sanguine_blade", "challenge", {"blade": has("iaf_legends:sanguine_blade")}, "iaf_legends:vampire/lord")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
