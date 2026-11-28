"""Generates the data files of the Dread content (M3): structures, structure sets, pools, tags, loot tables, recipes
and advancements.

Usage: python -I tools/gen_dread_data.py <resources dir>
"""
import json
import sys
from pathlib import Path

ROOT = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("src/main/resources")
D = "data/iaf_legends"
BIOMES = ["iaf_legends:dread_wastes", "iaf_legends:dreadwood_forest", "iaf_legends:black_glacier", "iaf_legends:ossuary_fields"]


def w(path, data):
    p = ROOT / path
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


# name: (spacing, separation, salt, start_height, terrain adaptation)
STRUCTS = {
    # separation 160 chunks = at least 2560 blocks between two castles (on average about 3200)
    "dread_citadel": (200, 160, 71236501, 0, "beard_box"),
    "lich_spire": (22, 8, 71236502, 0, "beard_thin"),
    "frozen_crypt": (18, 7, 71236503, -14, "none"),
}
for name, (spacing, sep, salt, start, adapt) in STRUCTS.items():
    w(f"{D}/tags/worldgen/biome/has_structure/{name}.json", {"values": BIOMES})
    w(f"{D}/worldgen/template_pool/{name}/start.json", {
        "fallback": "minecraft:empty",
        "elements": [{"weight": 1, "element": {"element_type": "minecraft:single_pool_element", "location": f"iaf_legends:{name}",
                                               "processors": "minecraft:empty", "projection": "rigid"}}]})
    w(f"{D}/worldgen/structure/{name}.json", {
        "type": "minecraft:jigsaw", "biomes": f"#iaf_legends:has_structure/{name}", "step": "surface_structures",
        "spawn_overrides": {}, "terrain_adaptation": adapt, "start_pool": f"iaf_legends:{name}/start", "size": 1,
        "start_height": {"absolute": start}, "project_start_to_heightmap": "WORLD_SURFACE_WG",
        "max_distance_from_center": 80, "use_expansion_hack": False})
    w(f"{D}/worldgen/structure_set/{name}.json", {
        "structures": [{"structure": f"iaf_legends:{name}", "weight": 1}],
        "placement": {"type": "minecraft:random_spread", "spacing": spacing, "separation": sep, "salt": salt}})
w(f"{D}/tags/worldgen/structure/dread_citadel.json", {"values": ["iaf_legends:dread_citadel"]})


def item(name, weight=1, cmin=1, cmax=1, extra=None):
    e = {"type": "minecraft:item", "name": name, "weight": weight}
    f = []
    if (cmin, cmax) != (1, 1):
        f.append({"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": cmin, "max": cmax}})
    if extra:
        f += extra
    if f:
        e["functions"] = f
    return e


ENCH = [{"function": "minecraft:enchant_with_levels", "levels": {"type": "minecraft:uniform", "min": 20, "max": 39}}]


def chest(pools):
    return {"type": "minecraft:chest", "pools": pools}


w(f"{D}/loot_table/chest/dread_citadel.json", chest([
    {"rolls": {"type": "minecraft:uniform", "min": 4, "max": 7}, "entries": [
        item("minecraft:diamond", 4, 1, 3), item("minecraft:emerald", 4, 2, 6), item("iceandfire:ice_dragon_blood", 3, 1, 2),
        item("iceandfire:dread_shard", 8, 4, 12), item("minecraft:golden_apple", 3, 1, 2), item("iceandfire:dragonsteel_ice_ingot", 1, 1, 2),
        item("minecraft:book", 3, 1, 1, ENCH), item("iaf_legends:eye_of_the_dread", 2, 1, 2), item("iceandfire:dread_key", 2)]},
    {"rolls": 1, "entries": [item("minecraft:enchanted_golden_apple", 1), {"type": "minecraft:empty", "weight": 4}]}]))
w(f"{D}/loot_table/chest/lich_spire.json", chest([
    {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 6}, "entries": [
        item("minecraft:bone", 8, 2, 6), item("iceandfire:dread_shard", 8, 2, 6), item("minecraft:lapis_lazuli", 4, 3, 9),
        item("minecraft:ender_pearl", 3, 1, 2), item("minecraft:book", 4, 1, 1, ENCH), item("iceandfire:dread_key", 3),
        item("iaf_legends:eye_of_the_dread", 2), item("minecraft:experience_bottle", 4, 2, 5)]}]))
