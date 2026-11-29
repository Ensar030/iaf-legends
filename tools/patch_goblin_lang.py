"""One-off patch: goblin lang entries and item models in LegendsDataGen. Kept for reference."""
p = "src/main/java/dev/ohnelags/iaflegends/data/LegendsDataGen.java"
s = open(p, encoding="utf-8").read()

en = '''
            add(LegendsEntities.FOREST_GOBLIN.get(), "Forest Goblin");
            add(LegendsEntities.CAVE_GOBLIN.get(), "Cave Goblin");
            add(LegendsEntities.GOBLIN_CHIEF.get(), "Goblin Chief");
            add(LegendsEntities.GOBLIN_KING.get(), "Goblin King");
            add(LegendsEntities.GOBLIN_BOMB.get(), "Goblin Bomb");
            add(LegendsItems.GOBLIN_DAGGER.get(), "Goblin Dagger");
            add(LegendsItems.GOBLIN_DAGGER.get().getDescriptionId() + ".desc", "Its blade is stained with poison");
            add(LegendsItems.GOBLIN_BOMB.get(), "Goblin Bomb");
            add(LegendsItems.GOBLIN_BOMB.get().getDescriptionId() + ".desc", "Throw it. It goes off where it lands");
            add(LegendsItems.CHIEF_TOTEM.get(), "Chief's Totem");
            add(LegendsItems.CHIEF_TOTEM.get().getDescriptionId() + ".desc", "Carry it and goblins leave you alone");
            add(LegendsItems.KING_CROWN.get(), "King's Crown");
            add(LegendsItems.KING_CROWN.get().getDescriptionId() + ".desc", "Goblins do not attack its wearer");
            add(LegendsItems.GOBLIN_BANNER_PATTERN.get(), "Banner Pattern");
            add(LegendsItems.GOBLIN_BANNER_PATTERN.get().getDescriptionId() + ".desc", "Goblin");
            add(LegendsItems.FOREST_GOBLIN_SPAWN_EGG.get(), "Forest Goblin Spawn Egg");
            add(LegendsItems.CAVE_GOBLIN_SPAWN_EGG.get(), "Cave Goblin Spawn Egg");
            add(LegendsItems.GOBLIN_CHIEF_SPAWN_EGG.get(), "Goblin Chief Spawn Egg");
            add(LegendsItems.GOBLIN_KING_SPAWN_EGG.get(), "Goblin King Spawn Egg");
            bannerColors(this::add, "goblin", "Goblin", ENGLISH_COLORS);
            advancement(this::add, "goblin.root", "Warlike Little Things", "Obtain a Goblin Dagger or a Goblin Bomb");
            advancement(this::add, "goblin.chief", "Chief of Chiefs", "Slay a Goblin Chief");
            advancement(this::add, "goblin.totem", "Under Their Protection", "Obtain a Chief's Totem");
            advancement(this::add, "goblin.king", "Long Live the King", "Slay a Goblin King");
            advancement(this::add, "goblin.crown", "Heavy Is the Head", "Obtain the King's Crown");'''
de = '''
            add(LegendsEntities.FOREST_GOBLIN.get(), "Waldgoblin");
            add(LegendsEntities.CAVE_GOBLIN.get(), "Höhlengoblin");
            add(LegendsEntities.GOBLIN_CHIEF.get(), "Goblin-Häuptling");
            add(LegendsEntities.GOBLIN_KING.get(), "Goblinkönig");
            add(LegendsEntities.GOBLIN_BOMB.get(), "Goblinbombe");
            add(LegendsItems.GOBLIN_DAGGER.get(), "Goblindolch");
            add(LegendsItems.GOBLIN_DAGGER.get().getDescriptionId() + ".desc", "Seine Klinge ist mit Gift bestrichen");
            add(LegendsItems.GOBLIN_BOMB.get(), "Goblinbombe");
            add(LegendsItems.GOBLIN_BOMB.get().getDescriptionId() + ".desc", "Wirf sie. Sie explodiert, wo sie landet");
            add(LegendsItems.CHIEF_TOTEM.get(), "Totem des Häuptlings");
            add(LegendsItems.CHIEF_TOTEM.get().getDescriptionId() + ".desc", "Trag es bei dir, und Goblins lassen dich in Ruhe");
            add(LegendsItems.KING_CROWN.get(), "Krone des Königs");
            add(LegendsItems.KING_CROWN.get().getDescriptionId() + ".desc", "Goblins greifen ihren Träger nicht an");
            add(LegendsItems.GOBLIN_BANNER_PATTERN.get(), "Bannervorlage");
            add(LegendsItems.GOBLIN_BANNER_PATTERN.get().getDescriptionId() + ".desc", "Goblin");
            add(LegendsItems.FOREST_GOBLIN_SPAWN_EGG.get(), "Waldgoblin-Spawn-Ei");
            add(LegendsItems.CAVE_GOBLIN_SPAWN_EGG.get(), "Höhlengoblin-Spawn-Ei");
            add(LegendsItems.GOBLIN_CHIEF_SPAWN_EGG.get(), "Goblin-Häuptling-Spawn-Ei");
            add(LegendsItems.GOBLIN_KING_SPAWN_EGG.get(), "Goblinkönig-Spawn-Ei");
            bannerColors(this::add, "goblin", "Goblin", GERMAN_COLORS);
            advancement(this::add, "goblin.root", "Kriegerische Kleinwüchsige", "Erhalte einen Goblindolch oder eine Goblinbombe");
            advancement(this::add, "goblin.chief", "Häuptling der Häuptlinge", "Erschlage einen Goblin-Häuptling");
            advancement(this::add, "goblin.totem", "Unter ihrem Schutz", "Erhalte das Totem eines Häuptlings");
            advancement(this::add, "goblin.king", "Der König ist tot", "Erschlage einen Goblinkönig");
            advancement(this::add, "goblin.crown", "Schwer wiegt das Haupt", "Erhalte die Krone des Königs");'''
models = '''
            basicItem(LegendsItems.GOBLIN_BOMB.get());
            basicItem(LegendsItems.CHIEF_TOTEM.get());
            basicItem(LegendsItems.KING_CROWN.get());
            basicItem(LegendsItems.GOBLIN_BANNER_PATTERN.get());
            handheldItem(LegendsItems.GOBLIN_DAGGER.get());
            spawnEggItem(LegendsItems.FOREST_GOBLIN_SPAWN_EGG.get());
            spawnEggItem(LegendsItems.CAVE_GOBLIN_SPAWN_EGG.get());
            spawnEggItem(LegendsItems.GOBLIN_CHIEF_SPAWN_EGG.get());
            spawnEggItem(LegendsItems.GOBLIN_KING_SPAWN_EGG.get());'''

for marker, text in (('bannerColors(this::add, "vampire", "Vampire", ENGLISH_COLORS);', en),
                     ('bannerColors(this::add, "vampire", "Vampir", GERMAN_COLORS);', de),
                     ('            handheldItem(LegendsItems.SANGUINE_BLADE.get());', models)):
    assert s.count(marker) == 1, marker
    s = s.replace(marker, marker + text)
open(p, "w", encoding="utf-8").write(s)
