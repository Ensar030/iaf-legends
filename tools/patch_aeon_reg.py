"""One-off patch: registers the Aeon Dragon entity."""


def edit(p, pairs):
    s = open(p, encoding="utf-8").read()
    for old, new in pairs:
        assert s.count(old) == 1, (p, old)
        s = s.replace(old, new)
    open(p, "w", encoding="utf-8").write(s)


b = "src/main/java/dev/ohnelags/iaflegends/"
edit(b + "registry/LegendsEntities.java", [
    ("import dev.ohnelags.iaflegends.goblin.entity.Goblin;",
     "import dev.ohnelags.iaflegends.aeon.entity.AeonDragon;\nimport dev.ohnelags.iaflegends.goblin.entity.Goblin;"),
    ("    /** A bat-winged blood drinker", """    /** The body and attacks of the End boss. Health, boss bar and death belong to a vanilla Ender Dragon bound to it. */
    public static final DeferredHolder<EntityType<?>, EntityType<AeonDragon>> AEON_DRAGON = REGISTRY.register("aeon_dragon",
            () -> EntityType.Builder.of(AeonDragon::new, MobCategory.MONSTER)
                    .sized(18.0F, 18.0F).clientTrackingRange(32).updateInterval(2).fireImmune()
                    .build(IafLegends.id("aeon_dragon").toString()));

    /** A bat-winged blood drinker"""),
    ("        event.put(KRAKEN.get(), Kraken.createAttributes().build());",
     "        event.put(KRAKEN.get(), Kraken.createAttributes().build());\n        event.put(AEON_DRAGON.get(), AeonDragon.createAttributes().build());"),
])
