"""Data of the goblins: loot, recipes, structures, spawns, banner pattern, advancements.

Usage: python -I tools/gen_goblin_data.py <src/main/resources/data/iaf_legends dir>
"""
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from gen_vampire_data import item, pool, write, advancement as _adv, has, kill  # noqa: E402


def advancement(root, name, icon, frame, criteria, parent=None, background=None):
    display = {"icon": {"id": icon}, "title": {"translate": f"advancements.iaf_legends.goblin.{name}.title"},
               "description": {"translate": f"advancements.iaf_legends.goblin.{name}.description"},
               "frame": frame, "show_toast": True, "announce_to_chat": frame != "task", "hidden": False}
    if background:
        display["background"] = background
    data = {"display": display, "criteria": criteria, "requirements": [list(criteria.keys())]}
    if parent:
        data["parent"] = parent
    write(root, f"advancement/goblin/{name}.json", data)


def structure(root, name, biomes_tag, start_height, adaptation, spacing, separation, salt, pool_name):
    write(root, f"worldgen/structure/{name}.json", {
        "type": "minecraft:jigsaw", "biomes": f"#iaf_legends:has_structure/{biomes_tag}", "step": "surface_structures",
        "spawn_overrides": {}, "terrain_adaptation": adaptation, "start_pool": f"iaf_legends:{pool_name}/start", "size": 1,
        "start_height": {"absolute": start_height}, "project_start_to_heightmap": "WORLD_SURFACE_WG", "max_distance_from_center": 40,
        "use_expansion_hack": False})
    write(root, f"worldgen/structure_set/{name}.json", {
        "structures": [{"structure": f"iaf_legends:{name}", "weight": 1}],
        "placement": {"type": "minecraft:random_spread", "spacing": spacing, "separation": separation, "salt": salt}})


def template_pool(root, pool_name, templates):
    write(root, f"worldgen/template_pool/{pool_name}/start.json", {"fallback": "minecraft:empty", "elements": [{
        "weight": 1, "element": {"element_type": "minecraft:single_pool_element", "location": f"iaf_legends:{t}",
                                  "processors": "minecraft:empty", "projection": "rigid"}} for t in templates]})


def by_player(p):
    """Rare drops only for kills by players: tribes fight each other, and the woods must not fill up with loot."""
    p.setdefault("conditions", []).append({"condition": "minecraft:killed_by_player"})
    return p


