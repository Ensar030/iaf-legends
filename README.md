# Ice and Fire: Legends

*Deutsch weiter unten.*

An addon for **Ice and Fire Community Edition 2.2+** (NeoForge 1.21.1) that adds the content the Ice and Fire wiki has listed as *upcoming* for years. It also makes Ice and Fire items obtainable that CE registers but never drops (Blade and Staff of the Dreaded Queen, Lich Staff, Dreadwood, ...).

**Status: 0.11.0.** Done: every category of the wiki's Upcoming page: Unicorns, the Dread Queen with Black Frost and the Dreadlands, Werewolves, the Kraken, Vampires, Goblins, the Ifrit, a reworked End boss and the Automatons.

## Content

- **Unicorns:** spawning, taming, healing aura, horn, Potion of Purity, banner pattern.
- **Dread Queen, Black Frost and the Dreadlands:** every mausoleum holds a Dread Portal; 9 Dread Portal Shards from mausoleum chests open the way into the Dreadlands, a dark frozen dimension with four biomes, thick fog and an everlasting snowstorm. Cryona, the Dread Queen, waits in her castle with the undead ice dragon Black Frost (two-phase boss fight, minion waves, dragon riding). Wearing her crown, three fully charged staff shots tame Black Frost. Lich Spires, Frozen Crypts, Frostbone armour, Dreadsteel.
- **Werewolves:** hermits by day, wolf-men by night; only silver hurts them. Their bite spreads a curse that is cured only by dying to a silver weapon. Wolf Amulet, Moonhide armour, wolfsbane.
- **Kraken:** a multipart mini-boss in the cold deep sea with eight severable tentacles; wakes to noise or the Abyssal Lure. Optional: attacks Sable ships.
- **Vampires:** cave vampires, castle nobles and the Vampire Lord; silver, garlic and the sun are their bane.
- **Goblins:** forest and cave tribes at war with each other, led by a Chief or a King, with poison, bombs and wolf and spider riders.
- **Aeon Dragon:** the Ender Dragon keeps all its vanilla behaviour (phases, crystals, boss bar) but wears the lightning dragon model with its own skin, and its fire is replaced by a violet laser. It leaves *The End of Eternity* (turns time and weather, rewinds death) and an Aeon Egg that hatches by lightning into a stage 6 dragon with a dimension leap (key J).
- **Ifrit:** the fire lord of the Nether sleeps in no cave: a basalt sanctum with a lava moat holds his altar. A Primordial Ember calls him. He hovers, hurls fireballs, lets lava erupt under his enemies and splits off fire clones in the second phase. He leaves the Primordial Ring: immunity to fire and lava, speed in lava and Pyrokinesis (key G; sneaking puts fires out).
- **Automatons:** the Automaton Creator sleeps in the Clockwork Foundry, a walled copper hall in the desert and badlands. He wakes when you come near, rains arrows from his gatling, stamps the ground, builds Barb Wheels (arrow shooters) and Bladeseekers (sword fighters) and, in the second phase, charges. When he falls, the machines he built fall silent. He leaves the Automaton Core: with Clockwork Gears it makes the Control Rod, which takes over Barb Wheels and Bladeseekers as your own army.

- **Bestiary:** nine pages of this mod join the Ice and Fire bestiary (handed out by its lectern).
- **Sounds:** every new mob has its own voice (ambient, hurt, death and special attacks), synthesized by `tools/gen_sounds.py`, with subtitles.

## Requirements
- NeoForge 21.1.x, Minecraft 1.21.1
- Ice and Fire Community Edition 2.2+ (with uranus and jupiter)
- GeckoLib 4.9+
- Optional: Sable 2.x (the Kraken then also attacks ships)

## Config
`config/iaf_legends-common.toml`: one section per category, each with `enabled` where it makes sense (the Aeon Dragon can be switched off to keep the vanilla Ender Dragon). Dread: queen and dragon health, awaken range, portal shard chances, lich staff chance. Kraken: health, wake radius, lure range, boat destruction. Vampire: lord health, lifesteal, sun burn, silver factor. Goblin: tribal war, bombs breaking blocks, leader health. Aeon: boss health, laser damage, loot, level costs, leap cooldown. Ifrit: health, griefing, Pyrokinesis cooldown and range. Automaton: Creator health, whether he wakes by himself.

## Credits and license
LGPL-3.0-only (see `LICENSE` and `LICENSE-GPL`), the same as Ice and Fire. See `CREDITS.md`. This addon references Ice and Fire assets at runtime and does not redistribute them, with one exception listed there.

---

## Deutsch

Addon für **Ice and Fire Community Edition 2.2+** (NeoForge 1.21.1). Es bringt die Inhalte, die im Ice-and-Fire-Wiki seit Jahren unter *Upcoming* stehen. Außerdem bekommen CE-Items, die registriert, aber nirgends erhältlich sind, endlich eine Quelle.

