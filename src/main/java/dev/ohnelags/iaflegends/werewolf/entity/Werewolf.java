package dev.ohnelags.iaflegends.werewolf.entity;

import dev.ohnelags.iaflegends.registry.LegendsSounds;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.werewolf.LycanEvents;
import dev.ohnelags.iaflegends.werewolf.Lycanthropy;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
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
import net.minecraft.world.level.ServerLevelAccessor;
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
 * The werewolf: a wandering hermit by day, a ravening wolf-man by night.
 * <ul>
 *     <li>In human form (the hermit) it is peaceful. Attack it and it throws off its disguise in a rage.</li>
 *     <li>In wolf form it hunts players and villagers, leaps at them and bites. A bite may pass on the curse.</li>
 *     <li>Only silver hurts it properly: anything else does a fraction of its damage (see {@code LycanEvents}).</li>
 * </ul>
 */
public class Werewolf extends Monster implements GeoEntity {
    public static final int VARIANTS = 3;
    public static final int RAGE_TICKS = 600;
    public static final EntityDimensions WOLF_SIZE = EntityDimensions.scalable(0.9F, 2.3F).withEyeHeight(2.0F);
    public static final EntityDimensions HERMIT_SIZE = EntityDimensions.scalable(0.6F, 1.95F).withEyeHeight(1.7F);

