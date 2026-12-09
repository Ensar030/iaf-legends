# Changelog

## 0.13.3 – Weniger Höhlenvampire
- Der Spawn-Anteil der Höhlenvampire sinkt von Gewicht 6 auf 2 (rund zwei Drittel weniger; Gewichte sind ganzzahlig, genau 70 % gehen nicht). Gruppengröße 2 bis 3 bleibt.

## 0.13.2 – Köpfe zucken nicht mehr
- **Fehler:** Die Köpfe sprangen weiter in alle Richtungen. Ursache: `HeadLook` addierte den Blickwinkel in jedem Bild auf den aktuellen Wert des Knochens; GeckoLib setzt einen Knochen ohne Keyframes nicht zurück, also summierte sich der Winkel Bild für Bild auf. Jetzt wird der Winkel von der Ruhepose des Knochens aus gesetzt. Bewegungsbereich wieder klein (45 Grad seitlich, 30 hoch/runter). Gilt für Goblins, Vampire, Werwolf, Ifrit und Einhorn. **Ungesehen im Spiel**; die Ursache folgt aus dem GeckoLib-Code. Nebenwirkung: Eine Kopf-Animation (z. B. Nicken) wird dabei vom Blickwinkel überschrieben.

## 0.13.1 – Black Frost kleiner, Kraken-Arme
- **Black Frost** ist standardmäßig Stufe 5 statt 6 (eine Stufe kleiner). Der Config-Schlüssel heißt jetzt `blackFrostSizeStage`, damit der alte Wert 6 aus bestehenden Configs nicht mehr gilt; bereits gespawnte Black Frosts behalten ihre Größe.
- **Kraken:** Arme, die nichts halten, werden pro Bild aus der gezeichneten Körperposition berechnet statt aus der (nachhinkenden) Teilentität; sie schweben so nicht mehr vom bewegten Kraken weg. **Ungesehen im Spiel**, die Ursache ist aus dem Screenshot und dem Code vermutet.
- Dread Queen („stirbt nicht“) auf Wunsch übersprungen.

## 0.13.0 – Große Fehlerliste
Abgearbeitet nach der Liste des Spielers. **Nichts davon im Spiel gesehen**; Gametests (138) laufen, Modelle wurden nur mit einem Software-Vorschauprogramm (`tools/preview_geo.py`) angeschaut.
- **Äon-Drache:** kleiner (`MODEL_SCALE` 0,5), Flügel im festen Takt ohne Hänger, Laser dreht sich beim Schießen nach (`hover`), Zeit- und Wettersteuerung bezahlt in XP-Punkten statt Leveln (`Xp`). Offen: ob der Strahl genau am Maul austritt.
- **Dread:** Dread-Staff friert schon bei kleinster Ladung sichtbar ein (Effekt „Gefroren“), länger je Stufe; Eissäule auch auf Schnee; Eis bröckelt von unten nach oben; Drachen zerstören keine Blöcke der Dread Citadel (Tag `dread_citadel_blocks`); Drachen der Königin erscheinen mit Abstand. Offen: Trefferbox des Black Frost beim Ruhen, „Königin stirbt nicht“ (im Test nicht nachstellbar).
- **Kraken:** Arme sind überall treffbar und lassen im Überlebensmodus los. Offen: „Arme schweben ab“.
- **Goblin:** Camp ohne Bäume im Gebäude und ohne schwebende Fackeln; Reitpose auf dem Wolf.
- **Köpfe:** größerer Bewegungsbereich (100 Grad seitlich, 60 hoch).
- **Neue Modelle und Texturen** nach den Wiki-Bildern: Ifrit, Vampire, Automatons samt Schöpfer.
- **Einhorn:** blaue Augen; der ganze Hals dreht sich mit dem Kopf am Halsansatz; Sitzposition wie beim Pferd; neue Geh- und Laufanimation (Beinheben, Körperwippen, Nicken).
- **Werwolf:** der Einsiedler hält den Stab jetzt in der Hand; das Wolfsamulett allein genügt zur Verwandlung (auch ohne Biss), die Taste wirkt, sobald man das Amulett trägt.
- **Vampirburg:** Teppich, Truhen und Vampire standen im Boden; Tore und Tür sind jetzt ebenerdig.
- **Blutrausch** und die anderen drei Effekte haben jetzt Symbole (`textures/mob_effect`, `tools/effect_icons.py`).
- **Kreativmenü** sortiert: Altäre, Waffen, Rüstung, Materialien, Tränke, Bannermuster, Spawn-Eier.
- **Nebel** in den Dreadlands dünner (Standard 24 bis 110 Blöcke statt 2 bis 36; bestehende Configs behalten ihre Werte).
- Logo der Mod.
- **Nicht angefasst/unklar:** Einsiedler-Kopf (Punkt 5), Namen-Wunsch beim Amulett war mehrdeutig, Textur des Einhorns nur als Vorschau geprüft.

## 0.12.1 – Köpfe und Goblin-Stimmen
- **Fehler:** Nach einem Schlag drehten sich die Köpfe von Goblins (z. B. Goblin-König), Vampiren, Werwölfen und dem Ifrit wild herum. GeckoLib liefert den Kopfwinkel als einfache Differenz von Kopf- und Körperdrehung, ohne sie in den Bereich -180 bis 180 Grad zu bringen; nach Rückstoß oder einer Drehung zum Angreifer sind das z. B. 340 statt -20 Grad. Neue Klasse `HeadLook` bringt den Winkel in den Bereich und begrenzt ihn auf 70 Grad zur Seite und 45 Grad hoch/runter. **Ungesehen im Spiel:** die Ursache folgt aus dem GeckoLib-Code, der Fehler selbst wurde nicht nachgestellt.
- **Goblin-Stimmen:** Die synthetischen Goblin-Laute klangen schlecht und sind entfernt (9 Klangereignisse, 21 Dateien). Goblins sprechen jetzt mit Plünderer-Stimmen (klein hoch, Häuptlinge und König mit Vindicator-Stimme und Ravager-Gebrüll, tiefer). **Ungehört**, wie das klingt.

## 0.12.0 – Der Äon-Drache, neu gebaut
Auf Wunsch komplett überarbeitet: Der Äon-Drache **ist jetzt der Vanilla-Enderdrache** mit seiner ganzen Logik; nur das Feuer wird ersetzt.
- **Logik:** keine eigene Entität und keine eigene KI mehr. Phasen, Landen, Kristalle, Bossleiste, Tod und Ei bleiben Vanilla. Der Feuerball des Sturzflugs und die Atemwolke im Sitzen werden beim Erscheinen abgefangen und durch den violetten Laser ersetzt (Aufladen 1,5 s, Strahl 2 s, begrenzte Drehgeschwindigkeit, vorausgezielt). Schaden `AEON_LASER_DAMAGE`, Krater nur mit Griefing.
- **Modell:** das Modell des Blitzdrachen von Ice and Fire mit der bisherigen Äon-Textur samt Leuchtaugen, an Stelle des Vanilla-Modells.
- **Flügel:** schlugen vorher nur minimal (die Flugphase des Modells wurde nie weitergezählt). Sie folgt jetzt dem Flügelschlag des Vanilla-Drachen und deckt alle sechs Posen ab.
- **Entfernt** (wörtlich „nur das Feuerspucken überschreiben“): Blinzeln, Gravitations-Singularität, Nie-Landen-KI, 10 % Kristall-Schadensminderung, Kristall-Heilung, Schildkugel, eigene Schmerz-/Todes-/Warp-/Flügel-Laute. Die Config-Schlüssel `AEON_CRYSTAL_HEAL` und `AEON_SINGULARITY_*` sind weg.
- **Alte Welten:** Der unsichtbare Vanilla-Drache aus 0.9–0.11 wird sichtbar und hörbar; die Entität `aeon_dragon` gibt es nicht mehr (Warnung „unknown entity“ möglich).
- **Größer, schlagende Flügel, Angriffe:** Das Modell ist zwei Wachstumsstufen größer (Darstellungsgröße 30 wie ein Ice-and-Fire-Drache der letzten Stufe, vorher 12); der Laser tritt am Maul des größeren Kopfes aus (`MOUTH_REACH`) und ist dicker. Die Flügel schlagen in gleichmäßigem Takt (alle 25 Ticks; der Vanilla-`flapTime` ist im Reiseflug zu langsam und im Schweben viel zu schnell). Der Drache fliegt außerdem in festem Takt Angriffsläufe auf den nächsten Spieler (Config `strafeInterval`, Standard 200 Ticks, 0 = Vanilla), denn der Vanilla-Drache kreist lange, bevor er angreift. Kreative und Zuschauer werden nicht gejagt. Die Trefferbox bleibt die des Vanilla-Drachen.
- Tests: 16 Äon-Gametests (15 neu geschrieben, 1 für die Angriffsläufe). **Im Dev-Client per Screenshot gesehen:** Modell und Größe, wechselnde Flügelposen, der Angriffslauf und der Laser (Aufladekugel am Maul, Strahl aus der Ich-Sicht); nicht gesehen: der Strahl in der Seitenansicht. **Ungesehen:** die Todesanimation (die Vanilla-Todesstrahlen werden nicht gezeichnet).