w(f"{D}/loot_table/chest/frozen_crypt.json", chest([
    {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 5}, "entries": [
        item("minecraft:bone", 8, 2, 6), item("iceandfire:dread_shard", 6, 1, 4), item("minecraft:iron_ingot", 5, 2, 5),
        item("minecraft:rotten_flesh", 6, 2, 5), item("iceandfire:dread_key", 3)]}]))
w(f"{D}/loot_table/chest/frozen_crypt_vault.json", chest([
    {"rolls": {"type": "minecraft:uniform", "min": 4, "max": 6}, "entries": [
        item("minecraft:diamond", 5, 2, 4), item("minecraft:gold_ingot", 5, 3, 8), item("iceandfire:dread_shard", 6, 4, 10),
        item("minecraft:golden_apple", 3, 1, 2), item("iceandfire:ice_dragon_blood", 2), item("minecraft:diamond_sword", 2, 1, 1, ENCH),
        item("minecraft:diamond_chestplate", 1, 1, 1, ENCH), item("iaf_legends:eye_of_the_dread", 3, 1, 2)]},
    {"rolls": 1, "entries": [item("minecraft:enchanted_golden_apple", 1), {"type": "minecraft:empty", "weight": 3}]}]))

w(f"{D}/loot_table/entities/dread_queen.json", {"type": "minecraft:entity", "pools": [
    {"rolls": 1, "entries": [item("iceandfire:dread_queen_sword")]},
    {"rolls": 1, "entries": [item("iceandfire:dread_queen_staff")]},
    {"rolls": 1, "entries": [item("iaf_legends:dread_queen_crown")]},
    {"rolls": 1, "entries": [item("iaf_legends:dread_queen_heart")]},
    {"rolls": 1, "entries": [item("iceandfire:dread_shard", 1, 12, 24)]}]})
w(f"{D}/loot_table/entities/black_frost.json", {"pools": [
    {"rolls": 1, "entries": [item("iaf_legends:black_frost_scales", 1, 8, 14)]},
    {"rolls": 1, "entries": [item("iaf_legends:black_frost_blood", 1, 1, 3)]},
    {"rolls": {"type": "minecraft:uniform", "min": 2, "max": 4}, "entries": [
        item("iceandfire:dragonbone", 3, 1, 3), item("iceandfire:dread_shard", 2, 2, 5)]}]})
