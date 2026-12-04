package dev.ohnelags.iaflegends.data;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.registry.LegendsBlocks;
import dev.ohnelags.iaflegends.registry.LegendsEffects;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import net.minecraft.world.item.DyeColor;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.common.data.LanguageProvider;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/** Data generation: run with {@code gradlew runData}, output goes to src/generated/resources. */
@EventBusSubscriber(modid = IafLegends.MOD_ID)
public final class LegendsDataGen {
    @SubscribeEvent
    public static void gather(GatherDataEvent event) {
        DataGenerator gen = event.getGenerator();
        PackOutput out = gen.getPackOutput();
        ExistingFileHelper files = event.getExistingFileHelper();
        gen.addProvider(event.includeClient(), new English(out));
        gen.addProvider(event.includeClient(), new German(out));
        gen.addProvider(event.includeClient(), new ItemModels(out, files));
    }

    static final class English extends LanguageProvider {
        English(PackOutput out) {
            super(out, IafLegends.MOD_ID, "en_us");
        }

        @Override
        protected void addTranslations() {
            add("itemGroup.iaf_legends", "Ice and Fire: Legends");
            dev.ohnelags.iaflegends.registry.LegendsSounds.INFO.forEach(i -> add(i.subtitleKey(), i.en()));
            add(LegendsItems.DREAD_PORTAL_SHARD.get(), "Dread Portal Shard");
            add(LegendsItems.DREAD_PORTAL_SHARD.get().getDescriptionId() + ".desc", "Nine of them awaken the portal beneath a mausoleum");
            add(LegendsEntities.DREAD_QUEEN.get(), "Cryona, the Dread Queen");
            add(LegendsEntities.BLACK_FROST.get(), "Black Frost");
            add(LegendsItems.DREAD_QUEEN_SPAWN_EGG.get(), "Dread Queen Spawn Egg");
            add(LegendsItems.BLACK_FROST_SPAWN_EGG.get(), "Black Frost Spawn Egg");

            add(LegendsEntities.UNICORN.get(), "Unicorn");
            add(LegendsItems.UNICORN_HORN.get(), "Unicorn Horn");
            add(LegendsItems.UNICORN_BANNER_PATTERN.get(), "Banner Pattern");
            add(LegendsItems.UNICORN_BANNER_PATTERN.get().getDescriptionId() + ".desc", "Unicorn");
            add(LegendsItems.UNICORN_SPAWN_EGG.get(), "Unicorn Spawn Egg");
            add(LegendsEffects.PURITY.get(), "Purity");
            potion(this::add, "purity", "Potion of Purity", "Splash Potion of Purity", "Lingering Potion of Purity", "Arrow of Purity");
            bannerColors(this::add, "unicorn", "Unicorn", ENGLISH_COLORS);

            add(LegendsEntities.KRAKEN.get(), "Kraken");
            add(LegendsItems.KRAKEN_BEAK.get(), "Kraken Beak");
            add(LegendsItems.KRAKEN_TENTACLE.get(), "Kraken Tentacle");
            add(LegendsItems.ABYSSAL_INK.get(), "Abyssal Ink");
            add(LegendsItems.ABYSSAL_LURE.get(), "Abyssal Lure");
            add(LegendsItems.ABYSSAL_LURE.get().getDescriptionId() + ".desc", "Use it at sea: whatever sleeps in the deep will hear it");
            add(LegendsItems.KRAKEN_GRASP.get(), "Kraken's Grasp");
            add(LegendsItems.KRAKEN_GRASP.get().getDescriptionId() + ".desc", "Right click: lash out and drag what you see towards you");
            add(LegendsItems.KRAKEN_BANNER_PATTERN.get(), "Banner Pattern");
            add(LegendsItems.KRAKEN_BANNER_PATTERN.get().getDescriptionId() + ".desc", "Kraken");
            add(LegendsItems.KRAKEN_SPAWN_EGG.get(), "Kraken Spawn Egg");
            add("message.iaf_legends.kraken.lure_answered", "Something stirs in the deep...");
            add("message.iaf_legends.kraken.lure_silent", "The lure rings, and nothing answers");
            bannerColors(this::add, "kraken", "Kraken", ENGLISH_COLORS);
            add(LegendsEntities.CAVE_VAMPIRE.get(), "Cave Vampire");
            add(LegendsEntities.CASTLE_VAMPIRE.get(), "Castle Vampire");
            add(LegendsEntities.VAMPIRE_LORD.get(), "Vampire Lord");
            add("bestiary.legends_unicorn", "Unicorns");
            add("bestiary.legends_dread", "The Dread Queen");
            add("bestiary.legends_werewolf", "Werewolves");
            add("bestiary.legends_kraken", "The Kraken");
            add("bestiary.legends_vampire", "Vampires");
            add("bestiary.legends_goblin", "Goblins");
            add("bestiary.legends_ifrit", "The Ifrit");
            add("bestiary.legends_aeon", "The Aeon Dragon");
            add("bestiary.legends_automaton", "Automatons");
            add(LegendsEntities.BARB_WHEEL.get(), "Barb Wheel");
            add(LegendsEntities.BLADESEEKER.get(), "Bladeseeker");
            add(LegendsEntities.AUTOMATON_CREATOR.get(), "Automaton Creator");
            add(LegendsItems.CLOCKWORK_GEAR.get(), "Clockwork Gear");
            add("item.iaf_legends.clockwork_gear.desc", "A brass gear from the machines of the Automaton Creator.");
            add(LegendsItems.AUTOMATON_CORE.get(), "Automaton Core");
            add("item.iaf_legends.automaton_core.desc", "The heart of a mech. Four gears, a core and an iron ingot make a Control Rod.");
            add(LegendsItems.CONTROL_ROD.get(), "Control Rod");
            add("item.iaf_legends.control_rod.desc", "Use on a Barb Wheel or Bladeseeker to take it over. Sneak-use on your own machine sets it free.");
            add(LegendsItems.BARB_WHEEL_SPAWN_EGG.get(), "Barb Wheel Spawn Egg");
            add(LegendsItems.BLADESEEKER_SPAWN_EGG.get(), "Bladeseeker Spawn Egg");
            add(LegendsItems.AUTOMATON_CREATOR_SPAWN_EGG.get(), "Automaton Creator Spawn Egg");
            advancement(this::add, "automaton.root", "Clockwork", "Find a Clockwork Gear.");
            advancement(this::add, "automaton.creator", "The Maker Unmade", "Defeat the Automaton Creator.");
            advancement(this::add, "automaton.rod", "Master of Machines", "Get a Control Rod.");
            add(LegendsEntities.IFRIT.get(), "Ifrit");
            add(LegendsEntities.IFRIT_CLONE.get(), "Fire Clone");
            add(LegendsBlocks.IFRIT_ALTAR.get(), "Altar of the Ifrit");
            add(LegendsItems.PRIMORDIAL_EMBER.get(), "Primordial Ember");
            add("item.iaf_legends.primordial_ember.desc", "Laid on the altar of an Ifrit sanctum in the Nether, it calls the lord of flame.");
            add(LegendsItems.PRIMORDIAL_RING.get(), "Primordial Ring");
            add("item.iaf_legends.primordial_ring.desc", "In hand: immune to fire and lava, fast in lava. Key G commands flames; sneaking puts them out.");
            add(LegendsItems.IFRIT_ASH.get(), "Ifrit Ash");
            add("item.iaf_legends.ifrit_ash.desc", "Ash of the lord of flame. With two blaze rods it makes a new Primordial Ember.");
            add(LegendsItems.IFRIT_SPAWN_EGG.get(), "Ifrit Spawn Egg");
            add("key.iaf_legends.pyrokinesis", "Pyrokinesis (Primordial Ring)");
            add("message.iaf_legends.ifrit.disabled", "The altar is cold. The Ifrit is disabled in the config.");
            add("message.iaf_legends.ifrit.wrong_dimension", "The flames answer only in the Nether.");
            add("message.iaf_legends.ifrit.peaceful", "The ember will not light in peaceful mode.");
            add("message.iaf_legends.ifrit.already", "The Ifrit is already awake.");
            add("message.iaf_legends.ifrit.no_room", "There is no room over the altar for the Ifrit to rise.");
            advancement(this::add, "ifrit.root", "Ashes and Embers", "Get a Primordial Ember or the ash of an Ifrit.");
            advancement(this::add, "ifrit.ifrit", "Lord of Flame", "Defeat the Ifrit.");
            advancement(this::add, "ifrit.ring", "Ring of the First Fire", "Take the Primordial Ring from the Ifrit.");
            add(LegendsItems.VAMPIRE_FANG.get(), "Vampire Fang");
            add(LegendsItems.VIAL_OF_BLOOD.get(), "Vial of Blood");
            add(LegendsItems.VIAL_OF_BLOOD.get().getDescriptionId() + ".desc", "Drink it: bloodlust, and a share of your damage heals you");
            add(LegendsItems.VAMPIRE_CLOAK.get(), "Vampire Cloak");
            add(LegendsItems.VAMPIRE_CLOAK.get().getDescriptionId() + ".desc", "Vampires leave you alone. Sneak in the air to glide down slowly");
            add(LegendsItems.SANGUINE_BLADE.get(), "Sanguine Blade");
            add(LegendsItems.SANGUINE_BLADE.get().getDescriptionId() + ".desc", "Every hit gives a little blood back");
            add(LegendsItems.VAMPIRE_BANNER_PATTERN.get(), "Banner Pattern");
            add(LegendsItems.VAMPIRE_BANNER_PATTERN.get().getDescriptionId() + ".desc", "Vampire");
            add(LegendsItems.CAVE_VAMPIRE_SPAWN_EGG.get(), "Cave Vampire Spawn Egg");
            add(LegendsItems.CASTLE_VAMPIRE_SPAWN_EGG.get(), "Castle Vampire Spawn Egg");
            add(LegendsItems.VAMPIRE_LORD_SPAWN_EGG.get(), "Vampire Lord Spawn Egg");
            add(LegendsEffects.BLOODLUST.get(), "Bloodlust");
            add(LegendsBlocks.GARLIC.get(), "Garlic");
            bannerColors(this::add, "vampire", "Vampire", ENGLISH_COLORS);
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
            add(dev.ohnelags.iaflegends.aeon.AeonBinding.NAME_KEY, "Aeon Dragon");
            add(LegendsEntities.AEON_TAMED.get(), "Aeon Dragon");
            add(LegendsItems.END_OF_ETERNITY.get(), "The End of Eternity");
            add(LegendsItems.END_OF_ETERNITY.get().getDescriptionId() + ".desc", "Main hand: turn time and weather (right click, or sneak and scroll). Offhand: rewind a deadly blow");
            add(LegendsBlocks.AEON_EGG.get(), "Aeon Egg");
            add("message.iaf_legends.eternity.no_xp", "You need %s experience levels");
            add("message.iaf_legends.eternity.rewind", "Time turns back...");
            add("message.iaf_legends.eternity.no_sky", "There is no time of day here");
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
            advancement(this::add, "aeon.egg", "Black as the Void", "Obtain an Aeon Egg");
            advancement(this::add, "goblin.root", "Warlike Little Things", "Obtain a Goblin Dagger or a Goblin Bomb");
            advancement(this::add, "goblin.chief", "Chief of Chiefs", "Slay a Goblin Chief");
            advancement(this::add, "goblin.totem", "Under Their Protection", "Obtain a Chief's Totem");
            advancement(this::add, "goblin.king", "Long Live the King", "Slay a Goblin King");
            advancement(this::add, "goblin.crown", "Heavy Is the Head", "Obtain the King's Crown");
            advancement(this::add, "vampire.root", "Fangs in the Dark", "Obtain a Vampire Fang or garlic");
            advancement(this::add, "vampire.bloodlust", "A Taste of Blood", "Obtain a Vial of Blood");
            advancement(this::add, "vampire.cloak", "Dressed for the Night", "Obtain a Vampire Cloak");
            advancement(this::add, "vampire.lord", "Sunrise at Last", "Slay the Vampire Lord");
            advancement(this::add, "vampire.sanguine_blade", "Thirsty Steel", "Obtain the Sanguine Blade");
            advancement(this::add, "kraken.root", "Beware the Great Depths", "Obtain Abyssal Ink or an Abyssal Lure");
            advancement(this::add, "kraken.severed", "Calamari", "Sever a tentacle of the Kraken");
            advancement(this::add, "kraken.slain", "Release the Kraken", "Slay a Kraken");
            advancement(this::add, "kraken.grasp", "Reach of the Deep", "Obtain Kraken's Grasp");

            add(LegendsBlocks.DREAD_PORTAL_KEYSTONE.get(), "Dread Portal Keystone");
            add(LegendsBlocks.DREAD_PORTAL.get(), "Dread Portal");
            add("message.iaf_legends.portal.inserted", "Dread Portal Shards: %s / %s");
            add("message.iaf_legends.portal.awakened", "The Dread Portal awakens...");
            add("message.iaf_legends.portal.frame_broken", "The portal frame is broken");
            add("message.iaf_legends.portal.blocked", "Something blocks the portal");

            add("message.iaf_legends.black_frost.bond", "Black Frost shudders... (%s/%s)");
            add("message.iaf_legends.black_frost.tamed", "Black Frost bows her head. She is yours.");
            add("biome.iaf_legends.dread_wastes", "Dread Wastes");
            add("biome.iaf_legends.dreadwood_forest", "Dreadwood Forest");
            add("biome.iaf_legends.black_glacier", "Black Glacier");
            add("biome.iaf_legends.ossuary_fields", "Ossuary Fields");
            add("dimension.iaf_legends.dreadlands", "The Dreadlands");

            add(LegendsEntities.FROST_ORB.get(), "Frost Orb");
            add(LegendsItems.DREAD_QUEEN_CROWN.get(), "Crown of the Dread Queen");
            add(LegendsItems.DREAD_QUEEN_CROWN.get().getDescriptionId() + ".desc", "Dread creatures do not attack its wearer");
            add(LegendsItems.DREAD_QUEEN_HEART.get(), "Heart of the Dread Queen");
            add(LegendsItems.DREAD_QUEEN_HEART.get().getDescriptionId() + ".desc", "Still cold. Still beating.");
            add(LegendsItems.BLACK_FROST_SCALES.get(), "Black Frost Scales");
            add(LegendsItems.BLACK_FROST_BLOOD.get(), "Black Frost Blood");
            add(LegendsItems.BLACK_FROST_BLOOD.get().getDescriptionId() + ".desc", "Forges ice dragonsteel into Dreadsteel");
            for (var item : new net.minecraft.world.item.Item[]{LegendsItems.FROSTBONE_HELMET.get(), LegendsItems.FROSTBONE_CHESTPLATE.get(),
                    LegendsItems.FROSTBONE_LEGGINGS.get(), LegendsItems.FROSTBONE_BOOTS.get()}) {
                add(item.getDescriptionId() + ".desc", "Full set: attackers freeze");
            }
            add(LegendsItems.FROSTBONE_HELMET.get(), "Frostbone Helmet");
            add(LegendsItems.FROSTBONE_CHESTPLATE.get(), "Frostbone Chestplate");
            add(LegendsItems.FROSTBONE_LEGGINGS.get(), "Frostbone Leggings");
            add(LegendsItems.FROSTBONE_BOOTS.get(), "Frostbone Boots");
            add(LegendsItems.DREADSTEEL_INGOT.get(), "Dreadsteel Ingot");
            add(LegendsItems.DREADSTEEL_SWORD.get(), "Dreadsteel Sword");
            add(LegendsItems.DREADSTEEL_SWORD.get().getDescriptionId() + ".desc", "Every hit freezes the target");
            add(LegendsItems.EYE_OF_THE_DREAD.get(), "Eye of the Dread");
            add(LegendsItems.EYE_OF_THE_DREAD.get().getDescriptionId() + ".desc", "Leads to the Dread Citadel in the Dreadlands");
            add(LegendsBlocks.DREAD_ALTAR.get(), "Dread Altar");
            add("message.iaf_legends.eye.wrong_dimension", "The eye only sees in the Dreadlands");
            add("message.iaf_legends.eye.nothing", "The eye finds no citadel");
            add("message.iaf_legends.altar.wrong_dimension", "The altar only answers in the Dreadlands");
            add("message.iaf_legends.altar.queen_near", "The Dread Queen is already near");
            add("message.iaf_legends.blizzard.freezing", "The blizzard freezes you - seek shelter, a fire or warm clothing");
            add(LegendsEffects.FROSTBITE.get(), "Frostbite");
            add(LegendsEntities.ICE_SHARD.get(), "Ice Shard");
            add(LegendsEntities.GLACIAL_ORB.get(), "Glacial Orb");
            add(LegendsItems.ICE_SHARD.get(), "Ice Shard");
            add(LegendsBlocks.FROST_PILLAR.get(), "Frost Pillar");
            add("tooltip.iaf_legends.queen_staff.0", "Tap right click: fast ice shard");
            add("tooltip.iaf_legends.queen_staff.1", "Hold right click: charge a glacial orb");
            add("tooltip.iaf_legends.queen_staff.2", "Look down and hold right click on your block: ice pillar");
            add("tooltip.iaf_legends.queen_staff.3", "Strikes deepen the frostbite");
            add("tooltip.iaf_legends.queen_staff.stamina", "Stamina: %s%% (10 shards, 1 full orb or 30 pillar blocks)");
            advancement(this::add, "root", "Ice and Fire: Legends", "Find a Dread Portal Shard in a mausoleum");
            advancement(this::add, "awaken_portal", "Nine Shards", "Set a shard into a Dread Portal Keystone");
            advancement(this::add, "enter_dreadlands", "Eternal Night", "Step through a Dread Portal into the Dreadlands");
            advancement(this::add, "open_vault", "Gravemaster", "Open a crypt vault with a Gravemaster's Key");
            advancement(this::add, "find_citadel", "The Frozen Throne", "Enter the Dread Citadel");
            advancement(this::add, "defeat_queen", "Long Live the Queen?", "Defeat Cryona, the Dread Queen");
            advancement(this::add, "dreadsteel", "Colder than Steel", "Forge Dreadsteel with the blood of Black Frost");
            add(LegendsEntities.WEREWOLF.get(), "Werewolf");
            add(LegendsItems.WEREWOLF_SPAWN_EGG.get(), "Werewolf Spawn Egg");
            add(LegendsItems.WEREWOLF_PELT.get(), "Werewolf Pelt");
            add(LegendsItems.WEREWOLF_FANG.get(), "Werewolf Fang");
            add(LegendsItems.WOLF_AMULET.get(), "Wolf Amulet");
            add(LegendsItems.WOLF_AMULET.get().getDescriptionId() + ".desc", "Carry it to keep your mind as a werewolf. Key: change form");
            add(LegendsItems.MOONHIDE_HELMET.get(), "Moonhide Cap");
            add(LegendsItems.MOONHIDE_CHESTPLATE.get(), "Moonhide Jerkin");
            add(LegendsItems.MOONHIDE_LEGGINGS.get(), "Moonhide Leggings");
            add(LegendsItems.MOONHIDE_BOOTS.get(), "Moonhide Boots");
            for (var item : new net.minecraft.world.item.Item[]{LegendsItems.MOONHIDE_HELMET.get(), LegendsItems.MOONHIDE_CHESTPLATE.get(),
                    LegendsItems.MOONHIDE_LEGGINGS.get(), LegendsItems.MOONHIDE_BOOTS.get()}) {
                add(item.getDescriptionId() + ".desc", "Full set: higher jumps, unseen while sneaking");
            }
            add(LegendsBlocks.WOLFSBANE.get(), "Wolfsbane");
            add(LegendsEffects.WOLFSBANE.get(), "Wolfsbane Ward");
            potion(this::add, "wolfsbane", "Potion of Wolfsbane", "Splash Potion of Wolfsbane", "Lingering Potion of Wolfsbane", "Arrow of Wolfsbane");
            add("key.iaf_legends.transform", "Change form (Wolf Amulet)");
            add("key.categories.iaf_legends", "Ice and Fire: Legends");
            add("message.iaf_legends.lycan.bitten", "The bite burns. Something in your blood answers the moon...");
            add("message.iaf_legends.lycan.transform", "The moon takes you! You are no longer yourself...");
            add("message.iaf_legends.lycan.transform_aware", "The moon calls - but the amulet keeps your mind");
            add("message.iaf_legends.lycan.dawn", "Dawn. The wolf withdraws");
            add("message.iaf_legends.lycan.cured", "The silver cuts the curse from your blood. You are free.");
            advancement(this::add, "lycan.root", "Mark of the Beast", "Obtain a werewolf's fang or pelt");
            advancement(this::add, "lycan.wolfsbane", "Pale Flower", "Pick wolfsbane in a dark forest");
            advancement(this::add, "lycan.bitten", "Moonstruck", "Be infected by a werewolf");
            advancement(this::add, "lycan.howl", "Howl at the Moon", "Turn into a werewolf for the first time");
            advancement(this::add, "lycan.wolf_amulet", "Master of the Beast", "Obtain a Wolf Amulet");
            advancement(this::add, "lycan.cured", "Silver Lining", "Be cured of the curse by dying by a silver weapon");

        }
    }

