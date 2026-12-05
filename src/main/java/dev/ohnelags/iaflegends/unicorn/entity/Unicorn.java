package dev.ohnelags.iaflegends.unicorn.entity;

import dev.ohnelags.iaflegends.registry.LegendsSounds;

import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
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

import java.util.UUID;

/**
 * The Unicorn: a gentle, horse-like creature with a grey, pink or yellow mane.
 * <ul>
 *     <li>Tamed like a horse (ride it until it trusts you); once tamed it carries its rider without a saddle.</li>
 *     <li>Shies away from monsters while it is wild.</li>
 *     <li>Its presence heals: a tamed unicorn mends its owner and the owner's pets nearby, a wild one the animals around it.</li>
 * </ul>
 */
public class Unicorn extends AbstractHorse implements GeoEntity {
    public enum ManeColor {
        GREY, PINK, YELLOW;

        public static ManeColor byId(int id) {
            ManeColor[] values = values();
            return values[Math.floorMod(id, values.length)];
        }

        public String key() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final int HEAL_INTERVAL_TICKS = 60;
    public static final double HEAL_RADIUS = 6.0;
    public static final float HEAL_AMOUNT = 1.0F;

    private static final EntityDataAccessor<Integer> MANE = SynchedEntityData.defineId(Unicorn.class, EntityDataSerializers.INT);

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.unicorn.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.unicorn.walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.unicorn.run");
    private static final RawAnimation GRAZE = RawAnimation.begin().thenPlay("animation.unicorn.graze");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public Unicorn(EntityType<? extends AbstractHorse> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractHorse.createBaseHorseAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.JUMP_STRENGTH, 0.85);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        // wild unicorns keep their distance from monsters; tamed ones trust their rider
        this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, LivingEntity.class, 10.0F, 1.2, 1.6,
                e -> e instanceof Enemy && !this.isTamed() && !this.isVehicle()));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MANE, 0);
    }

    public ManeColor getManeColor() {
        return ManeColor.byId(this.entityData.get(MANE));
    }

    public void setManeColor(ManeColor color) {
        this.entityData.set(MANE, color.ordinal());
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor level, @NotNull DifficultyInstance difficulty,
                                                  @NotNull MobSpawnType reason, @Nullable SpawnGroupData data) {
        RandomSource random = level.getRandom();
        this.setManeColor(ManeColor.byId(random.nextInt(ManeColor.values().length)));
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    // --- riding: a tamed unicorn needs no saddle ---

    @Override
    public boolean isSaddleable() {
        return false;
    }

    @Override
    public boolean isSaddled() {
        return this.isTamed();
    }

    // --- healing presence ---

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level() instanceof ServerLevel server && !this.isBaby() && this.tickCount % HEAL_INTERVAL_TICKS == 0) {
            this.healNearby(server);
        }
    }

    /** Heals the creatures this unicorn cares about. Returns how many were healed. */
    public int healNearby(ServerLevel level) {
        int healed = 0;
        AABB area = this.getBoundingBox().inflate(HEAL_RADIUS);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, this::caresFor)) {
            if (target.getHealth() < target.getMaxHealth()) {
                target.heal(HEAL_AMOUNT);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.getX(), target.getY() + target.getBbHeight() * 0.6,
                        target.getZ(), 4, 0.3, 0.3, 0.3, 0.0);
                healed++;
            }
        }
        if (healed > 0) {
            this.playSound(LegendsSounds.UNICORN_HEAL.get(), 0.8F, 1.0F);
            level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 2.4, this.getZ(), 6, 0.2, 0.2, 0.2, 0.02);
        }
        return healed;
    }

    private boolean caresFor(LivingEntity target) {
        if (target == this || !target.isAlive() || target instanceof Enemy) {
            return false;
        }
        if (this.isTamed()) {
            UUID owner = this.getOwnerUUID();
            if (owner == null) {
                return false;
            }
            if (target instanceof Player player) {
                return owner.equals(player.getUUID());
            }
            return target instanceof OwnableEntity pet && owner.equals(pet.getOwnerUUID());
        }
        return target instanceof Animal;
    }

    // --- breeding ---

    @Override
    public boolean canMate(@NotNull net.minecraft.world.entity.animal.Animal other) {
        return other instanceof Unicorn && this.canParent() && ((Unicorn) other).canParent();
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(@NotNull ServerLevel level, @NotNull AgeableMob partner) {
        Unicorn foal = LegendsEntities.UNICORN.get().create(level);
        if (foal != null) {
            ManeColor color = partner instanceof Unicorn other && this.random.nextBoolean() ? other.getManeColor() : this.getManeColor();
            foal.setManeColor(color);
            this.setOffspringAttributes(partner, foal);
        }
        return foal;
    }

    // --- save data ---

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("ManeColor", this.getManeColor().key());
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        for (ManeColor color : ManeColor.values()) {
            if (color.key().equals(tag.getString("ManeColor"))) {
                this.setManeColor(color);
            }
        }
    }

    // --- spawning ---

    public static boolean checkUnicornSpawnRules(EntityType<? extends Animal> type, ServerLevelAccessor level, MobSpawnType reason,
                                                 net.minecraft.core.BlockPos pos, RandomSource random) {
        return LegendsConfig.UNICORN_ENABLED.get() && Animal.checkAnimalSpawnRules(type, level, reason, pos, random);
    }

    // --- GeckoLib ---

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 4, this::movementAnimation));
    }

    private PlayState movementAnimation(AnimationState<Unicorn> state) {
        if (this.isEating()) {
            return state.setAndContinue(GRAZE);
        }
        if (state.isMoving()) {
            boolean fast = this.isVehicle() && this.getDeltaMovement().horizontalDistanceSqr() > 0.04
                    || !this.isVehicle() && this.getDeltaMovement().horizontalDistanceSqr() > 0.012;
            return state.setAndContinue(fast ? RUN : WALK);
        }
        return state.setAndContinue(IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    // --- sounds ---

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return LegendsSounds.UNICORN_AMBIENT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return LegendsSounds.UNICORN_HURT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return LegendsSounds.UNICORN_DEATH.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAngrySound() {
        return LegendsSounds.UNICORN_WHINNY.get();
    }
}
