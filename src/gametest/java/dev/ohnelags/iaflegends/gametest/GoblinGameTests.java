package dev.ohnelags.iaflegends.gametest;

import com.mojang.authlib.GameProfile;
import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.goblin.GoblinLogic;
import dev.ohnelags.iaflegends.goblin.GoblinTribe;
import dev.ohnelags.iaflegends.goblin.GoblinEvents;
import dev.ohnelags.iaflegends.goblin.entity.Goblin;
import dev.ohnelags.iaflegends.goblin.entity.GoblinBomb;
import dev.ohnelags.iaflegends.goblin.entity.GoblinLeader;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** Goblins: tribes and their wars, weapons, leaders and loot. */
@GameTestHolder("iaf_legends")
@PrefixGameTestTemplate(false)
public final class GoblinGameTests {
    private static final BlockPos AT = new BlockPos(20, 2, 20);

    private GoblinGameTests() {
    }

    private static ServerPlayer player(GameTestHelper helper, BlockPos rel) {
        ServerPlayer p = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "goblin_tester"));
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            p.setItemSlot(slot, ItemStack.EMPTY);
        }
        p.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(rel)));
        return p;
    }

    private static <T extends Goblin> T goblin(GameTestHelper helper, EntityType<T> type, BlockPos rel, int tribe, Goblin.Role role, boolean noAi) {
        T goblin = type.create(helper.getLevel());
        goblin.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(rel)));
        goblin.setTribe(GoblinTribe.byId(tribe));
        goblin.setRole(role);
        goblin.setNoAi(noAi);
        helper.getLevel().addFreshEntity(goblin);
        return goblin;
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void tribesAreOfTheirKindAndFightEachOther(GameTestHelper helper) {
        for (int roll = 0; roll < 9; roll++) {
            helper.assertTrue(!GoblinTribe.pick(false, roll).cave && GoblinTribe.pick(true, roll).cave, "forest tribes in forests, cave tribes in caves");
        }
        helper.assertTrue(GoblinTribe.byId(-1) == null && GoblinTribe.byId(6) == null && GoblinTribe.byId(3) == GoblinTribe.DEEPDELVER, "ids resolve");
        helper.assertTrue(GoblinTribe.atWar(0, 1) && !GoblinTribe.atWar(2, 2) && !GoblinTribe.atWar(-1, 1), "tribes fight, a tribe does not, strangers do not");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void spawnedGoblinsJoinATribeOfTheirKind(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Goblin first = LegendsEntities.CAVE_GOBLIN.get().create(level);
        first.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(AT)));
        var pack = first.finalizeSpawn(level, level.getCurrentDifficultyAt(first.blockPosition()), MobSpawnType.NATURAL, null);
        Goblin second = LegendsEntities.CAVE_GOBLIN.get().create(level);
        second.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(AT)));
        second.finalizeSpawn(level, level.getCurrentDifficultyAt(second.blockPosition()), MobSpawnType.NATURAL, pack);
        helper.assertTrue(first.getTribe() != null && first.getTribe().cave, "a cave goblin joins a cave tribe");
        helper.assertTrue(first.getTribeId() == second.getTribeId(), "goblins born together share their tribe");
        Goblin forest = LegendsEntities.FOREST_GOBLIN.get().create(level);
        forest.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(AT)));
        forest.finalizeSpawn(level, level.getCurrentDifficultyAt(forest.blockPosition()), MobSpawnType.NATURAL, null);
        helper.assertTrue(forest.getTribe() != null && !forest.getTribe().cave, "a forest goblin joins a forest tribe");
        helper.assertTrue(Goblin.checkSpawnRules(LegendsEntities.FOREST_GOBLIN.get(), level, MobSpawnType.SPAWN_EGG, helper.absolutePos(AT), level.random),
                "an egg always works");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void rivalTribesGoToWarKinsmenDoNot(GameTestHelper helper) {
        Goblin red = goblin(helper, LegendsEntities.FOREST_GOBLIN.get(), new BlockPos(10, 2, 10), 2, Goblin.Role.FIGHTER, false);
        Goblin green = goblin(helper, LegendsEntities.FOREST_GOBLIN.get(), new BlockPos(14, 2, 10), 0, Goblin.Role.FIGHTER, false);
        Goblin kin = goblin(helper, LegendsEntities.FOREST_GOBLIN.get(), new BlockPos(10, 2, 14), 2, Goblin.Role.FIGHTER, false);
        for (int t = 0; t < 160; t++) {
            red.tick();
            green.tick();
            kin.tick();
        }
        helper.assertTrue(red.getTarget() == green || green.getTarget() == red || red.getHealth() < red.getMaxHealth() || green.getHealth() < green.getMaxHealth(),
                "goblins of rival tribes fight");
        helper.assertTrue(red.getTarget() != kin && kin.getTarget() != red, "but not their own tribe");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void totemAndCrownKeepGoblinsAway(GameTestHelper helper) {
        Goblin goblin = goblin(helper, LegendsEntities.FOREST_GOBLIN.get(), AT, 0, Goblin.Role.FIGHTER, true);
        ServerPlayer plain = player(helper, new BlockPos(5, 2, 5));
        ServerPlayer totem = player(helper, new BlockPos(6, 2, 5));
        totem.getInventory().add(new ItemStack(LegendsItems.CHIEF_TOTEM.get()));
        ServerPlayer crowned = player(helper, new BlockPos(7, 2, 5));
        crowned.setItemSlot(EquipmentSlot.HEAD, new ItemStack(LegendsItems.KING_CROWN.get()));
        helper.assertTrue(!GoblinLogic.isProtected(plain) && GoblinLogic.isProtected(totem) && GoblinLogic.isProtected(crowned), "who is protected");
        LivingChangeTargetEvent refused = new LivingChangeTargetEvent(goblin, totem, LivingChangeTargetEvent.LivingTargetType.MOB_TARGET);
        GoblinEvents.onChangeTarget(refused);
        helper.assertTrue(refused.isCanceled(), "the totem bearer is left alone");
        LivingChangeTargetEvent prey = new LivingChangeTargetEvent(goblin, plain, LivingChangeTargetEvent.LivingTargetType.MOB_TARGET);
        GoblinEvents.onChangeTarget(prey);
        helper.assertTrue(!prey.isCanceled(), "everyone else is prey");
        goblin.hurt(helper.getLevel().damageSources().playerAttack(totem), 1.0F);
        LivingChangeTargetEvent revenge = new LivingChangeTargetEvent(goblin, totem, LivingChangeTargetEvent.LivingTargetType.MOB_TARGET);
        GoblinEvents.onChangeTarget(revenge);
        helper.assertTrue(!revenge.isCanceled(), "unless the bearer attacked first");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void bombsHurtButSparetheWallsByDefault(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Goblin bomber = goblin(helper, LegendsEntities.FOREST_GOBLIN.get(), new BlockPos(10, 2, 20), 0, Goblin.Role.BOMBER, true);
        Zombie target = new Zombie(level);
        target.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(16, 2, 20))));
        target.setNoAi(true);
        level.addFreshEntity(target);
        bomber.throwBomb(target);
        helper.assertTrue(!level.getEntitiesOfClass(GoblinBomb.class, bomber.getBoundingBox().inflate(6)).isEmpty(), "the bomber throws a bomb");
        helper.setBlock(new BlockPos(17, 2, 20), Blocks.STONE);
        GoblinBomb bomb = new GoblinBomb(level, bomber);
        bomb.moveTo(target.position().add(0.5, 0.5, 0.0));
        level.addFreshEntity(bomb);
        float before = target.getHealth();
        bomb.detonate();
        helper.assertTrue(target.getHealth() < before, "the blast hurts");
        helper.assertTrue(level.getBlockState(helper.absolutePos(new BlockPos(17, 2, 20))).is(Blocks.STONE), "and spares the blocks");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void daggersAndDartsPoison(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Goblin fighter = goblin(helper, LegendsEntities.FOREST_GOBLIN.get(), AT, 0, Goblin.Role.FIGHTER, true);
        net.minecraft.world.entity.animal.Cow prey = new net.minecraft.world.entity.animal.Cow(EntityType.COW, level);
        prey.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(AT.east(1))));
        prey.setNoAi(true);
        level.addFreshEntity(prey);
        fighter.doHurtTarget(prey);
        helper.assertTrue(prey.hasEffect(MobEffects.POISON), "a goblin stab poisons");
        net.minecraft.world.entity.animal.Cow second = new net.minecraft.world.entity.animal.Cow(EntityType.COW, level);
        second.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(AT.west(2))));
        second.setNoAi(true);
        level.addFreshEntity(second);
        LegendsItems.GOBLIN_DAGGER.get().hurtEnemy(new ItemStack(LegendsItems.GOBLIN_DAGGER.get()), second, fighter);
        helper.assertTrue(second.hasEffect(MobEffects.POISON), "so does the dagger in any hand");
        Goblin thrower = goblin(helper, LegendsEntities.FOREST_GOBLIN.get(), AT.north(5), 0, Goblin.Role.THROWER, true);
        thrower.performRangedAttack(prey, 1.0F);
        helper.assertTrue(!level.getEntitiesOfClass(Arrow.class, thrower.getBoundingBox().inflate(4)).isEmpty(), "throwers shoot darts");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void leadersInspireAndRallyTheirOwnTribe(GameTestHelper helper) {
        GoblinLeader chief = goblin(helper, LegendsEntities.GOBLIN_CHIEF.get(), AT, 0, Goblin.Role.FIGHTER, true);
        Goblin kin = goblin(helper, LegendsEntities.FOREST_GOBLIN.get(), AT.east(4), 0, Goblin.Role.FIGHTER, true);
        Goblin rival = goblin(helper, LegendsEntities.FOREST_GOBLIN.get(), AT.west(4), 1, Goblin.Role.FIGHTER, true);
        helper.assertTrue(chief.isLeader() && chief.getMaxHealth() >= 100.0F, "a chief is tough");
        helper.assertTrue(chief.inspire() == 1, "only his own tribe is inspired");
        helper.assertTrue(kin.hasEffect(MobEffects.DAMAGE_BOOST) && !rival.hasEffect(MobEffects.DAMAGE_BOOST), "with Strength");
        ServerPlayer enemy = player(helper, new BlockPos(30, 2, 20));
        helper.assertTrue(chief.rally(enemy) == 1, "the war cry reaches his tribe");
        helper.assertTrue(kin.getTarget() == enemy && rival.getTarget() == null, "and nobody else");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void leadersDropTheirRelics(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (var pair : new Object[][]{{"goblin_chief", LegendsEntities.GOBLIN_CHIEF.get(), LegendsItems.CHIEF_TOTEM.get()},
                {"goblin_king", LegendsEntities.GOBLIN_KING.get(), LegendsItems.KING_CROWN.get()}}) {
            var table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, IafLegends.id("entities/" + pair[0])));
            @SuppressWarnings("unchecked")
            Goblin leader = ((EntityType<Goblin>) pair[1]).create(level);
            leader.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(AT)));
            for (int i = 0; i < 20; i++) {
                LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, leader)
                        .withParameter(LootContextParams.ORIGIN, leader.position())
                        .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic()).create(LootContextParamSets.ENTITY);
                helper.assertTrue(table.getRandomItems(params).stream().anyMatch(d -> d.is((net.minecraft.world.item.Item) pair[2])), pair[0] + " always drops its relic");
            }
        }
        var recipes = level.getRecipeManager().getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING);
        helper.assertTrue(recipes.stream().anyMatch(r -> r.value().getResultItem(level.registryAccess()).is(LegendsItems.GOBLIN_BOMB.get())), "bomb recipe");
        helper.assertTrue(recipes.stream().anyMatch(r -> r.value().getResultItem(level.registryAccess()).is(LegendsItems.GOBLIN_DAGGER.get())), "dagger recipe");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void goblinsClimbOntoTheirMounts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        net.minecraft.world.entity.animal.Wolf wolf = new net.minecraft.world.entity.animal.Wolf(EntityType.WOLF, level);
        wolf.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(AT)));
        wolf.setNoAi(true);
        level.addFreshEntity(wolf);
        Goblin rider = goblin(helper, LegendsEntities.FOREST_GOBLIN.get(), AT, 0, Goblin.Role.FIGHTER, true);
        helper.assertTrue(rider.climbOnto() && rider.getVehicle() == wolf, "the goblin mounts the wolf");
        Goblin second = goblin(helper, LegendsEntities.FOREST_GOBLIN.get(), AT, 0, Goblin.Role.FIGHTER, true);
        helper.assertTrue(!second.climbOnto(), "a wolf carries one rider");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void goblinsSpawnWhereTheirKindLives(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);
        helper.assertTrue(!Goblin.habitatAllows(LegendsEntities.CAVE_GOBLIN.get(), level, pos, level.random),
                "cave goblins never spawn under open sky");
        helper.assertTrue(Goblin.habitatAllows(LegendsEntities.FOREST_GOBLIN.get(), level, pos, level.random),
                "forest goblins do");
        helper.succeed();
    }
}
