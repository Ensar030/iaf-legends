# M0: Ergebnisse der Spikes (Ice and Fire CE 2.2, dekompiliert mit Vineflower)

| Frage | Ergebnis | Folge |
|---|---|---|
| Lässt sich `DreadQueenEntity` registrieren? | **Ja.** Öffentlicher Konstruktor `(EntityType, Level)`, erbt von `DreadMobEntity`. Hat Boss-Bar, `ANIMATION_SPAWN` und die Ausrüstung Queen-Schwert/-Stab, sonst nur Vanilla-Nahkampf-KI. | `DreadQueen extends DreadQueenEntity`; Kampf-KI und Phasen kommen in M3 dazu |
| Gibt es ein Queen-Modell? | **Nein.** Nur Texturen (128×64, gleiches Format wie die Dread Knights): `dread_queen`, `_eyes`, `_inactive`, `_injured`. `DreadBaseModel` ist package-private, `DreadKnightModel` an `DreadKnightEntity` gebunden. | GeckoLib-Modell in M3, bis dahin Platzhalter-Renderer |
| Black Frost als Unterklasse von `IceDragonEntity`? | **Ja.** `black_frost.png` und `_eyes` haben dasselbe 512×256-UV-Layout wie die Eisdrachen-Texturen. Renderer: `DragonBaseEntityRenderer` mit `TabulaModelHandlerHelper.getModel(IafRenderers.ICE_DRAGON, …)`, Farb-Layer entfernt. | Kein eigener Drachen nötig, die IaF-Flug-KI läuft im Gametest |
| Drachen-HP | IaF skaliert HP mit dem Alter in `refreshDirtyAttributes()` | Override setzt die HP aus der Config |
| Drachen-Loot | IaF-Drachen hinterlassen einen Kadaver, der Loot kommt beim Ernten aus `getDeadLootTable()` | `iaf_legends:entities/black_frost` |
| `DragonForgeSpeed`-Attribut | IaF fügt es nur seinen eigenen Drachen hinzu | wird in `EntityAttributeModificationEvent` ergänzt |
| `DreadQueenStaffItem` | **Leere Klasse** ohne Funktion | Funktion in M3 über `PlayerInteractEvent.RightClickItem` |
| `LichStaffItem` | Funktioniert (schießt `DreadLichSkullEntity`), steht aber in keiner Loot-Tabelle | Global Loot Modifier in M2 (5 %) |
| Bestiary | `IafRegistries.BESTIARY_PAGE` ist eine eigene, nicht eingefrorene `DefaultedMappedRegistry`; Texte liegen unter `assets/iceandfire/lang/bestiary/<lang>_0/<name>_<n>.txt` | Eigene Seiten per `Registry.register` + Textdateien im iceandfire-Namespace (M10) |
| Dragonforge-Rezepte | datengetrieben (`"type": "iceandfire:dragonforge"`, `dragonType`, `blood`, `input`, `result`) | Black-Frost-Blut-Rezepte als reine JSONs (M3) |
| Lich-Konvertierung | `DreadMobEntity.necromancyEntity` per `instanceof` (Zombie/IHumanoid → Ghoul, Untote/Skelett/Spieler → Thrall, Arthropoden → Scuttler, Pferd → Dread Horse, Tier → Beast) | Neue Mobs fallen automatisch in diese Klassen |
| Gametest mit Spieler | Ein Mock-`ServerPlayer` bringt den Gametest-Server zum Absturz, weil IaF Attachments per Netzwerk synchronisiert | Spielerabhängige Logik bekommt Spielerlisten als Parameter, Tests nutzen `FakePlayer` |
