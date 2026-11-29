"""Data of the Aeon content: advancements. Run after the other generators.

Usage: python -I tools/gen_aeon_data.py <src/main/resources/data/iaf_legends dir>
"""
import json
import sys
from pathlib import Path


def write(root, rel, data):
    path = root / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def has(item_id):
    return {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": item_id}]}}


def advancement(root, name, icon, frame, criteria, parent=None, background=None):
    display = {"icon": {"id": icon}, "title": {"translate": f"advancements.iaf_legends.aeon.{name}.title"},
               "description": {"translate": f"advancements.iaf_legends.aeon.{name}.description"},
               "frame": frame, "show_toast": True, "announce_to_chat": frame != "task", "hidden": False}
    if background:
        display["background"] = background
    data = {"display": display, "criteria": criteria, "requirements": [list(criteria.keys())]}
    if parent:
        data["parent"] = parent
    write(root, f"advancement/aeon/{name}.json", data)


def main(root: Path):
    kill = {"trigger": "minecraft:player_killed_entity", "conditions": {"entity": [
        {"condition": "minecraft:entity_properties", "entity": "this", "predicate": {"type": "minecraft:ender_dragon"}}]}}
    advancement(root, "root", "minecraft:end_crystal", "task", {"kill": kill}, background="minecraft:textures/block/end_stone.png")
    advancement(root, "artifact", "iaf_legends:end_of_eternity", "challenge", {"item": has("iaf_legends:end_of_eternity")}, "iaf_legends:aeon/root")
    advancement(root, "egg", "iaf_legends:aeon_egg", "goal", {"item": has("iaf_legends:aeon_egg")}, "iaf_legends:aeon/root")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