def main(root: Path):
    write(root, "loot_table/entities/forest_goblin.json", {"pools": [
        pool([item("minecraft:stick", 1, 2), item("minecraft:leather", 0, 1), item("minecraft:iron_nugget", 1, 3)]),
        by_player(pool([item("iaf_legends:goblin_dagger")], chance=0.08)), by_player(pool([item("iaf_legends:goblin_bomb", 1, 2)], chance=0.12)),
        by_player(pool([item("minecraft:emerald")], chance=0.1))]})
    write(root, "loot_table/entities/cave_goblin.json", {"pools": [
        pool([item("minecraft:coal", 1, 3), item("minecraft:iron_nugget", 1, 4), item("minecraft:raw_copper", 0, 2)]),
        by_player(pool([item("iaf_legends:goblin_dagger")], chance=0.08)), by_player(pool([item("iaf_legends:goblin_bomb", 1, 2)], chance=0.12)),
        by_player(pool([item("minecraft:gold_nugget", 1, 4)], chance=0.3))]})
    write(root, "loot_table/entities/goblin_chief.json", {"pools": [
        pool([item("iaf_legends:chief_totem")]), pool([item("iaf_legends:goblin_dagger")], chance=0.5),
        pool([item("iaf_legends:goblin_bomb", 2, 5)]), pool([item("minecraft:emerald", 2, 6), item("minecraft:iron_ingot", 3, 8)], rolls=2)]})
    write(root, "loot_table/entities/goblin_king.json", {"pools": [
        pool([item("iaf_legends:king_crown")]), pool([item("iaf_legends:goblin_dagger")], chance=0.5),
        pool([item("iaf_legends:goblin_bomb", 2, 5)]), pool([item("minecraft:gold_ingot", 4, 10), item("minecraft:diamond", 1, 2)], rolls=2)]})
    write(root, "loot_table/chest/goblin_camp.json", {"type": "minecraft:chest", "pools": [
        pool([item("minecraft:iron_ingot", 1, 5, 4), item("minecraft:emerald", 1, 3, 3), item("minecraft:arrow", 4, 14, 3),
              item("minecraft:bread", 2, 6, 3), item("minecraft:gunpowder", 2, 6, 3), item("minecraft:leather", 1, 4, 2),
              item("iaf_legends:goblin_bomb", 1, 3, 2)], rolls={"type": "minecraft:uniform", "min": 3, "max": 6}),
        pool([item("iaf_legends:goblin_dagger")], chance=0.2)]})
    write(root, "loot_table/chest/goblin_warren.json", {"type": "minecraft:chest", "pools": [
        pool([item("minecraft:gold_ingot", 2, 7, 4), item("minecraft:iron_ingot", 2, 6, 4), item("minecraft:diamond", 1, 2, 1),
              item("minecraft:gunpowder", 3, 8, 3), item("minecraft:coal", 4, 10, 3), item("minecraft:redstone", 3, 9, 2),
              item("iaf_legends:goblin_bomb", 2, 4, 3)], rolls={"type": "minecraft:uniform", "min": 4, "max": 7}),
        pool([item("iaf_legends:goblin_dagger")], chance=0.25), pool([item("minecraft:enchanted_golden_apple")], chance=0.03)]})
    # recipes
    write(root, "recipe/goblin_bomb.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
          "ingredients": [{"item": "minecraft:gunpowder"}, {"item": "minecraft:gunpowder"}, {"item": "minecraft:string"}],
          "result": {"id": "iaf_legends:goblin_bomb", "count": 2}})
    write(root, "recipe/goblin_dagger.json", {"type": "minecraft:crafting_shapeless", "category": "equipment",
          "ingredients": [{"item": "minecraft:iron_ingot"}, {"item": "minecraft:stick"}, {"item": "minecraft:spider_eye"}],
          "result": {"id": "iaf_legends:goblin_dagger", "count": 1}})
    write(root, "recipe/goblin_banner_pattern.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
          "ingredients": [{"item": "minecraft:paper"}, {"item": "iaf_legends:chief_totem"}],
          "result": {"id": "iaf_legends:goblin_banner_pattern", "count": 1}})
    write(root, "banner_pattern/goblin.json", {"asset_id": "iaf_legends:goblin", "translation_key": "block.iaf_legends.banner.goblin"})
    write(root, "tags/banner_pattern/pattern_item/goblin.json", {"values": ["iaf_legends:goblin"]})
    # structures
    write(root, "tags/worldgen/biome/has_structure/goblin_camp.json", {"values": [
        "#minecraft:is_forest", "#minecraft:is_taiga", "minecraft:jungle", "minecraft:swamp"]})
    write(root, "tags/worldgen/biome/has_structure/goblin_warren.json", {"values": ["#minecraft:is_mountain", "#minecraft:is_hill"]})
    structure(root, "goblin_camp", "goblin_camp", -2, "beard_thin", 32, 16, 77210341, "goblin_camp")
    template_pool(root, "goblin_camp", ["goblin_camp_0", "goblin_camp_1", "goblin_camp_2"])
    structure(root, "goblin_warren", "goblin_warren", -37, "none", 36, 18, 41982276, "goblin_warren")
    template_pool(root, "goblin_warren", ["goblin_warren_3", "goblin_warren_4", "goblin_warren_5"])
    # spawns
    write(root, "neoforge/biome_modifier/forest_goblin_spawns.json", {"type": "neoforge:add_spawns", "biomes": "#minecraft:is_forest",
          "spawners": {"type": "iaf_legends:forest_goblin", "weight": 6, "minCount": 2, "maxCount": 4}})
    write(root, "neoforge/biome_modifier/forest_goblin_spawns_taiga.json", {"type": "neoforge:add_spawns", "biomes": "#minecraft:is_taiga",
          "spawners": {"type": "iaf_legends:forest_goblin", "weight": 6, "minCount": 2, "maxCount": 4}})
    write(root, "neoforge/biome_modifier/cave_goblin_spawns.json", {"type": "neoforge:add_spawns", "biomes": "#minecraft:is_overworld",
          "spawners": {"type": "iaf_legends:cave_goblin", "weight": 6, "minCount": 2, "maxCount": 3}})
    # advancements
    advancement(root, "root", "iaf_legends:goblin_dagger", "task", {"dagger": has("iaf_legends:goblin_dagger"), "bomb": has("iaf_legends:goblin_bomb")},
                background="minecraft:textures/block/mossy_cobblestone.png")
    advancement(root, "chief", "iaf_legends:chief_totem", "goal", {"kill": kill("iaf_legends:goblin_chief")}, "iaf_legends:goblin/root")
    advancement(root, "totem", "iaf_legends:chief_totem", "task", {"totem": has("iaf_legends:chief_totem")}, "iaf_legends:goblin/chief")
    advancement(root, "king", "iaf_legends:king_crown", "challenge", {"kill": kill("iaf_legends:goblin_king")}, "iaf_legends:goblin/root")
    advancement(root, "crown", "iaf_legends:king_crown", "task", {"crown": has("iaf_legends:king_crown")}, "iaf_legends:goblin/king")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
