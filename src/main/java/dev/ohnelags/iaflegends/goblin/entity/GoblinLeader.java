package dev.ohnelags.iaflegends.goblin.entity;

import dev.ohnelags.iaflegends.registry.LegendsSounds;

import dev.ohnelags.iaflegends.config.LegendsConfig;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * The Goblin Chief (forest) or Goblin King (caves). Stronger and bigger; his tribe fights harder around him
 * (Strength) and he rallies it with a war cry as soon as he has a target. Drops the tribe's relic.
 */
public class GoblinLeader extends Goblin {
    public static final double AURA_RANGE = 16.0;
    public static final double RALLY_RANGE = 40.0;

    private int auraCooldown = 20;
    private boolean rallied;

    public GoblinLeader(EntityType<? extends GoblinLeader> type, Level level, boolean cave) {
        super(type, level, cave);
        this.xpReward = 60;
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(LegendsConfig.get(LegendsConfig.GOBLIN_LEADER_HEALTH));
        this.setHealth(this.getMaxHealth());
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createLeaderAttributes() {
        return Goblin.createAttributes()
                .add(Attributes.MAX_HEALTH, 120.0)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    public boolean isLeader() {
        return true;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            return;
        }
        if (--this.auraCooldown <= 0) {
            this.inspire();
        }
        LivingEntity target = this.getTarget();
        if (target != null && !this.rallied) {
            this.rally(target);
        } else if (target == null) {
            this.rallied = false;
        }
    }

    /** Gives every goblin of the tribe nearby Strength. Returns how many were inspired. */
    public int inspire() {
        this.auraCooldown = 100;
        int count = 0;
        for (Goblin goblin : this.level().getEntitiesOfClass(Goblin.class, this.getBoundingBox().inflate(AURA_RANGE),
                g -> g != this && g.getTribeId() == this.getTribeId())) {
            goblin.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 140, 0, true, true));
            count++;
        }
        return count;
    }

    /** The war cry: every goblin of the tribe within reach takes up the leader's fight. Returns how many answered. */
    public int rally(@NotNull LivingEntity target) {
        this.rallied = true;
        int count = 0;
        for (Goblin goblin : this.level().getEntitiesOfClass(Goblin.class, this.getBoundingBox().inflate(RALLY_RANGE),
                g -> g != this && g.getTribeId() == this.getTribeId() && g.getTarget() == null)) {
            goblin.setTarget(target);
            count++;
        }
        this.playSound(LegendsSounds.GOBLIN_LEADER_ROAR.get(), 2.0F, 1.0F);
        return count;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    // --- sounds ---

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return LegendsSounds.GOBLIN_LEADER_AMBIENT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return LegendsSounds.GOBLIN_LEADER_HURT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return LegendsSounds.GOBLIN_LEADER_DEATH.get();
    }
}
