package dev.ohnelags.iaflegends.gametest;

import com.iafenvoy.iceandfire.entity.DreadBeastEntity;
import com.iafenvoy.iceandfire.entity.DreadLichEntity;
import com.iafenvoy.iceandfire.entity.DreadMobEntity;
import com.iafenvoy.iceandfire.entity.DreadThrallEntity;
import com.iafenvoy.iceandfire.registry.IafBlocks;
import com.iafenvoy.iceandfire.registry.IafEntities;
import com.iafenvoy.iceandfire.registry.IafItems;
import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.dread.DreadEvents;
import dev.ohnelags.iaflegends.dread.block.DreadAltarBlock;
import dev.ohnelags.iaflegends.dread.entity.BlackFrost;
import dev.ohnelags.iaflegends.dread.entity.DreadQueen;
import dev.ohnelags.iaflegends.dread.entity.FrostOrb;
import dev.ohnelags.iaflegends.dread.portal.DreadPortalTravel;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** M3: the Dread Queen fight, Black Frost, their drops, items and the Dreadlands structures (not shipped). */
@GameTestHolder("iaf_legends")
@PrefixGameTestTemplate(false)
public final class DreadQueenGameTests {
    private DreadQueenGameTests() {
    }

    private static <T extends Mob> T spawn(GameTestHelper helper, EntityType<T> type, BlockPos rel) {
        ServerLevel level = helper.getLevel();
        T mob = type.create(level);
        BlockPos pos = helper.absolutePos(rel);
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.SPAWN_EGG, null);
        level.addFreshEntity(mob);
        return mob;
    }

    private static DreadQueen awakeQueen(GameTestHelper helper, BlockPos rel) {
        DreadQueen queen = spawn(helper, LegendsEntities.DREAD_QUEEN.get(), rel);
        ServerPlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.moveTo(queen.position().add(3, 0, 0));
        queen.checkAwaken(helper.getLevel(), List.of(player));
        return queen;
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void phaseTwoWoundsTheQueenAndRaisesBlackFrostOnce(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DreadQueen queen = awakeQueen(helper, new BlockPos(20, 2, 20));
        BlackFrost first = queen.getBlackFrost();
        helper.assertTrue(first != null && queen.getPhase() == 1, "awake queen must have Black Frost and be in phase 1");
        first.hurt(level.damageSources().genericKill(), Float.MAX_VALUE);
        helper.assertTrue(first.isModelDead() || !first.isAlive(), "Black Frost did not fall");

        queen.setHealth(queen.getMaxHealth() * 0.4F);
        queen.enterPhaseTwo(level);
        helper.assertTrue(queen.getPhase() == 2, "queen not in phase 2");
        BlackFrost revived = queen.getBlackFrost();
        helper.assertTrue(revived != null && revived != first && revived.isAlive() && !revived.isModelDead(), "Black Frost not raised again");
        helper.assertTrue(Math.abs(revived.getHealth() - revived.getMaxHealth() / 2) < 1, "revived Black Frost must have half health: " + revived.getHealth());
        helper.assertTrue(queen.reviveBlackFrost(level) == null, "Black Frost may only be raised once");
        revived.discard();
        queen.discard();
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void queenRaisesCommandedMinionsUpToTheCap(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DreadQueen queen = awakeQueen(helper, new BlockPos(20, 2, 20));
        int raised = 0;
        for (int i = 0; i < 6; i++) {
            raised += queen.summonMinions(level);
        }
        helper.assertTrue(raised == DreadQueen.MAX_MINIONS, "raised " + raised + " minions");
        helper.assertTrue(queen.countMinions(level) == DreadQueen.MAX_MINIONS, "minion count " + queen.countMinions(level));
        List<DreadMobEntity> minions = level.getEntitiesOfClass(DreadMobEntity.class, queen.getBoundingBox().inflate(20),
                m -> queen.getUUID().equals(m.getCommanderId()));
        helper.assertTrue(minions.stream().allMatch(m -> m.isAlliedTo(queen)), "minions must be allied to the queen");
        minions.forEach(Entity::discard);
        queen.getBlackFrost().discard();
        queen.discard();
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 120)
    public static void frostOrbAndNovaHurtFoesButSpareDreadAllies(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DreadQueen queen = awakeQueen(helper, new BlockPos(10, 2, 10));
        queen.getBlackFrost().discard();
        Pig far = spawn(helper, EntityType.PIG, new BlockPos(10, 2, 18));
        far.setNoAi(true);
        FrostOrb.shoot(level, queen, far.getEyePosition().subtract(queen.getEyePosition()), 0.9F);

        Pig near = spawn(helper, EntityType.PIG, new BlockPos(12, 2, 10));
        near.setNoAi(true);
        DreadThrallEntity thrall = spawn(helper, IafEntities.DREAD_THRALL.get(), new BlockPos(8, 2, 10));
        thrall.setNoAi(true);
        float thrallHealth = thrall.getHealth();
        int hit = queen.frostNova(level);
        helper.assertTrue(hit >= 1, "nova hit nothing");
        helper.assertTrue(near.getHealth() < near.getMaxHealth() && near.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && near.getTicksFrozen() > 0,
                "nova did not freeze the pig");
        helper.assertTrue(thrall.getHealth() == thrallHealth, "nova hurt a Dread ally");

        helper.runAfterDelay(40, () -> {
            helper.assertTrue(far.getHealth() < far.getMaxHealth(), "frost orb did not hit the pig 8 blocks away");
            helper.assertTrue(far.getTicksFrozen() > 0, "frost orb did not freeze");
            queen.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void creaturesSlainByBlackFrostRiseAsTheQueensServants(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DreadQueen queen = awakeQueen(helper, new BlockPos(20, 2, 20));
        BlackFrost frost = queen.getBlackFrost();
        Cow cow = spawn(helper, EntityType.COW, new BlockPos(5, 2, 5));
        cow.hurt(level.damageSources().mobAttack(frost), 1000.0F);
        List<DreadBeastEntity> beasts = level.getEntitiesOfClass(DreadBeastEntity.class, new AABB(cow.position(), cow.position()).inflate(2));
        helper.assertTrue(beasts.size() == 1, "expected one Dread Beast from the cow, found " + beasts.size());
        helper.assertTrue(queen.getUUID().equals(beasts.get(0).getCommanderId()), "the beast does not serve the queen");
        beasts.get(0).discard();
        frost.discard();
        queen.discard();
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void queenRidesOnBlackFrostsBackNotInHerMouth(GameTestHelper helper) {
        DreadQueen queen = awakeQueen(helper, new BlockPos(20, 2, 20));
        BlackFrost frost = queen.getBlackFrost();
        frost.setNoAi(true);
        float health = queen.getHealth();
        helper.assertTrue(queen.mountBlackFrost(frost), "queen could not mount Black Frost");
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(queen.isPassenger() && queen.getVehicle() == frost, "queen fell off");
            helper.assertTrue(queen.getY() > frost.getY() + 1, "queen is not on the back: " + queen.getY() + " vs " + frost.getY());
            helper.assertTrue(queen.getHealth() >= health, "the dragon hurt its queen");
            queen.stopRiding();
            frost.discard();
            queen.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void queenAndBlackFrostDropTheirTreasures(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DreadQueen queen = awakeQueen(helper, new BlockPos(10, 2, 10));
        BlackFrost frost = queen.getBlackFrost();
        frost.discard();
        ServerPlayer player = FakePlayerFactory.getMinecraft(level);
        Vec3 at = queen.position();
        queen.hurt(level.damageSources().playerAttack(player), Float.MAX_VALUE);
        helper.runAfterDelay(5, () -> {
            List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(at, at).inflate(3));
            for (var expected : new net.minecraft.world.item.Item[]{IafItems.DREAD_QUEEN_SWORD.get(), IafItems.DREAD_QUEEN_STAFF.get(),
                    LegendsItems.DREAD_QUEEN_CROWN.get(), LegendsItems.DREAD_QUEEN_HEART.get()}) {
                helper.assertTrue(drops.stream().filter(d -> d.getItem().is(expected)).count() == 1, "queen must drop exactly one " + expected);
            }
            var table = level.getServer().reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(
                    net.minecraft.core.registries.Registries.LOOT_TABLE, BlackFrost.CORPSE_LOOT));
            List<ItemStack> corpse = table.getRandomItems(new LootParams.Builder(level).create(LootContextParamSets.EMPTY));
            helper.assertTrue(corpse.stream().anyMatch(s -> s.is(LegendsItems.BLACK_FROST_SCALES.get())), "corpse without scales");
            helper.assertTrue(corpse.stream().anyMatch(s -> s.is(LegendsItems.BLACK_FROST_BLOOD.get())), "corpse without blood");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void crownWardsOffDreadMobsAndFrostboneChillsAttackers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DreadThrallEntity thrall = spawn(helper, IafEntities.DREAD_THRALL.get(), new BlockPos(5, 2, 5));
        ArmorStand crowned = helper.spawn(EntityType.ARMOR_STAND, new BlockPos(7, 2, 5));
        crowned.setItemSlot(EquipmentSlot.HEAD, new ItemStack(LegendsItems.DREAD_QUEEN_CROWN.get()));
        ArmorStand plain = helper.spawn(EntityType.ARMOR_STAND, new BlockPos(9, 2, 5));
        thrall.setTarget(crowned);
        helper.assertTrue(thrall.getTarget() == null, "thrall targets the crown wearer");
        thrall.setTarget(plain);
        helper.assertTrue(thrall.getTarget() == plain, "thrall must still target others");

        Zombie wearer = spawn(helper, EntityType.ZOMBIE, new BlockPos(5, 2, 12));
        wearer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(LegendsItems.FROSTBONE_HELMET.get()));
        wearer.setItemSlot(EquipmentSlot.CHEST, new ItemStack(LegendsItems.FROSTBONE_CHESTPLATE.get()));
        wearer.setItemSlot(EquipmentSlot.LEGS, new ItemStack(LegendsItems.FROSTBONE_LEGGINGS.get()));
        wearer.setItemSlot(EquipmentSlot.FEET, new ItemStack(LegendsItems.FROSTBONE_BOOTS.get()));
        Skeleton attacker = spawn(helper, EntityType.SKELETON, new BlockPos(7, 2, 12));
        wearer.hurt(level.damageSources().mobAttack(attacker), 6.0F);
        helper.assertTrue(attacker.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && attacker.getTicksFrozen() > 0, "frostbone did not chill the attacker");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 160)
    public static void altarCallsTheQueenBackOnlyOnceAndOnlyInTheDreadlands(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // far from the other tests' queens; force-loaded so the summoned entities can be looked up
        BlockPos altar = helper.absolutePos(new BlockPos(0, 1, -3000));
        int cx = altar.getX() >> 4;
        int cz = altar.getZ() >> 4;
        level.setChunkForced(cx, cz, true);
        helper.runAfterDelay(90, () -> {
            helper.assertTrue(DreadAltarBlock.summon(level, altar, null) == null, "altar worked outside the Dreadlands");
            var previous = DreadPortalTravel.dreadlandsLevel;
            DreadPortalTravel.dreadlandsLevel = server -> level;
            try {
                DreadQueen queen = DreadAltarBlock.summon(level, altar, FakePlayerFactory.getMinecraft(level));
                helper.assertTrue(queen != null && !queen.isDormant() && queen.getBlackFrost() != null, "altar did not call an awake queen: queen="
                        + queen + " dormant=" + (queen != null && queen.isDormant()) + " frost=" + (queen == null ? null : queen.getBlackFrost())
                        + " nearby queens=" + level.getEntitiesOfClass(DreadQueen.class, new net.minecraft.world.phys.AABB(altar).inflate(300)).size());
                helper.assertTrue(DreadAltarBlock.summon(level, altar, null) == null, "altar called a second queen");
                queen.getBlackFrost().discard();
                queen.discard();
            } finally {
                DreadPortalTravel.dreadlandsLevel = previous;
                level.setChunkForced(cx, cz, false);
            }
            helper.succeed();
        });
    }

    private static final BlockPos CITADEL_AT = new BlockPos(0, 10, 2000);
    private static final BlockPos SPIRE_AT = new BlockPos(200, 10, 2000);
    private static final BlockPos CRYPT_AT = new BlockPos(300, 10, 2000);

    /**
     * Force-loads the chunks a template will cover. Far-away chunks that are merely loaded do not make their entities
     * visible to lookups reliably; force-loaded ones do (after a short while).
     */
    private static List<net.minecraft.world.level.ChunkPos> forceArea(GameTestHelper helper, String name, BlockPos offset, boolean force) {
        ServerLevel level = helper.getLevel();
        StructureTemplate template = level.getStructureManager().getOrCreate(IafLegends.id(name));
        BlockPos pos = helper.absolutePos(BlockPos.ZERO).offset(offset);
        List<net.minecraft.world.level.ChunkPos> chunks = new java.util.ArrayList<>();
        for (int x = pos.getX() >> 4; x <= (pos.getX() + template.getSize().getX()) >> 4; x++) {
            for (int z = pos.getZ() >> 4; z <= (pos.getZ() + template.getSize().getZ()) >> 4; z++) {
                level.setChunkForced(x, z, force);
                chunks.add(new net.minecraft.world.level.ChunkPos(x, z));
            }
        }
        return chunks;
    }

    private static BlockPos placeTemplate(GameTestHelper helper, String name, BlockPos offset) {
        ServerLevel level = helper.getLevel();
        StructureTemplate template = level.getStructureManager().getOrCreate(IafLegends.id(name));
        helper.assertTrue(template.getSize().getX() > 0, "template " + name + " missing");
        BlockPos pos = helper.absolutePos(BlockPos.ZERO).offset(offset);
        template.placeInWorld(level, pos, pos, new StructurePlaceSettings(), level.getRandom(), 2);
        return pos;
    }

    @GameTest(template = "arena", timeoutTicks = 140)
    public static void dreadlandsStructuresAreFurnishedAndTheCryptVaultOpensWithAKey(GameTestHelper helper) {
        forceArea(helper, "dread_citadel", CITADEL_AT, true);
        forceArea(helper, "lich_spire", SPIRE_AT, true);
        forceArea(helper, "frozen_crypt", CRYPT_AT, true);
        helper.runAfterDelay(40, () -> {
            try {
                checkStructures(helper);
            } finally {
                forceArea(helper, "dread_citadel", CITADEL_AT, false);
                forceArea(helper, "lich_spire", SPIRE_AT, false);
                forceArea(helper, "frozen_crypt", CRYPT_AT, false);
            }
            helper.succeed();
        });
    }

    private static void checkStructures(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos citadel = placeTemplate(helper, "dread_citadel", CITADEL_AT);
        AABB castle = new AABB(citadel).expandTowards(97, 48, 97);
        List<DreadQueen> queens = level.getEntitiesOfClass(DreadQueen.class, castle);
        helper.assertTrue(queens.size() == 1 && queens.get(0).isDormant(), "castle must hold one dormant queen, found " + queens.size());
        BlockPos throne = queens.get(0).blockPosition();
        helper.assertTrue(BlockPos.betweenClosedStream(throne.offset(-6, 1, -2), throne.offset(6, 30, 10))
                .allMatch(p -> level.getBlockState(p).isAir() || !level.getBlockState(p).blocksMotion() || p.getZ() <= throne.getZ() - 1),
                "the sky above the throne plaza must be open for Black Frost");
        helper.assertTrue(level.getEntitiesOfClass(com.iafenvoy.iceandfire.entity.DreadHorseEntity.class, castle).size() == 4, "stables need 4 dread horses");
        long castleSpawners = BlockPos.betweenClosedStream(citadel, citadel.offset(96, 47, 96)).filter(p -> level.getBlockState(p).is(Blocks.SPAWNER)).count();
        long castleChests = BlockPos.betweenClosedStream(citadel, citadel.offset(96, 47, 96)).filter(p -> level.getBlockState(p).is(Blocks.CHEST)).count();
        helper.assertTrue(castleSpawners == 4, "castle spawners: " + castleSpawners);
        helper.assertTrue(castleChests >= 16, "castle chests: " + castleChests);

        BlockPos spire = placeTemplate(helper, "lich_spire", SPIRE_AT);
        AABB spireBox = new AABB(spire).expandTowards(11, 31, 11);
        helper.assertTrue(level.getEntitiesOfClass(DreadLichEntity.class, spireBox).size() == 1, "spire must hold a lich");
        long spawners = BlockPos.betweenClosedStream(spire, spire.offset(10, 30, 10)).filter(p -> level.getBlockState(p).is(Blocks.SPAWNER)).count();
        helper.assertTrue(spawners == 3, "spire spawners: " + spawners);

        BlockPos crypt = placeTemplate(helper, "frozen_crypt", CRYPT_AT);
        BlockPos lock = crypt.offset(7, 2, 5);
        helper.assertTrue(level.getBlockState(lock).is(IafBlocks.DREADWOOD_PLANKS_LOCK.get()), "vault lock missing");
        int guards = level.getEntitiesOfClass(DreadThrallEntity.class, new AABB(crypt).expandTowards(15, 20, 15)).size();
        helper.assertTrue(guards == 3, "crypt guards: " + guards);
        ServerPlayer player = FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "crypt_test"));
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        ItemStack key = new ItemStack(IafItems.DREAD_KEY.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, key);
        level.getBlockState(lock).useItemOn(key, level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(lock), Direction.SOUTH, lock, false));
        long locks = BlockPos.betweenClosedStream(crypt.offset(6, 1, 5), crypt.offset(8, 3, 5))
                .filter(p -> level.getBlockState(p).is(IafBlocks.DREADWOOD_PLANKS_LOCK.get())).count();
        helper.assertTrue(locks == 0, "the key left " + locks + " lock blocks");
        helper.assertTrue(key.isEmpty(), "the key was not used up");
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void blizzardFreezesOnlyUnprotectedPlayersUnderTheOpenSky(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = FakePlayerFactory.getMinecraft(level);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            player.setItemSlot(slot, ItemStack.EMPTY);
        }
        // outside the barrier box that encloses every gametest
        BlockPos column = helper.absolutePos(BlockPos.ZERO).offset(0, 0, -5000);
        level.getChunk(column.getX() >> 4, column.getZ() >> 4);
        BlockPos open = new BlockPos(column.getX(), level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
                column.getX(), column.getZ()), column.getZ());
        player.moveTo(Vec3.atBottomCenterOf(open));
        player.setTicksFrozen(0);
        helper.assertTrue(DreadEvents.blizzardTick(level, player) && player.getTicksFrozen() == 3, "open sky must freeze: " + player.getTicksFrozen());

        level.setBlock(open.offset(2, 0, 0), Blocks.CAMPFIRE.defaultBlockState(), 3);
        helper.assertTrue(!DreadEvents.blizzardTick(level, player), "a campfire must keep the player warm");
        level.setBlock(open.offset(2, 0, 0), Blocks.AIR.defaultBlockState(), 3);

        level.setBlock(open.above(3), Blocks.STONE.defaultBlockState(), 3);
        helper.assertTrue(!DreadEvents.blizzardTick(level, player), "a roof must protect the player");
        level.setBlock(open.above(3), Blocks.AIR.defaultBlockState(), 3);

        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        helper.assertTrue(!DreadEvents.blizzardTick(level, player), "leather must protect the player");
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.setTicksFrozen(0);
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void dreadCastlesAreAtLeast2500BlocksApart(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET);
        var set = registry.get(IafLegends.id("dread_citadel"));
        helper.assertTrue(set != null && set.placement() instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement,
                "castle structure set must use random spread");
        var placement = (net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement) set.placement();
        // every possible castle position (before the biome check) in a 12x12 grid of placement cells, for several seeds
        double closest = Double.MAX_VALUE;
        for (long seed : new long[]{0L, 42L, 1234567L, -987654321L}) {
            List<net.minecraft.world.level.ChunkPos> spots = new java.util.ArrayList<>();
            for (int cx = -6; cx < 6; cx++) {
                for (int cz = -6; cz < 6; cz++) {
                    spots.add(placement.getPotentialStructureChunk(seed, cx * placement.spacing(), cz * placement.spacing()));
                }
            }
            for (int i = 0; i < spots.size(); i++) {
                for (int j = i + 1; j < spots.size(); j++) {
                    double dx = (spots.get(i).x - spots.get(j).x) * 16.0;
                    double dz = (spots.get(i).z - spots.get(j).z) * 16.0;
                    closest = Math.min(closest, Math.sqrt(dx * dx + dz * dz));
                }
            }
        }
        helper.assertTrue(closest >= 2500, "two castles only " + (int) closest + " blocks apart");
        IafLegends.LOGGER.info("Closest possible Dread castles: {} blocks", (int) closest);
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void blackFrostGrowsBeyondStageFive(GameTestHelper helper) {
        BlackFrost frost = spawn(helper, LegendsEntities.BLACK_FROST.get(), new BlockPos(20, 2, 20));
        helper.assertTrue(frost.getSizeStage() == dev.ohnelags.iaflegends.config.LegendsConfig.BLACK_FROST_STAGE.get(), "size stage from config");
        helper.assertTrue(frost.getDragonStage() == 5, "game logic must stay at stage 5");
        frost.setSizeStage(5);
        float stage5 = frost.getRenderSize();
        frost.setSizeStage(6);
        helper.assertTrue(frost.getRenderSize() == 42.5F && frost.getRenderSize() > stage5, "stage 6 size " + frost.getRenderSize() + " vs " + stage5);
        frost.setSizeStage(7);
        helper.assertTrue(frost.getRenderSize() == 57.5F, "stage 7 size " + frost.getRenderSize());
        BlackFrost copy = LegendsEntities.BLACK_FROST.get().create(helper.getLevel());
        copy.load(frost.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
        helper.assertTrue(copy.getSizeStage() == 7, "size stage not saved");
        frost.discard();
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void recipesAndAdvancementsAreLoaded(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        for (String r : new String[]{"dragonforge/dreadsteel_ingot", "dreadsteel_sword", "frostbone_chestplate", "eye_of_the_dread", "dread_altar"}) {
            helper.assertTrue(server.getRecipeManager().byKey(IafLegends.id(r)).isPresent(), "recipe " + r + " missing");
        }
        for (String a : new String[]{"root", "awaken_portal", "enter_dreadlands", "open_vault", "find_citadel", "defeat_queen", "dreadsteel"}) {
            helper.assertTrue(server.getAdvancements().get(IafLegends.id("dread/" + a)) != null, "advancement " + a + " missing");
        }
        helper.assertTrue(new ItemStack(LegendsItems.DREAD_QUEEN_CROWN.get()).is(net.minecraft.tags.ItemTags.FREEZE_IMMUNE_WEARABLES), "crown not freeze immune");
        helper.assertTrue(Items.AIR != LegendsItems.EYE_OF_THE_DREAD.get(), "eye registered");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void theQueenDiesOfAPlayersBlowOnTheGroundAndOnTheDragon(GameTestHelper helper) {
        DreadQueen queen = awakeQueen(helper, new BlockPos(3, 2, 3));
        ServerPlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
        queen.setHealth(1.0F);
        queen.hurt(player.damageSources().playerAttack(player), 50.0F);
        helper.assertTrue(queen.isDeadOrDying(), "a blow kills her on the ground, health " + queen.getHealth());
        DreadQueen rider = awakeQueen(helper, new BlockPos(8, 2, 8));
        BlackFrost frost = rider.getBlackFrost();
        helper.assertTrue(frost != null && rider.mountBlackFrost(frost), "she mounts her dragon");
        rider.setHealth(1.0F);
        rider.hurt(player.damageSources().playerAttack(player), 50.0F);
        helper.assertTrue(rider.isDeadOrDying(), "a blow kills her on the dragon, health " + rider.getHealth());
        helper.succeed();
    }
}
