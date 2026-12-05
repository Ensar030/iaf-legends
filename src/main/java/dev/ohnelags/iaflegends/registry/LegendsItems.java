package dev.ohnelags.iaflegends.registry;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.aeon.item.EndOfEternityItem;
import dev.ohnelags.iaflegends.common.DescribedArmorItem;
import dev.ohnelags.iaflegends.common.DescribedItem;
import dev.ohnelags.iaflegends.dread.item.DreadsteelSwordItem;
import dev.ohnelags.iaflegends.dread.item.EyeOfTheDreadItem;
import dev.ohnelags.iaflegends.vampire.item.SanguineBladeItem;
import dev.ohnelags.iaflegends.vampire.item.VialOfBloodItem;
import dev.ohnelags.iaflegends.goblin.item.GoblinBombItem;
import dev.ohnelags.iaflegends.goblin.item.GoblinDaggerItem;
import dev.ohnelags.iaflegends.kraken.item.AbyssalLureItem;
import dev.ohnelags.iaflegends.kraken.item.KrakenGraspItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.BannerPatternItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class LegendsItems {
    public static final DeferredRegister.Items REGISTRY = DeferredRegister.createItems(IafLegends.MOD_ID);

    /** Found only in mausoleum chests (at most 2 per mausoleum); 9 of them activate a Dread Portal. */
    public static final DeferredItem<Item> DREAD_PORTAL_SHARD = REGISTRY.register("dread_portal_shard",
            () -> new DescribedItem(new Item.Properties().rarity(Rarity.RARE).fireResistant()));
    public static final DeferredItem<BlockItem> DREAD_PORTAL_KEYSTONE = REGISTRY.registerSimpleBlockItem(LegendsBlocks.DREAD_PORTAL_KEYSTONE,
            new Item.Properties().rarity(Rarity.EPIC));

    // --- Aeon ---
    /** The loot of the Aeon Dragon: turns time and weather, and rewinds death. */
    public static final DeferredItem<Item> END_OF_ETERNITY = REGISTRY.register("end_of_eternity",
            () -> new EndOfEternityItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final DeferredItem<BlockItem> AEON_EGG = REGISTRY.registerSimpleBlockItem(LegendsBlocks.AEON_EGG,
            new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));

    // --- Ifrit ---
    public static final DeferredItem<BlockItem> IFRIT_ALTAR = REGISTRY.registerSimpleBlockItem(LegendsBlocks.IFRIT_ALTAR,
            new Item.Properties().rarity(Rarity.EPIC).fireResistant());
    /** Lit on the altar of the sanctum, it calls the Ifrit. */
    public static final DeferredItem<Item> PRIMORDIAL_EMBER = REGISTRY.register("primordial_ember",
            () -> new DescribedItem(new Item.Properties().rarity(Rarity.RARE).fireResistant()));
    /** The loot of the Ifrit: fire immunity, swimming in lava and Pyrokinesis. */
    public static final DeferredItem<Item> PRIMORDIAL_RING = REGISTRY.register("primordial_ring",
            () -> new dev.ohnelags.iaflegends.ifrit.item.PrimordialRingItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    public static final DeferredItem<Item> IFRIT_ASH = REGISTRY.register("ifrit_ash",
            () -> new DescribedItem(new Item.Properties().rarity(Rarity.UNCOMMON).fireResistant()));
    public static final DeferredItem<DeferredSpawnEggItem> IFRIT_SPAWN_EGG = REGISTRY.register("ifrit_spawn_egg",
            () -> new DeferredSpawnEggItem(LegendsEntities.IFRIT, 0x2A1008, 0xFF6A10, new Item.Properties()));

    // --- Automatons ---
    public static final DeferredItem<Item> CLOCKWORK_GEAR = REGISTRY.register("clockwork_gear",
            () -> new DescribedItem(new Item.Properties()));
    /** The heart of the Creator's mech; the Control Rod is made from it. */
    public static final DeferredItem<Item> AUTOMATON_CORE = REGISTRY.register("automaton_core",
            () -> new DescribedItem(new Item.Properties().rarity(Rarity.RARE)));
    public static final DeferredItem<Item> CONTROL_ROD = REGISTRY.register("control_rod",
            () -> new dev.ohnelags.iaflegends.automaton.item.ControlRodItem(new Item.Properties().durability(8).rarity(Rarity.EPIC)));
    public static final DeferredItem<DeferredSpawnEggItem> BARB_WHEEL_SPAWN_EGG = REGISTRY.register("barb_wheel_spawn_egg",
            () -> new DeferredSpawnEggItem(LegendsEntities.BARB_WHEEL, 0x6A6E75, 0xB8683A, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> BLADESEEKER_SPAWN_EGG = REGISTRY.register("bladeseeker_spawn_egg",
            () -> new DeferredSpawnEggItem(LegendsEntities.BLADESEEKER, 0x3A3D42, 0x5ED0E0, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> AUTOMATON_CREATOR_SPAWN_EGG = REGISTRY.register("automaton_creator_spawn_egg",
            () -> new DeferredSpawnEggItem(LegendsEntities.AUTOMATON_CREATOR, 0x6A6E75, 0xC9A227, new Item.Properties()));

    // --- Goblins ---
    public static final DeferredItem<SwordItem> GOBLIN_DAGGER = REGISTRY.register("goblin_dagger",
            () -> new GoblinDaggerItem(LegendsArmor.GOBLIN, new Item.Properties()
                    .attributes(SwordItem.createAttributes(LegendsArmor.GOBLIN, 1, -1.8F))));
    public static final DeferredItem<Item> GOBLIN_BOMB = REGISTRY.register("goblin_bomb",
            () -> new GoblinBombItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> CHIEF_TOTEM = REGISTRY.register("chief_totem",
            () -> new DescribedItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<ArmorItem> KING_CROWN = REGISTRY.register("king_crown",
            () -> new DescribedArmorItem(LegendsArmor.GOBLIN_CROWN, ArmorItem.Type.HELMET,
                    new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(25)).rarity(Rarity.RARE)));
    public static final DeferredItem<BannerPatternItem> GOBLIN_BANNER_PATTERN = REGISTRY.register("goblin_banner_pattern",
            () -> new BannerPatternItem(LegendsBannerPatterns.GOBLIN_PATTERN_ITEM, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<DeferredSpawnEggItem> FOREST_GOBLIN_SPAWN_EGG = REGISTRY.register("forest_goblin_spawn_egg",
            () -> new DeferredSpawnEggItem(LegendsEntities.FOREST_GOBLIN, 0x6B8F3A, 0x3B2A1A, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> CAVE_GOBLIN_SPAWN_EGG = REGISTRY.register("cave_goblin_spawn_egg",
            () -> new DeferredSpawnEggItem(LegendsEntities.CAVE_GOBLIN, 0x6A7480, 0x2A2A33, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> GOBLIN_CHIEF_SPAWN_EGG = REGISTRY.register("goblin_chief_spawn_egg",
            () -> new DeferredSpawnEggItem(LegendsEntities.GOBLIN_CHIEF, 0x4F7A2A, 0xD8C46A, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> GOBLIN_KING_SPAWN_EGG = REGISTRY.register("goblin_king_spawn_egg",
            () -> new DeferredSpawnEggItem(LegendsEntities.GOBLIN_KING, 0x55606A, 0xD4AF37, new Item.Properties()));

    // --- Vampire ---
    public static final DeferredItem<Item> VAMPIRE_FANG = REGISTRY.registerSimpleItem("vampire_fang", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> VIAL_OF_BLOOD = REGISTRY.register("vial_of_blood",
            () -> new VialOfBloodItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<BlockItem> GARLIC = REGISTRY.registerSimpleBlockItem(LegendsBlocks.GARLIC, new Item.Properties());
    public static final DeferredItem<ArmorItem> VAMPIRE_CLOAK = REGISTRY.register("vampire_cloak",
            () -> new DescribedArmorItem(LegendsArmor.VAMPIRE, ArmorItem.Type.CHESTPLATE,
                    new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(30)).rarity(Rarity.EPIC)));
    public static final DeferredItem<SwordItem> SANGUINE_BLADE = REGISTRY.register("sanguine_blade",
            () -> new SanguineBladeItem(LegendsArmor.SANGUINE, new Item.Properties().rarity(Rarity.EPIC)
                    .attributes(SwordItem.createAttributes(LegendsArmor.SANGUINE, 3, -2.4F))));
    public static final DeferredItem<BannerPatternItem> VAMPIRE_BANNER_PATTERN = REGISTRY.register("vampire_banner_pattern",
            () -> new BannerPatternItem(LegendsBannerPatterns.VAMPIRE_PATTERN_ITEM, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<DeferredSpawnEggItem> CAVE_VAMPIRE_SPAWN_EGG = REGISTRY.register("cave_vampire_spawn_egg",
            () -> new DeferredSpawnEggItem(LegendsEntities.CAVE_VAMPIRE, 0x3B2A4A, 0xB02040, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> CASTLE_VAMPIRE_SPAWN_EGG = REGISTRY.register("castle_vampire_spawn_egg",
            () -> new DeferredSpawnEggItem(LegendsEntities.CASTLE_VAMPIRE, 0x1A1420, 0xC02030, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> VAMPIRE_LORD_SPAWN_EGG = REGISTRY.register("vampire_lord_spawn_egg",
            () -> new DeferredSpawnEggItem(LegendsEntities.VAMPIRE_LORD, 0x2A0E16, 0xD4AF37, new Item.Properties()));

    // --- Unicorn ---
    /** Dropped by adult unicorns; brews into the Potion of Purity and crafts the Unicorn banner pattern. */
    public static final DeferredItem<Item> UNICORN_HORN = REGISTRY.registerSimpleItem("unicorn_horn",
            new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<BannerPatternItem> UNICORN_BANNER_PATTERN = REGISTRY.register("unicorn_banner_pattern",
            () -> new BannerPatternItem(LegendsBannerPatterns.UNICORN_PATTERN_ITEM, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<DeferredSpawnEggItem> UNICORN_SPAWN_EGG = REGISTRY.register("unicorn_spawn_egg",
            () -> new DeferredSpawnEggItem(LegendsEntities.UNICORN, 0xF6F4FA, 0xF29AC8, new Item.Properties()));

    // --- Dread ---
    public static final DeferredItem<DeferredSpawnEggItem> DREAD_QUEEN_SPAWN_EGG = REGISTRY.register("dread_queen_spawn_egg",
            () -> new DeferredSpawnEggItem(LegendsEntities.DREAD_QUEEN, 0x1B2A3F, 0x8FD3FF, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> BLACK_FROST_SPAWN_EGG = REGISTRY.register("black_frost_spawn_egg",
            () -> new DeferredSpawnEggItem(LegendsEntities.BLACK_FROST, 0x0E1620, 0x5FA8D3, new Item.Properties()));

    // queen drops
    public static final DeferredItem<ArmorItem> DREAD_QUEEN_CROWN = REGISTRY.register("dread_queen_crown",
            () -> new DescribedArmorItem(LegendsArmor.DREAD_CROWN, ArmorItem.Type.HELMET,
                    new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(40)).rarity(Rarity.EPIC).fireResistant()));
    public static final DeferredItem<Item> DREAD_QUEEN_HEART = REGISTRY.register("dread_queen_heart",
            () -> new DescribedItem(new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    // Black Frost drops
    public static final DeferredItem<Item> BLACK_FROST_SCALES = REGISTRY.registerSimpleItem("black_frost_scales",
            new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> BLACK_FROST_BLOOD = REGISTRY.register("black_frost_blood",
            () -> new DescribedItem(new Item.Properties().rarity(Rarity.RARE)));
    public static final DeferredItem<ArmorItem> FROSTBONE_HELMET = frostbone("frostbone_helmet", ArmorItem.Type.HELMET);
    public static final DeferredItem<ArmorItem> FROSTBONE_CHESTPLATE = frostbone("frostbone_chestplate", ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<ArmorItem> FROSTBONE_LEGGINGS = frostbone("frostbone_leggings", ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<ArmorItem> FROSTBONE_BOOTS = frostbone("frostbone_boots", ArmorItem.Type.BOOTS);
    public static final DeferredItem<Item> DREADSTEEL_INGOT = REGISTRY.registerSimpleItem("dreadsteel_ingot",
            new Item.Properties().rarity(Rarity.RARE).fireResistant());
    public static final DeferredItem<SwordItem> DREADSTEEL_SWORD = REGISTRY.register("dreadsteel_sword",
            () -> new DreadsteelSwordItem(LegendsArmor.DREADSTEEL, new Item.Properties().rarity(Rarity.EPIC).fireResistant()
                    .attributes(SwordItem.createAttributes(LegendsArmor.DREADSTEEL, 3, -2.4F))));

    // --- Werewolf ---
    // Kraken
    public static final DeferredItem<Item> KRAKEN_BEAK = REGISTRY.registerSimpleItem("kraken_beak", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> KRAKEN_TENTACLE = REGISTRY.registerSimpleItem("kraken_tentacle", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> ABYSSAL_INK = REGISTRY.registerSimpleItem("abyssal_ink", new Item.Properties().rarity(Rarity.UNCOMMON));
    /** Wakes every sleeping Kraken in range. Craftable from sea loot alone, so the first Kraken never needs another. */
    public static final DeferredItem<Item> ABYSSAL_LURE = REGISTRY.register("abyssal_lure",
            () -> new AbyssalLureItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    /** The legendary drop of the Kraken: a living tentacle that drags its prey to the wielder. */
    public static final DeferredItem<Item> KRAKEN_GRASP = REGISTRY.register("kraken_grasp",
            () -> new KrakenGraspItem(new Item.Properties().stacksTo(1).durability(400).rarity(Rarity.EPIC)));
    public static final DeferredItem<BannerPatternItem> KRAKEN_BANNER_PATTERN = REGISTRY.register("kraken_banner_pattern",
            () -> new BannerPatternItem(LegendsBannerPatterns.KRAKEN_PATTERN_ITEM, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<DeferredSpawnEggItem> KRAKEN_SPAWN_EGG = REGISTRY.register("kraken_spawn_egg",
            () -> new DeferredSpawnEggItem(LegendsEntities.KRAKEN, 0x1E2A4A, 0x7A2E5E, new Item.Properties()));

    public static final DeferredItem<Item> WEREWOLF_PELT = REGISTRY.registerSimpleItem("werewolf_pelt", new Item.Properties());
    public static final DeferredItem<Item> WEREWOLF_FANG = REGISTRY.registerSimpleItem("werewolf_fang", new Item.Properties().rarity(Rarity.UNCOMMON));
    /** Carried anywhere in the inventory: an infected player keeps their mind as a werewolf and can change form with a key. */
    public static final DeferredItem<Item> WOLF_AMULET = REGISTRY.register("wolf_amulet",
            () -> new DescribedItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    public static final DeferredItem<ArmorItem> MOONHIDE_HELMET = moonhide("moonhide_helmet", ArmorItem.Type.HELMET);
    public static final DeferredItem<ArmorItem> MOONHIDE_CHESTPLATE = moonhide("moonhide_chestplate", ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<ArmorItem> MOONHIDE_LEGGINGS = moonhide("moonhide_leggings", ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<ArmorItem> MOONHIDE_BOOTS = moonhide("moonhide_boots", ArmorItem.Type.BOOTS);
    public static final DeferredItem<BlockItem> WOLFSBANE = REGISTRY.registerSimpleBlockItem(LegendsBlocks.WOLFSBANE, new Item.Properties());
    public static final DeferredItem<DeferredSpawnEggItem> WEREWOLF_SPAWN_EGG = REGISTRY.register("werewolf_spawn_egg",
            () -> new DeferredSpawnEggItem(LegendsEntities.WEREWOLF, 0x4A4F5C, 0xE8B83A, new Item.Properties()));

    private static DeferredItem<ArmorItem> moonhide(String name, ArmorItem.Type type) {
        return REGISTRY.register(name, () -> new DescribedArmorItem(LegendsArmor.MOONHIDE, type,
                new Item.Properties().durability(type.getDurability(24)).rarity(Rarity.UNCOMMON)));
    }

    /** Ammunition look of the staff's ice shards (not obtainable). */
    public static final DeferredItem<Item> ICE_SHARD = REGISTRY.registerSimpleItem("ice_shard", new Item.Properties());

    // finding the queen
    public static final DeferredItem<Item> EYE_OF_THE_DREAD = REGISTRY.register("eye_of_the_dread",
            () -> new EyeOfTheDreadItem(new Item.Properties().rarity(Rarity.RARE)));
    public static final DeferredItem<BlockItem> DREAD_ALTAR = REGISTRY.registerSimpleBlockItem(LegendsBlocks.DREAD_ALTAR,
            new Item.Properties().rarity(Rarity.EPIC));

    private static DeferredItem<ArmorItem> frostbone(String name, ArmorItem.Type type) {
        return REGISTRY.register(name, () -> new DescribedArmorItem(LegendsArmor.FROSTBONE, type,
                new Item.Properties().durability(type.getDurability(38)).rarity(Rarity.RARE)));
    }

    private LegendsItems() {
    }
}
