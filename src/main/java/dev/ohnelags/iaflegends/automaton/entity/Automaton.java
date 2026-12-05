package dev.ohnelags.iaflegends.automaton.entity;

import dev.ohnelags.iaflegends.registry.LegendsSounds;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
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
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;
import java.util.UUID;

/**
 * The machines of the Automaton Creator: Barb Wheels roll about and shoot arrows, Bladeseekers rush in with swords.
 * Their maker's death shuts them down. Someone who holds a Control Rod can take one over: it then follows its new owner,
 * fights what is hostile to him and never turns on him.
 */
public class Automaton extends Monster implements GeoEntity, RangedAttackMob {
    public enum Kind {
        BARB_WHEEL("barb_wheel"), BLADESEEKER("bladeseeker");

        public final String id;

        Kind(String id) {
            this.id = id;
        }
    }

    public static final double FOLLOW_DISTANCE = 7.0;
    public static final double TELEPORT_DISTANCE = 28.0;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Kind kind;
    @Nullable
    private UUID master;
    private int makerMisses;
    @Nullable
    private UUID owner;

    public Automaton(EntityType<? extends Automaton> type, Level level, Kind kind) {
        super(type, level);
        this.kind = kind;
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes(Kind kind) {
        AttributeSupplier.Builder builder = Monster.createMonsterAttributes().add(Attributes.FOLLOW_RANGE, 28.0);
        return kind == Kind.BARB_WHEEL
                ? builder.add(Attributes.MAX_HEALTH, 24.0).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.ARMOR, 4.0).add(Attributes.ATTACK_DAMAGE, 2.0)
                : builder.add(Attributes.MAX_HEALTH, 34.0).add(Attributes.MOVEMENT_SPEED, 0.36).add(Attributes.ARMOR, 6.0).add(Attributes.ATTACK_DAMAGE, 6.0);
    }

    public Kind kind() {
        return this.kind;
    }

    @Nullable
    public UUID master() {
        return this.master;
    }

    public void setMaster(@Nullable UUID master) {
        this.master = master;
    }

    @Nullable
    public UUID owner() {
        return this.owner;
    }

    public boolean isOwned() {
        return this.owner != null;
    }