    static void advancement(java.util.function.BiConsumer<String, String> add, String name, String title, String description) {
        add.accept("advancements.iaf_legends." + name + ".title", title);
        add.accept("advancements.iaf_legends." + name + ".description", description);
    }

    /** Pattern names per dye colour, in DyeColor order. */
    static final String[] ENGLISH_COLORS = {"White", "Orange", "Magenta", "Light Blue", "Yellow", "Lime", "Pink", "Gray",
            "Light Gray", "Cyan", "Purple", "Blue", "Brown", "Green", "Red", "Black"};
    static final String[] GERMAN_COLORS = {"Weißes", "Oranges", "Magenta", "Hellblaues", "Gelbes", "Hellgrünes", "Rosa", "Graues",
            "Hellgraues", "Türkises", "Violettes", "Blaues", "Braunes", "Grünes", "Rotes", "Schwarzes"};

    static void bannerColors(java.util.function.BiConsumer<String, String> add, String pattern, String name, String[] colors) {
        for (DyeColor color : DyeColor.values()) {
            add.accept("block.iaf_legends.banner." + pattern + "." + color.getName(), colors[color.getId()] + " " + name);
        }
    }

    static void potion(java.util.function.BiConsumer<String, String> add, String effect, String potion, String splash, String lingering, String arrow) {
        add.accept("item.minecraft.potion.effect." + effect, potion);
        add.accept("item.minecraft.splash_potion.effect." + effect, splash);
        add.accept("item.minecraft.lingering_potion.effect." + effect, lingering);
        add.accept("item.minecraft.tipped_arrow.effect." + effect, arrow);
    }

