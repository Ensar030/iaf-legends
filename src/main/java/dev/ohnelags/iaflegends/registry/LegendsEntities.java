package dev.ohnelags.iaflegends.registry;

import com.iafenvoy.iceandfire.entity.DreadQueenEntity;
import com.iafenvoy.iceandfire.entity.IceDragonEntity;
import com.iafenvoy.iceandfire.registry.IafAttributes;
import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.automaton.entity.Automaton;
import dev.ohnelags.iaflegends.automaton.entity.AutomatonCreator;
import dev.ohnelags.iaflegends.dread.entity.BlackFrost;
import dev.ohnelags.iaflegends.dread.entity.DreadQueen;
import dev.ohnelags.iaflegends.dread.entity.FrostOrb;
import dev.ohnelags.iaflegends.dread.entity.GlacialOrb;
import dev.ohnelags.iaflegends.dread.entity.IceShard;
import dev.ohnelags.iaflegends.aeon.entity.AeonDragon;
import dev.ohnelags.iaflegends.aeon.entity.AeonTamed;
import dev.ohnelags.iaflegends.goblin.entity.Goblin;
import dev.ohnelags.iaflegends.goblin.entity.GoblinBomb;
import dev.ohnelags.iaflegends.goblin.entity.GoblinLeader;
import dev.ohnelags.iaflegends.ifrit.entity.Ifrit;
import dev.ohnelags.iaflegends.kraken.entity.Kraken;
import dev.ohnelags.iaflegends.vampire.entity.CastleVampire;
import dev.ohnelags.iaflegends.vampire.entity.CaveVampire;
import dev.ohnelags.iaflegends.vampire.entity.VampireLord;
import dev.ohnelags.iaflegends.unicorn.entity.Unicorn;
import dev.ohnelags.iaflegends.werewolf.entity.Werewolf;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class LegendsEntities {
    public static final DeferredRegister<EntityType<?>> REGISTRY = DeferredRegister.create(Registries.ENTITY_TYPE, IafLegends.MOD_ID);

    /** Cryona, the Dread Queen. Built on the DreadQueenEntity that Ice and Fire CE ships but never registers. */
    public static final DeferredHolder<EntityType<?>, EntityType<DreadQueen>> DREAD_QUEEN = REGISTRY.register("dread_queen",
            () -> EntityType.Builder.of(DreadQueen::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).clientTrackingRange(16).fireImmune()
                    .build(IafLegends.id("dread_queen").toString()));

    /** Black Frost, the undead ice dragon of the Dread Queen. Same base size as the Ice and Fire ice dragon. */
    public static final DeferredHolder<EntityType<?>, EntityType<BlackFrost>> BLACK_FROST = REGISTRY.register("black_frost",
            () -> EntityType.Builder.of(BlackFrost::new, MobCategory.MONSTER)
                    .sized(0.78F, 1.2F).clientTrackingRange(16)
                    .build(IafLegends.id("black_frost").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<FrostOrb>> FROST_ORB = REGISTRY.register("frost_orb",
            () -> EntityType.Builder.<FrostOrb>of(FrostOrb::new, MobCategory.MISC)
                    .sized(0.6F, 0.6F).clientTrackingRange(8).updateInterval(2)
                    .build(IafLegends.id("frost_orb").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<IceShard>> ICE_SHARD = REGISTRY.register("ice_shard",
            () -> EntityType.Builder.<IceShard>of(IceShard::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(8).updateInterval(1)
                    .build(IafLegends.id("ice_shard").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<GlacialOrb>> GLACIAL_ORB = REGISTRY.register("glacial_orb",
            () -> EntityType.Builder.<GlacialOrb>of(GlacialOrb::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(10).updateInterval(2)
                    .build(IafLegends.id("glacial_orb").toString()));

    /** The werewolf: a hermit by day, a wolf-man by night. Its size changes with its form (see Werewolf#getDefaultDimensions). */
    public static final DeferredHolder<EntityType<?>, EntityType<Werewolf>> WEREWOLF = REGISTRY.register("werewolf",
            () -> EntityType.Builder.of(Werewolf::new, MobCategory.MONSTER)
                    .sized(0.9F, 2.3F).eyeHeight(2.0F).clientTrackingRange(10)
                    .build(IafLegends.id("werewolf").toString()));

    /** The Kraken. Its beak and tentacles are separate hitboxes (see KrakenPart). */
    public static final DeferredHolder<EntityType<?>, EntityType<Kraken>> KRAKEN = REGISTRY.register("kraken",
            () -> EntityType.Builder.of(Kraken::new, MobCategory.MONSTER)
                    .sized(3.6F, 3.6F).eyeHeight(2.0F).clientTrackingRange(16).fireImmune().updateInterval(2)
                    .build(IafLegends.id("kraken").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<Goblin>> FOREST_GOBLIN = REGISTRY.register("forest_goblin",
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

    /** The body and attacks of the End boss. Health, boss bar and death belong to a vanilla Ender Dragon bound to it. */
    public static final DeferredHolder<EntityType<?>, EntityType<AeonDragon>> AEON_DRAGON = REGISTRY.register("aeon_dragon",
            () -> EntityType.Builder.of(AeonDragon::new, MobCategory.MONSTER)
                    .sized(8.0F, 8.0F).clientTrackingRange(32).updateInterval(2).fireImmune()
                    .build(IafLegends.id("aeon_dragon").toString()));

    /** The dragon that hatches from the Aeon Egg. An Ice and Fire dragon that grows on to stage 6. */
    public static final DeferredHolder<EntityType<?>, EntityType<AeonTamed>> AEON_TAMED = REGISTRY.register("aeon_dragon_tamed",
            () -> EntityType.Builder.of(AeonTamed::new, MobCategory.CREATURE)
                    .sized(0.78F, 1.2F).clientTrackingRange(16).fireImmune()
                    .build(IafLegends.id("aeon_dragon_tamed").toString()));

    /** The fiendish lord of the Nether. Hovers; see Ifrit. */
    public static final DeferredHolder<EntityType<?>, EntityType<Ifrit>> IFRIT = REGISTRY.register("ifrit",
            () -> EntityType.Builder.<Ifrit>of((type, level) -> new Ifrit(type, level, false), MobCategory.MONSTER)
                    .sized(1.6F, 3.8F).eyeHeight(3.2F).clientTrackingRange(16).fireImmune().updateInterval(2)
                    .build(IafLegends.id("ifrit").toString()));
    /** A fire clone of the Ifrit: weak, short-lived, leaves nothing behind. */
    public static final DeferredHolder<EntityType<?>, EntityType<Ifrit>> IFRIT_CLONE = REGISTRY.register("ifrit_clone",
            () -> EntityType.Builder.<Ifrit>of((type, level) -> new Ifrit(type, level, true), MobCategory.MONSTER)
                    .sized(0.9F, 2.1F).eyeHeight(1.8F).clientTrackingRange(12).fireImmune().updateInterval(2)
                    .build(IafLegends.id("ifrit_clone").toString()));

    /** A rolling machine that shoots arrows. */
    public static final DeferredHolder<EntityType<?>, EntityType<Automaton>> BARB_WHEEL = REGISTRY.register("barb_wheel",
            () -> EntityType.Builder.<Automaton>of((type, level) -> new Automaton(type, level, Automaton.Kind.BARB_WHEEL), MobCategory.MONSTER)
                    .sized(1.0F, 1.3F).eyeHeight(1.0F).clientTrackingRange(10).build(IafLegends.id("barb_wheel").toString()));
    /** A fast machine with swords for arms. */
    public static final DeferredHolder<EntityType<?>, EntityType<Automaton>> BLADESEEKER = REGISTRY.register("bladeseeker",
            () -> EntityType.Builder.<Automaton>of((type, level) -> new Automaton(type, level, Automaton.Kind.BLADESEEKER), MobCategory.MONSTER)
                    .sized(0.7F, 1.8F).eyeHeight(1.5F).clientTrackingRange(10).build(IafLegends.id("bladeseeker").toString()));
    /** The maker of the machines, in his huge mech. */
    public static final DeferredHolder<EntityType<?>, EntityType<AutomatonCreator>> AUTOMATON_CREATOR = REGISTRY.register("automaton_creator",
            () -> EntityType.Builder.of(AutomatonCreator::new, MobCategory.MONSTER)
                    .sized(2.6F, 4.6F).eyeHeight(4.0F).clientTrackingRange(16).fireImmune().build(IafLegends.id("automaton_creator").toString()));

    /** A bat-winged blood drinker of the caves; flies in swarms. */
    public static final DeferredHolder<EntityType<?>, EntityType<CaveVampire>> CAVE_VAMPIRE = REGISTRY.register("cave_vampire",
            () -> EntityType.Builder.of(CaveVampire::new, MobCategory.MONSTER)
                    .sized(0.8F, 1.1F).eyeHeight(0.8F).clientTrackingRange(10)
                    .build(IafLegends.id("cave_vampire").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<CastleVampire>> CASTLE_VAMPIRE = REGISTRY.register("castle_vampire",
            () -> EntityType.Builder.of(CastleVampire::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).eyeHeight(1.7F).clientTrackingRange(10)
                    .build(IafLegends.id("castle_vampire").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<VampireLord>> VAMPIRE_LORD = REGISTRY.register("vampire_lord",
            () -> EntityType.Builder.of(VampireLord::new, MobCategory.MONSTER)
                    .sized(0.75F, 2.45F).eyeHeight(2.15F).clientTrackingRange(12)
                    .build(IafLegends.id("vampire_lord").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<Unicorn>> UNICORN = REGISTRY.register("unicorn",
            () -> EntityType.Builder.of(Unicorn::new, MobCategory.CREATURE)
                    .sized(1.3964844F, 1.6F).eyeHeight(1.52F).clientTrackingRange(10)
                    .build(IafLegends.id("unicorn").toString()));

    public static void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(WEREWOLF.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Werewolf::checkSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        for (var type : java.util.List.of(FOREST_GOBLIN, CAVE_GOBLIN, GOBLIN_CHIEF, GOBLIN_KING)) {
            @SuppressWarnings("unchecked")
            EntityType<Goblin> goblinType = (EntityType<Goblin>) (EntityType<?>) type.get();
            event.register(goblinType, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Goblin::checkSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
        event.register(CAVE_VAMPIRE.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                CaveVampire::checkSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(UNICORN.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Unicorn::checkUnicornSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(UNICORN.get(), Unicorn.createAttributes().build());
        event.put(KRAKEN.get(), Kraken.createAttributes().build());
        event.put(AEON_DRAGON.get(), AeonDragon.createAttributes().build());
        event.put(IFRIT.get(), Ifrit.createAttributes().build());
        event.put(BARB_WHEEL.get(), Automaton.createAttributes(Automaton.Kind.BARB_WHEEL).build());
        event.put(BLADESEEKER.get(), Automaton.createAttributes(Automaton.Kind.BLADESEEKER).build());
        event.put(AUTOMATON_CREATOR.get(), AutomatonCreator.createAttributes().build());
        event.put(IFRIT_CLONE.get(), Ifrit.createAttributes().build());
        event.put(AEON_TAMED.get(), com.iafenvoy.iceandfire.entity.LightningDragonEntity.bakeAttributes().build());
        event.put(FOREST_GOBLIN.get(), Goblin.createAttributes().build());
        event.put(CAVE_GOBLIN.get(), Goblin.createAttributes().build());
        event.put(GOBLIN_CHIEF.get(), GoblinLeader.createLeaderAttributes().build());
        event.put(GOBLIN_KING.get(), GoblinLeader.createLeaderAttributes().build());
        event.put(CAVE_VAMPIRE.get(), CaveVampire.createAttributes().build());
        event.put(CASTLE_VAMPIRE.get(), CastleVampire.createAttributes().build());
        event.put(VAMPIRE_LORD.get(), VampireLord.createAttributes().build());
        event.put(WEREWOLF.get(), Werewolf.createAttributes().build());
        event.put(DREAD_QUEEN.get(), DreadQueenEntity.bakeAttributes()
                .add(Attributes.MAX_HEALTH, DreadQueen.DEFAULT_HEALTH)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .build());
        event.put(BLACK_FROST.get(), IceDragonEntity.bakeAttributes().build());
    }

    public static void modifyAttributes(EntityAttributeModificationEvent event) {
        // Ice and Fire adds this attribute to its own dragons only, but the dragon code reads it for every dragon.
        event.add(BLACK_FROST.get(), IafAttributes.DRAGON_FORGE_SPEED, 0.025);
        event.add(AEON_TAMED.get(), IafAttributes.DRAGON_FORGE_SPEED, 0.025);
    }

    private LegendsEntities() {
    }
}