w(f"{D}/loot_table/blocks/dread_altar.json", {"type": "minecraft:block", "pools": [
    {"rolls": 1, "entries": [item("iaf_legends:dread_altar")], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

R = f"{D}/recipe"


def shaped(name, pattern, key, result, count=1, cat="equipment"):
    w(f"{R}/{name}.json", {"type": "minecraft:crafting_shaped", "category": cat, "pattern": pattern,
                           "key": {k: {"item": v} for k, v in key.items()}, "result": {"id": result, "count": count}})


SC = "iaf_legends:black_frost_scales"
shaped("frostbone_helmet", ["SSS", "S S"], {"S": SC}, "iaf_legends:frostbone_helmet")
shaped("frostbone_chestplate", ["S S", "SSS", "SSS"], {"S": SC}, "iaf_legends:frostbone_chestplate")
shaped("frostbone_leggings", ["SSS", "S S", "S S"], {"S": SC}, "iaf_legends:frostbone_leggings")
shaped("frostbone_boots", ["S S", "S S"], {"S": SC}, "iaf_legends:frostbone_boots")
shaped("dreadsteel_sword", [" I ", " I ", " B "], {"I": "iaf_legends:dreadsteel_ingot", "B": "iceandfire:dragonbone"}, "iaf_legends:dreadsteel_sword")
shaped("eye_of_the_dread", [" D ", "DED", " D "], {"D": "iceandfire:dread_shard", "E": "minecraft:ender_eye"}, "iaf_legends:eye_of_the_dread", 2, "misc")
shaped("dread_altar", ["CDC", "DBD", "CCC"], {"C": "iceandfire:dread_stone_bricks_chiseled", "D": "iceandfire:dread_shard",
                                              "B": "iceandfire:ice_dragon_blood"}, "iaf_legends:dread_altar", 1, "misc")
w(f"{R}/dragonforge/dreadsteel_ingot.json", {
    "type": "iceandfire:dragonforge", "dragonType": "ice", "cookTime": 1500,
    "input": {"item": "iceandfire:dragonsteel_ice_ingot"}, "blood": {"item": "iaf_legends:black_frost_blood"},
    "result": {"id": "iaf_legends:dreadsteel_ingot"}})

w("data/minecraft/tags/item/freeze_immune_wearables.json", {"replace": False, "values": [
    "iaf_legends:dread_queen_crown", "iaf_legends:frostbone_helmet", "iaf_legends:frostbone_chestplate",
    "iaf_legends:frostbone_leggings", "iaf_legends:frostbone_boots"]})
# one file per slot tag, so the Moonhide armour of the werewolf content is listed here as well
for slot, items in (("head", ["iaf_legends:dread_queen_crown", "iaf_legends:frostbone_helmet", "iaf_legends:moonhide_helmet"]),
                    ("chest", ["iaf_legends:frostbone_chestplate", "iaf_legends:moonhide_chestplate"]),
                    ("legs", ["iaf_legends:frostbone_leggings", "iaf_legends:moonhide_leggings"]),
                    ("foot", ["iaf_legends:frostbone_boots", "iaf_legends:moonhide_boots"])):
    w(f"data/minecraft/tags/item/{slot}_armor.json", {"replace": False, "values": items})
w("data/minecraft/tags/item/swords.json", {"replace": False, "values": ["iaf_legends:dreadsteel_sword"]})
w("data/minecraft/tags/block/mineable/pickaxe.json", {"replace": False, "values": ["iaf_legends:dread_altar"]})
w("data/minecraft/tags/block/needs_diamond_tool.json", {"replace": False, "values": ["iaf_legends:dread_altar"]})

A = f"{D}/advancement/dread"


def adv(name, parent, icon, criteria, frame="task"):
    d = {"display": {"icon": {"id": icon},
                     "title": {"translate": f"advancements.iaf_legends.{name}.title"},
                     "description": {"translate": f"advancements.iaf_legends.{name}.description"},
                     "frame": frame, "show_toast": True, "announce_to_chat": True, "hidden": False},
         "criteria": criteria, "requirements": [list(criteria)]}
    if parent:
        d["parent"] = parent
    else:
        d["display"]["background"] = "iceandfire:textures/block/dread_stone_bricks.png"
        d["display"]["announce_to_chat"] = False
    w(f"{A}/{name}.json", d)


def used_on(block, tool):
    return {"trigger": "minecraft:item_used_on_block", "conditions": {"location": [
        {"condition": "minecraft:location_check", "predicate": {"block": {"blocks": block}}},
        {"condition": "minecraft:match_tool", "predicate": {"items": tool}}]}}


adv("root", None, "iaf_legends:dread_portal_shard",
    {"shard": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": "iaf_legends:dread_portal_shard"}]}}})
adv("awaken_portal", "iaf_legends:dread/root", "iaf_legends:dread_portal_keystone",
    {"awaken": used_on("iaf_legends:dread_portal_keystone", "iaf_legends:dread_portal_shard")})
adv("enter_dreadlands", "iaf_legends:dread/awaken_portal", "iceandfire:dread_stone",
    {"enter": {"trigger": "minecraft:changed_dimension", "conditions": {"to": "iaf_legends:dreadlands"}}}, "goal")
adv("open_vault", "iaf_legends:dread/enter_dreadlands", "iceandfire:dread_key",
    {"vault": used_on("iceandfire:dreadwood_planks_lock", "iceandfire:dread_key")})
adv("find_citadel", "iaf_legends:dread/enter_dreadlands", "iaf_legends:eye_of_the_dread",
    {"citadel": {"trigger": "minecraft:location", "conditions": {"player": [
        {"condition": "minecraft:entity_properties", "entity": "this", "predicate": {"location": {"structures": "iaf_legends:dread_citadel"}}}]}}})
adv("defeat_queen", "iaf_legends:dread/find_citadel", "iaf_legends:dread_queen_crown",
    {"queen": {"trigger": "minecraft:player_killed_entity", "conditions": {"entity": [
        {"condition": "minecraft:entity_properties", "entity": "this", "predicate": {"type": "iaf_legends:dread_queen"}}]}}}, "challenge")
adv("dreadsteel", "iaf_legends:dread/defeat_queen", "iaf_legends:dreadsteel_ingot",
    {"ingot": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": "iaf_legends:dreadsteel_ingot"}]}}})
print("dread data written")
