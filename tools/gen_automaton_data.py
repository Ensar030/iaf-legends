"""Data of the Automatons: loot tables, the Control Rod recipe, the Clockwork Foundry's worldgen and advancements.

Usage: python -I tools/gen_automaton_data.py <src/main/resources/data/iaf_legends dir>
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from gen_vampire_data import item, pool, write, has, kill  # noqa: E402
from gen_goblin_data import structure, template_pool  # noqa: E402


def advancement(root, name, icon, frame, criteria, parent=None, background=None):
    display = {"icon": {"id": icon}, "title": {"translate": f"advancements.iaf_legends.automaton.{name}.title"},
               "description": {"translate": f"advancements.iaf_legends.automaton.{name}.description"},
               "frame": frame, "show_toast": True, "announce_to_chat": frame != "task", "hidden": False}
    if background:
        display["background"] = background
    data = {"display": display, "criteria": criteria, "requirements": [list(criteria.keys())]}
    if parent:
        data["parent"] = parent
    write(root, f"advancement/automaton/{name}.json", data)


def main(root: Path):
    write(root, "loot_table/entities/barb_wheel.json", {"pools": [
        pool([item("minecraft:iron_nugget", 2, 5)]),
        pool([item("iaf_legends:clockwork_gear", 1, 1)], chance=0.4),
        pool([item("minecraft:arrow", 1, 3)], chance=0.5)]})
    write(root, "loot_table/entities/bladeseeker.json", {"pools": [
        pool([item("minecraft:iron_nugget", 3, 6)]),
        pool([item("iaf_legends:clockwork_gear", 1, 2)], chance=0.5),
        pool([item("minecraft:copper_ingot", 1, 2)], chance=0.3)]})
    write(root, "loot_table/entities/automaton_creator.json", {"pools": [
        pool([item("iaf_legends:automaton_core", 1, 1)]),
        pool([item("iaf_legends:clockwork_gear", 6, 10)]),
        pool([item("minecraft:iron_ingot", 8, 16)]),
        pool([item("minecraft:copper_ingot", 12, 24)]),
        pool([item("minecraft:redstone", 10, 20)]),
        pool([item("iaf_legends:control_rod", 1, 1)], chance=0.35)]})
    write(root, "loot_table/chest/clockwork_foundry.json", {"type": "minecraft:chest", "pools": [
        pool([item("minecraft:iron_ingot", 3, 8, 5), item("minecraft:copper_ingot", 4, 10, 5), item("minecraft:redstone", 4, 12, 4),
              item("minecraft:gold_ingot", 1, 4, 3), item("minecraft:piston", 1, 2, 2), item("minecraft:iron_nugget", 6, 14, 3),
              item("minecraft:clock", 1, 1, 1), item("minecraft:spyglass", 1, 1, 1)],
             rolls={"type": "minecraft:uniform", "min": 3, "max": 6}),
        pool([item("iaf_legends:clockwork_gear", 1, 3)], chance=0.7),
        pool([item("iaf_legends:automaton_core", 1, 1)], chance=0.1)]})
    write(root, "recipe/control_rod.json", {"type": "minecraft:crafting_shaped", "category": "equipment",
          "pattern": [" G ", "GCG", " I "], "key": {"G": {"item": "iaf_legends:clockwork_gear"}, "C": {"item": "iaf_legends:automaton_core"},
                                                    "I": {"item": "minecraft:iron_ingot"}},
          "result": {"id": "iaf_legends:control_rod", "count": 1}})
    write(root, "tags/worldgen/biome/has_structure/clockwork_foundry.json", {"values": ["minecraft:desert", "#minecraft:is_badlands"]})
    structure(root, "clockwork_foundry", "clockwork_foundry", -1, "beard_thin", 36, 14, 52917304, "clockwork_foundry")
    template_pool(root, "clockwork_foundry", ["clockwork_foundry"])
    advancement(root, "root", "iaf_legends:clockwork_gear", "task", {"gear": has("iaf_legends:clockwork_gear")},
                background="minecraft:textures/block/smooth_stone.png")
    advancement(root, "creator", "iaf_legends:automaton_core", "goal", {"kill": kill("iaf_legends:automaton_creator")}, "iaf_legends:automaton/root")
    advancement(root, "rod", "iaf_legends:control_rod", "challenge", {"rod": has("iaf_legends:control_rod")}, "iaf_legends:automaton/creator")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
