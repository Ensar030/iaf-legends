package dev.ohnelags.iaflegends.ifrit.entity;

import dev.ohnelags.iaflegends.registry.LegendsSounds;

import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.ifrit.IfritBrain;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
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

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The Ifrit, fiendish lord of the Nether's flames. He hovers out of reach of swords, hurls fireballs, lets lava erupt
 * under his enemies (a short warning first), and sweeps everyone near him away with a whirl of flame. Under half
 * health he fights twice as fast and splits off fire clones. A clone is a weak, short-lived copy of him that leaves nothing behind.
 */
public class Ifrit extends Monster implements GeoEntity {
    public static final double DEFAULT_HEALTH = 600.0;
    public static final double CLONE_HEALTH = 30.0;
    public static final int FIREBALL_COOLDOWN = 50;
    public static final int ERUPTION_COOLDOWN = 140;
    public static final int VORTEX_COOLDOWN = 240;
    public static final int SUMMON_COOLDOWN = 360;
    public static final int MAX_CLONES = 3;
    public static final int CLONE_LIFETIME = 900;
    public static final double VORTEX_RANGE = 7.5;
    /** Ticks between two attacks, so that they come one after the other. */
    public static final int ATTACK_GAP = 24;

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.ifrit.idle");
    private static final RawAnimation CAST = RawAnimation.begin().thenPlay("animation.ifrit.cast");
    private static final RawAnimation SLAM = RawAnimation.begin().thenPlay("animation.ifrit.slam");

    private record Eruption(Vec3 pos, int ticks) {
    }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final boolean clone;
    private final ServerBossEvent bossEvent = new ServerBossEvent(this.getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
    private final List<Eruption> eruptions = new ArrayList<>();
    private Vec3 velocity = Vec3.ZERO;
    private int fireballCooldown = 60;
    private int eruptionCooldown = 120;
    private int vortexCooldown = 200;
    private int summonCooldown = 200;
    private int attackGap = 40;
    private int lifetime;
    @Nullable
    private UUID master;

    public Ifrit(EntityType<? extends Ifrit> type, Level level, boolean clone) {
        super(type, level);
        this.clone = clone;
        this.xpReward = clone ? 0 : 1000;
        this.setNoGravity(true);
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(clone ? CLONE_HEALTH : LegendsConfig.get(LegendsConfig.IFRIT_HEALTH));
        this.setHealth(this.getMaxHealth());
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, DEFAULT_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 48.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FLYING_SPEED, 0.4);
    }

    public boolean isClone() {
        return this.clone;
    }

    public boolean isEnraged() {
        return !this.clone && this.getHealth() < this.getMaxHealth() * 0.5F;
    }

    /** In the second phase everything comes twice as fast. */
    public int cooldown(int base) {
        return this.isEnraged() ? base / 2 : base;
    }

    public void setMaster(@Nullable UUID master) {
        this.master = master;
    }

    @Nullable
    public UUID master() {
        return this.master;
    }

    public int clonesNear() {
        if (!(this.level() instanceof ServerLevel server)) {
            return 0;
        }
        return server.getEntitiesOfClass(Ifrit.class, this.getBoundingBox().inflate(64.0),
                e -> e.isClone() && this.getUUID().equals(e.master()) && e.isAlive()).size();
    }

