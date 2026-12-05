package dev.ohnelags.iaflegends.dread.entity;

import dev.ohnelags.iaflegends.dread.staff.QueenStaff;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/** A narrow, fast ice shard from the staff: hurts one creature and deepens its frostbite. */
public class IceShard extends ThrowableItemProjectile {
    public static final float DAMAGE = 4.0F;
    public static final float SPEED = 3.0F;
    public static final int LIFETIME = 40;

    public IceShard(EntityType<? extends IceShard> type, Level level) {
        super(type, level);
    }

    public static IceShard shoot(ServerLevel level, LivingEntity shooter) {
        IceShard shard = new IceShard(LegendsEntities.ICE_SHARD.get(), level);
        shard.setOwner(shooter);
        Vec3 eye = shooter.getEyePosition();
        shard.setPos(eye.x, eye.y - 0.1, eye.z);
        shard.shootFromRotation(shooter, shooter.getXRot(), shooter.getYRot(), 0.0F, SPEED, 0.2F);
        level.addFreshEntity(shard);
        return shard;
    }

    @Override
    protected @NotNull Item getDefaultItem() {
        return LegendsItems.ICE_SHARD.get();
    }

    @Override
    protected double getDefaultGravity() {
        return 0.0;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.level().addParticle(ParticleTypes.SNOWFLAKE, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
        } else if (this.tickCount > LIFETIME) {
            this.discard();
        }
    }

    @Override
    protected void onHitEntity(@NotNull EntityHitResult result) {
        super.onHitEntity(result);
        if (result.getEntity() instanceof LivingEntity target) {
            target.hurt(this.damageSources().indirectMagic(this, this.getOwner()), DAMAGE);
            QueenStaff.addFrostbite(target, 1, this.getOwner());
        }
    }

    @Override
    protected void onHit(@NotNull HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide) {
            ((ServerLevel) this.level()).sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY(), this.getZ(), 10, 0.2, 0.2, 0.2, 0.05);
            this.discard();
        }
    }
}
