package dev.ohnelags.iaflegends.gametest;

import com.iafenvoy.iceandfire.registry.IafItems;
import com.mojang.authlib.GameProfile;
import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.registry.LegendsBlocks;
import dev.ohnelags.iaflegends.registry.LegendsEffects;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import dev.ohnelags.iaflegends.werewolf.LycanEvents;
import dev.ohnelags.iaflegends.werewolf.Lycanthropy;
import dev.ohnelags.iaflegends.werewolf.SilverWeapons;
import dev.ohnelags.iaflegends.werewolf.entity.Werewolf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** The werewolf and the curse (not shipped). Never touches the world clock: tests run side by side. */
@GameTestHolder("iaf_legends")
@PrefixGameTestTemplate(false)
public final class WerewolfGameTests {
    private WerewolfGameTests() {
    }

    /** A survival fake player of its own, with a clean inventory and no curse. */
    private static ServerPlayer player(GameTestHelper helper, String name, BlockPos rel) {
        ServerPlayer p = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), name));
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            p.setItemSlot(slot, ItemStack.EMPTY);
        }
        p.moveTo(helper.absoluteVec(net.minecraft.world.phys.Vec3.atBottomCenterOf(rel)));
        LycanEvents.set(p, Lycanthropy.NONE);
        LycanEvents.applyForm(p, false);
        return p;
    }

    private static Werewolf werewolf(GameTestHelper helper, BlockPos rel, boolean wolf) {
        Werewolf w = LegendsEntities.WEREWOLF.get().create(helper.getLevel());
        w.moveTo(helper.absoluteVec(net.minecraft.world.phys.Vec3.atBottomCenterOf(rel)));
        w.setNoAi(true);
        w.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(w.blockPosition()), MobSpawnType.SPAWN_EGG, null);
        w.setTransformed(wolf);
        helper.getLevel().addFreshEntity(w);
        return w;
    }

    private static float loss(LivingEntity target, ServerPlayer attacker, ServerLevel level, float damage) {
        float before = target.getHealth();
        target.invulnerableTime = 0;
        target.hurt(level.damageSources().playerAttack(attacker), damage);
        return before - target.getHealth();
    }

    // --- the curse's schedule: pure ---

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void theCurseFollowsTheNightsOnce(GameTestHelper helper) {
        helper.assertTrue(!Lycanthropy.isNight(12999) && Lycanthropy.isNight(13000) && Lycanthropy.isNight(22999) && !Lycanthropy.isNight(23000),
                "night runs from 13000 to 22999");
        helper.assertTrue(Lycanthropy.isNight(24000 * 5 + 15000) && !Lycanthropy.isNight(24000 * 5 + 6000), "night repeats every day");

        Lycanthropy healthy = Lycanthropy.NONE;
        helper.assertTrue(healthy.step(15000, true) == healthy, "a healthy player never changes");
        Lycanthropy infected = healthy.infect();
        helper.assertTrue(infected.infected() && !infected.transformed() && infected.infect() == infected, "infection");
        helper.assertTrue(infected.step(6000, true) == infected, "an infected player is human by day");

        Lycanthropy wolf = infected.step(15000, true);
        helper.assertTrue(wolf.transformed() && !wolf.manual() && wolf.lastNight() == 0, "the night turns the infected: " + wolf);
        helper.assertTrue(wolf.step(20000, true) == wolf, "stays a wolf through the night");
        Lycanthropy dawn = wolf.step(24000 + 6000, true);
        helper.assertTrue(!dawn.transformed() && dawn.infected(), "dawn ends the change");
        helper.assertTrue(dawn.step(24000 + 15000, true).transformed(), "the next night turns them again");

        // a night changes you once: whoever turned back (amulet key) is not forced a second time
        Lycanthropy back = wolf.toggle(true);
        helper.assertTrue(!back.transformed() && back.step(21000, true) == back, "no second change in the same night");

        // no cycle in dimensions with a fixed time
        helper.assertTrue(infected.step(15000, false) == infected, "the curse rests without a day cycle");
        helper.assertTrue(!wolf.step(15000, false).transformed(), "an automatic change ends where there is no cycle");
        Lycanthropy chosen = infected.toggle(true);
        helper.assertTrue(chosen.transformed() && chosen.manual() && chosen.step(6000, true) == chosen && chosen.step(15000, false) == chosen,
                "a form chosen with the amulet stays until it is changed back");
        helper.assertTrue(infected.toggle(false) == infected && healthy.toggle(false) == healthy, "no amulet: no change");
        helper.assertTrue(healthy.toggle(true).transformed(), "the amulet alone is enough");
        helper.assertTrue(chosen.toggle(true).transformed() == false, "the key switches back");

        // sync and save round trip
        var buf = io.netty.buffer.Unpooled.buffer();
        Lycanthropy.STREAM_CODEC.encode(buf, wolf);
        helper.assertTrue(Lycanthropy.STREAM_CODEC.decode(buf).equals(wolf), "network round trip");
        var nbt = Lycanthropy.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, wolf).getOrThrow();
        helper.assertTrue(Lycanthropy.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, nbt).getOrThrow().equals(wolf), "save round trip");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void dimensionsWithAFixedTimeHaveNoCycle(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        helper.assertTrue(Lycanthropy.cycleRunsIn(helper.getLevel()), "the gametest overworld has a cycle");
        for (ResourceKey<Level> key : java.util.List.of(Level.NETHER, Level.END)) {
            ServerLevel level = server.getLevel(key);
            if (level != null) {
                helper.assertTrue(!Lycanthropy.cycleRunsIn(level), key.location() + " must have no cycle");
            }
        }
        helper.succeed();
    }

    // --- silver ---

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void silverToolsAreSilverAndNothingElseIs(GameTestHelper helper) {
        ServerPlayer p = player(helper, "silver_test", new BlockPos(5, 2, 5));
        for (var silver : java.util.List.of(IafItems.SILVER_SWORD, IafItems.SILVER_AXE, IafItems.SILVER_PICKAXE, IafItems.SILVER_SHOVEL, IafItems.SILVER_HOE)) {
            helper.assertTrue(SilverWeapons.isSilver(new ItemStack(silver.get())), silver.getId() + " must count as silver");
        }
        helper.assertTrue(!SilverWeapons.isSilver(new ItemStack(Items.IRON_SWORD)) && !SilverWeapons.isSilver(new ItemStack(Items.GOLDEN_SWORD)), "iron and gold are not silver");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(IafItems.SILVER_SWORD.get()));
        helper.assertTrue(SilverWeapons.isSilverHit(helper.getLevel().damageSources().playerAttack(p)), "a blow with a silver sword is silver");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        helper.assertTrue(!SilverWeapons.isSilverHit(helper.getLevel().damageSources().playerAttack(p)), "iron is not");
        helper.assertTrue(!SilverWeapons.isSilverHit(helper.getLevel().damageSources().magic()), "magic is not");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void aWerewolfBleedsOnlyFromSilverAndTheHermitIsOnlyAMan(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = player(helper, "hunter", new BlockPos(5, 2, 5));
        Werewolf silverTarget = werewolf(helper, new BlockPos(10, 2, 10), true);
        Werewolf ironTarget = werewolf(helper, new BlockPos(14, 2, 10), true);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(IafItems.SILVER_SWORD.get()));
        float silverLoss = loss(silverTarget, p, level, 10.0F);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        float ironLoss = loss(ironTarget, p, level, 10.0F);
        helper.assertTrue(silverLoss > 4.0F, "silver must hurt properly: " + silverLoss);
        helper.assertTrue(ironLoss > 0.0F && ironLoss < silverLoss * 0.4F, "iron must barely scratch: " + ironLoss + " vs " + silverLoss);

        // the hermit: a man, until the first blow unmasks it
        Werewolf hermit = werewolf(helper, new BlockPos(18, 2, 10), false);
        helper.assertTrue(!hermit.isTransformed(), "setup: hermit form");
        float hermitLoss = loss(hermit, p, level, 10.0F);
        helper.assertTrue(hermitLoss >= ironLoss * 2.0F, "the first blow lands on a man: " + hermitLoss + " vs " + ironLoss);
        helper.assertTrue(hermit.isTransformed() && hermit.isEnraged(), "the blow unmasks it");
        helper.assertTrue(loss(hermit, p, level, 10.0F) < hermitLoss * 0.5F, "unmasked, iron barely hurts");
        helper.assertTrue(hermit.getDimensions(hermit.getPose()).height() > 2.2F, "the wolf is taller than the hermit");
        helper.assertTrue(hermit.getAttributeValue(Attributes.ATTACK_DAMAGE) >= 9.0, "the wolf hits hard: " + hermit.getAttributeValue(Attributes.ATTACK_DAMAGE));
        hermit.setTransformed(false);
        helper.assertTrue(hermit.getAttributeValue(Attributes.ATTACK_DAMAGE) < 4.0 && hermit.getDimensions(hermit.getPose()).height() < 2.0F,
                "back to the hermit: stats and size follow");
        for (Werewolf w : new Werewolf[]{silverTarget, ironTarget, hermit}) {
            w.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 20)
    public static void aMobWithASilverSwordDealsASilverBlow(GameTestHelper helper) {
        // in singleplayer a mob is the only one who can end the curse, so its blow must count
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(5, 2, 5));
        zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(IafItems.SILVER_SWORD.get()));
        helper.assertTrue(SilverWeapons.isSilverHit(helper.getLevel().damageSources().mobAttack(zombie)), "a zombie with a silver sword");
        zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        helper.assertTrue(!SilverWeapons.isSilverHit(helper.getLevel().damageSources().mobAttack(zombie)), "a zombie with an iron sword");
        zombie.discard();
        helper.succeed();
    }

    // --- bite, infection, cure ---

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void aBiteInfectsUnlessWolfsbaneWardsItOff(GameTestHelper helper) {
        double before = LegendsConfig.INFECTION_CHANCE.get();
        try {
            LegendsConfig.INFECTION_CHANCE.set(1.0);
            ServerPlayer bitten = player(helper, "bitten", new BlockPos(5, 2, 5));
            helper.assertTrue(LycanEvents.tryInfect(bitten, 1.0) && LycanEvents.get(bitten).infected(), "chance 1: the bite infects");

            ServerPlayer warded = player(helper, "warded", new BlockPos(8, 2, 5));
            warded.addEffect(new MobEffectInstance(LegendsEffects.WOLFSBANE, 600));
            helper.assertTrue(!LycanEvents.tryInfect(warded, 1.0) && !LycanEvents.get(warded).infected(), "wolfsbane wards off the curse");

            ServerPlayer creative = player(helper, "creative", new BlockPos(11, 2, 5));
            creative.setGameMode(GameType.CREATIVE);
            helper.assertTrue(!LycanEvents.tryInfect(creative, 1.0), "creative players are immune");

            LegendsConfig.INFECTION_CHANCE.set(0.0);
            ServerPlayer lucky = player(helper, "lucky", new BlockPos(14, 2, 5));
            helper.assertTrue(!LycanEvents.tryInfect(lucky, 1.0), "chance 0: no infection");

            // a real bite of a wolf-form werewolf
            LegendsConfig.INFECTION_CHANCE.set(1.0);
            ServerPlayer victim = player(helper, "victim", new BlockPos(17, 2, 5));
            // (fake players are invulnerable, so a blow never "lands" on them: the bite's effect is called directly)
            Werewolf wolf = werewolf(helper, new BlockPos(17, 2, 6), true);
            wolf.afterBite(victim);
            helper.assertTrue(LycanEvents.get(victim).infected(), "the werewolf's bite passes the curse");
            wolf.discard();
        } finally {
            LegendsConfig.INFECTION_CHANCE.set(before);
        }
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void onlyDyingBySilverCuresAndTheCurseSurvivesOtherDeaths(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer killer = player(helper, "killer", new BlockPos(5, 2, 5));

        ServerPlayer silverVictim = player(helper, "silver_victim", new BlockPos(9, 2, 5));
        LycanEvents.set(silverVictim, new Lycanthropy(true, true, false, 3));
        killer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(IafItems.SILVER_SWORD.get()));
        LycanEvents.onDeath(new LivingDeathEvent(silverVictim, level.damageSources().playerAttack(killer)));
        helper.assertTrue(LycanEvents.get(silverVictim).equals(Lycanthropy.NONE), "a silver death cures: " + LycanEvents.get(silverVictim));

        ServerPlayer ironVictim = player(helper, "iron_victim", new BlockPos(13, 2, 5));
        LycanEvents.set(ironVictim, new Lycanthropy(true, true, false, 3));
        killer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        LycanEvents.onDeath(new LivingDeathEvent(ironVictim, level.damageSources().playerAttack(killer)));
        helper.assertTrue(LycanEvents.get(ironVictim).infected(), "any other death keeps the curse");

        // the respawn copies the curse (copyOnDeath) - and a cure done before it is not undone
        ServerPlayer reborn = player(helper, "reborn", new BlockPos(17, 2, 5));
        reborn.restoreFrom(ironVictim, false);
        helper.assertTrue(LycanEvents.get(reborn).infected(), "the curse is carried over to the respawned player");
        ServerPlayer rebornCured = player(helper, "reborn_cured", new BlockPos(21, 2, 5));
        rebornCured.restoreFrom(silverVictim, false);
        helper.assertTrue(!LycanEvents.get(rebornCured).infected(), "the cure is carried over, too");

        helper.succeed();
    }

    // --- the change and the berserker ---

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void theWolfFormGivesPowerAndEndsCleanly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = player(helper, "wolf", new BlockPos(5, 2, 5));
        double baseDamage = p.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double baseSpeed = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        LycanEvents.set(p, new Lycanthropy(true, true, true, 0)); // chosen form: independent of the clock
        LycanEvents.tickSecond(level, p);
        helper.assertTrue(p.getAttributeValue(Attributes.ATTACK_DAMAGE) >= baseDamage + 3.9, "claws");
        helper.assertTrue(p.getAttributeValue(Attributes.MOVEMENT_SPEED) > baseSpeed * 1.2, "speed");
        helper.assertTrue(p.getAttributeValue(Attributes.SCALE) == 1.0 && p.getBbHeight() < 2.0F,
                "no size buff: a wolf must still fit through a two-block doorway, height " + p.getBbHeight());
        helper.assertTrue(p.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION), "night vision");
        LycanEvents.tickSecond(level, p);
        helper.assertTrue(p.getAttributeValue(Attributes.ATTACK_DAMAGE) < baseDamage + 4.1, "buffs must not stack");

        LycanEvents.set(p, Lycanthropy.NONE); // cured
        LycanEvents.tickSecond(level, p);
        helper.assertTrue(p.getAttributeValue(Attributes.ATTACK_DAMAGE) == baseDamage && p.getAttributeValue(Attributes.MOVEMENT_SPEED) == baseSpeed
                && p.getAttributeValue(Attributes.SCALE) == 1.0, "the buffs end with the curse");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void withoutAnAmuletTheWolfClawsEverythingAndCannotUseItems(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = player(helper, "berserker", new BlockPos(20, 2, 20));
        LycanEvents.set(p, new Lycanthropy(true, true, true, 0));
        helper.assertTrue(LycanEvents.isBerserk(p), "no amulet: berserk");

        Cow cow = helper.spawn(EntityType.COW, new BlockPos(20, 2, 22));
        cow.setNoAi(true);
        Wolf pet = helper.spawn(EntityType.WOLF, new BlockPos(18, 2, 20));
        pet.setTame(true, false);
        pet.setOwnerUUID(p.getUUID());
        ServerPlayer spectator = player(helper, "spectator", new BlockPos(20, 2, 18));
        spectator.setGameMode(GameType.CREATIVE);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, cow.position());
        LivingEntity struck = LycanEvents.berserkStrike(level, p);
        helper.assertTrue(struck == cow && cow.getHealth() < cow.getMaxHealth(), "the nearest creature is clawed: " + struck);
        // who may be a target, tested directly (fake players cannot be hurt, so "health unchanged" would prove nothing)
        ArmorStand stand = helper.spawn(EntityType.ARMOR_STAND, new BlockPos(22, 2, 20));
        helper.assertTrue(LycanEvents.isValidTarget(p, cow), "a cow is a target");
        helper.assertTrue(!LycanEvents.isValidTarget(p, pet), "the player's own pet is spared");
        helper.assertTrue(!LycanEvents.isValidTarget(p, spectator), "creative players are spared");
        helper.assertTrue(!LycanEvents.isValidTarget(p, stand), "armour stands are spared");
        helper.assertTrue(!LycanEvents.isValidTarget(p, p), "never itself");

        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        var useSword = new PlayerInteractEvent.RightClickItem(p, InteractionHand.MAIN_HAND);
        LycanEvents.onRightClickItem(useSword);
        helper.assertTrue(useSword.isCanceled(), "items cannot be used");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
        var eat = new PlayerInteractEvent.RightClickItem(p, InteractionHand.MAIN_HAND);
        LycanEvents.onRightClickItem(eat);
        helper.assertTrue(!eat.isCanceled(), "but the wolf may still eat");
        var swing = new AttackEntityEvent(p, cow);
        LycanEvents.onAttack(swing);
        helper.assertTrue(swing.isCanceled(), "attacks with held items become claw strikes");

        p.getInventory().add(new ItemStack(LegendsItems.WOLF_AMULET.get()));
        helper.assertTrue(!LycanEvents.isBerserk(p), "with the amulet the player keeps their mind");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        var allowed = new PlayerInteractEvent.RightClickItem(p, InteractionHand.MAIN_HAND);
        LycanEvents.onRightClickItem(allowed);
        helper.assertTrue(!allowed.isCanceled(), "items work with the amulet");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void theAmuletKeyChangesFormForWhoeverCarriesOne(GameTestHelper helper) {
        ServerPlayer p = player(helper, "key", new BlockPos(5, 2, 5));
        helper.assertTrue(!LycanEvents.toggleForm(p), "healthy and without an amulet: no change");
        LycanEvents.set(p, Lycanthropy.NONE.infect());
        helper.assertTrue(!LycanEvents.toggleForm(p), "infected but without an amulet: no change");
        p.getInventory().add(new ItemStack(LegendsItems.WOLF_AMULET.get()));
        helper.assertTrue(LycanEvents.toggleForm(p) && LycanEvents.get(p).transformed() && LycanEvents.get(p).manual(), "the key turns the player");
        helper.assertTrue(LycanEvents.toggleForm(p) && !LycanEvents.get(p).transformed(), "and back");
        helper.succeed();
    }

    // --- Moonhide, wolfsbane, data ---

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void moonhideHuntersJumpHigherAndSneakUnseen(GameTestHelper helper) {
        ServerPlayer p = player(helper, "hunter_moon", new BlockPos(20, 2, 20));
        double baseJump = p.getAttributeValue(Attributes.JUMP_STRENGTH);
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(LegendsItems.MOONHIDE_HELMET.get()));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(LegendsItems.MOONHIDE_CHESTPLATE.get()));
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(LegendsItems.MOONHIDE_LEGGINGS.get()));
        helper.assertTrue(!LycanEvents.hasFullMoonhide(p), "three pieces are no set");
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(LegendsItems.MOONHIDE_BOOTS.get()));
        helper.assertTrue(LycanEvents.hasFullMoonhide(p), "full set");
        LycanEvents.tickSecond(helper.getLevel(), p);
        helper.assertTrue(p.getAttributeValue(Attributes.JUMP_STRENGTH) > baseJump + 0.1, "the set jumps higher");

        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(20, 2, 28));
        p.setShiftKeyDown(true);
        zombie.setTarget(p);
        helper.assertTrue(zombie.getTarget() == null, "a sneaking hunter in Moonhide is not noticed");
        p.setShiftKeyDown(false);
        zombie.setTarget(p);
        helper.assertTrue(zombie.getTarget() == p, "standing up, they are");
        zombie.discard();
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void wolfsbaneBrewsAndTheWerewolfDropsItsTrophies(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack awkward = PotionContents.createItemStack(Items.POTION, Potions.AWKWARD);
        ItemStack flower = new ItemStack(LegendsItems.WOLFSBANE.get());
        helper.assertTrue(level.potionBrewing().hasMix(awkward, flower), "no brewing recipe awkward + wolfsbane");
        PotionContents brewed = level.potionBrewing().mix(flower, awkward).get(DataComponents.POTION_CONTENTS);
        helper.assertTrue(brewed != null && brewed.is(LegendsEffects.WOLFSBANE_POTION), "brewed " + brewed);
        helper.assertTrue(LegendsBlocks.WOLFSBANE.get().asItem() == LegendsItems.WOLFSBANE.get(), "block item");

        Werewolf wolf = werewolf(helper, new BlockPos(10, 2, 10), true);
        var table = level.getServer().reloadableRegistries().getLootTable(wolf.getLootTable());
        boolean pelt = false;
        for (int i = 0; i < 20 && !pelt; i++) {
            pelt = table.getRandomItems(new LootParams.Builder(level).create(LootContextParamSets.EMPTY)).stream()
                    .anyMatch(s -> s.is(LegendsItems.WEREWOLF_PELT.get()));
        }
        helper.assertTrue(pelt, "a werewolf must drop a pelt");
        wolf.discard();
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void werewolfDataIsLoaded(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        for (String r : new String[]{"moonhide_helmet", "moonhide_chestplate", "moonhide_leggings", "moonhide_boots", "wolf_amulet"}) {
            helper.assertTrue(server.getRecipeManager().byKey(IafLegends.id(r)).isPresent(), "recipe " + r + " missing");
        }
        for (String a : new String[]{"root", "wolfsbane", "bitten", "howl", "wolf_amulet", "cured"}) {
            helper.assertTrue(server.getAdvancements().get(IafLegends.id("lycan/" + a)) != null, "advancement " + a + " missing");
        }
        var access = helper.getLevel().registryAccess();
        helper.assertTrue(access.registryOrThrow(net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.BIOME_MODIFIERS)
                .containsKey(ResourceKey.create(net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.BIOME_MODIFIERS, IafLegends.id("werewolf_spawns"))), "spawn modifier");
        helper.assertTrue(access.registryOrThrow(net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.BIOME_MODIFIERS)
                .containsKey(ResourceKey.create(net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.BIOME_MODIFIERS, IafLegends.id("wolfsbane"))), "wolfsbane modifier");
        helper.assertTrue(access.registryOrThrow(Registries.PLACED_FEATURE).containsKey(ResourceKey.create(Registries.PLACED_FEATURE, IafLegends.id("wolfsbane"))),
                "wolfsbane feature");
        helper.assertTrue(new ItemStack(IafItems.SILVER_SWORD.get()).is(SilverWeapons.TAG), "silver tag");
        helper.succeed();
    }
}
