package dev.ohnelags.iaflegends.gametest;

import com.iafenvoy.iceandfire.registry.IafItems;
import dev.ohnelags.iaflegends.dread.entity.GlacialOrb;
import dev.ohnelags.iaflegends.dread.entity.IceShard;
import dev.ohnelags.iaflegends.dread.staff.FrostbiteEffect;
import dev.ohnelags.iaflegends.dread.staff.QueenStaff;
import dev.ohnelags.iaflegends.registry.LegendsBlocks;
import dev.ohnelags.iaflegends.registry.LegendsEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/** The powers of the Staff of the Dreaded Queen (not shipped). */
@GameTestHolder("iaf_legends")
@PrefixGameTestTemplate(false)
public final class QueenStaffGameTests {
    private QueenStaffGameTests() {
    }

    private static ServerPlayer wielder(GameTestHelper helper, BlockPos rel, float yaw) {
        // a fake player of its own: tests run side by side and would move a shared one around
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "staff_test"));
        player.setGameMode(GameType.SURVIVAL);
        player.getCooldowns().removeCooldown(IafItems.DREAD_QUEEN_STAFF.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(IafItems.DREAD_QUEEN_STAFF.get()));
        Vec3 pos = Vec3.atBottomCenterOf(helper.absolutePos(rel));
        player.moveTo(pos.x, pos.y, pos.z, yaw, 0.0F);
        QueenStaff.state(player).mode = QueenStaff.Mode.NONE;
        QueenStaff.state(player).lastShardTick = -100;
        return player;
    }

    private static Pig target(GameTestHelper helper, BlockPos rel) {
        Pig pig = helper.spawn(EntityType.PIG, rel);
        pig.setNoAi(true);
        return pig;
    }

    private static int stage(LivingEntity entity) {
        MobEffectInstance effect = entity.getEffect(LegendsEffects.FROSTBITE);
        return effect == null ? -1 : effect.getAmplifier();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void staffItemGainsHoldAbilitiesAndReach(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, new BlockPos(5, 2, 5), 0);
        ItemStack staff = player.getMainHandItem();
        helper.assertTrue(staff.getUseDuration(player) == QueenStaff.USE_DURATION, "mixin missing: staff has no use duration");
        var modifiers = staff.get(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS);
        helper.assertTrue(modifiers != null && modifiers.modifiers().stream().anyMatch(m -> m.attribute().is(Attributes.ENTITY_INTERACTION_RANGE)
                && m.modifier().amount() >= 1.5), "staff must reach farther: " + modifiers);
        helper.assertTrue(QueenStaff.isPillarStart(withPitch(player, 80), player.blockPosition().below(), Direction.UP) == player.onGround(),
                "looking down at the own block starts a pillar");
        helper.assertTrue(!QueenStaff.isPillarStart(withPitch(player, 10), player.blockPosition().below(), Direction.UP), "looking ahead must not");
        helper.assertTrue(!QueenStaff.isPillarStart(withPitch(player, 80), player.blockPosition().below().east(2), Direction.UP), "another block must not");
        helper.succeed();
    }

    private static ServerPlayer withPitch(ServerPlayer player, float pitch) {
        player.setXRot(pitch);
        return player;
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void frostbiteGrowsFromAChillToFrozenSolid(GameTestHelper helper) {
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(10, 2, 10));
        double baseSpeed = zombie.getAttributeValue(Attributes.MOVEMENT_SPEED);
        List<Double> speeds = new ArrayList<>();
        for (int i = 0; i <= FrostbiteEffect.MAX_AMPLIFIER + 1; i++) {
            int amp = QueenStaff.addFrostbite(zombie, 1, null);
            helper.assertTrue(amp == Math.min(i, FrostbiteEffect.MAX_AMPLIFIER), "stage after hit " + (i + 1) + ": " + amp);
            speeds.add(zombie.getAttributeValue(Attributes.MOVEMENT_SPEED));
        }
        helper.assertTrue(speeds.get(0) < baseSpeed && speeds.get(4) < speeds.get(0) * 0.5, "frostbite must slow more and more: " + speeds);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(zombie.isFullyFrozen(), "the fifth stage must freeze solid, frozen ticks " + zombie.getTicksFrozen());
            zombie.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void meleeBlowsWithTheStaffDeepenFrostbite(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, new BlockPos(5, 2, 5), 0);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(5, 2, 7));
        zombie.hurt(helper.getLevel().damageSources().playerAttack(player), 2.0F);
        helper.assertTrue(stage(zombie) == 0, "first blow: stage " + stage(zombie));
        zombie.invulnerableTime = 0;
        zombie.hurt(helper.getLevel().damageSources().playerAttack(player), 2.0F);
        helper.assertTrue(stage(zombie) == 1, "second blow: stage " + stage(zombie));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        zombie.invulnerableTime = 0;
        zombie.hurt(helper.getLevel().damageSources().playerAttack(player), 2.0F);
        helper.assertTrue(stage(zombie) == 1, "bare hands must not add frost");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void tappedShardFreezesItsTargetAndCanBeSpammedQuickly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = wielder(helper, new BlockPos(20, 2, 4), 0); // yaw 0 = south (+Z)
        Pig pig = target(helper, new BlockPos(20, 2, 12));
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, pig.position().add(0, 0.5, 0));
        QueenStaff.use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(QueenStaff.state(player).mode == QueenStaff.Mode.CHARGE, "right click into the air must charge");
        QueenStaff.releaseUsing(level, player, QueenStaff.USE_DURATION - 3); // a short tap
        List<IceShard> shards = level.getEntitiesOfClass(IceShard.class, player.getBoundingBox().inflate(4));
        helper.assertTrue(shards.size() == 1, "a tap must fire one shard, found " + shards.size());
        helper.assertTrue(QueenStaff.shootShard(level, player) == null, "shards fire at most every " + QueenStaff.SHARD_GAP + " ticks");
        helper.assertTrue(!player.getCooldowns().isOnCooldown(IafItems.DREAD_QUEEN_STAFF.get()), "shards must not put the staff on cooldown");
        helper.runAfterDelay(12, () -> {
            player.setXRot(-30); // shoot the next one into the sky
            helper.assertTrue(QueenStaff.shootShard(level, player) != null, "shard spam blocked too long");
        });
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(stage(pig) >= 0 && pig.getHealth() < pig.getMaxHealth(), "the shard did not freeze the pig");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void chargedGlacialOrbFreezesEveryoneOnItsWay(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = wielder(helper, new BlockPos(20, 2, 2), 0);
        player.setPos(player.getX(), player.getY(), player.getZ());
        // zombies (20 health) survive the orb's 12 damage, so their frostbite can be checked afterwards
        List<Zombie> pigs = new ArrayList<>();
        for (BlockPos rel : List.of(new BlockPos(20, 2, 9), new BlockPos(22, 2, 14), new BlockPos(18, 2, 19))) {
            Zombie zombie = helper.spawn(EntityType.ZOMBIE, rel);
            zombie.setNoAi(true);
            pigs.add(zombie);
        }
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(helper.absolutePos(new BlockPos(20, 2, 19))));
        QueenStaff.use(level, player, InteractionHand.MAIN_HAND);
        QueenStaff.releaseUsing(level, player, QueenStaff.USE_DURATION - 70); // fully charged
        List<GlacialOrb> orbs = level.getEntitiesOfClass(GlacialOrb.class, player.getBoundingBox().inflate(8));
        helper.assertTrue(orbs.size() == 1, "a long hold must fire one glacial orb, found " + orbs.size());
        GlacialOrb orb = orbs.get(0);
        helper.assertTrue(Math.abs(orb.getRadius() - GlacialOrb.radiusFor(1.0F)) < 0.01, "full charge radius " + orb.getRadius());
        helper.assertTrue(player.getCooldowns().isOnCooldown(IafItems.DREAD_QUEEN_STAFF.get()), "the orb must put the staff on cooldown");
        helper.assertTrue(GlacialOrb.radiusFor(0.2F) < GlacialOrb.radiusFor(1.0F), "longer charge, larger orb");
        helper.runAfterDelay(70, () -> {
            for (Zombie pig : pigs) {
                helper.assertTrue(stage(pig) >= 2, "zombie at " + pig.blockPosition() + " not frozen hard enough: stage " + stage(pig));
            }
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void tenShardsEmptyTheStaffAndExhaustIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = wielder(helper, new BlockPos(5, 2, 5), 0);
        player.setXRot(-60); // into the sky
        ItemStack staff = player.getMainHandItem();
        int fired = 0;
        for (int i = 0; i < 12; i++) {
            QueenStaff.state(player).lastShardTick = -100;
            if (QueenStaff.shootShard(level, player) != null) {
                fired++;
            }
        }
        helper.assertTrue(fired == 10, "a full staff must fire exactly 10 shards, fired " + fired);
        helper.assertTrue(QueenStaff.stamina(staff) == 0, "stamina left: " + QueenStaff.stamina(staff));
        helper.assertTrue(player.getCooldowns().isOnCooldown(IafItems.DREAD_QUEEN_STAFF.get()), "an empty staff must be exhausted");
        helper.assertTrue(QueenStaff.isBarVisible(staff) && QueenStaff.barWidth(staff) == 0, "the bar must show an empty staff");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void aFullOrbEmptiesTheStaffAndWeakChargesAreCappedByStamina(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = wielder(helper, new BlockPos(5, 2, 5), 0);
        player.setXRot(-60);
        ItemStack staff = player.getMainHandItem();
        helper.assertTrue(QueenStaff.shootGlacialOrb(level, player, 1.0F) != null, "full orb not fired");
        helper.assertTrue(QueenStaff.stamina(staff) == 0, "a full orb must empty the staff, left " + QueenStaff.stamina(staff));

        ServerPlayer other = wielder(helper, new BlockPos(9, 2, 5), 0);
        other.setXRot(-60);
        ItemStack half = other.getMainHandItem();
        QueenStaff.setStamina(half, QueenStaff.STAMINA_MAX / 2);
        helper.assertTrue(Math.abs(QueenStaff.affordablePower(other, half) - 0.5F) < 0.01, "half stamina allows half an orb");
        QueenStaff.use(level, other, InteractionHand.MAIN_HAND);
        QueenStaff.releaseUsing(level, other, QueenStaff.USE_DURATION - 70); // charged fully, but only half is paid for
        List<GlacialOrb> orbs = level.getEntitiesOfClass(GlacialOrb.class, other.getBoundingBox().inflate(10), o -> o.getOwner() == other);
        helper.assertTrue(orbs.size() == 1 && Math.abs(orbs.get(0).getRadius() - GlacialOrb.radiusFor(0.5F)) < 0.01,
                "orb must be capped at half power: " + (orbs.isEmpty() ? "none" : orbs.get(0).getRadius()));
        helper.assertTrue(QueenStaff.stamina(half) == 0, "the half orb must use the rest of the stamina");
        orbs.forEach(GlacialOrb::discard);
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void meleeCostsNoStaminaAndStaminaRefillsWhenResting(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = wielder(helper, new BlockPos(5, 2, 5), 0);
        ItemStack staff = player.getMainHandItem();
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(5, 2, 7));
        zombie.hurt(level.damageSources().playerAttack(player), 2.0F);
        helper.assertTrue(QueenStaff.stamina(staff) == QueenStaff.STAMINA_MAX, "melee must not cost stamina");

        QueenStaff.setStamina(staff, 0);
        QueenStaff.state(player).lastSpendTick = level.getGameTime(); // just spent
        QueenStaff.regenerate(level, player, staff);
        helper.assertTrue(QueenStaff.stamina(staff) == 0, "no refill right after use");
        QueenStaff.state(player).lastSpendTick = level.getGameTime() - QueenStaff.REGEN_DELAY;
        for (int i = 0; i < 10; i++) {
            QueenStaff.regenerate(level, player, staff);
        }
        helper.assertTrue(QueenStaff.stamina(staff) == 10 * QueenStaff.STAMINA_REGEN, "refill: " + QueenStaff.stamina(staff));
        for (int i = 0; i < 400; i++) {
            QueenStaff.regenerate(level, player, staff);
        }
        helper.assertTrue(QueenStaff.stamina(staff) == QueenStaff.STAMINA_MAX && !QueenStaff.isBarVisible(staff), "refill must stop at full");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void aFullStaffRaisesAPillarOfAboutThirtyBlocks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // a column of open sky far from the other tests (the arena is only 26 high)
        BlockPos base = helper.absolutePos(BlockPos.ZERO).offset(0, 0, -7000);
        level.getChunk(base.getX() >> 4, base.getZ() >> 4);
        BlockPos ground = base.atY(level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, base.getX(), base.getZ()));
        level.setBlock(ground, Blocks.STONE.defaultBlockState(), 3);
        ServerPlayer player = wielder(helper, new BlockPos(0, 0, 0), 0);
        player.moveTo(Vec3.atBottomCenterOf(ground.above()));
        ItemStack staff = player.getMainHandItem();
        QueenStaff.state(player).mode = QueenStaff.Mode.PILLAR;
        int height = 0;
        while (height < 40 && QueenStaff.raisePillar(level, player)) {
            height++;
        }
        helper.assertTrue(height == 30, "a full staff must raise 30 blocks, raised " + height);
        helper.assertTrue(QueenStaff.stamina(staff) == 0, "stamina left after the pillar: " + QueenStaff.stamina(staff));
        QueenStaff.stopUsing(level, player);
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 700)
    public static void icePillarLiftsThePlayerAndCrumblesFromTheTopAfterHalfAMinute(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos ground = helper.absolutePos(new BlockPos(30, 1, 30));
        level.setBlock(ground, Blocks.STONE.defaultBlockState(), 3);
        ServerPlayer player = wielder(helper, new BlockPos(30, 2, 30), 0);
        QueenStaff.state(player).mode = QueenStaff.Mode.PILLAR;
        int height = 5;
        for (int i = 0; i < height; i++) {
            helper.assertTrue(QueenStaff.raisePillar(level, player), "pillar did not grow at step " + i);
        }
        helper.assertTrue(player.blockPosition().getY() == ground.getY() + 1 + height, "player not lifted: y " + player.getY());
        List<BlockPos> pillar = new ArrayList<>(QueenStaff.state(player).pillar);
        helper.assertTrue(pillar.size() == height && pillar.stream().allMatch(p -> level.getBlockState(p).is(LegendsBlocks.FROST_PILLAR.get())),
                "pillar blocks missing");
        QueenStaff.stopUsing(level, player); // letting go
        helper.assertTrue(QueenStaff.state(player).pillar.isEmpty(), "pillar not handed over to crumbling");
        BlockPos top = pillar.get(height - 1);
        BlockPos bottom = pillar.get(0);
        helper.runAfterDelay(QueenStaff.PILLAR_LIFETIME - 20, () ->
                helper.assertTrue(level.getBlockState(top).is(LegendsBlocks.FROST_PILLAR.get()), "pillar crumbled before half a minute"));
        helper.runAfterDelay(QueenStaff.PILLAR_LIFETIME + 1, () -> {
            helper.assertTrue(level.getBlockState(bottom).isAir(), "the bottom must crumble first");
            helper.assertTrue(level.getBlockState(top).is(LegendsBlocks.FROST_PILLAR.get()), "the top must still stand");
        });
        helper.runAfterDelay(QueenStaff.PILLAR_LIFETIME + height * QueenStaff.PILLAR_CRUMBLE_STEP + 2, () -> {
            helper.assertTrue(pillar.stream().allMatch(p -> level.getBlockState(p).isAir()), "pillar not fully gone");
            helper.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void everyChargedLevelFreezesLongerAndThePillarStartsOnSnow(GameTestHelper helper) {
        ServerPlayer p = wielder(helper, new BlockPos(3, 2, 3), 0.0F);
        var weakest = dev.ohnelags.iaflegends.dread.entity.GlacialOrb.shoot(helper.getLevel(), p, QueenStaff.chargePower(QueenStaff.CHARGE_THRESHOLD));
        var full = dev.ohnelags.iaflegends.dread.entity.GlacialOrb.shoot(helper.getLevel(), p, 1.0F);
        helper.assertTrue(weakest.frozenTicks() >= 80, "even the weakest charged shot freezes for several seconds: " + weakest.frozenTicks());
        helper.assertTrue(full.frozenTicks() > weakest.frozenTicks(), "a stronger charge keeps the target frozen longer");
        weakest.discard();
        full.discard();
        BlockPos feet = helper.absolutePos(new BlockPos(6, 2, 6));
        helper.getLevel().setBlock(feet, Blocks.SNOW.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS, 3), 3);
        p.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0.0F, 90.0F);
        p.setOnGround(true);
        helper.assertTrue(QueenStaff.isPillarStart(p, feet, Direction.UP), "standing in snow, the player can start the pillar on the snow layer");
        helper.succeed();
    }
}
