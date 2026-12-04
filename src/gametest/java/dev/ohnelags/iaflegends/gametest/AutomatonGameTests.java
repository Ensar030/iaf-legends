package dev.ohnelags.iaflegends.gametest;

import com.mojang.authlib.GameProfile;
import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.automaton.entity.Automaton;
import dev.ohnelags.iaflegends.automaton.entity.AutomatonCreator;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/** The Automatons: the Creator's attacks and phases, his machines, the Control Rod, the loot and the Clockwork Foundry. */
@GameTestHolder("iaf_legends")
@PrefixGameTestTemplate(false)
public final class AutomatonGameTests {
    private static final BlockPos AT = new BlockPos(20, 2, 20);
    private static final AtomicInteger SLOTS = new AtomicInteger();

    private AutomatonGameTests() {
    }

    private static ServerPlayer player(GameTestHelper helper, BlockPos rel) {
        ServerPlayer p = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "automaton_tester"));
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        p.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(rel)));
        return p;
    }

    private static AutomatonCreator creator(GameTestHelper helper, BlockPos rel) {
        AutomatonCreator creator = LegendsEntities.AUTOMATON_CREATOR.get().create(helper.getLevel());
        creator.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(rel)));
        helper.getLevel().addFreshEntity(creator);
        return creator;
    }

    private static Automaton machine(GameTestHelper helper, Automaton.Kind kind, BlockPos rel) {
        Automaton machine = (kind == Automaton.Kind.BARB_WHEEL ? LegendsEntities.BARB_WHEEL : LegendsEntities.BLADESEEKER).get().create(helper.getLevel());
        machine.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(rel)));
        helper.getLevel().addFreshEntity(machine);
        return machine;
    }

    private static LivingEntity dummy(GameTestHelper helper, BlockPos rel) {
        var golem = EntityType.IRON_GOLEM.create(helper.getLevel());
        golem.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(rel)));
        golem.setNoAi(true);
        helper.getLevel().addFreshEntity(golem);
        return golem;
    }

    private static java.util.List<ItemStack> drops(ServerLevel level, LivingEntity entity, String table) {
        var loot = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, IafLegends.id("entities/" + table)));
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, entity)
                .withParameter(LootContextParams.ORIGIN, entity.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic()).create(LootContextParamSets.ENTITY);
        return loot.getRandomItems(params);
    }

    // --- the Creator ---

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void aSleepingCreatorWakesWhenHeIsHit(GameTestHelper helper) {
        AutomatonCreator creator = creator(helper, AT);
        creator.setDormant(true);
        helper.assertTrue(creator.isDormant() && creator.isNoAi(), "he sleeps, his mech does not move");
        creator.hurt(helper.getLevel().damageSources().generic(), 1.0F);
        helper.assertTrue(!creator.isDormant() && !creator.isNoAi(), "wakes at the first blow");
        var tag = new net.minecraft.nbt.CompoundTag();
        creator.setDormant(true);
        creator.addAdditionalSaveData(tag);
        var other = LegendsEntities.AUTOMATON_CREATOR.get().create(helper.getLevel());
        other.readAdditionalSaveData(tag);
        helper.assertTrue(other.isDormant(), "and sleep survives saving");
        creator.discard();
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theSecondPhaseHalvesTheCooldowns(GameTestHelper helper) {
        AutomatonCreator creator = creator(helper, AT);
        helper.assertTrue(!creator.isOverdriven() && creator.cooldown(100) == 100, "at first normal speed");
        creator.setHealth(creator.getMaxHealth() * 0.4F);
        helper.assertTrue(creator.isOverdriven() && creator.cooldown(100) == 50, "under half health twice as fast");
        creator.discard();
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theGatlingFiresFiveArrowsAndEightInTheSecondPhase(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AutomatonCreator creator = creator(helper, AT);
        LivingEntity target = dummy(helper, AT.offset(10, 0, 0));
        AABB box = new AABB(creator.blockPosition()).inflate(30.0);
        int before = level.getEntitiesOfClass(Arrow.class, box).size();
        helper.assertTrue(creator.gatling(target) == 5, "five shots");
        helper.assertTrue(level.getEntitiesOfClass(Arrow.class, box).size() == before + 5, "five arrows are in the air");
        creator.setHealth(creator.getMaxHealth() * 0.3F);
        helper.assertTrue(creator.gatling(target) == 8, "eight when he is overdriven");
        level.getEntitiesOfClass(Arrow.class, box).forEach(Arrow::discard);
        creator.discard();
        target.discard();
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void theStompHurtsOnlyAfterItsWarning(GameTestHelper helper) {
        AutomatonCreator creator = creator(helper, AT);
        LivingEntity golem = dummy(helper, AT.offset(3, 0, 0));
        golem.setOnGround(true); // a mob without AI never falls, so it never touches down by itself
        helper.runAfterDelay(5, () -> {
            float before = golem.getHealth();
            creator.startStomp();
            helper.assertTrue(creator.isStomping(), "the leg rises");
            helper.runAfterDelay(AutomatonCreator.STOMP_DELAY - 8, () -> helper.assertTrue(golem.getHealth() == before, "no harm during the warning"));
            helper.runAfterDelay(AutomatonCreator.STOMP_DELAY + 8, () -> {
                helper.assertTrue(golem.getHealth() < before, "then the ground shakes: " + golem.getHealth());
                helper.assertTrue(!creator.isStomping(), "and it is over");
                creator.discard();
                golem.discard();
                helper.succeed();
            });
        });
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void theCreatorBuildsAtMostFiveMachinesAndTheyFallSilentWithHim(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AutomatonCreator creator = creator(helper, AT);
        LivingEntity target = dummy(helper, AT.offset(8, 0, 0));
        int made = 0;
        for (int i = 0; i < 4; i++) {
            made += creator.summonMachines(target);
        }
        helper.assertTrue(made == AutomatonCreator.MAX_MACHINES && creator.machinesNear() == AutomatonCreator.MAX_MACHINES, "never more than five: " + made);
        var machines = level.getEntitiesOfClass(Automaton.class, creator.getBoundingBox().inflate(20.0), e -> creator.getUUID().equals(e.master()));
        helper.assertTrue(machines.stream().anyMatch(m -> m.kind() == Automaton.Kind.BLADESEEKER)
                && machines.stream().anyMatch(m -> m.kind() == Automaton.Kind.BARB_WHEEL), "both kinds");
        creator.die(level.damageSources().generic());
        helper.assertTrue(machines.stream().allMatch(net.minecraft.world.entity.Entity::isRemoved), "they stop with the maker");
        target.discard();
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void theCreatorAndHisMachinesNeverFightEachOther(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AutomatonCreator creator = creator(helper, AT);
        Automaton minion = machine(helper, Automaton.Kind.BLADESEEKER, AT.offset(4, 0, 0));
        minion.setMaster(creator.getUUID());
        Arrow stray = new Arrow(level, creator, new ItemStack(net.minecraft.world.item.Items.ARROW), null);
        float machineHealth = minion.getHealth();
        float creatorHealth = creator.getHealth();
        helper.assertTrue(!minion.hurt(level.damageSources().arrow(stray, creator), 5.0F) && minion.getHealth() == machineHealth, "his arrow does not hurt his machine");
        helper.assertTrue(!creator.hurt(level.damageSources().mobAttack(minion), 5.0F) && creator.getHealth() == creatorHealth, "nor a machine its maker");
        helper.assertTrue(!minion.canAttack(creator) && !creator.canAttack(minion), "so neither ever picks the other as a target");
        ServerPlayer p = player(helper, AT.offset(2, 0, 2));
        Automaton mine = machine(helper, Automaton.Kind.BARB_WHEEL, AT.offset(0, 0, 4));
        mine.setOwner(p.getUUID());
        helper.assertTrue(creator.canAttack(mine) && mine.canAttack(creator) && mine.canAttack(minion), "a machine of the player fights the Creator and his side");
        helper.assertTrue(creator.canAttack(p) && minion.canAttack(p) && !mine.canAttack(p), "and the player is prey for the Creator but never for his own machine");
        creator.discard();
        minion.discard();
        mine.discard();
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void aMachinesArrowsFlyThroughItsFriends(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = player(helper, AT.offset(2, 0, 2));
        Automaton mine = machine(helper, Automaton.Kind.BARB_WHEEL, AT);
        mine.setOwner(p.getUUID());
        Arrow arrow = new Arrow(level, mine, new ItemStack(net.minecraft.world.item.Items.ARROW), null);
        var onOwner = new net.neoforged.neoforge.event.entity.ProjectileImpactEvent(arrow, new net.minecraft.world.phys.EntityHitResult(p));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(onOwner);
        helper.assertTrue(onOwner.isCanceled(), "its arrow does not hit its owner");
        LivingEntity stranger = dummy(helper, AT.offset(5, 0, 0));
        var onStranger = new net.neoforged.neoforge.event.entity.ProjectileImpactEvent(arrow, new net.minecraft.world.phys.EntityHitResult(stranger));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(onStranger);
        helper.assertTrue(!onStranger.isCanceled(), "but a stranger is hit");
        mine.discard();
        stranger.discard();
        helper.succeed();
    }

    // --- the machines and the Control Rod ---

    @GameTest(template = "arena", timeoutTicks = 160)
    public static void aMachineWithoutItsMakerShutsDown(GameTestHelper helper) {
        Automaton machine = machine(helper, Automaton.Kind.BLADESEEKER, AT);
        machine.setMaster(UUID.randomUUID());
        helper.runAfterDelay(30, () -> helper.assertTrue(!machine.isRemoved(), "not at once: the maker may only be loading"));
        helper.runAfterDelay(125, () -> {
            helper.assertTrue(machine.isRemoved(), "no maker for five seconds, no machine");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void theControlRodTakesOverAndFreesAMachine(GameTestHelper helper) {
        ServerPlayer p = player(helper, AT.offset(2, 0, 0));
        Automaton machine = machine(helper, Automaton.Kind.BARB_WHEEL, AT);
        machine.setMaster(UUID.randomUUID());
        machine.hurt(helper.getLevel().damageSources().generic(), 10.0F);
        ItemStack rod = new ItemStack(LegendsItems.CONTROL_ROD.get());
        p.setItemInHand(InteractionHand.MAIN_HAND, rod);
        rod.getItem().interactLivingEntity(rod, p, machine, InteractionHand.MAIN_HAND);
        helper.assertTrue(p.getUUID().equals(machine.owner()) && machine.master() == null, "it is yours and no longer his");
        helper.assertTrue(machine.getHealth() == machine.getMaxHealth(), "and repaired");
        helper.assertTrue(rod.getDamageValue() == 1, "the rod wears");
        helper.assertTrue(!machine.canAttack(p), "it never turns on its owner");
        Automaton second = machine(helper, Automaton.Kind.BLADESEEKER, AT.offset(0, 0, 3));
        rod.getItem().interactLivingEntity(rod, p, second, InteractionHand.MAIN_HAND);
        helper.assertTrue(!machine.canAttack(second) && !second.canAttack(machine), "machines of one owner spare each other");
        helper.assertTrue(machine.canAttack(dummy(helper, AT.offset(5, 0, 0))), "but not every monster is spared");
        p.setShiftKeyDown(true);
        rod.getItem().interactLivingEntity(rod, p, machine, InteractionHand.MAIN_HAND);
        helper.assertTrue(!machine.isOwned(), "sneaking sets it free");
        machine.discard();
        second.discard();
        helper.succeed();
    }

    // --- loot ---

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theCreatorDropsHisCoreAndGearsAtEveryKill(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AutomatonCreator creator = creator(helper, AT);
        Automaton wheel = machine(helper, Automaton.Kind.BARB_WHEEL, AT.offset(4, 0, 0));
        boolean gear = false;
        for (int i = 0; i < 20; i++) {
            var loot = drops(level, creator, "automaton_creator");
            helper.assertTrue(loot.stream().anyMatch(d -> d.is(LegendsItems.AUTOMATON_CORE.get())), "the core at every kill");
            helper.assertTrue(loot.stream().anyMatch(d -> d.is(LegendsItems.CLOCKWORK_GEAR.get())), "and gears");
            gear |= drops(level, wheel, "barb_wheel").stream().anyMatch(d -> d.is(LegendsItems.CLOCKWORK_GEAR.get()));
        }
        helper.assertTrue(gear, "the machines sometimes leave a gear");
        creator.discard();
        wheel.discard();
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theControlRodHasItsRecipe(GameTestHelper helper) {
        var recipes = helper.getLevel().getServer().getRecipeManager();
        boolean found = recipes.getRecipes().stream().anyMatch(h -> h.value().getResultItem(helper.getLevel().registryAccess()).is(LegendsItems.CONTROL_ROD.get()));
        helper.assertTrue(found, "a recipe makes the rod");
        helper.succeed();
    }

    // --- the foundry ---

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void theFoundryHasItsSleeperGuardsAndChests(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = new BlockPos(3000 + SLOTS.getAndIncrement() * 64, 120, 3000);
        for (int dx = -1; dx <= 3; dx++) {
            for (int dz = -1; dz <= 3; dz++) {
                level.getChunk((origin.getX() >> 4) + dx, (origin.getZ() >> 4) + dz);
            }
        }
        var template = level.getStructureManager().get(IafLegends.id("clockwork_foundry"));
        helper.assertTrue(template.isPresent(), "the template loads");
        var settings = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings();
        helper.assertTrue(template.get().placeInWorld(level, origin, origin, settings, RandomSource.create(5), 2), "and is placed");
        AABB box = new AABB(origin).inflate(40.0);
        var creators = level.getEntitiesOfClass(AutomatonCreator.class, box);
        helper.assertTrue(creators.size() == 1 && creators.get(0).isDormant() && creators.get(0).isNoAi(), "one Creator sleeps on the dais");
        helper.assertTrue(level.getEntitiesOfClass(Automaton.class, box).size() == 5, "five guards stand around");
        int chests = 0;
        for (BlockPos pos : BlockPos.betweenClosed(origin, origin.offset(32, 12, 32))) {
            if (level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity) {
                chests++;
            }
        }
        helper.assertTrue(chests == 3, "three chests hold the spoils: " + chests);
        helper.assertTrue(!level.getBlockState(origin.offset(16, 10, 13)).isAir(), "the hall has its roof");
        level.getEntitiesOfClass(LivingEntity.class, box, e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(net.minecraft.world.entity.Entity::discard);
        helper.succeed();
    }
}
