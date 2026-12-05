package dev.ohnelags.iaflegends.automaton.entity;

import dev.ohnelags.iaflegends.registry.LegendsSounds;

import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The Automaton Creator, who rides a huge mech and commands an army of Barb Wheels and Bladeseekers. He rests in the
 * Clockwork Foundry until someone comes near. In battle he lets his gatling rain arrows, stamps the ground (a shockwave
 * after a warning), builds new machines and, in the second phase, charges at his enemy. When he falls, his machines go quiet.
 */
public class AutomatonCreator extends Monster implements GeoEntity {
    public static final double DEFAULT_HEALTH = 500.0;
    public static final int GATLING_COOLDOWN = 70;
    public static final int STOMP_COOLDOWN = 160;
    public static final int SUMMON_COOLDOWN = 320;
    public static final int CHARGE_COOLDOWN = 200;
    public static final int STOMP_DELAY = 18;
    public static final double STOMP_RADIUS = 8.0;
    public static final int MAX_MACHINES = 5;
    public static final double WAKE_RANGE = 18.0;
    public static final int ATTACK_GAP = 30;

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.automaton_creator.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.automaton_creator.walk");
    private static final RawAnimation STOMP = RawAnimation.begin().thenPlay("animation.automaton_creator.stomp");
    private static final RawAnimation VOLLEY = RawAnimation.begin().thenPlay("animation.automaton_creator.volley");
    private static final RawAnimation CAST = RawAnimation.begin().thenPlay("animation.automaton_creator.cast");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new ServerBossEvent(this.getDisplayName(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);
    private boolean dormant;
    private int gatlingCooldown = 60;
    private int stompCooldown = 100;
    private int summonCooldown = 60;
    private int chargeCooldown = 160;
    private int attackGap = 40;
    private int stompTicks;
    private int chargeTicks;
    private Vec3 chargeDirection = Vec3.ZERO;

    public AutomatonCreator(EntityType<? extends AutomatonCreator> type, Level level) {
        super(type, level);
        this.xpReward = 600;
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(LegendsConfig.get(LegendsConfig.AUTOMATON_CREATOR_HEALTH));
        this.setHealth(this.getMaxHealth());
        this.setPersistenceRequired();
        this.bossEvent.setVisible(false); // no bar while he sleeps
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, DEFAULT_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.26);
    }

    public boolean isDormant() {
        return this.dormant;
    }

    /** Puts the Creator to rest (his mech stands still until someone comes near or hits it). */
    public void setDormant(boolean dormant) {
        this.dormant = dormant;
        this.setNoAi(dormant);
    }

    public boolean isOverdriven() {
        return this.getHealth() < this.getMaxHealth() * 0.5F;
    }