## 0.11.0 – Eigene Mob-Sounds
Bisher liehen sich die neuen Mobs Vanilla-Geräusche (Wolf, Guardian, Blaze, Eisengolem ...). Jetzt haben sie eigene:
- **82 Klangereignisse, 150 OGG-Dateien** (Umgebungs- und Schmerzlaute in je drei Varianten) für Einhorn (Schnauben, Wiehern, Schmerz, Tod), Dread Queen (Flüstern, Schrei, Brüllen, Zauber), Werwolf (Knurren, Biss, Heulen), Kraken (Grollen, Brüllen, Schlag, Tinte, Tentakel-Schmerz), Höhlen-, Burg- und Vampirlord (Zirpen, Zischen, Biss, Teleport, Flügel, Herzschlag), Goblins und Häuptling (Schnattern, Kichern, Brüllen), Ifrit (Grollen, Feuerball, Flammen, Brüllen), Äon-Drache (Brüllen, Zeitverzerrung, Flügel, Schmerz, Tod) sowie Stachelrad und Klingensucher (Schritt, Schaden, Abschaltung, Sägen) und den Automaton-Schöpfer (Erwachen, Stampfer, Gatling, Maschinenbau, Schritt, Tod). Dazu Black Frost (Stimme, Zähmung), der gezähmte Äon-Drache, Schlag der Dread Queen, Goblin-Wurf, Einhorn-Heilung, Werwolf-Verwandlung, Sturmangriff des Schöpfers, Übernahme einer Maschine und das Zerspringen der Eiskugel.
- **Erzeugt, nicht aufgenommen:** `tools/gen_sounds.py` synthetisiert alles in reinem Python (Stimmformanten, Rauschen, Metallklänge, Flammenknistern) und kodiert mit `ffmpeg` zu OGG Vorbis; die Ausgabe ist deterministisch. Neue oder geänderte Klänge entstehen dort und schreiben auch `sounds.json`.
- Untertitel (EN/DE) für jedes Ereignis.
- Tests: 139 Gametests (2 neu: jedes Ereignis ist registriert, steht in `sounds.json`, hat echte OGG-Dateien; Untertitel in beiden Sprachen). **Ungehört:** wie die Klänge wirklich klingen und wie laut sie im Spiel sind; synthetische Stimmen klingen eher stilisiert als natürlich. Lautstärke und Tonhöhe lassen sich in `gen_sounds.py` (Wert `loud`, Funktionsparameter) und in den `playSound`-Aufrufen anpassen.

## 0.10.3 – Durchsicht, Teil 2
- **Fehler:** Pfeile von Maschinen trafen den eigenen Besitzer und die Freunde des Schützen (der Pfeil verschwand zwar ohne Schaden bei Maschinen, traf aber den Spieler). Sie fliegen jetzt durch Freunde hindurch (`AutomatonEvents`).
- **Fehler:** Die Pyrokinese verbrannte und verletzte das eigene Reittier, den Passagier, eigene Haustiere und Verbündete im Strahl. Sie werden jetzt ausgelassen.
- **Leistung:** Der Automaton-Schöpfer zählte seine Maschinen (Suche im Umkreis 64) jeden Tick, solange er kämpfte, aber nichts einsetzen konnte; jetzt erst, wenn die Abklingzeit abgelaufen ist.
- Tests: 137 Gametests (2 neu).

## 0.10.2 – Durchsicht
- **Fehler:** Der englische Name des Ifrit fehlte (er ging bei der Automatons-Änderung verloren): Im Spiel stand der Schlüssel `entity.iaf_legends.ifrit`. Behoben.
- **Leistung:** Die Zeit-Rücklauf-Aufzeichnung durchsuchte jeden Tick das ganze Inventar jedes Spielers nach dem Artefakt; jetzt einmal pro Sekunde.
- Durchsicht dieser Version: gelesen wurden Aeon (Binding, Zeit-Rücklauf, Sprung, Modus-Wächter, Singularität, Laser), Automatons, Pyrokinese und Ring, Dread-Portalreise und Königin (Tick), Teile von Kraken, Goblins und Werwolf-Ereignissen; alles andere nur per Mustersuche (Entity-Suchen, Tick-Takte, statische Speicher, Lang-Schlüssel, Texturen, Beutetabellen).

## 0.10.1 – Bestiary-Seiten
- Das Bestiary von Ice and Fire hat jetzt **neun Seiten dieses Mods**: Einhörner, Dread Queen, Werwölfe, Kraken, Vampire, Goblins, Ifrit, Äon-Drache und Automatons (15 Textseiten, Englisch und Deutsch). Die Seiten treten in die Seiten-Registry des Buches ein; das Lesepult von Ice and Fire verteilt sie wie seine eigenen. Die Texte liegen unter `assets/iceandfire/lang/bestiary/<sprache>_0/legends_*.txt` (Quelle: `tools/gen_bestiary.py`), die deutschen ohne Umlaute, weil das Buch eine eigene Bitmap-Schrift hat.
- Tests: 135 Gametests (2 neu: Seiten registriert und dem frischen Buch angeboten, Textdateien in beiden Sprachen vorhanden). **Ungesehen:** das Aussehen der Seiten im Buch (Zeilenbreite, Umbruch), ob das Lesepult sie wirklich ausgibt, die Schrift der deutschen Seiten.

## 0.10.0 – Die Automatons
Das Wiki sagt nur: Der Automaton Creator kontrolliert und erschafft Roboter, seine Armee besteht aus Barb Wheels (Feuerpfeile) und Bladeseekers (Schwertangriffe), er reitet einen riesigen Mech. Daraus ist geworden:
- **Uhrwerk-Gießerei:** ein ummauerter Hof mit Kupfer-Stein-Halle, vier Schornsteinen mit Rauch, Werkbank-Reihe, Schienen, drei Truhen, fünf Wachmaschinen und dem schlafenden Creator auf seinem Podest, in Wüste und Tafelbergen (Struktur `clockwork_foundry`).
- **Automaton Creator (Boss, GeckoLib, Mech):** schläft, bis ein Spieler näher als 18 Blöcke kommt oder er getroffen wird. Angriffe: **Gatling** (5 Pfeile, in Phase 2 8), **Stampfer** (Bein hebt sich, nach 0,9 Sekunden Schockwelle im Radius 8), **Maschinen bauen** (Klingensucher und Stachelräder im Wechsel, nie mehr als 5), in Phase 2 (unter der Hälfte der Lebenspunkte) der **Sturmangriff** und halbe Abklingzeiten. Fällt er, verstummen die Maschinen, die er gebaut hat (die Wachen der Gießerei gehören niemandem und bleiben). Er, seine Maschinen und seine Pfeile verletzen sich nie gegenseitig; Maschinen eines Spielers kämpfen auch gegen ihn.
- **Barb Wheel** (rollt, schießt Pfeile) und **Bladeseeker** (schnell, Schwerthiebe): Eigenbau-Modelle mit Animationen und Leuchtschicht.
- **Steuerstab:** Rechtsklick auf eine Maschine übernimmt sie (repariert sie, sie folgt dir, kämpft gegen Monster, greift dich und Maschinen desselben Besitzers nie an); Schleichen + Rechtsklick auf die eigene Maschine lässt sie frei. Acht Einsätze. Rezept: vier Uhrwerkzahnräder, ein Automatonkern, ein Eisenbarren.
- **Beute:** Automatonkern bei jedem Kill, Zahnräder, Eisen, Kupfer, Redstone, manchmal gleich ein Steuerstab; die Maschinen lassen Eisennuggets und manchmal ein Zahnrad fallen.
- Config-Abschnitt `automaton` (Erwachen ein/aus, Lebenspunkte des Creators), Fortschritte, EN/DE-Texte.
- Tests: 133 Gametests (11 neu: Schlaf und Erwachen, Creator und Maschinen kämpfen nie gegeneinander, Phase 2, Gatling, Stampfer erst nach der Warnung, höchstens fünf Maschinen und Stillstand mit dem Creator, Maschine ohne Meister, Steuerstab, Beute, Rezept, Gießerei-Vorlage). Der Smoke-Test findet die Gießerei im echten Overworld-Seed (Creator schläft, fünf Maschinen, fester Boden). **Ungesehen:** Modelle, Leuchten und Animationen im Client, Kampfgefühl und Balance, Erwachen durch Näherkommen (die Gametests nutzen Schläge, ein Testspieler scheitert an Sable), der Sturmangriff (ohne Test), die Bossleiste im Spiel.

