package dev.ohnelags.iaflegends.vampire.entity;

import dev.ohnelags.iaflegends.registry.LegendsSounds;

import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The Vampire Lord, master of the castle. A mini-boss: he drains the blood of everyone near him, calls swarms of cave
 * vampires and blinks about the hall. Under half health he turns faster and calls more. The sun does not burn him.
 */
public class VampireLord extends CastleVampire {
    public static final double DEFAULT_HEALTH = 300.0;
    public static final int DRAIN_COOLDOWN = 140;
    public static final int SUMMON_COOLDOWN = 260;
    public static final double DRAIN_RANGE = 9.0;
    public static final int MAX_SWARM = 6;

    private final ServerBossEvent bossEvent = new ServerBossEvent(this.getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
    private int drainCooldown = 80;
    private int summonCooldown = 120;

    public VampireLord(EntityType<? extends VampireLord> type, Level level) {
        super(type, level);
        this.xpReward = 400;
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(LegendsConfig.get(LegendsConfig.VAMPIRE_LORD_HEALTH));
        this.setHealth(this.getMaxHealth());
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return CastleVampire.createAttributes()
                .add(Attributes.MAX_HEALTH, DEFAULT_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    public boolean isEnraged() {
        return this.getHealth() < this.getMaxHealth() * 0.5F;
    }

    @Override
    protected boolean burnsInSun() {
        return false;
    }

    @Override
    protected int blinkCooldownTicks() {
        return this.isEnraged() ? 70 : 140;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            return;
        }
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        LivingEntity target = this.getTarget();
        this.bossEvent.setVisible(target != null && target.isAlive());
        if (this.drainCooldown > 0) {
            this.drainCooldown--;
        }
        if (this.summonCooldown > 0) {
            this.summonCooldown--;
        }
        if (target != null && target.isAlive()) {
            if (this.drainCooldown == 0) {
                this.drain();
            }
            if (this.summonCooldown == 0) {
                this.summonBats();
            }
        }
    }

    /** Drains the blood of everything within reach: damage to them, health to him. Returns how many were drained. */
    public int drain() {
        this.drainCooldown = this.isEnraged() ? DRAIN_COOLDOWN / 2 : DRAIN_COOLDOWN;
        int drained = 0;
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(DRAIN_RANGE),
                e -> e != this && !(e instanceof CastleVampire) && !(e instanceof CaveVampire) && e.isAlive()
                        && !(e instanceof net.minecraft.world.entity.player.Player p && (p.isSpectator() || p.getAbilities().invulnerable)))) {
            if (victim.hurt(this.damageSources().indirectMagic(this, this), 4.0F)) {
                drained++;
                this.heal(4.0F);
                if (this.level() instanceof ServerLevel server) {
                    server.sendParticles(ParticleTypes.DAMAGE_INDICATOR, victim.getX(), victim.getY() + 1.0, victim.getZ(), 6, 0.3, 0.5, 0.3, 0.1);
                }
            }
        }
        if (drained > 0) {
            this.triggerAnim("action", "cast");
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), LegendsSounds.VAMPIRE_LORD_HEARTBEAT.get(), SoundSource.HOSTILE, 3.0F, 1.0F);
        }
        return drained;
    }

    /** Calls cave vampires out of the dark, up to {@link #MAX_SWARM} at a time. Returns how many came. */
    public int summonBats() {
        this.summonCooldown = this.isEnraged() ? SUMMON_COOLDOWN / 2 : SUMMON_COOLDOWN;
        if (!(this.level() instanceof ServerLevel server)) {
            return 0;
        }
        int alive = server.getEntitiesOfClass(CaveVampire.class, this.getBoundingBox().inflate(24.0)).size();
        int summoned = 0;
        for (int i = 0; i < (this.isEnraged() ? 4 : 3) && alive + summoned < MAX_SWARM; i++) {
            CaveVampire bat = LegendsEntities.CAVE_VAMPIRE.get().create(server);
            if (bat == null) {
                continue;
            }
            bat.moveTo(this.getX() + (this.random.nextDouble() - 0.5) * 6.0, this.getY() + 1.5 + this.random.nextDouble() * 2.0,
                    this.getZ() + (this.random.nextDouble() - 0.5) * 6.0, this.random.nextFloat() * 360.0F, 0.0F);
            if (!server.noCollision(bat)) {
                continue;
            }
            bat.finalizeSpawn(server, server.getCurrentDifficultyAt(bat.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
            bat.setTarget(this.getTarget());
            server.addFreshEntity(bat);
            summoned++;
        }
        if (summoned > 0) {
            server.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 2.0, this.getZ(), 40, 1.0, 1.0, 1.0, 0.05);
            this.playSound(LegendsSounds.VAMPIRE_WINGS.get(), 2.0F, 1.0F);
        }
        return summoned;
    }

    @Override
    public void die(@NotNull DamageSource source) {
        super.die(source);
        this.bossEvent.setVisible(false);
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
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    // --- sounds ---

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return LegendsSounds.VAMPIRE_LORD_AMBIENT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return LegendsSounds.VAMPIRE_LORD_HURT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return LegendsSounds.VAMPIRE_LORD_DEATH.get();
    }
}
