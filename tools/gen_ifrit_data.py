"""Data of the Ifrit: loot tables, recipes, the sanctum's worldgen and advancements. Run after the other generators.

Usage: python -I tools/gen_ifrit_data.py <src/main/resources/data/iaf_legends dir>
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from gen_vampire_data import item, pool, write, has, kill  # noqa: E402


def advancement(root, name, icon, frame, criteria, parent=None, background=None):
    display = {"icon": {"id": icon}, "title": {"translate": f"advancements.iaf_legends.ifrit.{name}.title"},
               "description": {"translate": f"advancements.iaf_legends.ifrit.{name}.description"},
               "frame": frame, "show_toast": True, "announce_to_chat": frame != "task", "hidden": False}
    if background:
        display["background"] = background
    data = {"display": display, "criteria": criteria, "requirements": [list(criteria.keys())]}
    if parent:
        data["parent"] = parent
    write(root, f"advancement/ifrit/{name}.json", data)


def main(root: Path):
    # loot: the ring and ash at every kill; the fire clones leave nothing behind
    write(root, "loot_table/entities/ifrit.json", {"pools": [
        pool([item("iaf_legends:primordial_ring", 1, 1)]),
        pool([item("iaf_legends:ifrit_ash", 6, 10)]),
        pool([item("minecraft:blaze_rod", 4, 8)]),
        pool([item("minecraft:netherite_scrap", 1, 2), item("minecraft:gold_block", 1, 2), item("minecraft:magma_cream", 4, 9)], chance=0.6)]})
    write(root, "loot_table/entities/ifrit_clone.json", {"pools": []})
    write(root, "loot_table/blocks/ifrit_altar.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "entries": [item("iaf_legends:ifrit_altar")], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    write(root, "loot_table/chest/ifrit_sanctum.json", {"type": "minecraft:chest", "pools": [
        pool([item("minecraft:blaze_rod", 2, 5, 5), item("minecraft:gold_ingot", 3, 8, 4), item("minecraft:magma_cream", 2, 6, 4),
              item("minecraft:obsidian", 2, 6, 3), item("minecraft:ancient_debris", 1, 2, 1), item("minecraft:fire_charge", 2, 6, 3)],
             rolls={"type": "minecraft:uniform", "min": 3, "max": 6}),
        pool([item("iaf_legends:primordial_ember", 1, 1)], chance=0.5),
        pool([item("minecraft:ghast_tear", 1, 2)], chance=0.4)]})
    # recipes: the first ember needs a ghast tear, later ones can be made from the ash
    write(root, "recipe/primordial_ember.json", {"type": "minecraft:crafting_shaped", "category": "misc",
          "pattern": [" R ", "RGR", " R "], "key": {"R": {"item": "minecraft:blaze_rod"}, "G": {"item": "minecraft:ghast_tear"}},
          "result": {"id": "iaf_legends:primordial_ember", "count": 1}})
    write(root, "recipe/primordial_ember_from_ash.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
          "ingredients": [{"item": "iaf_legends:ifrit_ash"}, {"item": "minecraft:blaze_rod"}, {"item": "minecraft:blaze_rod"}],
          "result": {"id": "iaf_legends:primordial_ember", "count": 1}})
    # the sanctum
    write(root, "tags/worldgen/biome/has_structure/ifrit_sanctum.json", {"values": ["minecraft:nether_wastes", "minecraft:basalt_deltas"]})
    write(root, "worldgen/structure/ifrit_sanctum.json", {
        "type": "minecraft:jigsaw", "biomes": "#iaf_legends:has_structure/ifrit_sanctum", "step": "surface_structures",
        "spawn_overrides": {}, "start_pool": "iaf_legends:ifrit_sanctum/start", "size": 1,
        "start_height": {"absolute": 33}, "max_distance_from_center": 40, "use_expansion_hack": False})
    write(root, "worldgen/structure_set/ifrit_sanctum.json", {
        "structures": [{"structure": "iaf_legends:ifrit_sanctum", "weight": 1}],
        "placement": {"type": "minecraft:random_spread", "spacing": 24, "separation": 8, "salt": 71925631}})
    write(root, "worldgen/template_pool/ifrit_sanctum/start.json", {"fallback": "minecraft:empty", "elements": [{
        "weight": 1, "element": {"element_type": "minecraft:single_pool_element", "location": "iaf_legends:ifrit_sanctum",
                                  "processors": "minecraft:empty", "projection": "rigid"}}]})
    # advancements
    advancement(root, "root", "iaf_legends:primordial_ember", "task", {"ember": has("iaf_legends:primordial_ember"),
                "ash": has("iaf_legends:ifrit_ash")}, background="minecraft:textures/block/blackstone.png")
    advancement(root, "ifrit", "iaf_legends:ifrit_ash", "goal", {"kill": kill("iaf_legends:ifrit")}, "iaf_legends:ifrit/root")
    advancement(root, "ring", "iaf_legends:primordial_ring", "challenge", {"ring": has("iaf_legends:primordial_ring")}, "iaf_legends:ifrit/ifrit")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