## 0.9.0 – Der Ifrit
Das Wiki sagt nur: Herr des Feuers und Boss des Nethers, droppt möglicherweise einen "Primordialring", Pyrokinese-Quelle. Daraus ist geworden:
- **Heiligtum des Ifrit:** eine Basaltinsel mit Lavagraben, vier Brücken, acht Feuersäulen und dem Altar in der Mitte, in Nether-Wüsten und Basaltdeltas (Struktur `ifrit_sanctum`, zwei Truhen mit Beute). Die Insel steht auf eigenen Beinen und hat offene Luft darüber.
- **Ritual:** Eine **Urglut** auf den Altar legen ruft den Ifrit (nur im Nether, nicht im friedlichen Modus, nie zwei gleichzeitig; die Urglut bleibt bei einer Ablehnung erhalten). Das Ritual braucht den Ring nicht, weil der Ring die Beute ist: die erste Urglut kommt aus den Truhen des Heiligtums oder aus 4 Lohenruten und einer Ghast-Träne. Weitere Urglut gibt es aus **Ifrit-Asche** und zwei Lohenruten.
- **Der Ifrit (Boss, GeckoLib):** schwebt auf Abstand über seinem Gegner. Angriffe: drei Feuerbälle im Fächer, **Lava-Ausbrüche** unter und um den Gegner (1,5 Sekunden Warnung durch Flammen), ein **Flammenwirbel**, der alle in der Nähe verbrennt und wegschleudert. Unter der Hälfte der Lebenspunkte kämpft er doppelt so schnell und spaltet bis zu drei **Feuerklone** ab (klein, schwach, kurzlebig, ohne Beute, sie verschwinden mit ihm). Kälte und Wasser schaden ihm doppelt. Die Fireballs folgen der Spielregel mobGriefing, die Ausbrüche der Config `ifrit.griefing`.
- **Beute:** Primordialring bei jedem Kill, Ifrit-Asche, Lohenruten, manchmal Netherit-Schrott.
- **Primordialring:** in der Hand (Haupt- oder Nebenhand) feuer- und lavaimmun und deutlich schneller in Lava. **Taste G (Pyrokinese):** ein Flammenstrahl brennt und schiebt, was im Weg ist (auch Feuer, die er trifft, wandern mit) und entzündet, wo er landet; **beim Schleichen** löscht die Taste alle Feuer und Brennenden um den Zielpunkt. Abklingzeit und Reichweite in der Config.
- Config-Abschnitt `ifrit` (Ein/Aus, Lebenspunkte, Griefing, Abklingzeit, Reichweite), Fortschritte, Rezepte, EN/DE-Texte.
- Tests: 122 Gametests (9 neu: Hover-Logik, Altar nur im Nether, Altar im Friedensmodus, Heiligtums-Vorlage platzieren, Ausbruch erst nach der Warnung, zweite Phase und Klone, Beute, Ring, Pyrokinese). Der Smoke-Test findet und prüft das Heiligtum im echten Nether (Seed 7). **Ungesehen:** Modell, Leuchten, Animationen und Kampfgefühl im Client, Lavaschwimmen mit echten Spielern, die Sicht in Lava (Nebel bleibt wie Vanilla).

## 0.8.4 – Äon-Drache: Flügelschlag ruckelt nicht mehr
- Der in 0.8.3 von Hand gesetzte Flug-Zyklus ließ die Flügel hin und her springen. Echte Ice-and-Fire-Drachen zählen diesen Wert gar nicht, die Flügel schlagen aus der Spielzeit. Der Boss tut jetzt dasselbe.

## 0.8.3 – Äon-Drache: viel kleiner, Höhengrenze, Laser aus dem Maul, Flügelschlag
- **Größe:** Darstellungsgröße 15 statt 48, etwa so groß wie der Vanilla-Enderdrache. Hitboxen und Effekte (Laser, Schildkugel) wurden passend verkleinert.
- **Höhengrenze:** Er fliegt nur noch zwischen Y 80 und 108 (vorher 100 bis 150) und wird nach oben und unten begrenzt, auch wenn ein Spieler weit höher fliegt.
- **Laser:** Der Strahl beginnt am Maul des Modells. Die Hitbox-Geometrie war nicht auf die Größe des Modells abgestimmt, jetzt rechnet sie in Modellpixeln.
- **Animation:** Der Flügelschlag des Blitzdrachen läuft jetzt (das Modell las vorher einen Zyklus, den nur echte Drachen weiterzählen).
- Tests: 113 Gametests dreimal grün, Smoke-Test grün. **Ungesehen:** Position des Strahlursprungs, Höhe des Modells und Flügelschlag im echten Client.

## 0.8.2 – Äon-Drache: Blitzdrachen-Modell, kleiner, in Bewegung
Nach dem ersten Blick im Spiel (Screenshot):
- **Modell:** Der Äon-Drache nutzt jetzt das **Modell des Ice-and-Fire-Blitzdrachen** mit eigener schwarz-violetter Haut und leuchtenden magentafarbenen Augen (statt des eckigen Eigenbaus). Der zahme Äon-Drache hat dasselbe Modell und dieselbe Haut (vorher: Eisdrache). Die Haut wird von `tools/aeon_tamed_texture.py` auf dem Layout des Blitzdrachen gemalt.
- **Größe:** Der Boss ist etwa 2,3-mal kleiner (Darstellungsgröße 48, zum Vergleich: Black Frost 42,5, Stufe 5 ist 30). Hitboxen, Laser, Kugel und Aura wurden mitverkleinert.
- **Bewegung:** Er umkreist seinen Gegner in großem Abstand (vorher hing er still, sobald er seinen Abstand hatte) und zieht Runden über der Insel, wenn niemand da ist. Auch **Kreativspieler** gelten als Ziel (der Laser verletzt sie nicht).
- Die Schwingenfragmente und Ringe des Eigenbaus sind entfallen (GeckoLib-Modell, Animation und Textur des Bosses entfernt).
- Tests: 113 Gametests (2 neu: Patrouille und Kreisen), dreimal grün. **Weiterhin ungesehen:** Pose und Höhe des Blitzdrachen-Modells am Boss (der Boss steht im Flug- oder, beim Angriff, im Schwebe-Pose), Strahlursprung am Maul.

## 0.8.1 – Absturz im Ende behoben
- Der Client stürzte ab, sobald der Äon-Drache gezeichnet wurde („Missing elements in vertex: Normal“): Die Effekt-Flächen (Aura, Strahl, Kugel) lieferten nicht alle Vertex-Elemente. Behoben. Den Absturz fand erst ein echter Client; das Aussehen der Effekte ist weiterhin ungesehen.