    private static final EntityDataAccessor<Boolean> TRANSFORMED = SynchedEntityData.defineId(Werewolf.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(Werewolf.class, EntityDataSerializers.INT);

    private static final ResourceLocation CLAWS = IafLegends.id("werewolf_claws");
    private static final ResourceLocation SPEED = IafLegends.id("werewolf_speed");

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.werewolf.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.werewolf.walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.werewolf.run");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("animation.werewolf.attack");
    private static final RawAnimation HOWL = RawAnimation.begin().thenPlay("animation.werewolf.howl");
    private static final RawAnimation HERMIT_IDLE = RawAnimation.begin().thenLoop("animation.hermit.idle");
    private static final RawAnimation HERMIT_WALK = RawAnimation.begin().thenLoop("animation.hermit.walk");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int rage;

    public Werewolf(EntityType<? extends Werewolf> type, Level level) {
        super(type, level);
        this.xpReward = 20;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 60.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.45F) {
            @Override
            public boolean canUse() {
                return Werewolf.this.isTransformed() && super.canUse();
            }
        });
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, e -> this.isTransformed()));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, 10, true, false, e -> this.isTransformed()));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(TRANSFORMED, false);
        builder.define(VARIANT, 0);
    }

    // --- form ---

    public boolean isTransformed() {
        return this.entityData.get(TRANSFORMED);
    }

    public int getVariant() {
        return Math.floorMod(this.entityData.get(VARIANT), VARIANTS);
    }

    public void setVariant(int variant) {
        this.entityData.set(VARIANT, Math.floorMod(variant, VARIANTS));
    }

    /** Is it night where the werewolf stands? Dimensions with a fixed time use that time. */
    public boolean isNightHere() {
        long time = this.level().dimensionType().fixedTime().orElse(this.level().getDayTime());
        return Lycanthropy.isNight(time);
    }

    /** Sets the form, with everything that comes with it (stats, size, target). Called on the server. */
    public void setTransformed(boolean wolf) {
        boolean changed = wolf != this.isTransformed();
        this.entityData.set(TRANSFORMED, wolf);
        this.applyFormModifiers(wolf);
        if (changed) {
            this.refreshDimensions();
            if (!wolf) {
                this.setTarget(null);
            } else if (!this.level().isClientSide) {
                this.playSound(LegendsSounds.WEREWOLF_TRANSFORM.get(), 2.0F, 1.0F);
                this.playSound(LegendsSounds.WEREWOLF_HOWL.get(), 2.0F, 1.0F);
                this.triggerAnim("action", "howl");
            }
        }
    }

    /** Re-evaluates the form: wolf at night or while enraged, hermit otherwise. */
    public void updateForm() {
        boolean wolf = this.rage > 0 || this.isNightHere();
        if (wolf != this.isTransformed()) {
            this.setTransformed(wolf);
        }
    }

    private void applyFormModifiers(boolean wolf) {
        modifier(this.getAttribute(Attributes.ATTACK_DAMAGE), CLAWS, 6.0, AttributeModifier.Operation.ADD_VALUE, wolf);
        modifier(this.getAttribute(Attributes.MOVEMENT_SPEED), SPEED, 0.14, AttributeModifier.Operation.ADD_VALUE, wolf);
    }

    private static void modifier(@Nullable AttributeInstance attribute, ResourceLocation id, double amount, AttributeModifier.Operation op, boolean on) {
        if (attribute == null) {
            return;
        }
        boolean present = attribute.getModifier(id) != null;
        if (on && !present) {
            attribute.addTransientModifier(new AttributeModifier(id, amount, op));
        } else if (!on && present) {
            attribute.removeModifier(id);
        }
    }

    @Override
    public void onSyncedDataUpdated(@NotNull EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (TRANSFORMED.equals(key)) {
            this.refreshDimensions();
        }
    }

    @Override
    protected @NotNull EntityDimensions getDefaultDimensions(@NotNull Pose pose) {
        return this.isTransformed() ? WOLF_SIZE : HERMIT_SIZE;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor level, @NotNull DifficultyInstance difficulty,
                                                  @NotNull MobSpawnType reason, @Nullable SpawnGroupData data) {
        this.entityData.set(VARIANT, level.getRandom().nextInt(VARIANTS));
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data);
        this.setTransformed(this.isNightHere());
        return result;
    }

    @Override
    public void customServerAiStep() {
        super.customServerAiStep();
        if (this.rage > 0) {
            this.rage--;
        }
        if (this.tickCount % 20 == 0) {
            this.updateForm();
        }
    }

    // --- fighting ---

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        // the blow that unmasks the hermit still lands on a man: the silver rule only applies once it has changed
        boolean wasHermit = !this.isTransformed();
        boolean hurt = super.hurt(source, amount);
        if (hurt && wasHermit && !this.level().isClientSide && source.getEntity() instanceof LivingEntity) {
            this.rage = RAGE_TICKS; // the hermit throws off its disguise
            this.setTransformed(true);
        }
        return hurt;
    }

    public boolean isEnraged() {
        return this.rage > 0;
    }

    @Override
    public boolean doHurtTarget(@NotNull Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            this.playSound(LegendsSounds.WEREWOLF_BITE.get(), 1.0F, 1.0F);
            this.afterBite(target);
        }
        return hit;
    }

    /** What a landed blow brings with it: the claw swing and, for a player, the chance of the curse. */
    public void afterBite(Entity target) {
        this.triggerAnim("action", "attack");
        if (target instanceof ServerPlayer player) {
            LycanEvents.tryInfect(player, 1.0);
        }
    }

    // --- sounds ---

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return this.isTransformed() ? LegendsSounds.WEREWOLF_AMBIENT.get() : null;
    }

    @Override
    protected @NotNull SoundEvent getHurtSound(@NotNull DamageSource source) {
        return LegendsSounds.WEREWOLF_HURT.get();
    }

    @Override
    protected @NotNull SoundEvent getDeathSound() {
        return LegendsSounds.WEREWOLF_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.65F;
    }

    // --- spawning ---

    /** Werewolves roam on dark nights; on a full moon far more often. */
    public static boolean checkSpawnRules(EntityType<Werewolf> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (!LegendsConfig.WEREWOLF_ENABLED.get() || !Monster.checkMonsterSpawnRules(type, level, reason, pos, random)) {
            return false;
        }
        return reason != MobSpawnType.NATURAL || level.getMoonPhase() == 0 || random.nextInt(3) == 0;
    }

    // --- save data ---

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Transformed", this.isTransformed());
        tag.putInt("Variant", this.getVariant());
        tag.putInt("Rage", this.rage);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(VARIANT, tag.getInt("Variant"));
        this.rage = tag.getInt("Rage");
        this.entityData.set(TRANSFORMED, tag.getBoolean("Transformed"));
        this.applyFormModifiers(this.isTransformed());
    }

    // --- GeckoLib ---

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 4, this::movement));
        controllers.add(new AnimationController<>(this, "action", 2, state -> PlayState.STOP)
                .triggerableAnim("attack", ATTACK)
                .triggerableAnim("howl", HOWL));
    }

    private PlayState movement(AnimationState<Werewolf> state) {
        if (!this.isTransformed()) {
            return state.setAndContinue(state.isMoving() ? HERMIT_WALK : HERMIT_IDLE);
        }
        if (state.isMoving()) {
            return state.setAndContinue(this.isAggressive() ? RUN : WALK);
        }
        return state.setAndContinue(IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