    static final class German extends LanguageProvider {
        German(PackOutput out) {
            super(out, IafLegends.MOD_ID, "de_de");
        }

        @Override
        protected void addTranslations() {
            add("itemGroup.iaf_legends", "Ice and Fire: Legends");
            dev.ohnelags.iaflegends.registry.LegendsSounds.INFO.forEach(i -> add(i.subtitleKey(), i.de()));
            add(LegendsItems.DREAD_PORTAL_SHARD.get(), "Dread-Portalscherbe");
            add(LegendsItems.DREAD_PORTAL_SHARD.get().getDescriptionId() + ".desc", "Neun davon erwecken das Portal unter einem Mausoleum");
            add(LegendsEntities.DREAD_QUEEN.get(), "Cryona, die Dread Queen");
            add(LegendsEntities.BLACK_FROST.get(), "Black Frost");
            add(LegendsItems.DREAD_QUEEN_SPAWN_EGG.get(), "Dread-Queen-Spawn-Ei");
            add(LegendsItems.BLACK_FROST_SPAWN_EGG.get(), "Black-Frost-Spawn-Ei");

            add(LegendsEntities.UNICORN.get(), "Einhorn");
            add(LegendsItems.UNICORN_HORN.get(), "Einhorn-Horn");
            add(LegendsItems.UNICORN_BANNER_PATTERN.get(), "Bannervorlage");
            add(LegendsItems.UNICORN_BANNER_PATTERN.get().getDescriptionId() + ".desc", "Einhorn");
            add(LegendsItems.UNICORN_SPAWN_EGG.get(), "Einhorn-Spawn-Ei");
            add(LegendsEffects.PURITY.get(), "Reinheit");
            potion(this::add, "purity", "Trank der Reinheit", "Wurftrank der Reinheit", "Verweiltrank der Reinheit", "Pfeil der Reinheit");
            bannerColors(this::add, "unicorn", "Einhorn", GERMAN_COLORS);

            add(LegendsEntities.KRAKEN.get(), "Kraken");
            add(LegendsItems.KRAKEN_BEAK.get(), "Kraken-Schnabel");
            add(LegendsItems.KRAKEN_TENTACLE.get(), "Kraken-Tentakel");
            add(LegendsItems.ABYSSAL_INK.get(), "Abgrundtinte");
            add(LegendsItems.ABYSSAL_LURE.get(), "Abgrundlockruf");
            add(LegendsItems.ABYSSAL_LURE.get().getDescriptionId() + ".desc", "Auf See benutzen: was in der Tiefe schläft, wird es hören");
            add(LegendsItems.KRAKEN_GRASP.get(), "Griff des Krakens");
            add(LegendsItems.KRAKEN_GRASP.get().getDescriptionId() + ".desc", "Rechtsklick: Schlage zu und zieh heran, was du ansiehst");
            add(LegendsItems.KRAKEN_BANNER_PATTERN.get(), "Bannervorlage");
            add(LegendsItems.KRAKEN_BANNER_PATTERN.get().getDescriptionId() + ".desc", "Kraken");
            add(LegendsItems.KRAKEN_SPAWN_EGG.get(), "Kraken-Spawn-Ei");
            add("message.iaf_legends.kraken.lure_answered", "Etwas regt sich in der Tiefe...");
            add("message.iaf_legends.kraken.lure_silent", "Der Lockruf hallt, doch nichts antwortet");
            bannerColors(this::add, "kraken", "Kraken", GERMAN_COLORS);
            add(LegendsEntities.CAVE_VAMPIRE.get(), "Höhlenvampir");
            add(LegendsEntities.CASTLE_VAMPIRE.get(), "Schlossvampir");
            add(LegendsEntities.VAMPIRE_LORD.get(), "Vampirlord");
            add("bestiary.legends_unicorn", "Einhörner");
            add("bestiary.legends_dread", "Die Dread Queen");
            add("bestiary.legends_werewolf", "Werwölfe");
            add("bestiary.legends_kraken", "Der Kraken");
            add("bestiary.legends_vampire", "Vampire");
            add("bestiary.legends_goblin", "Goblins");
            add("bestiary.legends_ifrit", "Der Ifrit");
            add("bestiary.legends_aeon", "Der Äon-Drache");
            add("bestiary.legends_automaton", "Automatons");
            add(LegendsEntities.BARB_WHEEL.get(), "Stachelrad");
            add(LegendsEntities.BLADESEEKER.get(), "Klingensucher");
            add(LegendsEntities.AUTOMATON_CREATOR.get(), "Automaton-Schöpfer");
            add(LegendsItems.CLOCKWORK_GEAR.get(), "Uhrwerkzahnrad");
            add("item.iaf_legends.clockwork_gear.desc", "Ein Messingzahnrad aus den Maschinen des Automaton-Schöpfers.");
            add(LegendsItems.AUTOMATON_CORE.get(), "Automatonkern");
            add("item.iaf_legends.automaton_core.desc", "Das Herz eines Mechs. Vier Zahnräder, ein Kern und ein Eisenbarren ergeben einen Steuerstab.");
            add(LegendsItems.CONTROL_ROD.get(), "Steuerstab");
            add("item.iaf_legends.control_rod.desc", "Auf ein Stachelrad oder einen Klingensucher anwenden, um es zu übernehmen. Schleichend auf die eigene Maschine: sie wird freigelassen.");
            add(LegendsItems.BARB_WHEEL_SPAWN_EGG.get(), "Stachelrad-Spawn-Ei");
            add(LegendsItems.BLADESEEKER_SPAWN_EGG.get(), "Klingensucher-Spawn-Ei");
            add(LegendsItems.AUTOMATON_CREATOR_SPAWN_EGG.get(), "Automaton-Schöpfer-Spawn-Ei");
            advancement(this::add, "automaton.root", "Uhrwerk", "Finde ein Uhrwerkzahnrad.");
            advancement(this::add, "automaton.creator", "Der Macher entmachtet", "Besiege den Automaton-Schöpfer.");
            advancement(this::add, "automaton.rod", "Herr der Maschinen", "Erhalte einen Steuerstab.");
            add(LegendsEntities.IFRIT.get(), "Ifrit");
            add(LegendsEntities.IFRIT_CLONE.get(), "Feuerklon");
            add(LegendsBlocks.IFRIT_ALTAR.get(), "Altar des Ifrit");
            add(LegendsItems.PRIMORDIAL_EMBER.get(), "Urglut");
            add("item.iaf_legends.primordial_ember.desc", "Auf den Altar eines Ifrit-Heiligtums im Nether gelegt ruft sie den Herrn der Flammen.");
            add(LegendsItems.PRIMORDIAL_RING.get(), "Primordialring");
            add("item.iaf_legends.primordial_ring.desc", "In der Hand: immun gegen Feuer und Lava, schnell in Lava. Taste G befiehlt den Flammen, Schleichen löscht sie.");
            add(LegendsItems.IFRIT_ASH.get(), "Ifrit-Asche");
            add("item.iaf_legends.ifrit_ash.desc", "Asche des Herrn der Flammen. Mit zwei Lohenruten wird daraus eine neue Urglut.");
            add(LegendsItems.IFRIT_SPAWN_EGG.get(), "Ifrit-Spawn-Ei");
            add("key.iaf_legends.pyrokinesis", "Pyrokinese (Primordialring)");
            add("message.iaf_legends.ifrit.disabled", "Der Altar ist kalt. Der Ifrit ist in der Config abgeschaltet.");
            add("message.iaf_legends.ifrit.wrong_dimension", "Die Flammen antworten nur im Nether.");
            add("message.iaf_legends.ifrit.peaceful", "Die Urglut zündet im friedlichen Modus nicht.");
            add("message.iaf_legends.ifrit.already", "Der Ifrit ist schon wach.");
            add("message.iaf_legends.ifrit.no_room", "Über dem Altar ist kein Platz, damit der Ifrit aufsteigen kann.");
            advancement(this::add, "ifrit.root", "Asche und Glut", "Besorge dir eine Urglut oder die Asche eines Ifrit.");
            advancement(this::add, "ifrit.ifrit", "Herr der Flammen", "Besiege den Ifrit.");
            advancement(this::add, "ifrit.ring", "Ring des ersten Feuers", "Nimm dem Ifrit den Primordialring ab.");
            add(LegendsItems.VAMPIRE_FANG.get(), "Vampirzahn");
            add(LegendsItems.VIAL_OF_BLOOD.get(), "Blutfläschchen");
            add(LegendsItems.VIAL_OF_BLOOD.get().getDescriptionId() + ".desc", "Trinken: Blutrausch, und ein Teil deines Schadens heilt dich");
            add(LegendsItems.VAMPIRE_CLOAK.get(), "Vampirumhang");
            add(LegendsItems.VAMPIRE_CLOAK.get().getDescriptionId() + ".desc", "Vampire lassen dich in Ruhe. In der Luft schleichen: langsam hinabgleiten");
            add(LegendsItems.SANGUINE_BLADE.get(), "Blutklinge");
            add(LegendsItems.SANGUINE_BLADE.get().getDescriptionId() + ".desc", "Jeder Treffer gibt etwas Blut zurück");
            add(LegendsItems.VAMPIRE_BANNER_PATTERN.get(), "Bannervorlage");
            add(LegendsItems.VAMPIRE_BANNER_PATTERN.get().getDescriptionId() + ".desc", "Vampir");
            add(LegendsItems.CAVE_VAMPIRE_SPAWN_EGG.get(), "Höhlenvampir-Spawn-Ei");
            add(LegendsItems.CASTLE_VAMPIRE_SPAWN_EGG.get(), "Schlossvampir-Spawn-Ei");
            add(LegendsItems.VAMPIRE_LORD_SPAWN_EGG.get(), "Vampirlord-Spawn-Ei");
            add(LegendsEffects.BLOODLUST.get(), "Blutrausch");
            add(LegendsBlocks.GARLIC.get(), "Knoblauch");
            bannerColors(this::add, "vampire", "Vampir", GERMAN_COLORS);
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
            add(dev.ohnelags.iaflegends.aeon.AeonBinding.NAME_KEY, "Äon-Drache");
            add(LegendsEntities.AEON_TAMED.get(), "Äon-Drache");
            add(LegendsItems.END_OF_ETERNITY.get(), "Das Ende der Ewigkeit");
            add(LegendsItems.END_OF_ETERNITY.get().getDescriptionId() + ".desc", "Haupthand: Zeit und Wetter drehen (Rechtsklick oder Schleichen und Scrollen). Offhand: wendet einen tödlichen Schlag ab");
            add(LegendsBlocks.AEON_EGG.get(), "Äon-Ei");
            add("message.iaf_legends.eternity.no_xp", "Du brauchst %s Erfahrungslevel");
            add("message.iaf_legends.eternity.rewind", "Die Zeit dreht sich zurück...");
            add("message.iaf_legends.eternity.no_sky", "Hier gibt es keine Tageszeit");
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
            advancement(this::add, "aeon.egg", "Schwarz wie die Leere", "Erhalte ein Äon-Ei");
            advancement(this::add, "goblin.root", "Kriegerische Kleinwüchsige", "Erhalte einen Goblindolch oder eine Goblinbombe");
            advancement(this::add, "goblin.chief", "Häuptling der Häuptlinge", "Erschlage einen Goblin-Häuptling");
            advancement(this::add, "goblin.totem", "Unter ihrem Schutz", "Erhalte das Totem eines Häuptlings");
            advancement(this::add, "goblin.king", "Der König ist tot", "Erschlage einen Goblinkönig");
            advancement(this::add, "goblin.crown", "Schwer wiegt das Haupt", "Erhalte die Krone des Königs");
            advancement(this::add, "vampire.root", "Zähne in der Dunkelheit", "Erhalte einen Vampirzahn oder Knoblauch");
            advancement(this::add, "vampire.bloodlust", "Geschmack von Blut", "Erhalte ein Blutfläschchen");
            advancement(this::add, "vampire.cloak", "Für die Nacht gekleidet", "Erhalte einen Vampirumhang");
            advancement(this::add, "vampire.lord", "Endlich Sonnenaufgang", "Erschlage den Vampirlord");
            advancement(this::add, "vampire.sanguine_blade", "Durstiger Stahl", "Erhalte die Blutklinge");
            advancement(this::add, "kraken.root", "Hüte dich vor den großen Tiefen", "Erhalte Abgrundtinte oder einen Abgrundlockruf");
            advancement(this::add, "kraken.severed", "Calamari", "Trenne einen Tentakel des Krakens ab");
            advancement(this::add, "kraken.slain", "Lasst den Kraken frei", "Erschlage einen Kraken");
            advancement(this::add, "kraken.grasp", "Reichweite der Tiefe", "Erhalte den Griff des Krakens");

            add(LegendsBlocks.DREAD_PORTAL_KEYSTONE.get(), "Dread-Portal-Schlussstein");
            add(LegendsBlocks.DREAD_PORTAL.get(), "Dread-Portal");
            add("message.iaf_legends.portal.inserted", "Dread-Portalscherben: %s / %s");
            add("message.iaf_legends.portal.awakened", "Das Dread-Portal erwacht ...");
            add("message.iaf_legends.portal.frame_broken", "Der Portalrahmen ist beschädigt");
            add("message.iaf_legends.portal.blocked", "Etwas blockiert das Portal");
                        add("message.iaf_legends.black_frost.bond", "Black Frost erschaudert... (%s/%s)");
            add("message.iaf_legends.black_frost.tamed", "Black Frost senkt das Haupt. Sie gehört dir.");
            add("biome.iaf_legends.dread_wastes", "Dread-Ödnis");
            add("biome.iaf_legends.dreadwood_forest", "Dreadwood-Wald");
            add("biome.iaf_legends.black_glacier", "Schwarzer Gletscher");
            add("biome.iaf_legends.ossuary_fields", "Gebeinfelder");
            add("dimension.iaf_legends.dreadlands", "Die Dreadlands");

            add(LegendsEntities.FROST_ORB.get(), "Frostkugel");
            add(LegendsItems.DREAD_QUEEN_CROWN.get(), "Krone der Dread Queen");
            add(LegendsItems.DREAD_QUEEN_CROWN.get().getDescriptionId() + ".desc", "Dread-Kreaturen greifen den Träger nicht an");
            add(LegendsItems.DREAD_QUEEN_HEART.get(), "Herz der Dread Queen");
            add(LegendsItems.DREAD_QUEEN_HEART.get().getDescriptionId() + ".desc", "Noch kalt. Es schlägt noch.");
            add(LegendsItems.BLACK_FROST_SCALES.get(), "Black-Frost-Schuppen");
            add(LegendsItems.BLACK_FROST_BLOOD.get(), "Black-Frost-Blut");
            add(LegendsItems.BLACK_FROST_BLOOD.get().getDescriptionId() + ".desc", "Schmiedet Eis-Drachenstahl zu Dreadstahl");
            for (var item : new net.minecraft.world.item.Item[]{LegendsItems.FROSTBONE_HELMET.get(), LegendsItems.FROSTBONE_CHESTPLATE.get(),
                    LegendsItems.FROSTBONE_LEGGINGS.get(), LegendsItems.FROSTBONE_BOOTS.get()}) {
                add(item.getDescriptionId() + ".desc", "Volles Set: Angreifer erfrieren");
            }
            add(LegendsItems.FROSTBONE_HELMET.get(), "Frostbein-Helm");
            add(LegendsItems.FROSTBONE_CHESTPLATE.get(), "Frostbein-Brustpanzer");
            add(LegendsItems.FROSTBONE_LEGGINGS.get(), "Frostbein-Beinschutz");
            add(LegendsItems.FROSTBONE_BOOTS.get(), "Frostbein-Stiefel");
            add(LegendsItems.DREADSTEEL_INGOT.get(), "Dreadstahlbarren");
            add(LegendsItems.DREADSTEEL_SWORD.get(), "Dreadstahlschwert");
            add(LegendsItems.DREADSTEEL_SWORD.get().getDescriptionId() + ".desc", "Jeder Treffer lässt das Ziel erfrieren");
            add(LegendsItems.EYE_OF_THE_DREAD.get(), "Auge des Dread");
            add(LegendsItems.EYE_OF_THE_DREAD.get().getDescriptionId() + ".desc", "Führt in den Dreadlands zur Dread-Zitadelle");
            add(LegendsBlocks.DREAD_ALTAR.get(), "Dread-Altar");
            add("message.iaf_legends.eye.wrong_dimension", "Das Auge sieht nur in den Dreadlands");
            add("message.iaf_legends.eye.nothing", "Das Auge findet keine Zitadelle");
            add("message.iaf_legends.altar.wrong_dimension", "Der Altar antwortet nur in den Dreadlands");
            add("message.iaf_legends.altar.queen_near", "Die Dread Queen ist bereits in der Nähe");
            add("message.iaf_legends.blizzard.freezing", "Der Schneesturm lässt dich erfrieren - suche Schutz, ein Feuer oder warme Kleidung");
            add(LegendsEffects.FROSTBITE.get(), "Erfrierung");
            add(LegendsEntities.ICE_SHARD.get(), "Eissplitter");
            add(LegendsEntities.GLACIAL_ORB.get(), "Gletscherkugel");
            add(LegendsItems.ICE_SHARD.get(), "Eissplitter");
            add(LegendsBlocks.FROST_PILLAR.get(), "Frostsäule");
            add("tooltip.iaf_legends.queen_staff.0", "Kurz Rechtsklick: schneller Eissplitter");
            add("tooltip.iaf_legends.queen_staff.1", "Rechtsklick halten: Gletscherkugel aufladen");
            add("tooltip.iaf_legends.queen_staff.2", "Nach unten schauen, Rechtsklick auf deinen Block halten: Eisturm");
            add("tooltip.iaf_legends.queen_staff.3", "Schläge vertiefen die Erfrierung");
            add("tooltip.iaf_legends.queen_staff.stamina", "Ausdauer: %s%% (10 Splitter, 1 volle Kugel oder 30 Blöcke Turm)");
            advancement(this::add, "root", "Ice and Fire: Legends", "Finde eine Dread-Portalscherbe in einem Mausoleum");
            advancement(this::add, "awaken_portal", "Neun Scherben", "Setze eine Scherbe in einen Dread-Portal-Schlussstein");
            advancement(this::add, "enter_dreadlands", "Ewige Nacht", "Betritt durch ein Dread-Portal die Dreadlands");
            advancement(this::add, "open_vault", "Totengräber", "Öffne ein Gruftgewölbe mit einem Gravemaster's Key");
            advancement(this::add, "find_citadel", "Der gefrorene Thron", "Betritt die Dread-Zitadelle");
            advancement(this::add, "defeat_queen", "Lang lebe die Königin?", "Besiege Cryona, die Dread Queen");
            advancement(this::add, "dreadsteel", "Kälter als Stahl", "Schmiede Dreadstahl mit dem Blut von Black Frost");
            add(LegendsEntities.WEREWOLF.get(), "Werwolf");
            add(LegendsItems.WEREWOLF_SPAWN_EGG.get(), "Werwolf-Spawn-Ei");
            add(LegendsItems.WEREWOLF_PELT.get(), "Werwolffell");
            add(LegendsItems.WEREWOLF_FANG.get(), "Werwolf-Reißzahn");
            add(LegendsItems.WOLF_AMULET.get(), "Wolfsamulett");
            add(LegendsItems.WOLF_AMULET.get().getDescriptionId() + ".desc", "Bei dir getragen behältst du als Werwolf deinen Verstand. Taste: Gestalt wechseln");
            add(LegendsItems.MOONHIDE_HELMET.get(), "Mondfell-Kappe");
            add(LegendsItems.MOONHIDE_CHESTPLATE.get(), "Mondfell-Wams");
            add(LegendsItems.MOONHIDE_LEGGINGS.get(), "Mondfell-Hose");
            add(LegendsItems.MOONHIDE_BOOTS.get(), "Mondfell-Stiefel");
            for (var item : new net.minecraft.world.item.Item[]{LegendsItems.MOONHIDE_HELMET.get(), LegendsItems.MOONHIDE_CHESTPLATE.get(),
                    LegendsItems.MOONHIDE_LEGGINGS.get(), LegendsItems.MOONHIDE_BOOTS.get()}) {
                add(item.getDescriptionId() + ".desc", "Volles Set: höher springen, beim Schleichen ungesehen");
            }
            add(LegendsBlocks.WOLFSBANE.get(), "Wolfsbann");
            add(LegendsEffects.WOLFSBANE.get(), "Wolfsbann-Schutz");
            potion(this::add, "wolfsbane", "Wolfsbann-Trank", "Wolfsbann-Wurftrank", "Wolfsbann-Verweiltrank", "Wolfsbann-Pfeil");
            add("key.iaf_legends.transform", "Gestalt wechseln (Wolfsamulett)");
            add("key.categories.iaf_legends", "Ice and Fire: Legends");
            add("message.iaf_legends.lycan.bitten", "Der Biss brennt. Etwas in deinem Blut antwortet dem Mond ...");
            add("message.iaf_legends.lycan.transform", "Der Mond ergreift dich! Du bist nicht mehr du selbst ...");
            add("message.iaf_legends.lycan.transform_aware", "Der Mond ruft - doch das Amulett bewahrt deinen Verstand");
            add("message.iaf_legends.lycan.dawn", "Morgendämmerung. Der Wolf zieht sich zurück");
            add("message.iaf_legends.lycan.cured", "Das Silber schneidet den Fluch aus deinem Blut. Du bist frei.");
            advancement(this::add, "lycan.root", "Zeichen der Bestie", "Erbeute den Reißzahn oder das Fell eines Werwolfs");
            advancement(this::add, "lycan.wolfsbane", "Bleiche Blume", "Pflücke Wolfsbann in einem dunklen Wald");
            advancement(this::add, "lycan.bitten", "Mondsüchtig", "Lass dich von einem Werwolf anstecken");
            advancement(this::add, "lycan.howl", "Den Mond anheulen", "Verwandle dich zum ersten Mal in einen Werwolf");
            advancement(this::add, "lycan.wolf_amulet", "Herr der Bestie", "Erhalte ein Wolfsamulett");
            advancement(this::add, "lycan.cured", "Silberstreif", "Werde durch den Tod von einer Silberwaffe vom Fluch geheilt");

        }
    }