## 0.8.0 – Der Äon-Drache
Der Enderdrache wird durch den **Äon-Drachen** ersetzt (Config `aeon.enabled`).
- **Der Boss:** ein titanischer Drache aus lichtschluckendem Sternenstoff mit violetten Rissen, vier magentafarbenen Augen und Schwingen aus schwebenden Obsidian-Fragmenten. Um Hals und Schweif kreisen zerbrochene Endsteinringe. Er **landet nie**, hält Abstand (rund 55 Blöcke) und **springt per Teleport weg**, wenn sich ein Spieler mit Elytren oder einem fliegenden Reittier nähert.
  - **Endkristalle:** Solange ein Kristall steht, wird er zusätzlich geheilt und nimmt nur **10 % Schaden** (violette Zeitaura). Die Kristalle müssen zuerst fallen. Unter der Hälfte spricht „keine Kristalle“ schneller an: Blinzeln und Singularität kehren früher wieder.
  - **Violetter Laser:** Er lädt im Maul auf und feuert einen Strahl, der dem Ziel **mit Verzögerung** folgt: Wer in Bewegung bleibt, wird nicht getroffen, wer stehen bleibt, wird verbrannt. Der Strahl brennt Krater in den Endstein (Obsidian, Portal und Grundgestein bleiben heil, `aeon.griefing`).
  - **Gravitations-Singularität** (alle 2 bis 5 Minuten): Er fliegt über das Portal und erzeugt eine pulsierende Kugel. Erfasst werden nur Spieler **mit Sichtlinie**: Deckung hinter Säulen oder in Tunneln rettet. Wird niemand erfasst, bricht er nach wenigen Sekunden ab. Sonst werden Erfasste über 10 Sekunden vor sein Maul gezogen (hinter Deckung kommen sie frei) und aus der Höhe fallen gelassen.
  - **Technik:** Bossleiste, Gesundheit, Kristalle, Sterbeanimation, Portal und XP gehören einem unsichtbaren, stummen Vanilla-Enderdrachen („Schatten“), der dem Äon-Drachen folgt. Der Äon-Drache hat eigene Teile-Hitboxen und gibt jeden Treffer weiter. Respawn per Kristall-Ritual funktioniert unverändert. Die Gesundheit ist auf 1024 begrenzt (Vanilla-Grenze, Standard 1000).
- **Beute (bei jedem Kill, `aeon.lootEveryKill`):** das Artefakt **„Das Ende der Ewigkeit“** und ein **Äon-Ei** auf dem Portal. **Das Äon-Ei ersetzt das Vanilla-Drachenei.**
  - **Zeit und Wetter (Haupthand):** Rechtsklick öffnet ein kleines Fenster (Zeit-Schieberegler, Klar/Regen/Gewitter), oder Schleichen und Mausrad dreht die Uhr schrittweise. Jede Änderung kostet Erfahrungslevel (`timeCostLevelsPerHour`, `weatherCostLevels`), im Kreativmodus nichts. Im Nether und im Ende gibt es keine Tageszeit.
  - **Zeit-Rücklauf (Offhand):** Ein tödlicher Schlag wird abgewendet. Der Spieler wird zum unverwundbaren Geist, schwebt durch alle Blöcke zurück zu der Stelle von vor fünf Sekunden und ist dort wieder normal, mit der damaligen Gesundheit. Kostet 40 Level (`rewindCostLevels`), sonst stirbt er normal. 1 Minute Abklingzeit.
- **Das Äon-Ei und der zahme Äon-Drache:** Das Ei schlüpft, wenn ein **Blitz** in der Nähe einschlägt (`eggLightningRadius`). Besitzer ist, wer es aufgestellt hat, sonst der nächste Spieler (ohne Spieler schlüpft ein wilder Drache). Der Drache ist ein Ice-and-Fire-Drache (Reiten, Befehle, Futter wie gewohnt), wächst aber **über Stufe 5 hinaus**: ab Tag 150 (`stageSixAge`) ist er **Stufe 6**, größer, stärker und mit Drachenmahlzeit wie üblich zu füttern. Aussehen: schwarz-violette Haut mit leuchtenden Augen, gemalt auf dem Layout des Eisdrachens. Sein Atem ist ein dünner violetter Strahl.
- **Dimensionssprung (Taste J, nur Stufe 6):** Auf dem Drachen reitend, schaltet die Taste in eine **Freecam**: Der Reiter fliegt schnell durch alles hindurch (Zuschauermodus, die Welt lädt sich selbst), der Drache wartet. Die Taste noch einmal: Der Drache löst sich in Partikeln auf und erscheint samt Reiter an der Kamera. 12 Minuten Abklingzeit (`leapCooldownTicks`), höchstens 90 Sekunden Kamera (danach Rückkehr, halbe Abklingzeit). Der vorherige Spielmodus und die Flugschnelligkeit werden mit dem Spieler gespeichert und nach Absturz, Abmeldung, Respawn oder Dimensionswechsel wiederhergestellt.
- Neue Config-Sektion `aeon`, 3 Erfolge, DE/EN.
- Tests: 111 Gametests (24 neu, dreimal grün), darunter der Laser-Ausweichtest, der Endstein-Krater, die Singularität mit Deckung, der Zeit-Rücklauf, Schlüpfen per Blitz, Wachstum bis Stufe 6 und der Dimensionssprung. Der Smoke-Test lässt den echten Enderdrachen-Kampf einen Äon-Drachen anlegen und prüft, dass nach dem Kill Ei und Artefakt auf dem Portal liegen.
- **Nicht im Spiel geprüft:** das Aussehen (Modell in vierfacher Größe, Strahl, Kugel und Aura, die Haut des zahmen Drachen auf dem Eisdrachen-Layout, das Fenster), das Reiten eines Stufe-6-Drachens, die Freecam mit einem echten Spieler und ein ganzer Kampf mit Spielern. Ein End ohne Spieler tickt nicht, die Tests treiben die Entities von Hand. Alle Zahlen sind Schätzungen.

## 0.7.1 – Black Frost lässt sich zähmen
- Wer die **Krone der Dread Queen** trägt und mit dem **Stab der Dread Queen** **voll aufgeladene Schüsse** (Gletscherkugel mit 100 % Ladung) auf **Black Frost** abgibt, zähmt sie. Standard: **3 Treffer**, die höchstens 30 Sekunden auseinanderliegen (`dread.blackFrostTameShots`). Die Schüsse verletzen sie nicht, sie erschaudert (Schneepartikel, Anzeige 1/3, 2/3).
- Ohne Krone oder mit nicht voll aufgeladenem Schuss ändert sich nichts: Die Kugel verletzt sie und friert sie wie bisher.
- Gezähmt gehört sie dem Schützen, steht nicht mehr unter dem Befehl der Dread Queen und lässt sich wie jeder gezähmte Ice-and-Fire-Drache behandeln (Befehle, Reiten). Die Queen zählt sie nicht mehr zu sich; hat sie ihren Drachen noch nicht wiederbelebt, ruft sie in Phase 2 einmal einen neuen.
- Black Frost behält ihre Größe (Stufe 6 oder 7) und ihre Lebenspunkte. Dread-Kreaturen greifen sie weiter nicht an.
- Tests: 88 Gametests (3 neu), dreimal in Folge bestanden. **Nicht im Spiel geprüft:** Reiten und Befehle am gezähmten Black Frost (das übernimmt der Ice-and-Fire-Code), und ob die Kugel im Flug den Drachen so trifft, wie der Test es nachstellt.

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
- Tests: 85 Gametests (10 neu für Goblins), der Smoke-Test erzeugt auf einem echten Server ein Lager und einen Bau (Stamm, Anführer, Reiter, Boden, Truhe, Schachtleiter). Der Smoke-Test läuft jetzt auf einer festen Welt (`level-seed`) und ohne Watchdog, damit er reproduzierbar ist: Auf zufälligen Welten lagen Strukturen manchmal übereinander (ein Schiffswrack im Krakenhort), und die Strukturensuche dauerte länger als eine Minute. Das kann auch in echten Welten passieren.
- Seltene Goblin-Drops (Dolch, Bomben, Smaragd) gibt es nur bei Kills durch Spieler.
- Nicht gemacht: Kriegshorn, Stammesraids auf Lager, Goblins reiten keine Creeper. Die Goblins tragen ihre Waffen nur im Modell, nicht als Gegenstand in der Hand.

