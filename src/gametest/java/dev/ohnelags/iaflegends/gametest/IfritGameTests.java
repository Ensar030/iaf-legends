package dev.ohnelags.iaflegends.gametest;

import com.mojang.authlib.GameProfile;
import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.ifrit.IfritBrain;
import dev.ohnelags.iaflegends.ifrit.Pyrokinesis;
import dev.ohnelags.iaflegends.ifrit.block.IfritAltarBlock;
import dev.ohnelags.iaflegends.ifrit.entity.Ifrit;
import dev.ohnelags.iaflegends.ifrit.item.PrimordialRingItem;
import dev.ohnelags.iaflegends.registry.LegendsBlocks;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/** The Ifrit: his brain, the altar of the ritual, his attacks and phases, the Primordial Ring and the sanctum. */
@GameTestHolder("iaf_legends")
@PrefixGameTestTemplate(false)
public final class IfritGameTests {
    private static final BlockPos AT = new BlockPos(20, 2, 20);
    private static final AtomicInteger SLOTS = new AtomicInteger();

    private IfritGameTests() {
    }

    private static ServerPlayer player(GameTestHelper helper, BlockPos rel) {
        ServerPlayer p = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "ifrit_tester"));
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        p.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(rel)));
        return p;
    }

    private static Ifrit ifrit(GameTestHelper helper, boolean clone, BlockPos rel) {
        Ifrit ifrit = (clone ? LegendsEntities.IFRIT_CLONE : LegendsEntities.IFRIT).get().create(helper.getLevel());
        ifrit.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(rel)));
        helper.getLevel().addFreshEntity(ifrit);
        return ifrit;
    }

    /** A stretch of the Nether of its own, with the chunks loaded. */
    private static BlockPos netherStretch(ServerLevel nether) {
        BlockPos origin = new BlockPos(2000 + SLOTS.getAndIncrement() * 64, 80, 2000);
        for (int dx = -2; dx <= 3; dx++) {
            for (int dz = -2; dz <= 3; dz++) {
                nether.getChunk((origin.getX() >> 4) + dx, (origin.getZ() >> 4) + dz);
            }
        }
        return origin;
    }

    /** Air over the altar, so that the Ifrit has room to rise whatever the Nether had there. */
    private static void clearAround(ServerLevel nether, BlockPos altar) {
        for (BlockPos pos : BlockPos.betweenClosed(altar.offset(-4, 0, -4), altar.offset(4, 9, 4))) {
            nether.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        }
    }

    private static ServerLevel nether(GameTestHelper helper) {
        return helper.getLevel().getServer().getLevel(Level.NETHER);
    }

    // --- pure decisions ---

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theIfritHoversAtADistanceAboveItsPrey(GameTestHelper helper) {
        Vec3 target = new Vec3(10, 64, 10);
        Vec3 point = IfritBrain.hoverPoint(new Vec3(0, 70, 0), target);
        helper.assertTrue(Math.abs(Math.hypot(point.x - target.x, point.z - target.z) - IfritBrain.KEEP_AWAY) < 1.0E-6, "the distance is kept");
        helper.assertTrue(point.y > target.y + 3.0, "and he hangs above: " + point.y);
        Vec3 velocity = Vec3.ZERO;
        Vec3 position = new Vec3(0, 70, 0);
        for (int i = 0; i < 400; i++) {
            velocity = IfritBrain.steer(position, point, velocity, IfritBrain.MAX_SPEED);
            helper.assertTrue(velocity.length() <= IfritBrain.MAX_SPEED + 1.0E-9, "never faster than the limit");
            position = position.add(velocity);
        }
        helper.assertTrue(position.distanceTo(point) < 1.0, "and he arrives: " + position.distanceTo(point));
        var spots = IfritBrain.eruptionSpots(target, RandomSource.create(1), 5);
        helper.assertTrue(spots.size() == 5 && spots.get(0).equals(target), "the first eruption is right under the target");
        helper.succeed();
    }

    // --- the altar ---

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void theAltarCallsTheIfritOnlyInTheNether(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = player(helper, AT);
        helper.assertTrue(IfritAltarBlock.summon(level, helper.absolutePos(AT), p) == null, "not in the overworld");
        ServerLevel nether = nether(helper);
        BlockPos altar = netherStretch(nether);
        clearAround(nether, altar);
        Ifrit ifrit = IfritAltarBlock.summon(nether, altar, p);
        helper.assertTrue(ifrit != null && ifrit.isAlive() && !ifrit.isClone(), "in the Nether he comes");
        helper.assertTrue(ifrit.getY() > altar.getY() + 2.0, "and rises over the altar");
        helper.assertTrue(IfritAltarBlock.summon(nether, altar, p) == null, "never a second one while he lives");
        helper.assertTrue(nether.getEntitiesOfClass(Ifrit.class, new net.minecraft.world.phys.AABB(altar).inflate(64.0)).size() == 1, "exactly one");
        ifrit.discard();
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void theAltarRefusesInPeacefulMode(GameTestHelper helper) {
        ServerLevel nether = nether(helper);
        var server = helper.getLevel().getServer();
        Difficulty before = server.getWorldData().getDifficulty();
        BlockPos altar = netherStretch(nether);
        try {
            server.setDifficulty(Difficulty.PEACEFUL, true);
            helper.assertTrue(IfritAltarBlock.summon(nether, altar, player(helper, AT)) == null, "a monster would vanish at once: no summoning");
        } finally {
            server.setDifficulty(before, true);
        }
        helper.assertTrue(nether.getEntitiesOfClass(Ifrit.class, new net.minecraft.world.phys.AABB(altar).inflate(64.0)).isEmpty(), "nothing appeared");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theSanctumTemplateHasItsAltarAndMoat(GameTestHelper helper) {
        ServerLevel nether = nether(helper);
        BlockPos origin = netherStretch(nether);
        var template = nether.getStructureManager().get(IafLegends.id("ifrit_sanctum"));
        helper.assertTrue(template.isPresent(), "the template loads");
        var settings = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings();
        helper.assertTrue(template.get().placeInWorld(nether, origin, origin, settings, RandomSource.create(3), 2), "and is placed");
        int c = template.get().getSize().getX() / 2;
        helper.assertTrue(nether.getBlockState(origin.offset(c, 9, c)).is(LegendsBlocks.IFRIT_ALTAR.get()), "the altar stands in the middle");
        helper.assertTrue(nether.getBlockState(origin.offset(c + 10, 8, c + 10).atY(origin.getY() + 8)).is(Blocks.LAVA)
                || nether.getBlockState(origin.offset(c + 7, 8, c + 7)).is(Blocks.LAVA), "a moat of lava runs around");
        helper.assertTrue(nether.getBlockState(origin.offset(c, 15, c)).isAir(), "the arena above is open air");
        helper.assertTrue(!nether.getBlockState(origin.offset(c, 2, c)).isAir(), "and the island has legs");
        helper.succeed();
    }

    // --- the fight ---

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void anEruptionHurtsOnlyAfterItsWarning(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Ifrit ifrit = ifrit(helper, false, AT.offset(8, 4, 0));
        var golem = EntityType.IRON_GOLEM.create(level);
        golem.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(AT)));
        golem.setNoAi(true);
        level.addFreshEntity(golem);
        float before = golem.getHealth();
        ifrit.startEruptions(golem);
        helper.assertTrue(ifrit.pendingEruptions() >= 4, "the lava is announced");
        helper.runAfterDelay(IfritBrain.ERUPTION_DELAY - 8, () -> {
            helper.assertTrue(golem.getHealth() == before && !golem.isOnFire(), "no harm during the warning");
        });
        helper.runAfterDelay(IfritBrain.ERUPTION_DELAY + 10, () -> {
            helper.assertTrue(golem.getHealth() < before, "then the lava breaks out: " + golem.getHealth());
            helper.assertTrue(golem.isOnFire() && ifrit.pendingEruptions() == 0, "and burns");
            ifrit.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theSecondPhaseIsFasterAndSplitsOffAtMostThreeClones(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Ifrit ifrit = ifrit(helper, false, AT.offset(0, 6, 0));
        helper.assertTrue(!ifrit.isEnraged() && ifrit.cooldown(100) == 100, "at first he fights at normal speed");
        ifrit.setHealth(ifrit.getMaxHealth() * 0.4F);
        helper.assertTrue(ifrit.isEnraged() && ifrit.cooldown(100) == 50, "under half health twice as fast");
        var golem = EntityType.IRON_GOLEM.create(level);
        golem.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(AT)));
        golem.setNoAi(true);
        level.addFreshEntity(golem);
        int made = 0;
        for (int i = 0; i < 4; i++) {
            made += ifrit.summonClones(golem);
        }
        helper.assertTrue(made == Ifrit.MAX_CLONES && ifrit.clonesNear() == Ifrit.MAX_CLONES, "never more than three clones: " + made);
        var clones = level.getEntitiesOfClass(Ifrit.class, ifrit.getBoundingBox().inflate(20.0), Ifrit::isClone);
        helper.assertTrue(clones.stream().allMatch(c -> ifrit.getUUID().equals(c.master()) && c.getMaxHealth() < 100.0F), "weak copies of him");
        ifrit.die(level.damageSources().generic());
        helper.assertTrue(clones.stream().allMatch(net.minecraft.world.entity.Entity::isRemoved), "they vanish with the lord");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theIfritDropsTheRingAndHisCloneNothing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Ifrit boss = ifrit(helper, false, AT.offset(0, 4, 0));
        Ifrit clone = ifrit(helper, true, AT.offset(3, 4, 0));
        for (int i = 0; i < 10; i++) {
            helper.assertTrue(drops(level, boss, "ifrit").stream().anyMatch(d -> d.is(LegendsItems.PRIMORDIAL_RING.get())), "the ring at every kill");
            helper.assertTrue(drops(level, boss, "ifrit").stream().anyMatch(d -> d.is(LegendsItems.IFRIT_ASH.get())), "and ash");
            helper.assertTrue(drops(level, clone, "ifrit_clone").isEmpty(), "a clone leaves nothing");
        }
        boss.discard();
        clone.discard();
        helper.succeed();
    }

    private static java.util.List<ItemStack> drops(ServerLevel level, LivingEntity entity, String table) {
        var loot = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, IafLegends.id("entities/" + table)));
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, entity)
                .withParameter(LootContextParams.ORIGIN, entity.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic()).create(LootContextParamSets.ENTITY);
        return loot.getRandomItems(params);
    }

    // --- the ring ---

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theRingMakesItsBearerImmuneToFireAndFastInLava(GameTestHelper helper) {
        ServerPlayer p = player(helper, AT);
        ItemStack ring = new ItemStack(LegendsItems.PRIMORDIAL_RING.get());
        p.setItemInHand(InteractionHand.OFF_HAND, ring);
        p.getInventory().selected = 4;
        p.getInventory().tick(); // the way the game ticks the inventory of a player
        helper.assertTrue(p.hasEffect(MobEffects.FIRE_RESISTANCE), "in the offhand it protects from fire");
        ServerPlayer bare = player(helper, AT);
        bare.getInventory().tick();
        helper.assertTrue(!bare.hasEffect(MobEffects.FIRE_RESISTANCE), "without it there is no protection");
        ServerPlayer packed = player(helper, AT);
        packed.getInventory().setItem(20, new ItemStack(LegendsItems.PRIMORDIAL_RING.get()));
        packed.getInventory().tick();
        helper.assertTrue(!packed.hasEffect(MobEffects.FIRE_RESISTANCE), "a ring deep in the bag does nothing");
        helper.setBlock(AT.above(), Blocks.LAVA);
        helper.setBlock(AT, Blocks.LAVA);
        p.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(AT)));
        p.baseTick();
        p.baseTick(); // the first tick of an entity never counts as being in a fluid
        helper.assertTrue(p.isInLava(), "the test bearer swims in lava");
        p.setDeltaMovement(0.1, 0.0, 0.0);
        PrimordialRingItem.lavaSwim(p);
        helper.assertTrue(p.getDeltaMovement().x > 0.15, "and is pushed along faster: " + p.getDeltaMovement().x);
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void pyrokinesisIgnitesExtinguishesAndCoolsDown(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = player(helper, AT);
        p.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(AT)).x, helper.absoluteVec(Vec3.atBottomCenterOf(AT)).y, helper.absoluteVec(Vec3.atBottomCenterOf(AT)).z, 0.0F, 0.0F);
        helper.assertTrue(Pyrokinesis.trigger(p) == Pyrokinesis.Result.NO_RING, "no ring, no power");
        ItemStack ring = new ItemStack(LegendsItems.PRIMORDIAL_RING.get());
        p.setItemInHand(InteractionHand.OFF_HAND, ring);
        for (int y = 0; y <= 3; y++) {
            for (int x = -2; x <= 2; x++) {
                helper.setBlock(AT.offset(x, y, 6), Blocks.OAK_PLANKS);
            }
        }
        var cow = EntityType.COW.create(level);
        cow.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(AT.offset(0, 0, 3))));
        cow.setNoAi(true);
        level.addFreshEntity(cow);
        helper.assertTrue(Pyrokinesis.trigger(p) == Pyrokinesis.Result.IGNITED, "the flame goes out");
        helper.assertTrue(cow.isOnFire(), "it burns whoever is in its way");
        BlockPos fire = helper.absolutePos(AT.offset(0, 1, 5));
        helper.assertTrue(level.getBlockState(fire).is(net.minecraft.tags.BlockTags.FIRE), "and lights a fire where it lands: " + level.getBlockState(fire));
        helper.assertTrue(Pyrokinesis.trigger(p) == Pyrokinesis.Result.COOLDOWN, "then the ring must rest");
        p.getCooldowns().removeCooldown(ring.getItem());
        p.setShiftKeyDown(true);
        helper.assertTrue(Pyrokinesis.trigger(p) == Pyrokinesis.Result.EXTINGUISHED, "sneaking it puts out");
        helper.assertTrue(!level.getBlockState(fire).is(net.minecraft.tags.BlockTags.FIRE) && !cow.isOnFire(), "the fire and the burning cow");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void pyrokinesisSparesPetsAndMounts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = player(helper, AT);
        p.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(AT)).x, helper.absoluteVec(Vec3.atBottomCenterOf(AT)).y, helper.absoluteVec(Vec3.atBottomCenterOf(AT)).z, 0.0F, 0.0F);
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(LegendsItems.PRIMORDIAL_RING.get()));
        var wolf = EntityType.WOLF.create(level);
        wolf.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(AT.offset(0, 0, 3))));
        wolf.setNoAi(true);
        wolf.tame(p);
        level.addFreshEntity(wolf);
        var cow = EntityType.COW.create(level);
        cow.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(AT.offset(0, 0, 5))));
        cow.setNoAi(true);
        level.addFreshEntity(cow);
        helper.assertTrue(Pyrokinesis.trigger(p) == Pyrokinesis.Result.IGNITED, "the flame goes out");
        helper.assertTrue(!wolf.isOnFire() && wolf.getHealth() == wolf.getMaxHealth(), "the bearer's own wolf is spared");
        helper.assertTrue(cow.isOnFire(), "a stranger in the beam still burns");
        wolf.discard();
        cow.discard();
        helper.succeed();
    }
}
