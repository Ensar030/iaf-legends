"""One-off patch: changelog and version for taming Black Frost (0.7.1). Kept for reference."""
p = "CHANGELOG.md"
s = open(p, encoding="utf-8").read()
entry = """# Changelog

## 0.7.1 – Black Frost lässt sich zähmen
- Wer die **Krone der Dread Queen** trägt und mit dem **Stab der Dread Queen** **voll aufgeladene Schüsse** (Gletscherkugel mit 100 % Ladung) auf **Black Frost** abgibt, zähmt sie. Standard: **3 Treffer**, die höchstens 30 Sekunden auseinanderliegen (`dread.blackFrostTameShots`). Die Schüsse verletzen sie nicht, sie erschaudert (Schneepartikel, Anzeige 1/3, 2/3).
- Ohne Krone oder mit nicht voll aufgeladenem Schuss ändert sich nichts: Die Kugel verletzt sie und friert sie wie bisher.
- Gezähmt gehört sie dem Schützen, steht nicht mehr unter dem Befehl der Dread Queen und lässt sich wie jeder gezähmte Ice-and-Fire-Drache behandeln (Befehle, Reiten). Die Queen zählt sie nicht mehr zu sich; hat sie ihren Drachen noch nicht wiederbelebt, ruft sie in Phase 2 einmal einen neuen.
- Black Frost behält ihre Größe (Stufe 6 oder 7) und ihre Lebenspunkte. Dread-Kreaturen greifen sie weiter nicht an.
- Tests: 88 Gametests (3 neu), dreimal in Folge bestanden. **Nicht im Spiel geprüft:** Reiten und Befehle am gezähmten Black Frost (das übernimmt der Ice-and-Fire-Code), und ob die Kugel im Flug den Drachen so trifft, wie der Test es nachstellt.

"""
s = s.replace("# Changelog\n\n", entry, 1)
open(p, "w", encoding="utf-8").write(s)
p = "gradle.properties"
s = open(p, encoding="utf-8").read().replace("mod_version=0.7.0", "mod_version=0.7.1")
open(p, "w", encoding="utf-8").write(s)
p = "README.md"
s = open(p, encoding="utf-8").read()
s = s.replace("**Status: 0.7.0.**", "**Status: 0.7.1.**").replace("**Stand 0.7.0:**", "**Stand 0.7.1:**")
s = s.replace("a two-phase boss fight with frost magic, minion waves and dragon riding.", "a two-phase boss fight with frost magic, minion waves and dragon riding. Wearing her crown, three fully charged staff shots tame Black Frost.")
s = s.replace("ein Bosskampf in zwei Phasen mit Frostmagie, Dienerwellen und Drachenritt.", "ein Bosskampf in zwei Phasen mit Frostmagie, Dienerwellen und Drachenritt. Mit ihrer Krone auf dem Kopf zähmen drei voll aufgeladene Stabschüsse Black Frost.")
open(p, "w", encoding="utf-8").write(s)