    static final class ItemModels extends ItemModelProvider {
        ItemModels(PackOutput out, ExistingFileHelper files) {
            super(out, IafLegends.MOD_ID, files);
        }

        @Override
        protected void registerModels() {
            basicItem(LegendsItems.DREAD_PORTAL_SHARD.get());
            basicItem(LegendsItems.UNICORN_HORN.get());
            basicItem(LegendsItems.UNICORN_BANNER_PATTERN.get());
            spawnEggItem(LegendsItems.UNICORN_SPAWN_EGG.get());
            withExistingParent("dread_portal_keystone", modLoc("block/dread_portal_keystone_0"));
            withExistingParent("dread_altar", modLoc("block/dread_altar"));
            for (var item : new net.minecraft.world.item.Item[]{LegendsItems.DREAD_QUEEN_CROWN.get(), LegendsItems.DREAD_QUEEN_HEART.get(),
                    LegendsItems.BLACK_FROST_SCALES.get(), LegendsItems.BLACK_FROST_BLOOD.get(), LegendsItems.FROSTBONE_HELMET.get(),
                    LegendsItems.FROSTBONE_CHESTPLATE.get(), LegendsItems.FROSTBONE_LEGGINGS.get(), LegendsItems.FROSTBONE_BOOTS.get(),
                    LegendsItems.DREADSTEEL_INGOT.get(), LegendsItems.EYE_OF_THE_DREAD.get()}) {
                basicItem(item);
            }
            handheldItem(LegendsItems.DREADSTEEL_SWORD.get());
            basicItem(LegendsItems.ICE_SHARD.get());
            for (var item : new net.minecraft.world.item.Item[]{LegendsItems.WEREWOLF_PELT.get(), LegendsItems.WEREWOLF_FANG.get(),
                    LegendsItems.WOLF_AMULET.get(), LegendsItems.MOONHIDE_HELMET.get(), LegendsItems.MOONHIDE_CHESTPLATE.get(),
                    LegendsItems.MOONHIDE_LEGGINGS.get(), LegendsItems.MOONHIDE_BOOTS.get()}) {
                basicItem(item);
            }
            withExistingParent("wolfsbane", mcLoc("item/generated")).texture("layer0", modLoc("block/wolfsbane"));
            for (var item : new net.minecraft.world.item.Item[]{LegendsItems.KRAKEN_BEAK.get(), LegendsItems.KRAKEN_TENTACLE.get(),
                    LegendsItems.ABYSSAL_INK.get(), LegendsItems.ABYSSAL_LURE.get(), LegendsItems.KRAKEN_GRASP.get(),
                    LegendsItems.KRAKEN_BANNER_PATTERN.get()}) {
                basicItem(item);
            }
            spawnEggItem(LegendsItems.KRAKEN_SPAWN_EGG.get());
            basicItem(LegendsItems.PRIMORDIAL_EMBER.get());
            basicItem(LegendsItems.PRIMORDIAL_RING.get());
            basicItem(LegendsItems.IFRIT_ASH.get());
            spawnEggItem(LegendsItems.IFRIT_SPAWN_EGG.get());
            basicItem(LegendsItems.CLOCKWORK_GEAR.get());
            basicItem(LegendsItems.AUTOMATON_CORE.get());
            basicItem(LegendsItems.CONTROL_ROD.get());
            spawnEggItem(LegendsItems.BARB_WHEEL_SPAWN_EGG.get());
            spawnEggItem(LegendsItems.BLADESEEKER_SPAWN_EGG.get());
            spawnEggItem(LegendsItems.AUTOMATON_CREATOR_SPAWN_EGG.get());
            withExistingParent("ifrit_altar", modLoc("block/ifrit_altar"));
            for (var item : new net.minecraft.world.item.Item[]{LegendsItems.VAMPIRE_FANG.get(), LegendsItems.VIAL_OF_BLOOD.get(),
                    LegendsItems.VAMPIRE_CLOAK.get(), LegendsItems.VAMPIRE_BANNER_PATTERN.get()}) {
                basicItem(item);
            }
            handheldItem(LegendsItems.SANGUINE_BLADE.get());
            basicItem(LegendsItems.END_OF_ETERNITY.get());
            withExistingParent("aeon_egg", modLoc("block/aeon_egg"));
            basicItem(LegendsItems.GOBLIN_BOMB.get());
            basicItem(LegendsItems.CHIEF_TOTEM.get());
            basicItem(LegendsItems.KING_CROWN.get());
            basicItem(LegendsItems.GOBLIN_BANNER_PATTERN.get());
            handheldItem(LegendsItems.GOBLIN_DAGGER.get());
            spawnEggItem(LegendsItems.FOREST_GOBLIN_SPAWN_EGG.get());
            spawnEggItem(LegendsItems.CAVE_GOBLIN_SPAWN_EGG.get());
            spawnEggItem(LegendsItems.GOBLIN_CHIEF_SPAWN_EGG.get());
            spawnEggItem(LegendsItems.GOBLIN_KING_SPAWN_EGG.get());
            withExistingParent("garlic", mcLoc("item/generated")).texture("layer0", modLoc("block/garlic"));
            spawnEggItem(LegendsItems.CAVE_VAMPIRE_SPAWN_EGG.get());
            spawnEggItem(LegendsItems.CASTLE_VAMPIRE_SPAWN_EGG.get());
            spawnEggItem(LegendsItems.VAMPIRE_LORD_SPAWN_EGG.get());
            spawnEggItem(LegendsItems.WEREWOLF_SPAWN_EGG.get());
            spawnEggItem(LegendsItems.DREAD_QUEEN_SPAWN_EGG.get());
            spawnEggItem(LegendsItems.BLACK_FROST_SPAWN_EGG.get());
        }
    }

    private LegendsDataGen() {
    }
}
