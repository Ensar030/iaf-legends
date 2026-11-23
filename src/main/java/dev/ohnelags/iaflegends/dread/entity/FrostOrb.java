package dev.ohnelags.iaflegends.dread.entity;

import com.iafenvoy.iceandfire.entity.IceDragonChargeEntity;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/**
 * Icy orb cast by the Dread Queen and her staff. Looks like an Ice and Fire ice charge, but deals its own damage:
 * hurts, slows and freezes whatever it hits, and never harms the caster's allies.
 */
public class FrostOrb extends IceDragonChargeEntity {
    public static final float DAMAGE = 8.0F;

    public FrostOrb(EntityType<? extends Fireball> type, Level level) {
        super(type, level);
    }

    public static FrostOrb shoot(Level level, LivingEntity caster, Vec3 direction, float speed) {
        FrostOrb orb = new FrostOrb(LegendsEntities.FROST_ORB.get(), level);
        Vec3 start = caster.getEyePosition().add(direction.normalize().scale(1.2));
        orb.moveTo(start.x, start.y, start.z);
        orb.setOwner(caster);
        Vec3 dir = direction.normalize();
        orb.setDeltaMovement(dir.scale(speed));
        orb.accelerationPower = 0.08;
        level.addFreshEntity(orb);
        return orb;
    }

    @Override
    protected void onHit(@NotNull HitResult result) {
        if (this.level().isClientSide) {
            return;
        }
        Entity owner = this.getOwner();
        if (result.getType() == HitResult.Type.ENTITY) {
            Entity hit = ((EntityHitResult) result).getEntity();
            if (hit == owner || hit instanceof FrostOrb || owner != null && owner.isAlliedTo(hit)) {
                return;
            }
            if (hit instanceof LivingEntity living) {
                living.hurt(this.damageSources().indirectMagic(this, owner), DAMAGE);
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2), owner);
                living.setTicksFrozen(Math.max(living.getTicksFrozen(), 200));
            }
        }
        if (result.getType() != HitResult.Type.MISS) {
            this.level().levelEvent(2001, BlockPos.containing(this.position()), net.minecraft.world.level.block.Block.getId(
                    net.minecraft.world.level.block.Blocks.PACKED_ICE.defaultBlockState()));
            this.discard();
        }
    }
}