## 0.6.0 – Vampire
Laut Wiki gibt es zwei Arten: eine in Höhlen und eine in Schlössern.
- **Höhlenvampir:** fliegt in kleinen Schwärmen (2–3) durch dunkle Höhlen, Fledermausflügel, jeder Biss heilt ihn. Spawnt im ganzen Overworld unter der Oberfläche (unter Y 40, ohne Himmelssicht, im Dunkeln).
- **Schlossvampir:** ein Edelmann zu Fuß. **Blinzelt** hinter sein Opfer, **bezaubert** (zieht das Opfer mit einem Blick zu sich) und heilt sich mit jedem Biss.
- **Vampirlord (Mini-Boss, 300 HP):** saugt allen im Umkreis von 9 Blöcken Blut ab (Schaden für sie, Heilung für ihn), ruft Schwärme von Höhlenvampiren (höchstens 6) und blinzelt durch die Halle. Unter der Hälfte seiner Gesundheit alles doppelt so schnell. Ihn verbrennt die Sonne nicht.
- **Sonne und Silber:** Höhlen- und Schlossvampire brennen bei Tag unter freiem Himmel (abschaltbar), Silberwaffen richten das 1,5-Fache an (`silverFactor`). **Knoblauch** im Inventar oder der **Vampirumhang** am Körper: Vampire jagen den Träger nicht, außer er greift sie zuerst an.
- **Items:** Vampirzahn, Blutfläschchen (Trinken: Blutrausch, Stärke und 20 % des verursachten Schadens heilen dich, danach Hunger), Knoblauch (wächst wild in Ebenen, Wald und Wiesen), **Vampirumhang** (Brustplatte, schützt und lässt in der Luft beim Schleichen langsam gleiten), **Blutklinge** (Lord-Drop, jeder Treffer heilt 1 Herz), Bannervorlage (Papier + Zahn), drei Spawn-Eier. Drops: Lord 40 % Klinge, 40 % Umhang. 5 Erfolge (DE/EN).
- **Vampirschloss:** gotische Burg mit Ringmauer, vier Türmen und einem Thronsaal; der Lord wartet auf dem Thron, dazu 4 Schlossvampire, 2 Höhlenvampire und 4 Truhen. Erscheint in Dunklen Wäldern und Windgepeitschten Bergen, frühestens alle 320 Blöcke.
- **Modelle:** GeckoLib-Modelle für Höhlenvampir (Fledermausflügel) und Schlossvampir (Umhang), der Lord ist größer, blutrot und mit goldenen Augen. Aussehen **nicht im Spiel geprüft**.
- Neue Config-Sektion `vampire` (Lord-HP, Lebensraub, Sonnenbrand, Silberfaktor).
- Tests: 75 Gametests (10 neu, dreimal grün), der Smoke-Test erzeugt auf einem echten Server ein Schloss mit Hof, Kiste und festem Boden.

## 0.5.1 – Der Kraken greift Sable-Schiffe an
- **Sable ist optional** (`[2.0,3.0)`): ohne Sable ändert sich nichts. Mit Sable erkennt der Kraken **Schiffe mit einem Spieler an Bord**: Ein solches Schiff in Wake-Reichweite weckt ihn, und seine Tentakel (bis zu 2 pro Schiff) packen die Hülle.
- Gepackte Schiffe werden mit einem Impuls **nach unten gezogen** (`shipPull`, Standard 0,6 Blöcke/s pro Tick und Tentakel) und alle 1 Sekunde wird **ein Block aus der Hülle gerissen**. Der Kraken lässt los, wenn niemand mehr an Bord ist oder das Schiff außer Reichweite gerät. Unbesetzte Schiffe lässt er in Ruhe.
- Neue Config: `kraken.attacksShips`, `kraken.shipPull`.
- Tests: 65 Gametests (der neue baut ein echtes Schiff, reißt einen Hüllenblock heraus und zieht), der Smoke-Test ohne Sable besteht. **Nicht im Spiel geprüft:** wie stark `shipPull` ein echtes Schiff gegen Auftrieb nach unten zieht, und die Besatzungs-Erkennung mit echten Spielern (Gametests kennen nur FakePlayers). Der Wert ist ungetunt.

## 0.5.0 – Der Kraken
Reihenfolge geändert: Der Kraken kommt vor Vampiren, Goblins, Ifrit und Automatons.
- **Kraken (Mini-Boss):** schläft in einer Höhle am Grund von Kalten und Gefrorenen Tiefseen und wacht erst auf, wenn man ihn weckt:
  - durch **Lärm**: ein Boot mit Spieler in 24 Blöcken, ein Schwimmer in 12 Blöcken, eine Explosion in 48 Blöcken, ein Treffer;
  - durch den **Abgrundlockruf** (Rechtsklick weckt jeden schlafenden Kraken in 64 Blöcken; wird nur verbraucht, wenn er jemanden geweckt hat).
  - Er geht nach einer halben Minute ohne Beute zu seinem Hort zurück und schläft wieder ein.
- **Mehrteiliger Körper:** Schnabel und **8 Tentakel** haben eigene Treffer-Boxen. Ein Tentakel hat 40 eigene Lebenspunkte und wird bei 0 **abgetrennt** (er lässt einen Kraken-Tentakel fallen und wächst nach 30 Sekunden nach). Treffer auf Tentakel verletzen auch den Körper (30 %), der Schnabel ist eine Schwachstelle (1,5-facher Schaden). Explosionen treffen nur den Körper, nicht alle Tentakel auf einmal.
- **Angriffe:** Tentakel greifen Schwimmer und ziehen sie zum Schnabel (Quetschen: 3 Schaden pro Sekunde und Tentakel), **Boote mit Spielern werden umschlungen und nach 2 Sekunden zerschmettert**, der Schnabelbiss (14 Schaden) und die **Tintenwolke** (Blindheit), die er auch bei 50 % und 25 % Leben von sich gibt. Unter der Hälfte seiner Gesundheit greift er mit 4 statt 2 Tentakeln und tintet öfter.
- **Items:** Kraken-Schnabel, Kraken-Tentakel, Abgrundtinte, **Abgrundlockruf** (auch aus Tintenbeutel, Leuchttintenbeutel und Prismarinkristallen herstellbar, damit man den ersten Kraken ohne Kraken-Drops wecken kann), das legendäre **Griff des Krakens** (25 % Drop, Rechtsklick zieht das angesehene Ziel zu dir, 400 Haltbarkeit), die **Kraken-Bannervorlage** (Papier + Schnabel), Spawn-Ei. 4 Erfolge (DE/EN).
- **Kraken-Hort:** eine versunkene Höhle mit Wall, Säulen mit Seelaternen, Knochenrippen und einer Schatzkammer. Sie erscheint nur in Kalten und Gefrorenen Tiefseen, frühestens alle 384 Blöcke.
- **Modell:** GeckoLib-Körper (Mantel, Kopf, Schnabel, leuchtende Augen; Animationen für Schlaf, Idle, Schwimmen, Erwachen, Biss, Tinte). Die Tentakel zeichnet der Renderer als Röhren vom Körper zu den Tentakel-Teilen, die der Server berechnet. **Das Aussehen im Spiel konnte ich nicht prüfen, nur dass es lädt.**
- Technik: IDs der Körperteile wie beim Enderdrachen reserviert, damit Server und Client sie gleich nummerieren; Tentakelpositionen sind eine reine Funktion von Körper, Spielzeit und synchronisiertem Zustand.
- Tests: 64 Gametests (15 neu für den Kraken, auch die echte Tick-Schleife), mehrfach in Folge bestanden; der Smoke-Test erzeugt auf einem echten Server einen Hort und prüft, dass der Kraken im Wasser schläft und die Truhe unter Wasser steht. Der Altar-Test aus 0.3 war gelegentlich unzuverlässig und wartet jetzt länger.
- Noch nicht gemacht: Angriffe auf Sable-Schiffe (optional, erst nach Rückfrage), Sounds sind Vanilla-Platzhalter.

## 0.4.0 – Werwölfe, Lykanthropie und das Wolfsamulett
- **Werwolf (Mob):** ein Einsiedler bei Tag, ein reißender Wolfsmensch bei Nacht.
  - Zwei GeckoLib-Modelle: der **Einsiedler** (Kapuze, Bart, Laternenstab) und der **Werwolf** (gebückt, lange Arme mit Klauen, drei Fellfarben, leuchtende Augen). Animationen: Idle, Gehen, Rennen, Klauenhieb, Heulen.
  - Die Gestalt folgt der Nacht (bei fester Dimensionszeit wie im Nether nach dieser Zeit). Als Einsiedler ist er friedlich. Wer ihn angreift, enttarnt ihn für 30 Sekunden: Der erste Schlag trifft noch einen Menschen, danach gelten die Wolfswerte (60 HP, 9 Schaden, schneller) und die größere Hitbox.
  - Als Wolf jagt er Spieler und Dorfbewohner, springt und beißt.
  - **Silber:** Alles andere als Silber richtet nur ein Viertel Schaden an (`nonSilverDamageFactor`). Als Silber zählen die Silberwerkzeuge von Ice and Fire sowie alles im Tag `iaf_legends:silver_weapons`; andere Mods können dort eintragen.
  - Er spawnt nachts in Taiga, Altwald-Taiga, Schnee-Taiga und Dunkelwald, bei Vollmond viel öfter.
