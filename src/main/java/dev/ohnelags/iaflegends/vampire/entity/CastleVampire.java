package dev.ohnelags.iaflegends.vampire.entity;

import dev.ohnelags.iaflegends.registry.LegendsSounds;

import dev.ohnelags.iaflegends.vampire.VampireLogic;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The castle vampire, a noble of the night. It walks like a man, blinks behind its prey and draws victims towards
 * itself with a stare. Every bite heals it.
 */
public class CastleVampire extends Monster implements GeoEntity {
    public static final int BLINK_COOLDOWN = 160;
    public static final int CHARM_COOLDOWN = 200;

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.castle_vampire.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.castle_vampire.walk");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("animation.castle_vampire.attack");
    private static final RawAnimation CAST = RawAnimation.begin().thenPlay("animation.castle_vampire.cast");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int blinkCooldown = 60;
    private int charmCooldown = 100;

    public CastleVampire(EntityType<? extends CastleVampire> type, Level level) {
        super(type, level);
        this.xpReward = 20;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 50.0)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ARMOR, 4.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        if (this.burnsInSun()) {
            this.goalSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.RestrictSunGoal(this));
            this.goalSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.FleeSunGoal(this, 1.2));
        }
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, e -> !VampireLogic.isProtected(e)));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, 10, true, false, e -> true));
    }

    /** Does the sun burn this one? The Lord is above it. */
    protected boolean burnsInSun() {
        return true;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            return;
        }
        if (this.tickCount % 20 == 0 && this.burnsInSun() && VampireLogic.sunBurns(this)) {
            this.igniteForSeconds(6.0F);
        }
        if (this.blinkCooldown > 0) {
            this.blinkCooldown--;
        }
        if (this.charmCooldown > 0) {
            this.charmCooldown--;
        }
        LivingEntity target = this.getTarget();
        if (target != null && target.isAlive()) {
            if (this.blinkCooldown == 0 && this.distanceToSqr(target) > 6.0 * 6.0 && this.distanceToSqr(target) < 24.0 * 24.0) {
                this.blink(target);
            } else if (this.charmCooldown == 0 && this.distanceToSqr(target) > 5.0 * 5.0 && this.distanceToSqr(target) < 14.0 * 14.0) {
                this.charm(target);
            }
        }
    }

    /** Vanishes in a puff of bats and steps out behind the target. Returns false if there was no room. */
    public boolean blink(LivingEntity target) {
        this.blinkCooldown = this.blinkCooldownTicks();
        Vec3 look = target.getLookAngle().multiply(1.0, 0.0, 1.0);
        Vec3 back = look.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : look.normalize().scale(-2.0);
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4.0;
            Vec3 offset = i == 0 ? back : new Vec3(Math.cos(angle) * 2.5, 0.0, Math.sin(angle) * 2.5);
            Vec3 spot = target.position().add(offset);
            net.minecraft.world.phys.AABB box = this.getBoundingBox().move(spot.subtract(this.position()));
            if (this.level().noCollision(this, box) && !this.level().containsAnyLiquid(box)) {
                if (this.level() instanceof ServerLevel server) {
                    server.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 1.0, this.getZ(), 30, 0.4, 0.8, 0.4, 0.02);
                    server.sendParticles(ParticleTypes.CRIMSON_SPORE, spot.x, spot.y + 1.0, spot.z, 20, 0.4, 0.8, 0.4, 0.02);
                }
                this.teleportTo(spot.x, spot.y, spot.z);
                this.level().playSound(null, spot.x, spot.y, spot.z, LegendsSounds.VAMPIRE_TELEPORT.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
                return true;
            }
        }
        return false;
    }

    protected int blinkCooldownTicks() {
        return BLINK_COOLDOWN;
    }

    /** A hypnotic stare: the victim is dragged towards the vampire. */
    public void charm(LivingEntity target) {
        this.charmCooldown = CHARM_COOLDOWN;
        if (VampireLogic.isProtected(target)) {
            return;
        }
        Vec3 pull = this.position().subtract(target.position());
        if (pull.lengthSqr() < 1.0E-4) {
            return;
        }
        target.setDeltaMovement(target.getDeltaMovement().add(pull.normalize().scale(0.8)).add(0.0, 0.15, 0.0));
        target.hurtMarked = true;
        this.triggerAnim("action", "cast");
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), LegendsSounds.VAMPIRE_CAST.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
    }

    @Override
    public boolean doHurtTarget(@NotNull Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity) {
            VampireLogic.drink(this, (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE));
            this.triggerAnim("action", "attack");
            this.playSound(LegendsSounds.CAVE_VAMPIRE_BITE.get(), 1.0F, 0.8F);
        }
        return hit;
    }

    // --- sounds ---

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return LegendsSounds.CASTLE_VAMPIRE_AMBIENT.get();
    }

    @Override
    protected @Nullable SoundEvent getHurtSound(@NotNull DamageSource source) {
        return LegendsSounds.CASTLE_VAMPIRE_HURT.get();
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return LegendsSounds.CASTLE_VAMPIRE_DEATH.get();
    }

    // --- animation ---

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 4, this::movement));
        controllers.add(new AnimationController<>(this, "action", 2, state -> PlayState.STOP)
                .triggerableAnim("attack", ATTACK).triggerableAnim("cast", CAST));
    }

    private PlayState movement(AnimationState<CastleVampire> state) {
        return state.setAndContinue(state.isMoving() ? WALK : IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
