package dev.ohnelags.iaflegends.dread.staff;

import com.iafenvoy.iceandfire.registry.IafItems;
import dev.ohnelags.iaflegends.dread.entity.GlacialOrb;
import dev.ohnelags.iaflegends.dread.entity.IceShard;
import dev.ohnelags.iaflegends.registry.LegendsAttachments;
import dev.ohnelags.iaflegends.registry.LegendsBlocks;
import dev.ohnelags.iaflegends.registry.LegendsDataComponents;
import dev.ohnelags.iaflegends.registry.LegendsEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The powers of the Staff of the Dreaded Queen (an Ice and Fire item that had none). Hooked into the item by
 * {@code DreadQueenStaffItemMixin}; melee frost comes from {@code DreadEvents}.
 * <ul>
 *     <li><b>Ice pillar:</b> look down, hold right click on the block you stand on: a 1x1 pillar of ice lifts you up.
 *     Half a minute after you let go it crumbles again, from the bottom up.</li>
 *     <li><b>Tap right click:</b> a fast, narrow ice shard that freezes one creature (can be fired in quick succession).</li>
 *     <li><b>Hold right click:</b> charges a growing glacial orb; on release a slow orb with a large diameter flies and
 *     freezes every creature it passes.</li>
 *     <li><b>Melee:</b> longer reach; every blow deepens the target's frostbite, from a light chill to frozen solid.</li>
 * </ul>
 * The staff has <b>stamina</b> (shown as a bar on the item): ten shards, one fully charged orb or a pillar of about 30
 * blocks empty it; melee is free. An empty staff is exhausted for a few seconds (cooldown overlay like an ender pearl),
 * and stamina refills by itself while the staff is not in use.
 */
public final class QueenStaff {
    public static final int USE_DURATION = 72000;
    /** Holding at least this long charges a glacial orb instead of a shard. */
    public static final int CHARGE_THRESHOLD = 8;
    public static final int FULL_CHARGE = 60;
    public static final int SHARD_GAP = 4;
    public static final int PILLAR_STEP_TICKS = 5;
    public static final int PILLAR_MAX_HEIGHT = 30;

    // stamina: 10 shards, 1 full orb or 30 pillar blocks
    public static final int STAMINA_MAX = 300;
    public static final int COST_SHARD = 30;
    public static final int COST_ORB_FULL = 300;
    public static final int COST_PILLAR_BLOCK = 10;
    /** Refills 2 per tick (empty to full in 7.5 seconds), starting one second after the last use. */
    public static final int STAMINA_REGEN = 2;
    public static final int REGEN_DELAY = 20;
    /** An emptied staff is exhausted for 3 seconds. */
    public static final int EXHAUSTED_COOLDOWN = 60;
    public static final int BAR_COLOR = 0x7FD8FF;
    /** The pillar stands for half a minute after the player lets go, then crumbles from the top, one block every 3 ticks. */
    public static final int PILLAR_LIFETIME = 600;
    public static final int PILLAR_CRUMBLE_STEP = 3;
    public static final int FROSTBITE_DURATION = 100;

    public enum Mode { NONE, PILLAR, CHARGE }

    /** Per player and side, not saved. */
    public static final class State {
        public Mode mode = Mode.NONE;
        public final List<BlockPos> pillar = new ArrayList<>();
        public long lastShardTick = -100;
        public long lastSpendTick = -100;
    }

    private QueenStaff() {
    }

    public static State state(Player player) {
        return player.getData(LegendsAttachments.STAFF_STATE.get());
    }

    public static boolean isStaff(ItemStack stack) {
        return stack.is(IafItems.DREAD_QUEEN_STAFF.get());
    }

    // --- stamina ---

    public static int stamina(ItemStack stack) {
        return stack.getOrDefault(LegendsDataComponents.STAFF_STAMINA, STAMINA_MAX);
    }

    public static void setStamina(ItemStack stack, int stamina) {
        stack.set(LegendsDataComponents.STAFF_STAMINA, Math.max(0, Math.min(STAMINA_MAX, stamina)));
    }

    /** Spends stamina if there is enough. An emptied staff is exhausted (cooldown). Creative players spend nothing. */
    public static boolean spend(Player player, ItemStack stack, int cost) {
        if (player.getAbilities().instabuild) {
            return true;
        }
        int stamina = stamina(stack);
        if (stamina < cost) {
            return false;
        }
        setStamina(stack, stamina - cost);
        state(player).lastSpendTick = player.level().getGameTime();
        if (stamina - cost <= 0) {
            player.getCooldowns().addCooldown(stack.getItem(), EXHAUSTED_COOLDOWN);
            player.level().playSound(null, player.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.6F, 1.6F);
        }
        return true;
    }

