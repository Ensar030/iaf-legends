"""One-off patch: registers the goblin entities, items, armour and banner pattern. Kept for reference."""
import sys


def edit(p, pairs):
    s = open(p, encoding="utf-8").read()
    for old, new in pairs:
        assert s.count(old) == 1, (p, old)
        s = s.replace(old, new)
    open(p, "w", encoding="utf-8").write(s)


b = "src/main/java/dev/ohnelags/iaflegends/"
edit(b + "registry/LegendsArmor.java", [("    /** The Sanguine Blade", """    /** The crown of the Goblin King: a gold-trimmed helm. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> GOBLIN_CROWN = MATERIALS.register("goblin_crown", () -> new ArmorMaterial(
            Util.make(new EnumMap<>(ArmorItem.Type.class), m -> {
                m.put(ArmorItem.Type.HELMET, 3);
                m.put(ArmorItem.Type.CHESTPLATE, 0);
                m.put(ArmorItem.Type.LEGGINGS, 0);
                m.put(ArmorItem.Type.BOOTS, 0);
                m.put(ArmorItem.Type.BODY, 0);
            }),
            25, SoundEvents.ARMOR_EQUIP_GOLD, () -> Ingredient.of(net.minecraft.world.item.Items.GOLD_INGOT),
            List.of(new ArmorMaterial.Layer(IafLegends.id("goblin_crown"))), 0.0F, 0.0F));

    /** A goblin dagger: poor iron, good poison. */
    public static final Tier GOBLIN = new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL, 200, 6.0F, 1.0F, 10,
            () -> Ingredient.of(net.minecraft.world.item.Items.IRON_NUGGET));

    /** The Sanguine Blade""")])
edit(b + "registry/LegendsBannerPatterns.java", [("    private LegendsBannerPatterns() {", """    public static final ResourceKey<BannerPattern> GOBLIN = ResourceKey.create(Registries.BANNER_PATTERN, IafLegends.id("goblin"));
    public static final TagKey<BannerPattern> GOBLIN_PATTERN_ITEM = TagKey.create(Registries.BANNER_PATTERN, IafLegends.id("pattern_item/goblin"));

    private LegendsBannerPatterns() {""")])
edit(b + "registry/LegendsItems.java", [("    // --- Vampire ---", """    // --- Goblins ---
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

    // --- Vampire ---"""),
    ("import dev.ohnelags.iaflegends.kraken.item.AbyssalLureItem;",
     "import dev.ohnelags.iaflegends.goblin.item.GoblinBombItem;\nimport dev.ohnelags.iaflegends.goblin.item.GoblinDaggerItem;\nimport dev.ohnelags.iaflegends.kraken.item.AbyssalLureItem;")])
edit(b + "registry/LegendsEntities.java", [
    ("import dev.ohnelags.iaflegends.kraken.entity.Kraken;",
     "import dev.ohnelags.iaflegends.goblin.entity.Goblin;\nimport dev.ohnelags.iaflegends.goblin.entity.GoblinBomb;\nimport dev.ohnelags.iaflegends.goblin.entity.GoblinLeader;\nimport dev.ohnelags.iaflegends.kraken.entity.Kraken;"),
    ("    /** A bat-winged blood drinker", """    public static final DeferredHolder<EntityType<?>, EntityType<Goblin>> FOREST_GOBLIN = REGISTRY.register("forest_goblin",
            () -> EntityType.Builder.<Goblin>of((type, level) -> new Goblin(type, level, false), MobCategory.MONSTER)
                    .sized(0.5F, 1.3F).eyeHeight(1.1F).clientTrackingRange(8).build(IafLegends.id("forest_goblin").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<Goblin>> CAVE_GOBLIN = REGISTRY.register("cave_goblin",
            () -> EntityType.Builder.<Goblin>of((type, level) -> new Goblin(type, level, true), MobCategory.MONSTER)
                    .sized(0.5F, 1.3F).eyeHeight(1.1F).clientTrackingRange(8).build(IafLegends.id("cave_goblin").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<GoblinLeader>> GOBLIN_CHIEF = REGISTRY.register("goblin_chief",
            () -> EntityType.Builder.<GoblinLeader>of((type, level) -> new GoblinLeader(type, level, false), MobCategory.MONSTER)
                    .sized(0.7F, 1.8F).eyeHeight(1.55F).clientTrackingRange(10).build(IafLegends.id("goblin_chief").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<GoblinLeader>> GOBLIN_KING = REGISTRY.register("goblin_king",
            () -> EntityType.Builder.<GoblinLeader>of((type, level) -> new GoblinLeader(type, level, true), MobCategory.MONSTER)
                    .sized(0.7F, 1.8F).eyeHeight(1.55F).clientTrackingRange(10).build(IafLegends.id("goblin_king").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<GoblinBomb>> GOBLIN_BOMB = REGISTRY.register("goblin_bomb",
            () -> EntityType.Builder.<GoblinBomb>of(GoblinBomb::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(8).updateInterval(10).build(IafLegends.id("goblin_bomb").toString()));

    /** A bat-winged blood drinker"""),
    ("        event.register(CAVE_VAMPIRE.get(),", """        for (var type : java.util.List.of(FOREST_GOBLIN, CAVE_GOBLIN, GOBLIN_CHIEF, GOBLIN_KING)) {
            @SuppressWarnings("unchecked")
            EntityType<Goblin> goblinType = (EntityType<Goblin>) (EntityType<?>) type.get();
            event.register(goblinType, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Goblin::checkSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
        event.register(CAVE_VAMPIRE.get(),"""),
    ("        event.put(KRAKEN.get(), Kraken.createAttributes().build());", """        event.put(KRAKEN.get(), Kraken.createAttributes().build());
        event.put(FOREST_GOBLIN.get(), Goblin.createAttributes().build());
        event.put(CAVE_GOBLIN.get(), Goblin.createAttributes().build());
        event.put(GOBLIN_CHIEF.get(), GoblinLeader.createLeaderAttributes().build());
        event.put(GOBLIN_KING.get(), GoblinLeader.createLeaderAttributes().build());""")])
edit(b + "registry/LegendsCreativeTab.java", [("                output.accept(LegendsItems.VAMPIRE_FANG.get());", """                output.accept(LegendsItems.GOBLIN_DAGGER.get());
                output.accept(LegendsItems.GOBLIN_BOMB.get());
                output.accept(LegendsItems.CHIEF_TOTEM.get());
                output.accept(LegendsItems.KING_CROWN.get());
                output.accept(LegendsItems.GOBLIN_BANNER_PATTERN.get());
                output.accept(LegendsItems.FOREST_GOBLIN_SPAWN_EGG.get());
                output.accept(LegendsItems.CAVE_GOBLIN_SPAWN_EGG.get());
                output.accept(LegendsItems.GOBLIN_CHIEF_SPAWN_EGG.get());
                output.accept(LegendsItems.GOBLIN_KING_SPAWN_EGG.get());
                output.accept(LegendsItems.VAMPIRE_FANG.get());""")])
