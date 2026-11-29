"""One-off patch: changelog, README and version for the goblins (0.7.0). Kept for reference."""
p = "CHANGELOG.md"
s = open(p, encoding="utf-8").read()
entry = """# Changelog

## 0.7.0 – Goblins
Laut Wiki: kriegerische Stämme in zwei Arten (Höhle und Wald), geführt vom Häuptling beziehungsweise König, mit Waffen, Rüstung, Verbündeten, Gift und TNT.
- **Waldgoblin und Höhlengoblin:** kleine, flinke Krieger. Jeder gehört einem **Stamm** (Waldstämme: Mooskralle, Dornenspeer, Rotkappe; Höhlenstämme: Tiefgräber, Düsterzahn, Eisenkiefer) und **Stämme führen Krieg gegeneinander** (Config `tribalWar`). Goblins, die zusammen spawnen, teilen ihren Stamm.
- **Rollen:** Kämpfer (vergifteter Dolch), Werfer (vergiftete Pfeile) und Bomber (werfen Goblinbomben).
- **Goblin-Häuptling (Wald) und Goblinkönig (Höhlen):** 120 HP, stark gepanzert. Sie geben dem Stamm in 16 Blöcken Stärke und rufen ihn mit einem Kriegsschrei zur Hilfe, sobald sie ein Ziel haben. Der Häuptling lässt sein Totem fallen, der König seine Krone.
- **Verbündete:** Wolfsreiter im Waldlager, Spinnenreiter im Bau, und ein Troll als Wächter im Waldlager.
- **Items:** Goblindolch (vergiftet), **Goblinbombe** (wirfbar; zerstört standardmäßig keine Blöcke, `bombsBreakBlocks`), **Totem des Häuptlings** (im Inventar: Goblins lassen dich in Ruhe) und **Krone des Königs** (Helm, dasselbe), Bannervorlage (Papier + Totem), 4 Spawn-Eier. Dazu 5 Erfolge (DE/EN). Wer einen Goblin zuerst angreift, wird trotz Totem bekämpft.
- **Waldlager:** Palisade, vier Hütten, Häuptlingszelt in Stammesfarbe, Totempfahl mit Stammesbanner, Lagerfeuer, Truhen, Wolfsreiter und Troll. Erscheint in Wäldern, Taiga, Dschungel und Sumpf.
- **Höhlenbau:** ein tiefer Saal unter Bergen und Hügeln mit Thron, Gold, Netzen und Truhen. Ein Schacht mit Leiter führt zu einer kleinen Hütte an der Oberfläche. Erscheint in Bergen und Hügeln, selten.
- Natürliche Spawns: Waldgoblins in Wäldern und Taiga, Höhlengoblins unter der Oberfläche überall in der Oberwelt, jeweils in Gruppen.
- **Modelle:** ein GeckoLib-Modell für alle Goblins (Stammesfarbe auf der Kleidung), Häuptling mit Federkopfschmuck, König mit Krone. Das Aussehen **konnte ich nicht im Spiel prüfen**.
- Tests: 84 Gametests (9 neu für Goblins), der Smoke-Test erzeugt auf einem echten Server ein Lager und einen Bau (Stamm, Anführer, Reiter, Boden, Truhe, Schachtleiter). Der Smoke-Test läuft jetzt auf einer festen Welt (`level-seed`) und ohne Watchdog, weil die Strukturen sonst manchmal übereinanderlagen oder die Suche zu lange dauerte.
- Nicht gemacht: Kriegshorn, Stammesraids auf Lager, Goblins reiten keine Creeper. Die Goblins tragen ihre Waffen nur im Modell, nicht als Gegenstand in der Hand.

"""
s = s.replace("# Changelog\n\n", entry, 1)
open(p, "w", encoding="utf-8").write(s)

p = "README.md"
s = open(p, encoding="utf-8").read()
s = s.replace("**Status: 0.6.0.**", "**Status: 0.7.0.**").replace("**Stand 0.6.0:**", "**Stand 0.7.0:**")
s = s.replace("silver, garlic and the sun are their bane.",
              "silver, garlic and the sun are their bane. Goblin tribes of forest and cave wage war on each other, led by a Chief or a King, with poison, bombs and wolf and spider riders.")
s = s.replace("Silber, Knoblauch und die Sonne sind ihr Verhängnis.",
              "Silber, Knoblauch und die Sonne sind ihr Verhängnis. Goblinstämme in Wald und Höhle führen Krieg gegeneinander, geführt von Häuptling oder König, mit Gift, Bomben und Wolfs- und Spinnenreitern.")
s = s.replace("Vampire section: lord health, lifesteal, sun burn, silver factor.",
              "Vampire section: lord health, lifesteal, sun burn, silver factor. Goblin section: tribal war, bombs breaking blocks, leader health.")
open(p, "w", encoding="utf-8").write(s)

p = "gradle.properties"
s = open(p, encoding="utf-8").read().replace("mod_version=0.6.0", "mod_version=0.7.0")
open(p, "w", encoding="utf-8").write(s)
