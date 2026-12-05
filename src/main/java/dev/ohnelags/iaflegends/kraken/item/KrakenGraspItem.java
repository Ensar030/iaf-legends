package dev.ohnelags.iaflegends.kraken.item;

import dev.ohnelags.iaflegends.common.DescribedItem;
import dev.ohnelags.iaflegends.kraken.entity.Kraken;
import dev.ohnelags.iaflegends.kraken.entity.KrakenPart;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/** A living tentacle on a handle: it lashes out and drags what it catches towards the wielder. */
public class KrakenGraspItem extends DescribedItem {
    public static final double RANGE = 18.0;
    public static final int COOLDOWN = 30;

    public KrakenGraspItem(Properties properties) {
        super(properties);
    }

    /** The living thing the player is looking at within {@link #RANGE}, or null. Blocks in between stop the lash. */
    public static LivingEntity target(Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(RANGE));
        HitResult block = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) {
            end = block.getLocation();
        }
        AABB box = player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end, box,
                e -> !e.isSpectator() && e.isPickable() && e != player, RANGE * RANGE);
        if (hit == null) {
            return null;
        }
        Entity entity = hit.getEntity();
        if (entity instanceof KrakenPart part) {
            entity = part.getParent();
        }
        return entity instanceof LivingEntity living ? living : null;
    }

    /** Throws {@code victim} towards {@code puller}. Heavy things (the Kraken itself) hardly move. */
    public static void pull(LivingEntity puller, LivingEntity victim) {
        Vec3 to = puller.position().add(0.0, 0.5, 0.0).subtract(victim.position());
        double distance = Math.max(to.length(), 1.0);
        double strength = victim instanceof Kraken ? 0.0 : Math.min(0.9 + distance * 0.06, 2.2);
        victim.setDeltaMovement(victim.getDeltaMovement().scale(0.3).add(to.normalize().scale(strength)).add(0.0, 0.15, 0.0));
        victim.hurtMarked = true;
        victim.fallDistance = 0.0F;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        LivingEntity target = target(player);
        if (target == null) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            pull(player, target);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 1.5F, 0.6F);
            if (level instanceof ServerLevel server) {
                Vec3 from = player.getEyePosition().add(0.0, -0.3, 0.0);
                Vec3 line = target.position().add(0.0, target.getBbHeight() / 2.0, 0.0).subtract(from);
                int steps = (int) (line.length() * 2);
                for (int i = 0; i < steps; i++) {
                    Vec3 p = from.add(line.scale(i / (double) steps));
                    server.sendParticles(ParticleTypes.BUBBLE_POP, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
            stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        }
        player.getCooldowns().addCooldown(this, COOLDOWN);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