    public int cooldown(int base) {
        return this.isOverdriven() ? base / 2 : base;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 5, false, false, e -> true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Automaton.class, 5, false, false, e -> ((Automaton) e).isOwned()));
    }

    @Override
    public boolean canAttack(@NotNull LivingEntity target) {
        return !Automaton.sameSide(this, target) && super.canAttack(target);
    }

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        if (source.getEntity() != null && source.getEntity() != this && Automaton.sameSide(this, source.getEntity())) {
            return false; // a stray arrow of one of his machines
        }
        if (this.dormant && amount > 0.0F) {
            this.wake();
        }
        return super.hurt(source, amount);
    }

    /** The mech powers up. */
    public void wake() {
        this.setDormant(false);
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 4.0, this.getZ(), 30, 0.6, 0.4, 0.6, 0.05);
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 2.0, this.getZ(), 40, 1.0, 1.5, 1.0, 0.3);
        }
        this.playSound(LegendsSounds.CREATOR_WAKE.get(), 3.0F, 1.0F);
        this.triggerAnim("action", "cast");
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            return;
        }
        if (this.dormant) {
            Player near = this.level().getNearestPlayer(this, WAKE_RANGE);
            if (LegendsConfig.get(LegendsConfig.AUTOMATON_ENABLED) && near != null && !near.isSpectator() && !near.getAbilities().invulnerable) {
                this.wake();
            }
            return;
        }
        LivingEntity target = this.getTarget();
        if (target != null && !target.isAlive()) {
            target = null;
        }
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        this.bossEvent.setVisible(target != null);
        if (this.tickCount % 3 == 0 && this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX() - 0.6, this.getY() + 4.6, this.getZ() - 0.6, 1, 0.1, 0.0, 0.1, 0.01);
        }
        this.gatlingCooldown = Math.max(0, this.gatlingCooldown - 1);
        this.stompCooldown = Math.max(0, this.stompCooldown - 1);
        this.chargeCooldown = Math.max(0, this.chargeCooldown - 1);
        this.summonCooldown = Math.max(0, this.summonCooldown - 1);
        this.attackGap = Math.max(0, this.attackGap - 1);
        this.tickStomp();
        this.tickCharge();
        if (target != null && this.attackGap == 0 && this.stompTicks == 0 && this.chargeTicks == 0) {
            this.decide(target);
        }
    }

    private void decide(LivingEntity target) {
        double distance = this.distanceTo(target);
        if (this.summonCooldown == 0 && this.machinesNear() < 2) {
            this.summonMachines(target);
        } else if (this.isOverdriven() && this.chargeCooldown == 0 && distance > 6.0 && distance < 24.0) {
            this.startCharge(target);
        } else if (this.stompCooldown == 0 && distance < STOMP_RADIUS - 1.0) {
            this.startStomp();
        } else if (this.gatlingCooldown == 0 && distance > 5.0 && distance < 32.0) {
            this.gatling(target);
        }
    }

    // --- the attacks ---

    /** A burst of arrows from the gatling arm. Returns how many were fired. */
    public int gatling(LivingEntity target) {
        this.gatlingCooldown = this.cooldown(GATLING_COOLDOWN);
        this.attackGap = this.cooldown(ATTACK_GAP);
        int shots = this.isOverdriven() ? 8 : 5;
        for (int i = 0; i < shots; i++) {
            Arrow arrow = new Arrow(this.level(), this, new ItemStack(Items.ARROW), null);
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            arrow.setBaseDamage(3.5);
            arrow.setPos(this.getX(), this.getY() + 3.4, this.getZ());
            double dx = target.getX() - this.getX() + (this.random.nextDouble() - 0.5) * 3.0;
            double dy = target.getY(0.5) - arrow.getY();
            double dz = target.getZ() - this.getZ() + (this.random.nextDouble() - 0.5) * 3.0;
            arrow.shoot(dx, dy + Math.hypot(dx, dz) * 0.15, dz, 2.2F, 3.0F);
            this.level().addFreshEntity(arrow);
        }
        this.triggerAnim("action", "volley");
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), LegendsSounds.CREATOR_GATLING.get(), SoundSource.HOSTILE, 3.0F, 1.0F);
        return shots;
    }

    /** The mech raises a leg: the ground shakes {@link #STOMP_DELAY} ticks later. */
    public void startStomp() {
        this.stompCooldown = this.cooldown(STOMP_COOLDOWN);
        this.attackGap = this.cooldown(ATTACK_GAP);
        this.stompTicks = STOMP_DELAY;
        this.triggerAnim("action", "stomp");
    }

    public boolean isStomping() {
        return this.stompTicks > 0;
    }

    private void tickStomp() {
        if (this.stompTicks <= 0) {
            return;
        }
        this.stompTicks--;
        this.getNavigation().stop();
        if (this.stompTicks == 0 && this.level() instanceof ServerLevel server) {
            for (LivingEntity victim : server.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(STOMP_RADIUS, 1.5, STOMP_RADIUS),
                    e -> e != this && !(e instanceof Automaton) && e.isAlive() && e.onGround()
                            && !(e instanceof Player p && (p.isSpectator() || p.getAbilities().invulnerable)))) {
                Vec3 away = victim.position().subtract(this.position()).multiply(1.0, 0.0, 1.0);
                away = away.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : away.normalize();
                victim.hurt(this.damageSources().mobAttack(this), 10.0F);
                victim.setDeltaMovement(victim.getDeltaMovement().add(away.scale(0.9)).add(0.0, 0.7, 0.0));
                victim.hurtMarked = true;
            }
            for (int ring = 1; ring <= 4; ring++) {
                for (int k = 0; k < 20; k++) {
                    double angle = k * Math.PI / 10.0;
                    server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX() + Math.cos(angle) * ring * 2.0, this.getY() + 0.2,
                            this.getZ() + Math.sin(angle) * ring * 2.0, 1, 0.0, 0.05, 0.0, 0.02);
                }
            }
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), LegendsSounds.CREATOR_STOMP.get(), SoundSource.HOSTILE, 3.0F, 1.0F);
        }
    }

    /** Second phase: the mech charges at its enemy and rams whatever stands in the way. */
    public void startCharge(LivingEntity target) {
        this.chargeCooldown = CHARGE_COOLDOWN;
        this.attackGap = this.cooldown(ATTACK_GAP);
        Vec3 to = target.position().subtract(this.position()).multiply(1.0, 0.0, 1.0);
        this.chargeDirection = to.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : to.normalize();
        this.chargeTicks = 18;
        this.playSound(LegendsSounds.CREATOR_CHARGE.get(), 3.0F, 1.0F);
    }

    public boolean isCharging() {
        return this.chargeTicks > 0;
    }

    private void tickCharge() {
        if (this.chargeTicks <= 0) {
            return;
        }
        this.chargeTicks--;
        this.setDeltaMovement(this.chargeDirection.x * 0.85, this.getDeltaMovement().y, this.chargeDirection.z * 0.85);
        this.hasImpulse = true;
        this.setYRot((float) (Math.atan2(-this.chargeDirection.x, this.chargeDirection.z) * 180.0 / Math.PI));
        this.yBodyRot = this.getYRot();
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.8),
                e -> e != this && !(e instanceof Automaton) && e.isAlive() && !(e instanceof Player p && (p.isSpectator() || p.getAbilities().invulnerable)))) {
            if (victim.hurt(this.damageSources().mobAttack(this), 12.0F)) {
                victim.setDeltaMovement(victim.getDeltaMovement().add(this.chargeDirection.scale(1.4)).add(0.0, 0.5, 0.0));
                victim.hurtMarked = true;
            }
        }
    }

    public int machinesNear() {
        if (!(this.level() instanceof ServerLevel server)) {
            return 0;
        }
        return server.getEntitiesOfClass(Automaton.class, this.getBoundingBox().inflate(64.0), e -> this.getUUID().equals(e.master()) && e.isAlive()).size();
    }

    /** Builds new machines next to the mech, up to {@link #MAX_MACHINES}. Returns how many were built. */
    public int summonMachines(LivingEntity target) {
        this.summonCooldown = this.cooldown(SUMMON_COOLDOWN);
        this.attackGap = this.cooldown(ATTACK_GAP);
        if (!(this.level() instanceof ServerLevel server)) {
            return 0;
        }
        int built = 0;
        for (int i = 0; i < 3 && this.machinesNear() < MAX_MACHINES; i++) {
            var type = (i % 2 == 0 ? LegendsEntities.BLADESEEKER : LegendsEntities.BARB_WHEEL).get();
            Automaton machine = type.create(server);
            if (machine == null) {
                continue;
            }
            double angle = this.random.nextDouble() * Math.PI * 2.0;
            machine.moveTo(this.getX() + Math.cos(angle) * 3.5, this.getY(), this.getZ() + Math.sin(angle) * 3.5, this.getYRot(), 0.0F);
            if (!server.noCollision(machine)) {
                continue;
            }
            machine.finalizeSpawn(server, server.getCurrentDifficultyAt(machine.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
            machine.setMaster(this.getUUID());
            machine.setTarget(target);
            server.addFreshEntity(machine);
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, machine.getX(), machine.getY() + 0.8, machine.getZ(), 20, 0.3, 0.5, 0.3, 0.2);
            built++;
        }
        if (built > 0) {
            this.playSound(LegendsSounds.CREATOR_SUMMON.get(), 3.0F, 1.0F);
            this.triggerAnim("action", "cast");
        }
        return built;
    }

    // --- life and death ---

    @Override
    public void die(@NotNull DamageSource source) {
        super.die(source);
        this.bossEvent.setVisible(false);
        if (this.level() instanceof ServerLevel server) {
            for (Automaton machine : server.getEntitiesOfClass(Automaton.class, this.getBoundingBox().inflate(128.0), e -> this.getUUID().equals(e.master()))) {
                machine.shutDown();
            }
        }
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        this.bossEvent.setName(this.getDisplayName());
    }

    @Override
    public void startSeenByPlayer(@NotNull ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(@NotNull ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Dormant", this.dormant);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.dormant = tag.getBoolean("Dormant");
        if (this.hasCustomName()) {
            this.bossEvent.setName(this.getDisplayName());
        }
    }

    @Override
    protected @Nullable SoundEvent getHurtSound(@NotNull DamageSource source) {
        return LegendsSounds.CREATOR_HURT.get();
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return LegendsSounds.CREATOR_DEATH.get();
    }

    @Override
    protected void playStepSound(@NotNull net.minecraft.core.BlockPos pos, @NotNull net.minecraft.world.level.block.state.BlockState state) {
        this.playSound(LegendsSounds.CREATOR_STEP.get(), 1.2F, 1.0F);
    }

    // --- animation ---

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 4, state -> state.setAndContinue(state.isMoving() ? WALK : IDLE)));
        controllers.add(new AnimationController<>(this, "action", 2, state -> PlayState.STOP)
                .triggerableAnim("stomp", STOMP).triggerableAnim("volley", VOLLEY).triggerableAnim("cast", CAST));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
