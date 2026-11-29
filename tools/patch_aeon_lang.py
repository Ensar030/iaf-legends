"""One-off patch: Aeon lang entries and item models in LegendsDataGen."""
p = "src/main/java/dev/ohnelags/iaflegends/data/LegendsDataGen.java"
s = open(p, encoding="utf-8").read()

en = '''
            add(LegendsEntities.AEON_DRAGON.get(), "Aeon Dragon");
            add(LegendsEntities.AEON_TAMED.get(), "Aeon Dragon");
            add(LegendsItems.END_OF_ETERNITY.get(), "The End of Eternity");
            add(LegendsItems.END_OF_ETERNITY.get().getDescriptionId() + ".desc", "Main hand: turn time and weather (right click, or sneak and scroll). Offhand: rewind a deadly blow");
            add(LegendsBlocks.AEON_EGG.get(), "Aeon Egg");
            add("message.iaf_legends.eternity.no_xp", "You need %s experience levels");
            add("message.iaf_legends.eternity.rewind", "Time turns back...");
            add("message.iaf_legends.leap.camera", "Dimension leap: press the key again where the dragon should appear");
            add("message.iaf_legends.leap.cooldown", "The dragon needs %s more seconds to leap again");
            add("message.iaf_legends.leap.no_room", "There is no room for the dragon there");
            add("screen.iaf_legends.eternity", "The End of Eternity");
            add("screen.iaf_legends.eternity.time", "Time: %s");
            add("screen.iaf_legends.eternity.clear", "Clear");
            add("screen.iaf_legends.eternity.rain", "Rain");
            add("screen.iaf_legends.eternity.thunder", "Thunder");
            add("screen.iaf_legends.eternity.apply", "Turn");
            add("screen.iaf_legends.eternity.cost", "Cost: %s levels (you have %s)");
            add("key.iaf_legends.aeon_leap", "Aeon dimension leap");
            advancement(this::add, "aeon.root", "The End of the End", "Slay the Ender Dragon, now the Aeon Dragon");
            advancement(this::add, "aeon.artifact", "Time Is Mine", "Obtain The End of Eternity");
            advancement(this::add, "aeon.egg", "Black as the Void", "Obtain an Aeon Egg");'''
de = '''
            add(LegendsEntities.AEON_DRAGON.get(), "Äon-Drache");
            add(LegendsEntities.AEON_TAMED.get(), "Äon-Drache");
            add(LegendsItems.END_OF_ETERNITY.get(), "Das Ende der Ewigkeit");
            add(LegendsItems.END_OF_ETERNITY.get().getDescriptionId() + ".desc", "Haupthand: Zeit und Wetter drehen (Rechtsklick oder Schleichen und Scrollen). Offhand: wendet einen tödlichen Schlag ab");
            add(LegendsBlocks.AEON_EGG.get(), "Äon-Ei");
            add("message.iaf_legends.eternity.no_xp", "Du brauchst %s Erfahrungslevel");
            add("message.iaf_legends.eternity.rewind", "Die Zeit dreht sich zurück...");
            add("message.iaf_legends.leap.camera", "Dimensionssprung: Drücke die Taste erneut, wo der Drache erscheinen soll");
            add("message.iaf_legends.leap.cooldown", "Der Drache braucht noch %s Sekunden bis zum nächsten Sprung");
            add("message.iaf_legends.leap.no_room", "Dort ist kein Platz für den Drachen");
            add("screen.iaf_legends.eternity", "Das Ende der Ewigkeit");
            add("screen.iaf_legends.eternity.time", "Zeit: %s");
            add("screen.iaf_legends.eternity.clear", "Klar");
            add("screen.iaf_legends.eternity.rain", "Regen");
            add("screen.iaf_legends.eternity.thunder", "Gewitter");
            add("screen.iaf_legends.eternity.apply", "Drehen");
            add("screen.iaf_legends.eternity.cost", "Kosten: %s Level (du hast %s)");
            add("key.iaf_legends.aeon_leap", "Äon-Dimensionssprung");
            advancement(this::add, "aeon.root", "Das Ende vom Ende", "Besiege den Enderdrachen, jetzt den Äon-Drachen");
            advancement(this::add, "aeon.artifact", "Die Zeit gehört mir", "Erhalte Das Ende der Ewigkeit");
            advancement(this::add, "aeon.egg", "Schwarz wie die Leere", "Erhalte ein Äon-Ei");'''
models = '''
            basicItem(LegendsItems.END_OF_ETERNITY.get());
            withExistingParent("aeon_egg", modLoc("block/aeon_egg"));'''

for marker, text in (('bannerColors(this::add, "goblin", "Goblin", ENGLISH_COLORS);', en),
                     ('bannerColors(this::add, "goblin", "Goblin", GERMAN_COLORS);', de),
                     ('            handheldItem(LegendsItems.SANGUINE_BLADE.get());', models)):
    assert s.count(marker) == 1, marker
    s = s.replace(marker, marker + text)
open(p, "w", encoding="utf-8").write(s)
