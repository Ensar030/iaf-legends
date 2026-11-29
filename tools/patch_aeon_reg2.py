"""One-off patch: registers the Aeon egg block, its block entity and the tamed Aeon dragon."""


def edit(p, pairs):
    s = open(p, encoding="utf-8").read()
    for old, new in pairs:
        assert s.count(old) == 1, (p, old)
        s = s.replace(old, new)
    open(p, "w", encoding="utf-8").write(s)


b = "src/main/java/dev/ohnelags/iaflegends/"
edit(b + "registry/LegendsBlocks.java", [
    ("    /** Garlic, grown wild", """    /** The egg of the Aeon Dragon. Hatches when lightning strikes close by. */
    public static final DeferredBlock<AeonEggBlock> AEON_EGG = REGISTRY.register("aeon_egg",
            () -> new AeonEggBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(3.0F, 9.0F)
                    .sound(SoundType.AMETHYST)
                    .lightLevel(state -> 4)
                    .noOcclusion()));

    /** Garlic, grown wild"""),
    ("import dev.ohnelags.iaflegends.IafLegends;", "import dev.ohnelags.iaflegends.IafLegends;\nimport dev.ohnelags.iaflegends.aeon.block.AeonEggBlock;"),
])
edit(b + "registry/LegendsBlockEntities.java", [
    ("    private LegendsBlockEntities() {", """    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AeonEggBlock.Entity>> AEON_EGG =
            REGISTRY.register("aeon_egg", () -> BlockEntityType.Builder.of(AeonEggBlock.Entity::new, LegendsBlocks.AEON_EGG.get()).build(null));

    private LegendsBlockEntities() {"""),
    ("import dev.ohnelags.iaflegends.IafLegends;", "import dev.ohnelags.iaflegends.IafLegends;\nimport dev.ohnelags.iaflegends.aeon.block.AeonEggBlock;"),
])
edit(b + "registry/LegendsItems.java", [
    ("    // --- Goblins ---", """    public static final DeferredItem<BlockItem> AEON_EGG = REGISTRY.registerSimpleBlockItem(LegendsBlocks.AEON_EGG,
            new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));

    // --- Goblins ---"""),
])
edit(b + "registry/LegendsEntities.java", [
    ("import dev.ohnelags.iaflegends.aeon.entity.AeonDragon;", "import dev.ohnelags.iaflegends.aeon.entity.AeonDragon;\nimport dev.ohnelags.iaflegends.aeon.entity.AeonTamed;"),
    ("    /** A bat-winged blood drinker", """    /** The dragon that hatches from the Aeon Egg. An Ice and Fire dragon that grows on to stage 6. */
    public static final DeferredHolder<EntityType<?>, EntityType<AeonTamed>> AEON_TAMED = REGISTRY.register("aeon_dragon_tamed",
            () -> EntityType.Builder.of(AeonTamed::new, MobCategory.CREATURE)
                    .sized(0.78F, 1.2F).clientTrackingRange(16).fireImmune()
                    .build(IafLegends.id("aeon_dragon_tamed").toString()));

    /** A bat-winged blood drinker"""),
    ("        event.put(AEON_DRAGON.get(), AeonDragon.createAttributes().build());", """        event.put(AEON_DRAGON.get(), AeonDragon.createAttributes().build());
        event.put(AEON_TAMED.get(), IceDragonEntity.bakeAttributes().build());"""),
    ("        event.add(BLACK_FROST.get(), IafAttributes.DRAGON_FORGE_SPEED, 0.025);", """        event.add(BLACK_FROST.get(), IafAttributes.DRAGON_FORGE_SPEED, 0.025);
        event.add(AEON_TAMED.get(), IafAttributes.DRAGON_FORGE_SPEED, 0.025);"""),
])