- **Lykanthropie:** Ein Biss infiziert mit 35 % (bei Vollmond sicher). Wolfsbann-Schutz verhindert es, im Kreativmodus ist man immun.
  - Der Infizierte verwandelt sich **einmal pro Nacht** und am Morgen zurück. Als Werwolf hat er Klauen (+4 Schaden), 25 % mehr Tempo, höhere Sprünge und Nachtsicht. Die Boni sind vorübergehend und enden mit dem Fluch oder der Gestalt. Die Hitbox bleibt die eines Menschen, man passt weiter durch jede Tür.
  - In Dimensionen ohne Tag-Nacht-Zyklus (Nether, End, Dreadlands) läuft der Wechsel nicht, ein automatisch erzwungener Wechsel endet dort.
  - **Ohne Wolfsamulett ist der Wolf ein Berserker:** Er zerfleischt automatisch jedes Lebewesen in 3,5 Blöcken Reichweite (nicht Haustiere, Kreative, Rüstungsständer) und kann keine Gegenstände benutzen, essen aber schon. Spieler ohne Kontrolle können andere anstecken.
  - **Heilung nur durch den Tod von einer Silberwaffe.** Jeder andere Tod behält den Fluch, auch über den Respawn hinweg. Ein Tod, den eine andere Mod abbricht (Grabmod, Wiederbelebung), heilt nicht. Auch ein Mob mit Silberschwert zählt als Silber.
- **Wolfsamulett:** Im Inventar getragen behält der Infizierte als Werwolf seinen Verstand (Gegenstände benutzbar) und kann mit der Taste **V** die Gestalt wechseln, auch tagsüber. Eine so gewählte Gestalt bleibt, bis man zurückwechselt. Herstellung: 2 Reißzähne, Silberbarren, Fell und Faden.
- **Mondfell-Rüstung** aus Werwolffell: etwas robuster als Leder. Mit vollem Set springt man höher, und Monster bemerken einen beim Schleichen nicht, solange sie weiter als 3 Blöcke weg sind und einen nicht verletzt haben.
- **Wolfsbann:** eine bleiche Blume in Taiga, Wald, Birkenwald und Dunkelwald. Gebraut mit dem Seltsamen Trank ergibt sie den Trank des Wolfsbann-Schutzes (10 Minuten).
- Drops: Werwolffell, Reißzahn, Knochen. Dazu 6 neue Erfolge der Linie „Mark der Bestie“ (DE/EN).
- Spielerverwandlung im Client: Ein verwandelter Spieler wird für alle als Werwolf gezeichnet (mit einem Stellvertreter-Werwolf, der nie in die Welt kommt). **Das konnte ich nur laden, nicht im Spiel prüfen.**
- Technik: erster Netzwerk-Payload der Mod (die Amulett-Taste), Attachment mit Sync zu allen, die den Spieler sehen.
- Tests: 48 Gametests, dreimal hintereinander bestanden (11 neu für Werwolf und Fluch). Dazu der Smoke-Test auf einem echten Server: Spawns und Wolfsbann stimmen in Taiga und Dunkelwald und fehlen in Wüste und Ebene. Zeitlogik, Fluch und Heilung sind reine Funktionen und laufen ohne die Weltuhr anzufassen.

## 0.3.4 – Ausdauer für den Stab der Dreaded Queen
- Der Stab hat jetzt **Ausdauer**. Sie wird wie die Haltbarkeit als hellblaue Leiste am Item angezeigt, im Tooltip in Prozent.
  - **Kurz Rechtsklick (Eissplitter):** kostet ein Zehntel, nach **10 Splittern** ist der Stab leer.
  - **Rechtsklick halten (Gletscherkugel):** kostet je nach Ladung, eine **voll geladene Kugel** leert ihn. Bei wenig Ausdauer lädt die Kugel nur so weit, wie die Ausdauer reicht.
  - **Eisturm:** kostet pro Block, nach **30 Blöcken** ist der Stab leer. Die Höchsthöhe ist von 24 auf 30 gestiegen.
  - **Linksklick schlagen:** kostet nichts.
- Ist der Stab leer, ist er **3 Sekunden erschöpft**: Abklingzeit mit der Anzeige wie bei einer Enderperle. Die feste Abklingzeit nach der Kugel entfällt.
- Die Ausdauer füllt sich eine Sekunde nach dem letzten Einsatz von selbst wieder auf, von leer bis voll in 7,5 Sekunden, solange der Stab nicht benutzt wird. Sie wird mit dem Item gespeichert.
- Im Kreativmodus kostet nichts Ausdauer.
- Tests: 36 Gametests, dreimal hintereinander bestanden. Neu getestet:
  - 10 Splitter leeren den Stab.
  - Eine volle Kugel leert ihn, eine Kugel mit halber Ausdauer wird auf halbe Stärke begrenzt.
  - Ein voller Stab baut genau 30 Blöcke Turm.
  - Der Nahkampf kostet nichts.
  - Die Ausdauer füllt sich wieder auf und stoppt bei voll.

  Der Strukturtest lädt seine weit entfernten Chunks jetzt zwangsweise und wackelt nicht mehr.

## 0.3.3 – Die Kräfte des Stabs der Dreaded Queen
- **Eisturm:** Nach unten schauen und Rechtsklick auf den Block, auf dem man steht, gedrückt halten. Alle 5 Ticks wächst eine 1×1-Säule aus magischem Eis unter einem und hebt einen mit, höchstens 24 Blöcke hoch.
  - Eine halbe Minute nach dem Loslassen bröckelt die Säule wieder ab, von oben nach unten, ein Block alle 3 Ticks.
  - Das Eis droppt nichts.
- **Nahkampf:** etwas mehr Reichweite (+1,5 Blöcke) und 4 Schaden. Jeder Schlag vertieft die neue **Erfrierung** um eine Stufe.
- **Erfrierung (Frostbite):** ein Effekt mit 5 Stufen, der 5 Sekunden hält und sich bei jedem Treffer erneuert.
  - Jede Stufe verlangsamt um weitere 15 % und lässt das Ziel stärker erfrieren.
  - Ab Stufe 5 ist das Ziel völlig eingefroren: Frostbild, Frostschaden und kaum noch Bewegung.
- **Kurz Rechtsklick:** ein schmaler, schneller **Eissplitter** (4 Schaden, +1 Erfrierungsstufe). Er lässt sich schnell hintereinander feuern, alle 4 Ticks.
- **Rechtsklick halten:** lädt sichtbar eine wachsende **Gletscherkugel** auf, voll nach 3 Sekunden. Beim Loslassen fliegt sie langsam los.
  - Sie wird mit der Ladung größer: Radius 1 bis 3,5 Blöcke.
  - Sie fliegt durch Kreaturen hindurch und friert jede ein, die sie berührt: 3 bis 12 Schaden und 1 bis 3 Erfrierungsstufen.
  - An einer Wand oder nach 5 Sekunden zerplatzt sie und friert alles im Umkreis ein.
  - Danach braucht der Stab 1,5 Sekunden Abklingzeit.
- Der Tooltip des Stabs erklärt die Steuerung (DE/EN).
- Technik: Der Stab ist eine Ice-and-Fire-Klasse ohne Inhalt. Die Fähigkeiten zum Halten und Aufladen kommen per Mixin hinzu (`iaf_legends.mixins.json`), die Reichweite über die Standard-Komponenten des Items.
- Tests: 32 Gametests, dreimal hintereinander bestanden. Neu sind 6 Stab-Tests: Mixin und Reichweite, Erfrierung von schwach bis eingefroren, Schläge, Splitter und schnelles Feuern, Gletscherkugel friert drei Ziele, Eisturm hebt den Spieler und bröckelt nach 30 Sekunden von oben ab. Die Tests sind jetzt sauber getrennt: eigene Fake-Spieler, eigene Bereiche für weit entfernte Strukturen. Das behebt auch den gelegentlich wackelnden Gruft-Test.

