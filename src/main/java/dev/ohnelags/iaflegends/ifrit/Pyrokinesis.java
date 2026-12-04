package dev.ohnelags.iaflegends.ifrit;

import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.ifrit.item.PrimordialRingItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The power of the Primordial Ring. Without sneaking it lets a stream of flame fly along the view: it burns whom it hits,
 * pushes them and the fires it meets along its way, and lights fires where it lands. Sneaking, it does the opposite: it
 * puts out every fire (and everyone burning) around the point the player looks at.
 */
public final class Pyrokinesis {
    public enum Result {
        IGNITED, EXTINGUISHED, NO_RING, COOLDOWN
    }

    private Pyrokinesis() {
    }

    public static Result trigger(ServerPlayer player) {
        ItemStack ring = PrimordialRingItem.held(player);
        if (ring.isEmpty()) {
            return Result.NO_RING;
        }
        if (player.getCooldowns().isOnCooldown(ring.getItem())) {
            return Result.COOLDOWN;
        }
        player.getCooldowns().addCooldown(ring.getItem(), LegendsConfig.IFRIT_PYRO_COOLDOWN.get());
        ServerLevel level = player.serverLevel();
        double range = LegendsConfig.IFRIT_PYRO_RANGE.get();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        var hit = level.clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 end = hit.getType() == HitResult.Type.MISS ? eye.add(look.scale(range)) : hit.getLocation();
        if (player.isShiftKeyDown()) {
            extinguish(level, player, hit.getType() == HitResult.Type.MISS ? player.position() : end);
            return Result.EXTINGUISHED;
        }
        ignite(level, player, eye, look, end, hit);
        return Result.IGNITED;
    }

    private static void ignite(ServerLevel level, ServerPlayer player, Vec3 eye, Vec3 look, Vec3 end, net.minecraft.world.phys.BlockHitResult hit) {
        double length = end.subtract(eye).length();
        for (double t = 1.5; t < length; t += 0.7) {
            Vec3 p = eye.add(look.scale(t));
            level.sendParticles(ParticleTypes.FLAME, p.x, p.y - 0.2, p.z, 2, 0.1, 0.1, 0.1, 0.01);
            BlockPos at = BlockPos.containing(p);
            // the stream carries the fires it meets along, one step further
            if (level.getBlockState(at).is(BlockTags.FIRE) && level.isEmptyBlock(at.offset((int) Math.signum(look.x), 0, (int) Math.signum(look.z)))) {
                BlockPos moved = at.offset((int) Math.signum(look.x), 0, (int) Math.signum(look.z));
                if (BaseFireBlock.canBePlacedAt(level, moved, net.minecraft.core.Direction.UP) && LegendsConfig.get(LegendsConfig.IFRIT_GRIEFING)) {
                    level.setBlockAndUpdate(moved, BaseFireBlock.getState(level, moved));
                }
            }
        }
        AABB lane = new AABB(eye, end).inflate(1.5);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, lane, e -> isTarget(player, e))) {
            Vec3 toVictim = victim.position().add(0.0, victim.getBbHeight() / 2.0, 0.0).subtract(eye);
            double along = toVictim.dot(look);
            if (along > 0.0 && along <= length + 1.0 && toVictim.subtract(look.scale(along)).length() < 1.6) {
                victim.igniteForSeconds(5.0F);
                victim.hurt(player.damageSources().indirectMagic(player, player), 4.0F);
                victim.setDeltaMovement(victim.getDeltaMovement().add(look.scale(0.5)));
                victim.hurtMarked = true;
            }
        }
        if (hit.getType() == HitResult.Type.BLOCK && LegendsConfig.get(LegendsConfig.IFRIT_GRIEFING)) {
            BlockPos fire = hit.getBlockPos().relative(hit.getDirection());
            if (level.isEmptyBlock(fire) && BaseFireBlock.canBePlacedAt(level, fire, hit.getDirection())) {
                level.setBlockAndUpdate(fire, BaseFireBlock.getState(level, fire));
            }
        }
        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    /** Anyone in the beam except the bearer, his mount and passengers, his pets and his friends. */
    private static boolean isTarget(ServerPlayer player, LivingEntity e) {
        return e != player && e.isAlive() && e != player.getVehicle() && !e.hasPassenger(player) && !player.hasPassenger(e)
                && !(e instanceof net.minecraft.world.entity.OwnableEntity pet && player.getUUID().equals(pet.getOwnerUUID()))
                && !e.isAlliedTo(player);
    }

    /** Puts out the fires within {@link #EXTINGUISH_RADIUS} of {@code centre} and everyone who burns there (the player too). */
    public static final double EXTINGUISH_RADIUS = 8.0;

    private static void extinguish(ServerLevel level, ServerPlayer player, Vec3 centre) {
        BlockPos middle = BlockPos.containing(centre);
        int r = (int) EXTINGUISH_RADIUS;
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-r, -r, -r), middle.offset(r, r, r))) {
            if (pos.distToCenterSqr(centre) <= EXTINGUISH_RADIUS * EXTINGUISH_RADIUS && level.getBlockState(pos).is(BlockTags.FIRE)) {
                level.removeBlock(pos, false);
                level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2, 0.2, 0.2, 0.2, 0.02);
            }
        }
        for (LivingEntity burning : level.getEntitiesOfClass(LivingEntity.class, new AABB(centre, centre).inflate(EXTINGUISH_RADIUS), LivingEntity::isOnFire)) {
            burning.clearFire();
        }
        player.clearFire();
        level.playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
}
