package dev.ohnelags.iaflegends.vampire.entity;

import dev.ohnelags.iaflegends.registry.LegendsSounds;

import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.vampire.VampireLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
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

import java.util.EnumSet;

/**
 * The cave vampire: a bat-winged blood drinker that flies through the dark in small swarms. Every bite heals it.
 * Daylight burns it, silver hurts it, and it will not hunt anyone who carries garlic or wears the Vampire Cloak.
 */
public class CaveVampire extends Monster implements GeoEntity {
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("animation.cave_vampire.fly");
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.cave_vampire.idle");
    private static final RawAnimation BITE = RawAnimation.begin().thenPlay("animation.cave_vampire.bite");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int biteCooldown;

    public CaveVampire(EntityType<? extends CaveVampire> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.FOLLOW_RANGE, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FLYING_SPEED, 0.6);
    }

    @Override
    protected @NotNull PathNavigation createNavigation(@NotNull Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        navigation.setCanPassDoors(true);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new BiteGoal(this));
        this.goalSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.FleeSunGoal(this, 1.2));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, 1.0));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, e -> !VampireLogic.isProtected(e)));
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, @NotNull DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, @NotNull net.minecraft.world.level.block.state.BlockState state, @NotNull BlockPos pos) {
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide) {
            if (this.biteCooldown > 0) {
                this.biteCooldown--;
            }
            if (this.tickCount % 20 == 0 && VampireLogic.sunBurns(this)) {
                this.igniteForSeconds(6.0F);
            }
        }
    }

    @Override
    public boolean doHurtTarget(@NotNull Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity) {
            VampireLogic.drink(this, (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE));
            this.triggerAnim("action", "bite");
            this.playSound(LegendsSounds.CAVE_VAMPIRE_BITE.get(), 1.0F, 1.0F);
        }
        return hit;
    }

    /** Flies at the target and bites when close. */
    private static final class BiteGoal extends Goal {
        private final CaveVampire vampire;

        BiteGoal(CaveVampire vampire) {
            this.vampire = vampire;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = this.vampire.getTarget();
            return target != null && target.isAlive() && !VampireLogic.isProtected(target);
        }

        @Override
        public void tick() {
            LivingEntity target = this.vampire.getTarget();
            if (target == null) {
                return;
            }
            this.vampire.getLookControl().setLookAt(target, 30.0F, 30.0F);
            this.vampire.getMoveControl().setWantedPosition(target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(), 1.3);
            if (this.vampire.biteCooldown <= 0 && this.vampire.distanceToSqr(target) < 2.6 * 2.6) {
                this.vampire.biteCooldown = 20;
                this.vampire.doHurtTarget(target);
            }
        }
    }

    // --- spawning ---

    /** Underground and in the dark, wherever there is room to fly. */
    public static boolean checkSpawnRules(EntityType<CaveVampire> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (!LegendsConfig.VAMPIRE_ENABLED.get()) {
            return false;
        }
        if (reason == MobSpawnType.SPAWNER || reason == MobSpawnType.SPAWN_EGG || reason == MobSpawnType.COMMAND) {
            return true;
        }
        return pos.getY() < 40 && !level.canSeeSky(pos) && Monster.isDarkEnoughToSpawn(level, pos, random);
    }

    @Override
    public boolean checkSpawnObstruction(@NotNull net.minecraft.world.level.LevelReader level) {
        return level.isUnobstructed(this) && !level.containsAnyLiquid(this.getBoundingBox());
    }

    // --- sounds ---

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return LegendsSounds.CAVE_VAMPIRE_AMBIENT.get();
    }

    @Override
    protected @Nullable SoundEvent getHurtSound(@NotNull DamageSource source) {
        return LegendsSounds.CAVE_VAMPIRE_HURT.get();
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return LegendsSounds.CAVE_VAMPIRE_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return 0.6F;
    }

    // --- animation ---

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 3, this::movement));
        controllers.add(new AnimationController<>(this, "action", 2, state -> PlayState.STOP).triggerableAnim("bite", BITE));
    }

    private PlayState movement(AnimationState<CaveVampire> state) {
        return state.setAndContinue(state.isMoving() || !this.onGround() ? FLY : IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