## 0.3.2
- **Burgen der Dread Queen sind viel seltener:**
  - Zwei Burgen liegen mindestens 2560 Blöcke auseinander, im Schnitt etwa 3200 (Raster von 200 Chunks, Mindestabstand 160 Chunks). Dazu kommt die Biom-Prüfung.
  - In bestehenden Welten gilt das nur für neu generiertes Land; bereits generierte Burgen bleiben stehen.
- **Black Frost ist größer:**
  - Sie wird jetzt standardmäßig in der Größe einer **Stufe 6** gezeichnet (Rendergröße 42,5 statt 30, etwa 1,4-fach). Ice and Fire kennt nur 5 Stufen; Stufe 6 und 7 setzen dessen Wachstumskurve fort.
  - **Stufe 7** (57,5, etwa 1,9-fach) lässt sich über `dread.blackFrostStage` einstellen.
  - Atem- und Angriffsreichweite wachsen mit. Die Spiellogik und die Hitbox-Obergrenze von IaF bleiben die eines Stufe-5-Drachen.
  - Die Größe wird als Entity-Wert synchronisiert und gespeichert, im Multiplayer sehen also alle denselben Drachen. Bereits gespawnte Black Frosts behalten ihre alte Größe.
- Tests: 27 Gametests bestanden. Neu: Mindestabstand der Burgen über vier Seeds (engster möglicher Abstand: 2576 Blöcke) sowie Größe, Synchronisierung und Speichern bei Stufe 6 und 7. Der Smoke-Test ist grün.

## 0.3.1 (Burg der Dread Queen, Nebel und Schneesturm)
- **Neue Burg der Dread Queen** (ersetzt die kleine Citadel, die Struktur-ID `iaf_legends:dread_citadel` bleibt):
  - 97×97 Blöcke, bis 39 hoch.
  - **Ringmauer** (3 dick, Wehrgang, Zinnen) mit 4 großen und 3 kleineren Rundtürmen, alle mit Leitern, Holzböden und Dachzinnen. Dazu ein **Torhaus** mit Torgang und hochgezogenem Fallgitter.
  - **Vorburg:**
    - **Kaserne** mit Dread-Knight- und Thrall-Spawner, Pritschen und Truhen
    - **Stallungen** mit 4 Dread Horses
    - **Friedhof** mit Grabsteinen und Ghoul-Spawner
    - **Eisgarten** mit gefrorenem Teich und Eissäulen
  - **Innere Mauer** (Wehrgang auf Höhe 18) mit 4 Ecktürmen und Innentor.
  - **Thronplatz unter freiem Himmel**, damit Black Frost Platz zum Fliegen hat: Säulenreihen mit Dread-Fackeln, ein dreistufiges Podest, Thron mit hoher Lehne und Dread-Gesichtern zwischen zwei Eissäulen. Die Queen wartet schlafend davor.
  - **Bergfried** hinter dem Thron: 35 hoch, 4 Ecktürmchen, Halle mit langer Tafel, 3 Stockwerke mit Schatztruhen und ein Dread-Knight-Spawner.
  - Banner mit dem Dread-Muster von IaF an den Mauern, Schneeverwehungen überall. Die Burgen liegen etwas weiter auseinander (Abstand 48 Chunks).
- **Dichter Nebel in den Dreadlands:** bläulich-grau, undurchsichtig ab 36 Blöcken. Wasser, Lava und Pulverschnee behalten ihren eigenen Nebel. Einstellbar in `iaf_legends-client.toml` (`fogStart`, `fogEnd`).
- **Dauerhafter Schneesturm:**
  - Es schneit immer, egal wie das Wetter in der Overworld ist.
  - Dazu vom Wind getriebene Schneeflocken, deren Richtung sich langsam dreht und die in Böen stärker werden, sowie Windgeräusche. In Gebäuden und Höhlen bleibt es ruhig.
  - Abschaltbar oder in der Stärke regelbar über `blizzard` und `blizzardParticles`.
- **Die Kälte des Sturms:**
  - Wer unter freiem Himmel steht, erfriert nach etwa 7 Sekunden. Danach gibt es Frostschaden wie im Pulverschnee.
  - Schutz bieten ein Dach, Bäume, ein Feuer, Lagerfeuer, Lava oder Magma in 3 Blöcken Umkreis oder ein frostfestes Rüstungsteil (Leder, Frostbein-Rüstung, die Krone).
  - Abschaltbar über `dread.blizzardFreezing`.
- Tests: 25 Gametests bestanden. Neu sind die möblierte Burg (Queen, offener Himmel über dem Thronplatz, 4 Pferde, 4 Spawner, mindestens 16 Truhen) und die Sturmkälte (offen, Lagerfeuer, Dach, Leder). Der Smoke-Test findet die Burg mit ihrer Queen in den echten Dreadlands.

## 0.3.0 (M3: Dread Update – die Dread Queen)
- **Cryona, die Dread Queen:** eigenes GeckoLib-Modell (Kronenhelm mit offenem Visier, leuchtende Augen, Eisschwert, Kristallstab, weiße Schulterpanzer, wie im Wiki beschrieben). Animationen: ruhend, erwachen, Idle, gehen, Schlag, Zauber, Beschwören. In Phase 2 wechselt sie auf eine verletzte Textur.
  - Sie wartet schlafend vor ihrem Thron. Kommt ein Spieler in Reichweite, erwacht sie und **beschwört sofort Black Frost**.
  - **Phase 1:** Schwertschläge, Fächer aus 3 Frostkugeln (Schaden, Verlangsamung, Einfrieren), Wellen aus Thralls und Ghouls (höchstens 8 Diener), Frostnova gegen nahe Gegner. Dread-Verbündete bleiben verschont.
  - **Phase 2 (unter 50 % HP):** 5 Frostkugeln, Dread Knights statt Thralls, ein Schneesturm (Langsamkeit und Dunkelheit für Spieler in 32 Blöcken). Sie **reitet zeitweise auf Black Frost**, und zwar auf dem Rücken: IaF würde Mitreiter sonst ins Maul nehmen. Ist Black Frost gefallen, **erweckt sie ihn einmal mit halber HP**.
  - Sie bleibt an ihren Thron gebunden (Teleport zurück ab 40 Blöcken) und erholt sich ohne Gegner. Stirbt sie, sterben Black Frost und alle ihre Diener mit.
- **Black Frost:** Kreaturen, die er oder die Queen töten, erheben sich als Dread-Diener der Queen (nach der Nekromantie-Regel von IaF). Sein Kadaver liefert Black-Frost-Schuppen, Black-Frost-Blut, Drachenknochen und Dread Shards.
- **Drops und Items:**
  - Die Queen droppt Schwert und Stab der Dreaded Queen (endlich erhältlich), die **Krone der Dread Queen** (Dread-Kreaturen greifen den Träger nicht an, frostimmun) und ihr **Herz**.
  - Der **Stab der Dreaded Queen** hat jetzt eine Funktion: Er schießt 3 Frostkugeln, mit Abklingzeit.
  - **Frostbein-Rüstung** aus den Schuppen, stärker als Drachenschuppen und frostimmun. Mit vollem Set erfrieren Angreifer.
  - **Dreadstahl:** Eis-Drachenstahl plus Black-Frost-Blut in der Eis-Dragonforge von IaF. Daraus gibt es das **Dreadstahlschwert**, dessen Treffer einfrieren.
  - **Auge des Dread** (Ender-Auge plus Dread Shards): fliegt in den Dreadlands zur nächsten Citadel.
  - **Dread-Altar:** Eine Lich-Stab-Opfergabe ruft die Queen in den Dreadlands erneut, aber nur, wenn keine Queen in der Nähe ist.
- **Strukturen in den Dreadlands:**
  - **Dread-Zitadelle:** 41×41, Mauern, 4 Türme mit Schatztruhen, Thron-Podest unter offenem Himmel für den Drachenkampf.
  - **Lich-Turm:** 3 Spawner, Truhen und ein Lich auf der Spitze.
  - **Gefrorene Gruft:** unterirdisch, mit Eingangsschrein und Leiterschacht. Das Gewölbe liegt hinter einer Wand aus Dreadwood-Schlössern, die sich nur mit dem **Gravemaster's Key** öffnet. Damit hat der Schlüssel endlich eine Funktion.