    /** Refills the staff while it is not being used. Called every tick while it is in the inventory. */
    public static void regenerate(Level level, Player player, ItemStack stack) {
        if (level.isClientSide || player.getUseItem() == stack) {
            return;
        }
        int stamina = stamina(stack);
        if (stamina < STAMINA_MAX && level.getGameTime() - state(player).lastSpendTick >= REGEN_DELAY) {
            setStamina(stack, stamina + STAMINA_REGEN);
        }
    }

    /** The most of a glacial orb the remaining stamina allows (0-1). */
    public static float affordablePower(Player player, ItemStack stack) {
        return player.getAbilities().instabuild ? 1.0F : Math.min(1.0F, stamina(stack) / (float) COST_ORB_FULL);
    }

    public static int orbCost(float power) {
        return Math.max(COST_SHARD, Math.round(COST_ORB_FULL * power));
    }

    public static boolean isBarVisible(ItemStack stack) {
        return stamina(stack) < STAMINA_MAX;
    }

    public static int barWidth(ItemStack stack) {
        return Math.round(13.0F * stamina(stack) / STAMINA_MAX);
    }

    /** The staff the player is using, or holds (main hand first). */
    public static ItemStack staffInUse(Player player) {
        if (isStaff(player.getUseItem())) {
            return player.getUseItem();
        }
        return isStaff(player.getMainHandItem()) ? player.getMainHandItem() : player.getOffhandItem();
    }

    // --- item hooks (called from the mixin) ---

