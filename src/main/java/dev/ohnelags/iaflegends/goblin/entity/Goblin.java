package dev.ohnelags.iaflegends.goblin.entity;


import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.goblin.GoblinLogic;
import dev.ohnelags.iaflegends.goblin.GoblinTribe;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Items;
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

import java.util.EnumSet;

/**
 * A goblin of the forests or the caves. Every goblin belongs to a tribe and goes to war with the other tribes.
 * Fighters stab with poisoned daggers, throwers shoot poisoned darts, bombers lob goblin bombs. A Chief's Totem or the
 * King's Crown keeps them off your back.
 */
public class Goblin extends Monster implements GeoEntity, RangedAttackMob {
    public enum Role {FIGHTER, THROWER, BOMBER}

    /** Goblins born together at one spawn share a tribe. */
    public static final class Pack implements SpawnGroupData {
        public final GoblinTribe tribe;

        Pack(GoblinTribe tribe) {
            this.tribe = tribe;
        }
    }

    private static final EntityDataAccessor<Integer> TRIBE = SynchedEntityData.defineId(Goblin.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ROLE = SynchedEntityData.defineId(Goblin.class, EntityDataSerializers.INT);

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.goblin.idle");
    private static final RawAnimation RIDE = RawAnimation.begin().thenLoop("animation.goblin.ride");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.goblin.walk");
    private static final RawAnimation STAB = RawAnimation.begin().thenPlay("animation.goblin.attack");
    private static final RawAnimation THROW = RawAnimation.begin().thenPlay("animation.goblin.throw");

    private final boolean cave;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int bombCooldown;
    private boolean seekMount;

    public Goblin(EntityType<? extends Goblin> type, Level level, boolean cave) {
        super(type, level);
        this.cave = cave;
        this.xpReward = 6;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 18.0)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.FOLLOW_RANGE, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32);
    }

    public boolean isCave() {
        return this.cave;
    }

    public boolean isLeader() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(TRIBE, -1);
        builder.define(ROLE, Role.FIGHTER.ordinal());
    }

    public int getTribeId() {
        return this.entityData.get(TRIBE);
    }

    public @Nullable GoblinTribe getTribe() {
        return GoblinTribe.byId(this.getTribeId());
    }

    public void setTribe(GoblinTribe tribe) {
        this.entityData.set(TRIBE, tribe.ordinal());
    }

    public Role getRole() {
        Role[] roles = Role.values();
        return roles[Math.floorMod(this.entityData.get(ROLE), roles.length)];
    }

    public void setRole(Role role) {
        this.entityData.set(ROLE, role.ordinal());
    }

    // --- goals ---

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new BombGoal(this));
        this.goalSelector.addGoal(3, new RangedAttackGoal(this, 1.0, 30, 14.0F) {
            @Override
            public boolean canUse() {
                return Goblin.this.getRole() == Role.THROWER && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return Goblin.this.getRole() == Role.THROWER && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.2, true) {
            @Override
            public boolean canUse() {
                return Goblin.this.getRole() != Role.THROWER && super.canUse();
            }
        });
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Goblin.class, 10, true, false,
                other -> LegendsConfig.get(LegendsConfig.GOBLIN_TRIBAL_WAR) && GoblinTribe.atWar(this.getTribeId(), ((Goblin) other).getTribeId())));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, e -> !GoblinLogic.isProtected(e)));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, 10, true, false, e -> true));
    }

    // --- spawning ---

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor level, @NotNull DifficultyInstance difficulty,
                                                   @NotNull MobSpawnType reason, @Nullable SpawnGroupData group) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, group);
        Pack pack = data instanceof Pack existing ? existing : new Pack(GoblinTribe.pick(this.cave, this.random.nextInt(3)));
        if (this.getTribe() == null) {
            this.setTribe(pack.tribe);
        }
        if (!this.isLeader()) {
            float roll = this.random.nextFloat();
            this.setRole(roll < 0.25F ? Role.THROWER : roll < 0.4F ? Role.BOMBER : Role.FIGHTER);
        }
        return pack;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            return;
        }
        if (this.getTribe() == null) {
            // placed by a structure or a command: join a tribe of its kind
            this.setTribe(GoblinTribe.pick(this.cave, this.random.nextInt(3)));
        }
        if (this.bombCooldown > 0) {
            this.bombCooldown--;
        }
        if (this.seekMount && this.tickCount > 1) {
            this.seekMount = false;
            this.climbOnto();
        }
    }

    /** Structures cannot place riders: a goblin marked SeekMount mounts the wolf or spider standing next to it. */
    public boolean climbOnto() {
        for (net.minecraft.world.entity.Mob mount : this.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, this.getBoundingBox().inflate(1.5),
                m -> (m instanceof net.minecraft.world.entity.animal.Wolf || m instanceof net.minecraft.world.entity.monster.Spider) && m.getPassengers().isEmpty())) {
            return this.startRiding(mount, true);
        }
        return false;
    }

    public boolean isSeekingMount() {
        return this.seekMount;
    }

    public void setSeekMount(boolean seek) {
        this.seekMount = seek;
    }

    /** Underground and in the dark for the cave kind; forests for the forest kind (the biome decides). */
    public static boolean checkSpawnRules(EntityType<? extends Goblin> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (reason == MobSpawnType.SPAWNER || reason == MobSpawnType.SPAWN_EGG || reason == MobSpawnType.COMMAND) {
            return true;
        }
        if (!LegendsConfig.GOBLIN_ENABLED.get() || !Monster.checkAnyLightMonsterSpawnRules(type, level, reason, pos, random)) {
            return false;
        }
        return habitatAllows(type, level, pos, random);
    }

    /** Cave goblins live underground in the dark, forest goblins under the open sky. */
    public static boolean habitatAllows(EntityType<? extends Goblin> type, ServerLevelAccessor level, BlockPos pos, RandomSource random) {
        if (type == dev.ohnelags.iaflegends.registry.LegendsEntities.CAVE_GOBLIN.get()) {
            return pos.getY() < 48 && !level.canSeeSky(pos) && Monster.isDarkEnoughToSpawn(level, pos, random);
        }
        return level.canSeeSky(pos);
    }

    // --- combat ---

    @Override
    public boolean doHurtTarget(@NotNull net.minecraft.world.entity.Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0), this);
            this.triggerAnim("action", "attack");
        }
        return hit;
    }

    @Override
    public void performRangedAttack(@NotNull LivingEntity target, float power) {
        Arrow dart = new Arrow(this.level(), this,
                net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.TIPPED_ARROW, net.minecraft.world.item.alchemy.Potions.POISON), null);
        dart.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED;
        double dx = target.getX() - this.getX();
        double dy = target.getY(0.33) - dart.getY();
        double dz = target.getZ() - this.getZ();
        dart.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.2, dz, 1.6F, 10.0F);
        this.level().addFreshEntity(dart);
        this.playSound(SoundEvents.SPLASH_POTION_THROW, 0.8F, 1.4F);
        this.triggerAnim("action", "throw");
    }

    /** Lobs a goblin bomb at {@code target}. */
    public void throwBomb(LivingEntity target) {
        this.bombCooldown = 80;
        GoblinBomb bomb = new GoblinBomb(this.level(), this);
        double dx = target.getX() - this.getX();
        double dy = target.getY(0.5) - bomb.getY();
        double dz = target.getZ() - this.getZ();
        bomb.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.2, dz, 1.0F, 4.0F);
        this.level().addFreshEntity(bomb);
        this.playSound(SoundEvents.TNT_PRIMED, 1.0F, 1.0F);
        this.playSound(SoundEvents.WITCH_CELEBRATE, 1.0F, 1.5F);
        this.triggerAnim("action", "throw");
    }

    public boolean bombReady() {
        return this.bombCooldown <= 0;
    }

    private static final class BombGoal extends Goal {
        private final Goblin goblin;

        BombGoal(Goblin goblin) {
            this.goblin = goblin;
            this.setFlags(EnumSet.of(Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = this.goblin.getTarget();
            if (this.goblin.getRole() != Role.BOMBER || target == null || !this.goblin.bombReady()) {
                return false;
            }
            double distance = this.goblin.distanceToSqr(target);
            return distance > 4.0 * 4.0 && distance < 14.0 * 14.0 && this.goblin.hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            LivingEntity target = this.goblin.getTarget();
            if (target != null) {
                this.goblin.getLookControl().setLookAt(target);
                this.goblin.throwBomb(target);
            }
        }
    }

    // --- persistence ---

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Tribe", this.getTribeId());
        tag.putInt("Role", this.entityData.get(ROLE));
        tag.putBoolean("SeekMount", this.seekMount);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(TRIBE, tag.contains("Tribe") ? tag.getInt("Tribe") : -1);
        this.entityData.set(ROLE, tag.getInt("Role"));
        this.seekMount = tag.getBoolean("SeekMount");
    }

    // --- sounds ---

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return SoundEvents.PILLAGER_AMBIENT;
    }

    @Override
    protected @Nullable SoundEvent getHurtSound(@NotNull DamageSource source) {
        return SoundEvents.PILLAGER_HURT;
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return SoundEvents.PILLAGER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        // vanilla pillager voices: small goblins high, leaders low
        return this.isLeader() ? 0.8F : 1.5F;
    }

    // --- animation ---

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 4, this::movement));
        controllers.add(new AnimationController<>(this, "action", 2, state -> PlayState.STOP)
                .triggerableAnim("attack", STAB).triggerableAnim("throw", THROW));
    }

    private PlayState movement(AnimationState<Goblin> state) {
        if (state.getAnimatable().isPassenger()) {
            return state.setAndContinue(RIDE); // sits on its mount instead of standing on it
        }
        return state.setAndContinue(state.isMoving() ? WALK : IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