- **Advancements:** Scherbe gefunden, Portal erweckt, Dreadlands betreten, Gewölbe geöffnet, Zitadelle betreten, Queen besiegt, Dreadstahl geschmiedet.
- Tools:
  - `tools/queen_texture.py`, `tools/build_structures.py` (die drei Strukturen als NBT), `tools/gen_dread_data.py` (Worldgen, Loot, Rezepte, Advancements), `tools/dread_item_textures.py`
  - Modellquelle: `blockbench/dread_queen.bbmodel`
- Tests:
  - 24 Gametests, alle bestanden. Neu: Phase 2 und die einmalige Erweckung, Diener-Limit und Kommandant, Frostkugel und Nova (Verbündete verschont), Black Frost erhebt Getötete, Reiten auf dem Rücken, Queen- und Kadaver-Loot, Stab mit Abklingzeit, Krone und Frostbein-Set, Altar, möblierte Strukturen und das Gewölbe mit Schlüssel, Rezepte und Advancements.
  - Smoke-Test auf einem echten Server: Citadel, Turm und Gruft generieren in den Dreadlands, die Citadel enthält die schlafende Queen, und das Auge findet die Citadel.

## 0.2.0 (M2: Portal und Dreadlands)
- **Dread-Portal in jedem Mausoleum:** Das IaF-Mausoleum bekommt per Datapack-Override (`template_pool/mausoleum/start_pool.json` → `iaf_legends:mausoleum/building`) einen Portalrahmen hinter dem Altar der hinteren Halle. Der Rahmen ist 5×6 groß, aus gemeißelten Dread-Ziegeln, mit einem **Dread-Portal-Schlussstein** in der Mitte der unteren Reihe. Der Schlussstein ist unzerstörbar.
- **Dread-Portalscherben:** gibt es nur in Mausoleum-Kisten, **höchstens 2 pro Mausoleum**. Beim ersten Öffnen einer Kiste würfelt das Mausoleum, wie viele Scherben es versteckt: die erste mit 75 %, eine zweite mit 5 %. Danach steckt eine noch versteckte Scherbe mit 30 % in jeder weiteren geöffneten Kiste. Die Zählung pro Struktur wird gespeichert (`PortalShardData`). Kisten außerhalb eines echten Mausoleums geben nie eine Scherbe.
- **Aktivierung:** Rechtsklick setzt eine Scherbe ein, Schleichen plus Rechtsklick so viele wie möglich. Die Fassungen leuchten auf, und mit der 9. Scherbe erwacht das Portal dauerhaft. Ein beschädigter Rahmen nimmt keine Scherben an; ein Rechtsklick auf den aktiven Schlussstein entzündet das Portal neu.
- **Reise:** wie beim Netherportal mit Verzögerung und Übelkeitseffekt. Das Ziel liegt auf denselben X/Z-Koordinaten in den Dreadlands. Beim ersten Durchgang entstehen dort eine Plattform und ein gekoppeltes Rückportal. Das Rückportal führt zurück zum Mausoleum-Portal, spätere Reisen nutzen das bestehende Paar.
- **Dimension Dreadlands:** ewige Nacht (`fixed_time` 18000), Dread Stone statt Stein, gefrorene Seen und Meere, Schneefall und Ascheflocken. Kompass und Uhr spielen verrückt (`natural: false`). Gelände aus dem Overworld-Noise-Router, Meeresspiegel 40.
  - Biome: **Dread-Ödnis**, **Dreadwood-Wald** (hier wächst endlich das IaF-Dreadwood, inklusive großer Bäume), **Schwarzer Gletscher** (Eisspitzen), **Gebeinfelder**.
  - In den Biomen spawnen die IaF-Dread-Mobs natürlich (Thrall, Ghoul, Beast, Scuttler, Knight, Lich).
- **Lich-Stab:** Liches, die ein Spieler tötet, droppen mit 5 % ihren Stab (Global Loot Modifier).
- Tools: `tools/patch_mausoleum.py` (setzt den Portalrahmen ins Mausoleum), `tools/gen_dreadlands.py` (Dimension, Biome, Noise), `tools/portal_textures.py`, `tools/nbt.py`
- Tests:
  - 13 Gametests. Darunter Lich-Stab, die Scherben-Statistik über 4000 Mausoleen und der komplette Ablauf an einem echten Mausoleum: Kisten plündern, 8 Scherben bleiben inaktiv, die 9. erweckt das Portal, Hin- und Rückreise, die zweite Reise nutzt das bestehende Paar. Der Gametest-Server hat keine Datapack-Dimensionen, deshalb führt das Portal dort ersatzweise ins End.
  - **Smoke-Test** `gradlew runSmokeServer` auf einem echten Dedicated Server: dieselbe Reise in die echten Dreadlands plus eine Gelände- und Biom-Stichprobe. Bestanden; alle vier Biome kommen vor.

## 0.1.0 (M1: Unicorn)
- **Einhorn** (`iaf_legends:unicorn`): GeckoLib-Modell, gebaut in Blockbench (Quelle: `blockbench/unicorn.bbmodel`), Mähne in Grau, Pink oder Gelb (laut Wiki). Animationen: Idle, Schritt, Galopp, Grasen. Der Kopf folgt dem Blick.
  - Spawnt in Blumenwald, Wiese, Kirschhain und Sonnenblumenebene (2–3 Tiere, Gewicht 3); abschaltbar über `unicorn.enabled`.
  - Wird wie ein Pferd gezähmt. Gezähmt lässt es sich **ohne Sattel** reiten.
  - Wilde Einhörner weichen Monstern aus.
  - **Heilende Aura** (alle 3 s, Radius 6): Ein gezähmtes Einhorn heilt seinen Besitzer und dessen Haustiere, ein wildes heilt Tiere in der Nähe. Monster heilt es nie.
  - Fohlen erben die Mähnenfarbe eines Elternteils.
- **Einhorn-Horn**: droppt nur, wenn ein Spieler ein erwachsenes Einhorn tötet; dazu 0–2 Leder.
- **Trank der Reinheit** (Seltsamer Trank + Einhorn-Horn, auch als Wurf- und Verweiltrank): entfernt sofort alle negativen Effekte, positive bleiben.
- **Einhorn-Bannermuster** (Papier + Horn): nutzt die Bannertextur, die IaF CE mitliefert, aber nie registriert hat.
- Texturen werden mit `tools/unicorn_texture.py` erzeugt.
- Gametests: 9 Tests, alle bestanden (Mähnenfarben, Reiten ohne Sattel, Speichern, Vererbung, Heilziele, Horn-Drop nur von Erwachsenen, Brauen und Reinigung, Banner, Rezept und Biome Modifier registriert)

## 0.0.1 (M0, technisches Fundament)
- Projekt, Config mit Schaltern pro Kategorie, Creative Tab, Datagen (Lang DE/EN, Item-Modelle), GeckoLib als Abhängigkeit
- Dread Queen (`iaf_legends:dread_queen`): baut auf der CE-Klasse `DreadQueenEntity` auf, die nie registriert wurde. 750 HP, Queen-Schwert und -Stab. Sie spawnt ruhend und erwacht, sobald ein Spieler im Survival in Reichweite kommt (Standard 32 Blöcke). Dann beschwört sie genau einmal Black Frost. Stirbt sie, stirbt Black Frost mit ihr. Das Modell ist ein Platzhalter (Stray); das GeckoLib-Modell kommt in M3.
- Black Frost (`iaf_legends:black_frost`): voller Ice-and-Fire-Eisdrache mit KI und Eisatem, Stufe 5, 500 HP, nicht zähmbar, mit den Dread-Mobs verbündet. Gerendert mit dem IaF-Eisdrachenmodell und der ungenutzten CE-Textur `black_frost.png`. Der Kadaver lässt sich wie bei jedem IaF-Drachen ernten.
- Item `dread_portal_shard` (Funktion folgt in M2)
- Gametests: Queen-Attribute und -Ausrüstung, Black Frost (Stufe, HP, Bündnis, 5 s KI-Tick), Erwachen und einmalige Beschwörung, Black Frost stirbt mit der Queen
