"""Generates the data files of the werewolf content (M4): silver tag, loot, recipes, spawns, wolfsbane worldgen and
advancements. The Moonhide entries of the armour slot tags live in gen_dread_data.py (one file per tag).

Usage: python -I tools/gen_werewolf_data.py <resources dir>
"""
import json
import sys
from pathlib import Path

ROOT = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("src/main/resources")
D = "data/iaf_legends"
FOREST_BIOMES = ["minecraft:taiga", "minecraft:old_growth_pine_taiga", "minecraft:old_growth_spruce_taiga",
                 "minecraft:snowy_taiga", "minecraft:dark_forest"]


def w(path, data):
    p = ROOT / path
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def item(name, weight=1, cmin=1, cmax=1, looting=None):
    e = {"type": "minecraft:item", "name": name, "weight": weight}
    f = []
    if (cmin, cmax) != (1, 1):
        f.append({"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": cmin, "max": cmax}})
    if looting:
        f.append({"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting",
                  "count": {"type": "minecraft:uniform", "min": 0, "max": looting}})
    if f:
        e["functions"] = f
    return e


# silver: Ice and Fire's tools, plus the tools of other mods that tag themselves (the optional common tag)
w(f"{D}/tags/item/silver_weapons.json", {"values": [
    "iceandfire:silver_sword", "iceandfire:silver_axe", "iceandfire:silver_pickaxe", "iceandfire:silver_shovel",
    "iceandfire:silver_hoe", {"id": "#c:tools/silver", "required": False}]})

w(f"{D}/loot_table/entities/werewolf.json", {"type": "minecraft:entity", "pools": [
    {"rolls": 1, "entries": [item("iaf_legends:werewolf_pelt", 1, 1, 2, looting=1)]},
    {"rolls": 1, "entries": [item("iaf_legends:werewolf_fang", 1, 0, 2, looting=1), {"type": "minecraft:empty", "weight": 1}]},
    {"rolls": 1, "entries": [item("minecraft:bone", 1, 0, 2, looting=1)]}]})
w(f"{D}/loot_table/blocks/wolfsbane.json", {"type": "minecraft:block", "pools": [
    {"rolls": 1, "entries": [item("iaf_legends:wolfsbane")], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

R = f"{D}/recipe"


def shaped(name, pattern, key, result, cat="equipment"):
    w(f"{R}/{name}.json", {"type": "minecraft:crafting_shaped", "category": cat, "pattern": pattern,
                           "key": {k: {"item": v} for k, v in key.items()}, "result": {"id": result, "count": 1}})


P = {"P": "iaf_legends:werewolf_pelt"}
shaped("moonhide_helmet", ["PPP", "P P"], P, "iaf_legends:moonhide_helmet")
shaped("moonhide_chestplate", ["P P", "PPP", "PPP"], P, "iaf_legends:moonhide_chestplate")
shaped("moonhide_leggings", ["PPP", "P P", "P P"], P, "iaf_legends:moonhide_leggings")
shaped("moonhide_boots", ["P P", "P P"], P, "iaf_legends:moonhide_boots")
shaped("wolf_amulet", [" S ", "FIF", " P "],
       {"S": "minecraft:string", "F": "iaf_legends:werewolf_fang", "I": "iceandfire:silver_ingot", "P": "iaf_legends:werewolf_pelt"},
       "iaf_legends:wolf_amulet", "misc")

# spawns and the flower
w(f"{D}/neoforge/biome_modifier/werewolf_spawns.json", {
    "type": "neoforge:add_spawns", "biomes": FOREST_BIOMES,
    "spawners": {"type": "iaf_legends:werewolf", "weight": 6, "minCount": 1, "maxCount": 2}})
w(f"{D}/worldgen/configured_feature/wolfsbane_patch.json", {
    "type": "minecraft:random_patch",
    "config": {"tries": 24, "xz_spread": 6, "y_spread": 2, "feature": {
        "feature": {"type": "minecraft:simple_block", "config": {"to_place": {
            "type": "minecraft:simple_state_provider", "state": {"Name": "iaf_legends:wolfsbane"}}}},
        "placement": [{"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:all_of", "predicates": [
            {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
            {"type": "minecraft:matching_blocks", "offset": [0, -1, 0],
             "blocks": ["minecraft:grass_block", "minecraft:podzol", "minecraft:dirt", "minecraft:coarse_dirt"]}]}}]}}})
w(f"{D}/worldgen/placed_feature/wolfsbane.json", {
    "feature": "iaf_legends:wolfsbane_patch",
    "placement": [{"type": "minecraft:rarity_filter", "chance": 10}, {"type": "minecraft:in_square"},
                  {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING"}, {"type": "minecraft:biome"}]})
w(f"{D}/neoforge/biome_modifier/wolfsbane.json", {
    "type": "neoforge:add_features", "biomes": FOREST_BIOMES + ["minecraft:forest", "minecraft:birch_forest"],
    "features": "iaf_legends:wolfsbane", "step": "vegetal_decoration"})

# advancements: "event" ones are granted by LycanEvents.award
A = f"{D}/advancement/lycan"


def adv(name, parent, icon, criteria, frame="task", any_of=True):
    d = {"display": {"icon": {"id": icon},
                     "title": {"translate": f"advancements.iaf_legends.lycan.{name}.title"},
                     "description": {"translate": f"advancements.iaf_legends.lycan.{name}.description"},
                     "frame": frame, "show_toast": True, "announce_to_chat": name != "root", "hidden": False},
         "criteria": criteria, "requirements": [list(criteria)] if any_of else [[k] for k in criteria]}
    if parent:
        d["parent"] = parent
    else:
        d["display"]["background"] = "minecraft:textures/block/dark_oak_planks.png"
    w(f"{A}/{name}.json", d)


def has(*items):
    return {i.split(":")[1]: {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": i}]}} for i in items}


EVENT = {"event": {"trigger": "minecraft:impossible"}}
adv("root", None, "iaf_legends:werewolf_fang", has("iaf_legends:werewolf_fang", "iaf_legends:werewolf_pelt"))
adv("wolfsbane", "iaf_legends:lycan/root", "iaf_legends:wolfsbane", has("iaf_legends:wolfsbane"))
adv("bitten", "iaf_legends:lycan/root", "iaf_legends:werewolf_pelt", EVENT)
adv("howl", "iaf_legends:lycan/bitten", "iaf_legends:wolf_amulet", EVENT, "goal")
adv("wolf_amulet", "iaf_legends:lycan/howl", "iaf_legends:wolf_amulet", has("iaf_legends:wolf_amulet"))
adv("cured", "iaf_legends:lycan/howl", "iceandfire:silver_sword", EVENT, "challenge")
print("werewolf data written")