    @Override
    protected void registerGoals() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 5, false, false, e -> true));
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(@NotNull Entity entity) {
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, @NotNull DamageSource source) {
        return false;
    }

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        if (source.is(DamageTypes.FREEZE) || source.is(DamageTypes.DROWN)) {
            amount *= 2.0F; // the lord of flame hates cold and water
        }
        return super.hurt(source, amount);
    }

    @Override
    public void aiStep() {
        this.setDeltaMovement(Vec3.ZERO); // the flight below is steered by hand
        super.aiStep();
        if (this.level().isClientSide) {
            return;
        }
        this.setNoGravity(true);
        LivingEntity target = this.getTarget();
        if (target != null && !target.isAlive()) {
            target = null;
        }
        this.fly(target);
        this.tickEruptions();
        if (!this.clone) {
            this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
            this.bossEvent.setVisible(target != null);
            if (target == null && this.tickCount % 20 == 0) {
                this.heal(2.0F);
            }
        } else if (++this.lifetime > CLONE_LIFETIME || !this.masterAlive()) {
            this.vanish();
            return;
        }
        this.fireballCooldown = Math.max(0, this.fireballCooldown - (this.isEnraged() ? 2 : 1));
        this.eruptionCooldown = Math.max(0, this.eruptionCooldown - (this.isEnraged() ? 2 : 1));
        this.vortexCooldown = Math.max(0, this.vortexCooldown - (this.isEnraged() ? 2 : 1));
        this.summonCooldown = Math.max(0, this.summonCooldown - 1);
        this.attackGap = Math.max(0, this.attackGap - 1);
        if (target != null && this.attackGap == 0) {
            this.decide(target);
        }
        if (this.tickCount % 3 == 0 && this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 1.0, this.getZ(), 3, 0.5, 1.2, 0.5, 0.01);
            if (!this.clone) {
                server.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 3.2, this.getZ(), 1, 0.4, 0.3, 0.4, 0.01);
            }
        }
    }

    private boolean masterAlive() {
        if (this.master == null || !(this.level() instanceof ServerLevel server)) {
            return false;
        }
        Entity owner = server.getEntity(this.master);
        return owner != null && owner.isAlive();
    }

    private void vanish() {
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 1.0, this.getZ(), 20, 0.4, 0.8, 0.4, 0.02);
        }
        this.discard();
    }

    private void fly(@Nullable LivingEntity target) {
        if (target != null) {
            Vec3 goal = IfritBrain.hoverPoint(this.position(), target.position());
            this.velocity = IfritBrain.steer(this.position(), goal, this.velocity, this.clone ? 0.3 : IfritBrain.MAX_SPEED);
            float yaw = IfritBrain.yawTowards(this.position(), target.position());
            float turned = this.getYRot() + Mth.clamp(Mth.wrapDegrees(yaw - this.getYRot()), -8.0F, 8.0F);
            this.setYRot(turned);
            this.yBodyRot = turned;
            this.yHeadRot = turned;
            this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        } else {
            this.velocity = this.velocity.scale(0.8);
        }
        this.move(MoverType.SELF, this.velocity);
        if (this.horizontalCollision || this.verticalCollision) {
            this.velocity = this.velocity.scale(0.5);
        }
    }

    /** Chooses what to do next: the rarest attack that is ready, and only against a target close enough. */
    private void decide(LivingEntity target) {
        double distance = this.distanceTo(target);
        if (!this.clone && this.isEnraged() && this.summonCooldown == 0 && this.clonesNear() < MAX_CLONES) {
            this.summonClones(target);
        } else if (!this.clone && this.vortexCooldown == 0 && distance < VORTEX_RANGE) {
            this.vortex();
        } else if (!this.clone && this.eruptionCooldown == 0 && distance < 40.0) {
            this.startEruptions(target);
        } else if (this.fireballCooldown == 0 && distance < 40.0) {
            this.shootFireballs(target);
        }
    }

    // --- the attacks ---

    /** Three fireballs in a fan. Like every ghast or blaze fireball they only set blocks on fire if the mobGriefing game rule allows it. */
    public void shootFireballs(LivingEntity target) {
        this.fireballCooldown = this.cooldown(FIREBALL_COOLDOWN);
        this.attackGap = this.cooldown(ATTACK_GAP);
        Vec3 from = this.getEyePosition().add(0.0, -0.3, 0.0);
        Vec3 to = target.getEyePosition().subtract(from).normalize();
        for (int i = -1; i <= 1; i++) {
            double spread = i * 0.12;
            Vec3 dir = new Vec3(to.x + to.z * spread, to.y, to.z - to.x * spread).normalize().scale(0.9);
            SmallFireball ball = new SmallFireball(this.level(), this, dir);
            ball.setPos(from.x, from.y, from.z);
            this.level().addFreshEntity(ball);
        }
        this.triggerAnim("action", "cast");
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), LegendsSounds.IFRIT_FIREBALL.get(), SoundSource.HOSTILE, 3.0F, 1.0F);
    }

    /** Lava will break out under the target and around it. The warning lasts {@link IfritBrain#ERUPTION_DELAY} ticks. */
    public void startEruptions(LivingEntity target) {
        this.eruptionCooldown = this.cooldown(ERUPTION_COOLDOWN);
        this.attackGap = this.cooldown(ATTACK_GAP);
        Vec3 ground = new Vec3(target.getX(), target.getY(), target.getZ());
        for (Vec3 spot : IfritBrain.eruptionSpots(ground, this.random, this.isEnraged() ? 6 : 4)) {
            this.eruptions.add(new Eruption(spot, IfritBrain.ERUPTION_DELAY));
        }
        this.triggerAnim("action", "slam");
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), LegendsSounds.IFRIT_FLAMES.get(), SoundSource.HOSTILE, 3.0F, 1.0F);
    }

    public int pendingEruptions() {
        return this.eruptions.size();
    }

    private void tickEruptions() {
        if (this.eruptions.isEmpty() || !(this.level() instanceof ServerLevel server)) {
            return;
        }
        List<Eruption> next = new ArrayList<>();
        for (Eruption e : this.eruptions) {
            int left = e.ticks() - 1;
            if (left > 0) {
                if (left % 2 == 0) {
                    double radius = IfritBrain.ERUPTION_RADIUS * left / IfritBrain.ERUPTION_DELAY;
                    for (int k = 0; k < 6; k++) {
                        double angle = k * Math.PI / 3.0 + left * 0.3;
                        server.sendParticles(ParticleTypes.FLAME, e.pos().x + Math.cos(angle) * radius, e.pos().y + 0.2, e.pos().z + Math.sin(angle) * radius,
                                1, 0.0, 0.0, 0.0, 0.0);
                    }
                    server.sendParticles(ParticleTypes.LAVA, e.pos().x, e.pos().y + 0.2, e.pos().z, 1, 1.0, 0.0, 1.0, 0.0);
                }
                next.add(new Eruption(e.pos(), left));
            } else {
                this.erupt(server, e.pos());
            }
        }
        this.eruptions.clear();
        this.eruptions.addAll(next);
    }

    private void erupt(ServerLevel server, Vec3 pos) {
        AABB area = new AABB(pos.x - IfritBrain.ERUPTION_RADIUS, pos.y - 1.0, pos.z - IfritBrain.ERUPTION_RADIUS,
                pos.x + IfritBrain.ERUPTION_RADIUS, pos.y + 5.0, pos.z + IfritBrain.ERUPTION_RADIUS);
        for (LivingEntity victim : server.getEntitiesOfClass(LivingEntity.class, area, e -> !(e instanceof Ifrit) && e.isAlive()
                && !(e instanceof Player p && (p.isSpectator() || p.getAbilities().invulnerable)))) {
            if (Math.hypot(victim.getX() - pos.x, victim.getZ() - pos.z) <= IfritBrain.ERUPTION_RADIUS) {
                victim.hurt(this.damageSources().mobAttack(this), 12.0F);
                victim.igniteForSeconds(6.0F);
                victim.setDeltaMovement(victim.getDeltaMovement().add(0.0, 0.9, 0.0));
                victim.hurtMarked = true;
            }
        }
        server.sendParticles(ParticleTypes.LAVA, pos.x, pos.y + 0.5, pos.z, 40, 1.0, 1.5, 1.0, 0.2);
        server.sendParticles(ParticleTypes.FLAME, pos.x, pos.y + 1.0, pos.z, 40, 0.8, 2.0, 0.8, 0.15);
        server.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.5F, 0.6F);
        if (LegendsConfig.get(LegendsConfig.IFRIT_GRIEFING)) {
            BlockPos centre = BlockPos.containing(pos);
            for (int i = 0; i < 8; i++) {
                BlockPos fire = centre.offset(this.random.nextInt(5) - 2, 0, this.random.nextInt(5) - 2);
                if (server.isEmptyBlock(fire) && BaseFireBlock.canBePlacedAt(server, fire, net.minecraft.core.Direction.UP)) {
                    server.setBlockAndUpdate(fire, BaseFireBlock.getState(server, fire));
                }
            }
        }
    }

    /** A whirl of flame: everyone near is burned and thrown away. Returns how many it hit. */
    public int vortex() {
        this.vortexCooldown = this.cooldown(VORTEX_COOLDOWN);
        this.attackGap = this.cooldown(ATTACK_GAP);
        int hit = 0;
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(VORTEX_RANGE),
                e -> !(e instanceof Ifrit) && e.isAlive() && !(e instanceof Player p && (p.isSpectator() || p.getAbilities().invulnerable)))) {
            Vec3 away = victim.position().subtract(this.position()).multiply(1.0, 0.0, 1.0);
            away = away.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : away.normalize();
            if (victim.hurt(this.damageSources().mobAttack(this), 7.0F)) {
                victim.igniteForSeconds(5.0F);
                victim.setDeltaMovement(victim.getDeltaMovement().add(away.scale(1.6)).add(0.0, 0.5, 0.0));
                victim.hurtMarked = true;
                hit++;
            }
        }
        if (this.level() instanceof ServerLevel server) {
            for (int ring = 1; ring <= 3; ring++) {
                for (int k = 0; k < 24; k++) {
                    double angle = k * Math.PI / 12.0;
                    server.sendParticles(ParticleTypes.FLAME, this.getX() + Math.cos(angle) * ring * 2.4, this.getY() + 0.6, this.getZ() + Math.sin(angle) * ring * 2.4,
                            1, 0.0, 0.1, 0.0, 0.05);
                }
            }
        }
        this.triggerAnim("action", "slam");
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), LegendsSounds.IFRIT_FLAMES.get(), SoundSource.HOSTILE, 4.0F, 0.8F);
        return hit;
    }

    /** Splits off fire clones, up to {@link #MAX_CLONES} at a time. Returns how many came. */
    public int summonClones(LivingEntity target) {
        this.summonCooldown = SUMMON_COOLDOWN;
        this.attackGap = this.cooldown(ATTACK_GAP);
        if (!(this.level() instanceof ServerLevel server)) {
            return 0;
        }
        int made = 0;
        for (int i = 0; i < 2 && this.clonesNear() < MAX_CLONES; i++) {
            Ifrit copy = LegendsEntities.IFRIT_CLONE.get().create(server);
            if (copy == null) {
                continue;
            }
            double angle = this.random.nextDouble() * Math.PI * 2.0;
            copy.moveTo(this.getX() + Math.cos(angle) * 4.0, this.getY(), this.getZ() + Math.sin(angle) * 4.0, this.getYRot(), 0.0F);
            copy.finalizeSpawn(server, server.getCurrentDifficultyAt(copy.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
            copy.setMaster(this.getUUID());
            copy.setTarget(target);
            server.addFreshEntity(copy);
            made++;
        }
        if (made > 0) {
            server.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 2.0, this.getZ(), 60, 1.5, 1.5, 1.5, 0.1);
            this.playSound(LegendsSounds.IFRIT_ROAR.get(), 4.0F, 1.0F);
            this.triggerAnim("action", "cast");
        }
        return made;
    }

    // --- life and death ---

    @Override
    public void die(@NotNull DamageSource source) {
        super.die(source);
        this.bossEvent.setVisible(false);
        if (!this.clone && this.level() instanceof ServerLevel server) {
            for (Ifrit copy : server.getEntitiesOfClass(Ifrit.class, this.getBoundingBox().inflate(128.0), e -> e.isClone() && this.getUUID().equals(e.master()))) {
                copy.vanish();
            }
        }
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        this.bossEvent.setName(this.getDisplayName());
    }

    @Override
    public void startSeenByPlayer(@NotNull ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (!this.clone) {
            this.bossEvent.addPlayer(player);
        }
    }

    @Override
    public void stopSeenByPlayer(@NotNull ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.master != null) {
            tag.putUUID("Master", this.master);
        }
        tag.putInt("Lifetime", this.lifetime);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.master = tag.hasUUID("Master") ? tag.getUUID("Master") : null;
        this.lifetime = tag.getInt("Lifetime");
        if (this.hasCustomName()) {
            this.bossEvent.setName(this.getDisplayName());
        }
    }

    // --- sounds ---

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return this.clone ? null : LegendsSounds.IFRIT_AMBIENT.get();
    }

    @Override
    protected @Nullable SoundEvent getHurtSound(@NotNull DamageSource source) {
        return LegendsSounds.IFRIT_HURT.get();
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return LegendsSounds.IFRIT_DEATH.get();
    }

    // --- animation ---

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 4, state -> state.setAndContinue(IDLE)));
        controllers.add(new AnimationController<>(this, "action", 2, state -> PlayState.STOP)
                .triggerableAnim("cast", CAST).triggerableAnim("slam", SLAM));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