    /** Hands the machine to a new owner (or sets it free with null). The old maker no longer commands it. */
    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
        if (owner != null) {
            this.master = null;
            this.setPersistenceRequired();
        }
        this.setTarget(null);
    }

    @Nullable
    private Player ownerPlayer() {
        return this.owner == null ? null : this.level().getPlayerByUUID(this.owner);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        if (this.kind == Kind.BARB_WHEEL) {
            this.goalSelector.addGoal(3, new RangedAttackGoal(this, 1.0, 30, 18.0F));
        } else {
            this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.3, true));
        }
        this.goalSelector.addGoal(4, new FollowOwnerGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, Automaton.class).setAlertOthers(Automaton.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, e -> !this.isOwned()));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Mob.class, 5, true, false,
                e -> this.isOwned() && e instanceof Enemy));
    }

    private static final UUID WILD = new UUID(0L, 0L);

    /** The side an entity fights on: a player, or the machines he owns, or the Creator and every machine nobody owns. */
    private static UUID side(net.minecraft.world.entity.Entity entity) {
        if (entity instanceof Automaton machine) {
            return machine.owner != null ? machine.owner : WILD;
        }
        return entity instanceof AutomatonCreator ? WILD : entity.getUUID();
    }

    /** True for allies: the Creator and his machines, or a player and his own machines. Allies never hurt or target each other. */
    public static boolean sameSide(net.minecraft.world.entity.Entity a, net.minecraft.world.entity.Entity b) {
        return side(a).equals(side(b));
    }

    @Override
    public boolean hurt(@NotNull net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (source.getEntity() != null && source.getEntity() != this && sameSide(this, source.getEntity())) {
            return false; // a stray arrow of an ally
        }
        return super.hurt(source, amount);
    }

    /** An owned machine runs after its owner when he is out of reach. */
    private static final class FollowOwnerGoal extends Goal {
        private final Automaton automaton;

        FollowOwnerGoal(Automaton automaton) {
            this.automaton = automaton;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            Player owner = this.automaton.ownerPlayer();
            return owner != null && this.automaton.getTarget() == null && this.automaton.distanceToSqr(owner) > FOLLOW_DISTANCE * FOLLOW_DISTANCE;
        }

        @Override
        public boolean canContinueToUse() {
            return this.canUse() && !this.automaton.getNavigation().isDone();
        }

        @Override
        public void tick() {
            Player owner = this.automaton.ownerPlayer();
            if (owner == null) {
                return;
            }
            if (this.automaton.distanceToSqr(owner) > TELEPORT_DISTANCE * TELEPORT_DISTANCE && owner.onGround()) {
                this.automaton.teleportTo(owner.getX() + 1.5, owner.getY(), owner.getZ() + 1.5);
                this.automaton.getNavigation().stop();
            } else {
                this.automaton.getNavigation().moveTo(owner, 1.2);
            }
        }
    }

    @Override
    public boolean canAttack(@NotNull LivingEntity target) {
        return !sameSide(this, target) && super.canAttack(target); // never against the owner, his machines or the Creator's side
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            return;
        }
        if (this.master != null && this.tickCount % 20 == 0 && this.level() instanceof ServerLevel server) {
            Entity maker = server.getEntity(this.master);
            // a maker that is only not loaded for a moment (chunk order after a relog) does not count: five seconds without him
            this.makerMisses = maker != null && maker.isAlive() ? 0 : this.makerMisses + 1;
            if (this.makerMisses >= 5 || maker != null && !maker.isAlive()) {
                this.shutDown();
            }
        }
    }

    /** The maker is gone: the machine falls silent in a shower of sparks (and leaves nothing behind). */
    public void shutDown() {
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 0.8, this.getZ(), 30, 0.4, 0.6, 0.4, 0.2);
            server.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.8, this.getZ(), 10, 0.3, 0.4, 0.3, 0.02);
        }
        this.playSound(LegendsSounds.AUTOMATON_DEATH.get(), 1.0F, 1.0F);
        this.discard();
    }

    @Override
    public void performRangedAttack(@NotNull LivingEntity target, float power) {
        Arrow arrow = new Arrow(this.level(), this, new ItemStack(Items.ARROW), null);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.setBaseDamage(2.5);
        double dx = target.getX() - this.getX();
        double dy = target.getEyeY() - 0.8 - arrow.getY();
        double dz = target.getZ() - this.getZ();
        arrow.shoot(dx, dy + Math.hypot(dx, dz) * 0.2, dz, 1.6F, 6.0F);
        this.level().addFreshEntity(arrow);
        this.triggerAnim("action", "shoot");
        this.playSound(LegendsSounds.AUTOMATON_SHOOT.get(), 1.0F, 1.0F);
    }

    @Override
    public boolean doHurtTarget(@NotNull Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            this.triggerAnim("action", "attack");
            this.playSound(LegendsSounds.AUTOMATON_SAW.get(), 1.0F, 1.0F);
        }
        return hit;
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.master != null) {
            tag.putUUID("Master", this.master);
        }
        if (this.owner != null) {
            tag.putUUID("Owner", this.owner);
        }
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.master = tag.hasUUID("Master") ? tag.getUUID("Master") : null;
        this.owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }

    @Override
    protected @Nullable SoundEvent getHurtSound(@NotNull DamageSource source) {
        return LegendsSounds.AUTOMATON_HURT.get();
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return LegendsSounds.AUTOMATON_DEATH.get();
    }

    @Override
    protected void playStepSound(@NotNull net.minecraft.core.BlockPos pos, @NotNull net.minecraft.world.level.block.state.BlockState state) {
        this.playSound(LegendsSounds.AUTOMATON_STEP.get(), 0.5F, 1.0F);
    }

    // --- animation ---

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        String name = "animation." + this.kind.id + ".";
        controllers.add(new AnimationController<>(this, "movement", 3, state ->
                state.setAndContinue(RawAnimation.begin().thenLoop(name + (state.isMoving() ? "walk" : "idle")))));
        controllers.add(new AnimationController<>(this, "action", 2, state -> PlayState.STOP)
                .triggerableAnim("attack", RawAnimation.begin().thenPlay(name + "attack"))
                .triggerableAnim("shoot", RawAnimation.begin().thenPlay(name + "shoot")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return LegendsSounds.AUTOMATON_AMBIENT.get();
    }
}
