# Ice and Fire: Legends

*Deutsch weiter unten.*

An addon for **Ice and Fire Community Edition 2.2+** (NeoForge 1.21.1) that adds the content the Ice and Fire wiki has listed as *upcoming* for years: the Dread Queen and her dragon Black Frost, the Dreadlands, Kraken, Werewolves, Vampires, Goblins, the Ifrit, Automatons and Unicorns. It also makes Ice and Fire items obtainable that CE registers but never drops (Blade and Staff of the Dreaded Queen, Lich Staff, Dreadwood, …).

**Status: 0.4.0.** Unicorns are done (spawning, taming, healing aura, horn, Potion of Purity, banner pattern). Every mausoleum holds a Dread Portal: collect 9 Dread Portal Shards from mausoleum chests (at most 2 per mausoleum) to open the way into the Dreadlands, an eternally dark frozen dimension with four biomes and Dreadwood forests. Liches drop their staff. The Dreadlands lie under thick fog and an everlasting snowstorm that freezes the unprotected. In her vast castle waits Cryona, the Dread Queen, with her undead ice dragon Black Frost: a two-phase boss fight with frost magic, minion waves and dragon riding. Drops: her crown, sword and staff, Frostbone armour and Dreadsteel. Lich Spires and Frozen Crypts (opened with the Gravemaster's Key) complete the Dreadlands.

## Requirements
- NeoForge 21.1.x, Minecraft 1.21.1
- Ice and Fire Community Edition 2.2+ (with uranus and jupiter)
- GeckoLib 4.9+

## Config
`config/iaf_legends-common.toml`: one section per category, each with `enabled`. Dread section: queen/dragon health, awaken range, portal shard chances, lich staff chance.

## License
LGPL-3.0-only (see `LICENSE` and `LICENSE-GPL`), the same as Ice and Fire. Ice and Fire by Alexthe666, Community Edition by IAFEnvoy and contributors. This addon references Ice and Fire assets at runtime and does not redistribute them.

---

## Deutsch

Addon für **Ice and Fire Community Edition 2.2+** (NeoForge 1.21.1). Es bringt die Inhalte, die im Ice-and-Fire-Wiki seit Jahren unter *Upcoming* stehen: die Dread Queen mit ihrem Drachen Black Frost, die Dreadlands, Kraken, Werwölfe, Vampire, Goblins, den Ifrit, Automatons und Einhörner. Außerdem bekommen CE-Items, die registriert, aber nirgends erhältlich sind, endlich eine Quelle.

**Stand 0.4.0:** Die Einhörner sind fertig. Jedes Mausoleum hat ein Dread-Portal: 9 Dread-Portalscherben aus Mausoleum-Kisten (höchstens 2 pro Mausoleum) öffnen den Weg in die Dreadlands, eine ewig dunkle, gefrorene Dimension mit vier Biomen und Dreadwood-Wäldern. Liches droppen ihren Stab. Über den Dreadlands liegen dichter Nebel und ein ewiger Schneesturm, der Ungeschützte erfrieren lässt. In ihrer riesigen Burg wartet Cryona, die Dread Queen, mit ihrem untoten Eisdrachen Black Frost: ein Bosskampf in zwei Phasen mit Frostmagie, Dienerwellen und Drachenritt. Sie droppt Krone, Schwert und Stab; dazu gibt es Frostbein-Rüstung und Dreadstahl. Lich-Türme und gefrorene Grüfte (zu öffnen mit dem Gravemaster's Key) runden die Dreadlands ab.

**Testen:** `gradlew runGameTestServer` startet die Gametests gegen die Jars in `run/mods`, `gradlew runSmokeServer` den Smoke-Test auf einem echten Server mit den echten Dreadlands (Jars in `run-smoke/mods`), `gradlew runClient` den Dev-Client (Jars in `run-client/mods`).

## Building / Bauen
The jars of Ice and Fire CE 2.2, uranus and jupiter are not part of this repository. Copy them from the modpack into `libs/` (compile) and `run/mods/` (gametests), then run `gradlew build`.

Die Jars von Ice and Fire CE 2.2, uranus und jupiter liegen nicht im Repo: aus dem Modpack nach `libs/` (Kompilieren) und `run/mods/` (Gametests) kopieren, dann `gradlew build`.

Branches: `develop` is where development happens; `main` holds released versions.
