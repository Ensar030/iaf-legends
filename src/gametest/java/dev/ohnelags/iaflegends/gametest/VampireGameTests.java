package dev.ohnelags.iaflegends.gametest;

import com.iafenvoy.iceandfire.registry.IafItems;
import com.mojang.authlib.GameProfile;
import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.registry.LegendsEffects;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import dev.ohnelags.iaflegends.vampire.VampireEvents;
import dev.ohnelags.iaflegends.vampire.VampireLogic;
import dev.ohnelags.iaflegends.vampire.entity.CastleVampire;
import dev.ohnelags.iaflegends.vampire.entity.CaveVampire;
import dev.ohnelags.iaflegends.vampire.entity.VampireLord;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** Vampires, their bane and their loot. Everything runs through the entities' own methods (never the world clock). */
@GameTestHolder("iaf_legends")
@PrefixGameTestTemplate(false)
public final class VampireGameTests {
    private static final BlockPos AT = new BlockPos(20, 2, 20);

    private VampireGameTests() {
    }

    private static ServerPlayer player(GameTestHelper helper, BlockPos rel) {
        ServerPlayer p = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "vampire_tester"));
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            p.setItemSlot(slot, ItemStack.EMPTY);
        }
        p.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(rel)));
        return p;
    }

    private static <T extends Mob> T spawn(GameTestHelper helper, net.minecraft.world.entity.EntityType<T> type, BlockPos rel) {
        T mob = type.create(helper.getLevel());
        mob.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(rel)));
        mob.setNoAi(true);
        helper.getLevel().addFreshEntity(mob);
        return mob;
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void garlicAndTheCloakKeepVampiresAway(GameTestHelper helper) {
        ServerPlayer plain = player(helper, new BlockPos(5, 2, 5));
        helper.assertTrue(!VampireLogic.isProtected(plain), "an ordinary player is prey");
        ServerPlayer garlic = player(helper, new BlockPos(6, 2, 5));
        garlic.getInventory().add(new ItemStack(LegendsItems.GARLIC.get()));
        helper.assertTrue(VampireLogic.isProtected(garlic), "garlic in the pack protects");
        ServerPlayer cloaked = player(helper, new BlockPos(7, 2, 5));
        cloaked.setItemSlot(EquipmentSlot.CHEST, new ItemStack(LegendsItems.VAMPIRE_CLOAK.get()));
        helper.assertTrue(VampireLogic.isProtected(cloaked), "the cloak protects");
        CastleVampire vampire = spawn(helper, LegendsEntities.CASTLE_VAMPIRE.get(), AT);
        LivingChangeTargetEvent refused = new LivingChangeTargetEvent(vampire, garlic, LivingChangeTargetEvent.LivingTargetType.MOB_TARGET);
        VampireEvents.onChangeTarget(refused);
        helper.assertTrue(refused.isCanceled(), "a vampire does not turn on the garlic carrier");
        LivingChangeTargetEvent allowed = new LivingChangeTargetEvent(vampire, plain, LivingChangeTargetEvent.LivingTargetType.MOB_TARGET);
        VampireEvents.onChangeTarget(allowed);
        helper.assertTrue(!allowed.isCanceled(), "but it does turn on everyone else");
        vampire.hurt(helper.getLevel().damageSources().playerAttack(garlic), 1.0F);
        helper.assertTrue(vampire.getLastHurtByMob() == garlic, "the garlic carrier hit the vampire");
        LivingChangeTargetEvent revenge = new LivingChangeTargetEvent(vampire, garlic, LivingChangeTargetEvent.LivingTargetType.MOB_TARGET);
        VampireEvents.onChangeTarget(revenge);
        helper.assertTrue(!revenge.isCanceled(), "unless the carrier attacked it first");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void silverBurnsVampires(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CaveVampire vampire = spawn(helper, LegendsEntities.CAVE_VAMPIRE.get(), AT);
        ServerPlayer silver = player(helper, new BlockPos(5, 2, 5));
        silver.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(IafItems.SILVER_SWORD.get()));
        float before = vampire.getHealth();
        vampire.hurt(level.damageSources().playerAttack(silver), 6.0F);
        float silverLoss = before - vampire.getHealth();
        ServerPlayer iron = player(helper, new BlockPos(6, 2, 5));
        iron.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        vampire.setHealth(24.0F);
        vampire.invulnerableTime = 0;
        vampire.hurt(level.damageSources().playerAttack(iron), 6.0F);
        float ironLoss = 24.0F - vampire.getHealth();
        helper.assertTrue(Math.abs(ironLoss - 6.0F) < 0.01F, "iron is nothing special: " + ironLoss);
        helper.assertTrue(Math.abs(silverLoss - 9.0F) < 0.01F, "silver does one and a half times the damage: " + silverLoss);
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void biteHealsTheVampire(GameTestHelper helper) {
        CastleVampire vampire = spawn(helper, LegendsEntities.CASTLE_VAMPIRE.get(), AT);
        Zombie prey = new Zombie(helper.getLevel());
        prey.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(AT.east(1))));
        prey.setNoAi(true);
        helper.getLevel().addFreshEntity(prey);
        vampire.setHealth(10.0F);
        float before = prey.getHealth();
        helper.assertTrue(vampire.doHurtTarget(prey), "the bite lands");
        helper.assertTrue(prey.getHealth() < before, "and hurts");
        helper.assertTrue(vampire.getHealth() > 10.0F, "and heals the vampire: " + vampire.getHealth());
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void vialAndBladeGiveBloodBack(GameTestHelper helper) {
        ServerPlayer drinker = player(helper, new BlockPos(5, 2, 5));
        ItemStack vial = new ItemStack(LegendsItems.VIAL_OF_BLOOD.get());
        drinker.getInventory().add(vial);
        LegendsItems.VIAL_OF_BLOOD.get().finishUsingItem(vial, helper.getLevel(), drinker);
        helper.assertTrue(drinker.hasEffect(LegendsEffects.BLOODLUST), "the vial gives bloodlust");
        helper.assertTrue(drinker.getInventory().contains(new ItemStack(Items.GLASS_BOTTLE)) || vial.isEmpty(), "and leaves a bottle");
        ServerPlayer wielder = player(helper, new BlockPos(6, 2, 5));
        wielder.setHealth(10.0F);
        Zombie prey = new Zombie(helper.getLevel());
        helper.getLevel().addFreshEntity(prey);
        ItemStack blade = new ItemStack(LegendsItems.SANGUINE_BLADE.get());
        LegendsItems.SANGUINE_BLADE.get().hurtEnemy(blade, prey, wielder);
        helper.assertTrue(wielder.getHealth() > 10.0F, "the Sanguine Blade heals its wielder");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theLordDrainsAndSummons(GameTestHelper helper) {
        VampireLord lord = spawn(helper, LegendsEntities.VAMPIRE_LORD.get(), AT);
        lord.setHealth(200.0F);
        Zombie prey = new Zombie(helper.getLevel());
        prey.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(AT.east(3))));
        prey.setNoAi(true);
        helper.getLevel().addFreshEntity(prey);
        helper.assertTrue(lord.drain() == 1, "he drains the zombie");
        helper.assertTrue(lord.getHealth() > 200.0F, "and heals by it");
        int first = lord.summonBats();
        helper.assertTrue(first == 3, "he calls three cave vampires: " + first);
        int second = lord.summonBats();
        helper.assertTrue(first + second <= VampireLord.MAX_SWARM, "but never more than the swarm limit");
        helper.assertTrue(!lord.isEnraged(), "healthy lords are not enraged");
        lord.setHealth(lord.getMaxHealth() * 0.4F);
        helper.assertTrue(lord.isEnraged(), "below half health he is");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void vampiresBlinkAndCharm(GameTestHelper helper) {
        CastleVampire vampire = spawn(helper, LegendsEntities.CASTLE_VAMPIRE.get(), new BlockPos(5, 2, 5));
        ServerPlayer prey = player(helper, new BlockPos(25, 2, 25));
        helper.assertTrue(vampire.blink(prey), "the vampire finds room next to its prey");
        helper.assertTrue(vampire.position().distanceTo(prey.position()) < 3.5, "and steps out right beside it");
        ServerPlayer far = player(helper, new BlockPos(30, 2, 5));
        vampire.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(20, 2, 5))));
        vampire.charm(far);
        helper.assertTrue(far.getDeltaMovement().x < -0.3, "the stare drags the victim towards the vampire: " + far.getDeltaMovement());
        far.setDeltaMovement(Vec3.ZERO);
        far.getInventory().add(new ItemStack(LegendsItems.GARLIC.get()));
        vampire.charm(far);
        helper.assertTrue(far.getDeltaMovement().equals(Vec3.ZERO), "but not a garlic carrier");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void aCaveVampireHuntsOnTheWing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CaveVampire vampire = LegendsEntities.CAVE_VAMPIRE.get().create(level);
        vampire.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(10, 5, 10))));
        level.addFreshEntity(vampire);
        Zombie prey = new Zombie(level);
        prey.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(16, 5, 10))));
        prey.setNoAi(true);
        level.addFreshEntity(prey);
        vampire.setTarget(prey);
        double start = vampire.distanceTo(prey);
        float health = prey.getHealth();
        for (int t = 0; t < 120; t++) {
            vampire.tick();
        }
        helper.assertTrue(vampire.distanceTo(prey) < start - 1.0 || prey.getHealth() < health, "it flies at its prey and bites");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void caveVampiresOnlyHauntTheDark(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(AT);
        helper.assertTrue(CaveVampire.checkSpawnRules(LegendsEntities.CAVE_VAMPIRE.get(), level, MobSpawnType.SPAWN_EGG, pos, level.random),
                "an egg always works");
        helper.assertTrue(!CaveVampire.checkSpawnRules(LegendsEntities.CAVE_VAMPIRE.get(), level, MobSpawnType.NATURAL, pos, level.random),
                "nothing spawns naturally under open sky");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theLordDropsHisTreasures(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, IafLegends.id("entities/vampire_lord")));
        VampireLord lord = LegendsEntities.VAMPIRE_LORD.get().create(level);
        lord.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(AT)));
        int blade = 0;
        int cloak = 0;
        for (int i = 0; i < 200; i++) {
            LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, lord)
                    .withParameter(LootContextParams.ORIGIN, lord.position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic()).create(LootContextParamSets.ENTITY);
            var drops = table.getRandomItems(params);
            helper.assertTrue(drops.stream().anyMatch(d -> d.is(LegendsItems.VAMPIRE_FANG.get())), "fangs always");
            helper.assertTrue(drops.stream().anyMatch(d -> d.is(LegendsItems.VIAL_OF_BLOOD.get())), "and blood");
            blade += drops.stream().anyMatch(d -> d.is(LegendsItems.SANGUINE_BLADE.get())) ? 1 : 0;
            cloak += drops.stream().anyMatch(d -> d.is(LegendsItems.VAMPIRE_CLOAK.get())) ? 1 : 0;
        }
        helper.assertTrue(blade > 40 && blade < 120 && cloak > 40 && cloak < 120, "blade and cloak drop about 40% of the time: " + blade + "/" + cloak);
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theCloakAndBannerCanBeCrafted(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var recipes = level.getRecipeManager().getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING);
        helper.assertTrue(recipes.stream().anyMatch(r -> r.value().getResultItem(level.registryAccess()).is(LegendsItems.VAMPIRE_CLOAK.get())), "cloak recipe");
        helper.assertTrue(recipes.stream().anyMatch(r -> r.value().getResultItem(level.registryAccess()).is(LegendsItems.VAMPIRE_BANNER_PATTERN.get())), "banner recipe");
        helper.succeed();
    }
}
