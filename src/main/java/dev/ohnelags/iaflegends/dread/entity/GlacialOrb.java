package dev.ohnelags.iaflegends.dread.entity;

import dev.ohnelags.iaflegends.registry.LegendsSounds;

import dev.ohnelags.iaflegends.dread.staff.QueenStaff;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * The charged blast of the staff: a slow orb whose diameter grows with the charge. It passes through creatures and
 * freezes every one it touches; when it hits a wall or runs out, it bursts and freezes everything around.
 */
public class GlacialOrb extends Fireball {
    public static final double SPEED = 0.55;
    public static final int LIFETIME = 100;
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(GlacialOrb.class, EntityDataSerializers.FLOAT);

    private final Set<UUID> frozen = new HashSet<>();
    private float power = 1.0F;

    public GlacialOrb(EntityType<? extends GlacialOrb> type, Level level) {
        super(type, level);
        this.accelerationPower = 0.0;
    }

    public static GlacialOrb shoot(ServerLevel level, LivingEntity shooter, float power) {
        GlacialOrb orb = new GlacialOrb(LegendsEntities.GLACIAL_ORB.get(), level);
        orb.setOwner(shooter);
        orb.power = power;
        orb.setRadius(radiusFor(power));
        Vec3 look = shooter.getLookAngle();
        Vec3 start = shooter.getEyePosition().add(look.scale(1.5 + orb.getRadius()));
        orb.moveTo(start.x, start.y - 0.3, start.z, shooter.getYRot(), shooter.getXRot());
        orb.setDeltaMovement(look.scale(SPEED));
        level.addFreshEntity(orb);
        return orb;
    }

    /** Radius in blocks: 1 at the shortest charge, 3.5 at full charge. */
    public static float radiusFor(float power) {
        return 1.0F + 2.5F * power;
    }

    /** Damage to each creature it passes: 3 to 12. */
    public float damage() {
        return 3.0F + 9.0F * this.power;
    }

    /** Frostbite stages added to each creature it passes: 1 to 3. */
    public int frostStages() {
        return 1 + Math.round(2.0F * this.power);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(RADIUS, 1.0F);
    }

    public float getRadius() {
        return this.entityData.get(RADIUS);
    }

    private void setRadius(float radius) {
        this.entityData.set(RADIUS, radius);
    }

    @Override
    protected float getInertia() {
        return 1.0F; // keeps its slow, steady pace
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    @Override
    protected @NotNull ParticleOptions getTrailParticle() {
        return ParticleTypes.SNOWFLAKE;
    }

    @Override
    protected boolean canHitEntity(@NotNull Entity target) {
        return false; // passes through creatures, see tick()
    }

    @Override
    public void tick() {
        super.tick();
        float radius = this.getRadius();
        if (this.level() instanceof ServerLevel level) {
            Entity owner = this.getOwner();
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(radius),
                    e -> e.isAlive() && e != owner && !this.frozen.contains(e.getUUID()) && e.distanceToSqr(this) <= (radius + e.getBbWidth()) * (radius + e.getBbWidth()))) {
                this.freeze(target, owner);
            }
            if (this.tickCount > LIFETIME) {
                this.burst(level);
            }
        } else {
            // the visible size of the orb: a swirling shell of snow
            int count = (int) (radius * 6);
            for (int i = 0; i < count; i++) {
                double a = this.random.nextDouble() * Math.PI * 2;
                double b = this.random.nextDouble() * Math.PI - Math.PI / 2;
                this.level().addParticle(ParticleTypes.SNOWFLAKE,
                        this.getX() + Math.cos(a) * Math.cos(b) * radius, this.getY() + Math.sin(b) * radius,
                        this.getZ() + Math.sin(a) * Math.cos(b) * radius, 0, 0, 0);
            }
        }
    }

    private void freeze(LivingEntity target, Entity owner) {
        this.frozen.add(target.getUUID());
        if (this.power >= 0.99F && target instanceof BlackFrost frost && owner instanceof net.minecraft.world.entity.player.Player player
                && frost.canBeTamedBy(player)) {
            // a full charge from a crowned player does not hurt her: it works on her will
            frost.tameShot(player);
            return;
        }
        target.hurt(this.damageSources().indirectMagic(this, owner), this.damage());
        QueenStaff.addFrostbite(target, this.frostStages(), owner);
        // already the weakest charged shot encases the target in ice for several seconds; every level of charge keeps it frozen longer
        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(com.iafenvoy.iceandfire.registry.IafMobEffects.FROZEN, this.frozenTicks()), owner);
    }

    /** How long the target stays frozen solid: 4 seconds at the weakest charge, 12 at full charge. */
    public int frozenTicks() {
        return 80 + Math.round(160.0F * this.power);
    }

    /** Number of creatures this orb has frozen so far. */
    public int frozenCount() {
        return this.frozen.size();
    }

    @Override
    protected void onHitBlock(@NotNull BlockHitResult result) {
        super.onHitBlock(result);
        if (this.level() instanceof ServerLevel level) {
            this.burst(level);
        }
    }

    /** Bursts: freezes everything within one and a half times its radius. */
    public void burst(ServerLevel level) {
        if (this.isRemoved()) {
            return;
        }
        float radius = this.getRadius() * 1.5F;
        Entity owner = this.getOwner();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(radius),
                e -> e.isAlive() && e != owner && !this.frozen.contains(e.getUUID()))) {
            this.freeze(target, owner);
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY(), this.getZ(), (int) (60 * radius), radius / 2, radius / 2, radius / 2, 0.1);
        level.playSound(null, this.blockPosition(), LegendsSounds.FROST_SHATTER.get(), SoundSource.PLAYERS, 1.5F, 1.0F);
        this.discard();
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Power", this.power);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.power = tag.getFloat("Power");
        this.setRadius(radiusFor(this.power));
    }
}