**Stand 0.11.0.** Fertig: alle Kategorien der Upcoming-Seite des Wikis: Einhörner, die Dread Queen mit Black Frost und die Dreadlands, Werwölfe, der Kraken, Vampire, Goblins, der Ifrit, ein überarbeiteter End-Boss und die Automatons.

- **Einhörner:** Spawn, Zähmung, Heilaura, Horn, Trank der Reinheit, Bannermuster.
- **Dread Queen, Black Frost, Dreadlands:** Jedes Mausoleum hat ein Dread-Portal; 9 Portalscherben aus Mausoleum-Kisten öffnen den Weg in die Dreadlands (dunkle, gefrorene Dimension, dichter Nebel, ewiger Schneesturm). In ihrer Burg wartet Cryona mit dem untoten Eisdrachen Black Frost (Bosskampf in zwei Phasen, Dienerwellen, Drachenreiten). Mit ihrer Krone auf dem Kopf zähmen drei voll aufgeladene Stab-Schüsse Black Frost.
- **Werwölfe:** tagsüber Einsiedler, nachts Wolfsmenschen; nur Silber verletzt sie. Ihr Biss überträgt einen Fluch, der nur durch den Tod an einer Silberwaffe heilt.
- **Kraken:** Mehrteil-Mini-Boss der kalten Tiefsee mit acht abtrennbaren Tentakeln; wacht bei Lärm oder durch den Abgrundlockruf auf. Optional greift er Sable-Schiffe an.
- **Vampire:** Höhlenvampire, Burgadel und der Vampirlord; Silber, Knoblauch und die Sonne sind ihr Verhängnis.
- **Goblins:** Wald- und Höhlenstämme im Krieg gegeneinander, geführt von Häuptling oder König, mit Gift, Bomben und Wolf- und Spinnenreitern.
- **Äon-Drache:** Der Enderdrache behält sein Vanilla-Verhalten (Phasen, Kristalle, Bossleiste), trägt aber das Modell des Blitzdrachen mit eigener Textur; sein Feuer ist durch einen violetten Laser ersetzt. Beute: *Das Ende der Ewigkeit* (Zeit und Wetter, Zeit-Rücklauf beim Tod) und ein Äon-Ei, das nach einem Blitzschlag zu einem Stage-6-Drachen mit Dimensionssprung (Taste J) schlüpft.
- **Ifrit:** Der Herr der Flammen wohnt in einem Basalt-Heiligtum mit Lavagraben im Nether; eine Urglut auf dem Altar ruft ihn. Er schwebt, wirft Feuerbälle, lässt Lava unter seinen Feinden ausbrechen und spaltet in Phase 2 Feuerklone ab. Beute: der Primordialring (immun gegen Feuer und Lava, schnell in Lava, Pyrokinese auf Taste G; Schleichen löscht Feuer).
- **Automatons:** Der Automaton-Schöpfer schläft in der Uhrwerk-Gießerei, einer ummauerten Kupferhalle in Wüste und Tafelbergen. Er erwacht, wenn du näher kommst, lässt Pfeile aus seiner Gatling regnen, stampft den Boden, baut Stachelräder (Pfeilschützen) und Klingensucher (Schwertkämpfer) und stürmt in Phase 2. Fällt er, verstummen die Maschinen, die er gebaut hat. Beute: der Automatonkern; mit Uhrwerkzahnrädern wird daraus der Steuerstab, der Stachelräder und Klingensucher als eigene Armee übernimmt.
- **Sounds:** Jeder neue Mob hat seine eigene Stimme (Umgebung, Schaden, Tod und Spezialangriffe), erzeugt von `tools/gen_sounds.py`, mit Untertiteln.

**Testen:** `gradlew runGameTestServer` startet die Gametests gegen die Jars in `run/mods`, `gradlew runSmokeServer` den Smoke-Test auf einem echten Server mit den echten Dreadlands, dem Ende und dem Nether (Jars in `run-smoke/mods`), `gradlew runClient` den Dev-Client (Jars in `run-client/mods`).

## Building / Bauen
The jars of Ice and Fire CE 2.2, uranus and jupiter are not part of this repository. Copy them (and, for the optional ship attacks, the Sable jars) from the modpack into `libs/` (compile) and `run/mods/` (gametests), then run `gradlew build`.

Die Jars von Ice and Fire CE 2.2, uranus und jupiter liegen nicht im Repo: aus dem Modpack nach `libs/` (Kompilieren) und `run/mods/` (Gametests) kopieren, dann `gradlew build`.

Branches: `develop` is where development happens; `main` holds released versions.