    /** Right click on a block: starts the ice pillar when the player looks down at the block they stand on. */
    public static InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !isPillarStart(player, context.getClickedPos(), context.getClickedFace())) {
            return InteractionResult.PASS;
        }
        State state = state(player);
        state.mode = Mode.PILLAR;
        state.pillar.clear();
        player.startUsingItem(context.getHand());
        return InteractionResult.CONSUME;
    }

    public static boolean isPillarStart(Player player, BlockPos clicked, Direction face) {
        if (face != Direction.UP || player.getXRot() < 60.0F || !player.onGround()) {
            return false;
        }
        // on snow the player stands inside the snow layer: that block (not the one below) is what they are clicking
        return clicked.equals(player.blockPosition().below())
                || clicked.equals(player.blockPosition()) && player.level().getBlockState(clicked).is(net.minecraft.tags.BlockTags.SNOW);
    }

    /** Right click into the air (or a block that does not start a pillar): shard or charged orb, decided on release. */
    public static InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.getAbilities().instabuild && stamina(stack) < COST_SHARD) {
            return InteractionResultHolder.fail(stack);
        }
        state(player).mode = Mode.CHARGE;
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    public static void onUseTick(Level level, LivingEntity user, int remaining) {
        if (!(user instanceof Player player)) {
            return;
        }
        int held = USE_DURATION - remaining;
        State state = state(player);
        if (state.mode == Mode.PILLAR) {
            if (level instanceof ServerLevel server && held % PILLAR_STEP_TICKS == 0) {
                raisePillar(server, player);
            }
        } else if (state.mode == Mode.CHARGE && held >= CHARGE_THRESHOLD) {
            float power = Math.min(chargePower(held), affordablePower(player, player.getUseItem()));
            if (level.isClientSide) {
                chargeParticles(level, player, power);
            } else if (held % 10 == 0 && held <= FULL_CHARGE) {
                level.playSound(null, player.blockPosition(), SoundEvents.POWDER_SNOW_STEP, SoundSource.PLAYERS, 0.8F, 0.6F + power);
            }
        }
    }

    public static void releaseUsing(Level level, LivingEntity user, int remaining) {
        if (!(user instanceof Player player)) {
            return;
        }
        int held = USE_DURATION - remaining;
        State state = state(player);
        if (state.mode == Mode.CHARGE && level instanceof ServerLevel server) {
            if (held < CHARGE_THRESHOLD) {
                shootShard(server, player);
            } else {
                shootGlacialOrb(server, player, Math.min(chargePower(held), affordablePower(player, staffInUse(player))));
            }
        }
        stopUsing(level, player);
    }

    /** Ends the current use, whatever the reason (release, switching items, death...). */
    public static void stopUsing(Level level, LivingEntity user) {
        if (!(user instanceof Player player)) {
            return;
        }
        State state = state(player);
        if (state.mode == Mode.PILLAR && level instanceof ServerLevel server) {
            finishPillar(server, player);
        }
        state.mode = Mode.NONE;
    }

    public static float chargePower(int held) {
        return Math.min(held, FULL_CHARGE) / (float) FULL_CHARGE;
    }

    // --- ice pillar ---

    /** Places one pillar block under the player and lifts them onto it. Returns true if the pillar grew. */
    public static boolean raisePillar(ServerLevel level, Player player) {
        State state = state(player);
        if (state.pillar.size() >= PILLAR_MAX_HEIGHT) {
            return false;
        }
        BlockPos feet = player.blockPosition();
        BlockPos below = feet.below();
        boolean onOwnPillar = !state.pillar.isEmpty() && state.pillar.get(state.pillar.size() - 1).equals(below);
        boolean onGround = state.pillar.isEmpty() && !level.getBlockState(below).isAir();
        if (!onOwnPillar && !onGround) {
            return false; // the player stepped off the pillar
        }
        if (!level.getBlockState(feet).canBeReplaced() || level.getBlockState(feet.above()).blocksMotion()
                || level.getBlockState(feet.above(2)).blocksMotion()) {
            return false; // no room to rise
        }
        if (!spend(player, staffInUse(player), COST_PILLAR_BLOCK)) {
            return false; // out of stamina
        }
        level.setBlock(feet, LegendsBlocks.FROST_PILLAR.get().defaultBlockState(), Block.UPDATE_ALL);
        state.pillar.add(feet.immutable());
        player.teleportTo(player.getX(), feet.getY() + 1.0, player.getZ());
        player.setPos(player.getX(), feet.getY() + 1.0, player.getZ());
        player.resetFallDistance();
        level.playSound(null, feet, SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 0.9F, 0.7F + level.random.nextFloat() * 0.3F);
        level.sendParticles(ParticleTypes.SNOWFLAKE, feet.getX() + 0.5, feet.getY() + 0.5, feet.getZ() + 0.5, 12, 0.4, 0.4, 0.4, 0.02);
        return true;
    }

    /** Lets the pillar stand for half a minute, then crumble from the bottom up. */
    public static void finishPillar(ServerLevel level, Player player) {
        List<BlockPos> pillar = state(player).pillar;
        int n = pillar.size();
        for (int i = 0; i < n; i++) {
            BlockPos pos = pillar.get(i);
            if (level.getBlockState(pos).is(LegendsBlocks.FROST_PILLAR.get())) {
                level.scheduleTick(pos, LegendsBlocks.FROST_PILLAR.get(), PILLAR_LIFETIME + i * PILLAR_CRUMBLE_STEP);
            }
        }
        pillar.clear();
    }

    // --- shots ---

    @Nullable
    public static IceShard shootShard(ServerLevel level, Player player) {
        State state = state(player);
        if (level.getGameTime() - state.lastShardTick < SHARD_GAP) {
            return null;
        }
        if (!spend(player, staffInUse(player), COST_SHARD)) {
            return null;
        }
        state.lastShardTick = level.getGameTime();
        IceShard shard = IceShard.shoot(level, player);
        player.swing(InteractionHand.MAIN_HAND, true);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.6F);
        return shard;
    }

    @Nullable
    public static GlacialOrb shootGlacialOrb(ServerLevel level, Player player, float power) {
        if (player.getCooldowns().isOnCooldown(IafItems.DREAD_QUEEN_STAFF.get()) || power <= 0
                || !spend(player, staffInUse(player), orbCost(power))) {
            return null;
        }
        GlacialOrb orb = GlacialOrb.shoot(level, player, power);
        player.swing(InteractionHand.MAIN_HAND, true);
        level.playSound(null, player.blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.2F, 0.5F + 0.3F * (1 - power));
        return orb;
    }

    private static void chargeParticles(Level level, Player player, float power) {
        Vec3 look = player.getLookAngle();
        Vec3 center = player.getEyePosition().add(look.scale(1.6 + power));
        float radius = 0.2F + power * 1.2F;
        int count = 3 + (int) (power * 10);
        for (int i = 0; i < count; i++) {
            double a = level.random.nextDouble() * Math.PI * 2;
            double b = level.random.nextDouble() * Math.PI - Math.PI / 2;
            double x = center.x + Math.cos(a) * Math.cos(b) * radius;
            double y = center.y + Math.sin(b) * radius;
            double z = center.z + Math.sin(a) * Math.cos(b) * radius;
            level.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, (center.x - x) * 0.05, (center.y - y) * 0.05, (center.z - z) * 0.05);
        }
        if (power >= 1.0F && level.random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.END_ROD, center.x, center.y, center.z, 0, 0, 0);
        }
    }

    // --- frostbite ---

    /** Raises the target's frostbite by {@code stages} (up to the fifth stage) and refreshes it. Returns the new amplifier. */
    public static int addFrostbite(LivingEntity target, int stages, @Nullable Entity source) {
        MobEffectInstance current = target.getEffect(LegendsEffects.FROSTBITE);
        int amplifier = current == null ? stages - 1 : current.getAmplifier() + stages;
        amplifier = Math.min(FrostbiteEffect.MAX_AMPLIFIER, Math.max(0, amplifier));
        if (current != null) {
            target.removeEffect(LegendsEffects.FROSTBITE);
        }
        target.addEffect(new MobEffectInstance(LegendsEffects.FROSTBITE, FROSTBITE_DURATION, amplifier), source);
        if (target.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY(0.6), target.getZ(),
                    6 + amplifier * 6, target.getBbWidth() * 0.5, target.getBbHeight() * 0.4, target.getBbWidth() * 0.5, 0.02);
        }
        return amplifier;
    }
}
