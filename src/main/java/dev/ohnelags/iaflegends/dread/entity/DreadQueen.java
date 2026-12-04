package dev.ohnelags.iaflegends.dread.entity;

import dev.ohnelags.iaflegends.registry.LegendsSounds;

import com.iafenvoy.iceandfire.entity.DreadMobEntity;
import com.iafenvoy.iceandfire.entity.DreadQueenEntity;
import com.iafenvoy.iceandfire.registry.IafEntities;
import com.iafenvoy.iceandfire.registry.IafItems;
import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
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

import java.util.List;
import java.util.UUID;

/**
 * Cryona, the Dread Queen.
 * <ul>
 *     <li>Waits dormant on her throne. A player in range awakens her, and she summons her dragon Black Frost at once.</li>
 *     <li>Phase 1: sword strikes, volleys of frost orbs, waves of thralls and ghouls, a frost nova against close foes.</li>
 *     <li>Phase 2 (below half health): wounded look, larger volleys, Dread Knights instead of thralls, a blizzard that
 *     blinds and slows everyone near, she rides Black Frost from time to time and raises her once if the dragon fell.</li>
 *     <li>She never strays far from her throne and recovers when nobody fights her.</li>
 * </ul>
 */
public class DreadQueen extends DreadQueenEntity implements GeoEntity {
    public static final double DEFAULT_HEALTH = 750.0;
    public static final int MAX_MINIONS = 8;
    public static final double LEASH_RANGE = 40.0;
    public static final double NOVA_RANGE = 6.0;

    private static final EntityDataAccessor<Boolean> DORMANT = SynchedEntityData.defineId(DreadQueen.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(DreadQueen.class, EntityDataSerializers.INT);

    private static final RawAnimation DORMANT_ANIM = RawAnimation.begin().thenLoop("animation.dread_queen.dormant");
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.dread_queen.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.dread_queen.walk");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("animation.dread_queen.attack");
    private static final RawAnimation CAST = RawAnimation.begin().thenPlay("animation.dread_queen.cast");
    private static final RawAnimation SUMMON = RawAnimation.begin().thenPlay("animation.dread_queen.summon");
    private static final RawAnimation AWAKEN = RawAnimation.begin().thenPlay("animation.dread_queen.awaken");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    @Nullable
    private UUID blackFrostId;
    private boolean blackFrostSummoned;
    private boolean blackFrostRevived;
    @Nullable
    private BlockPos home;
    private boolean configApplied;
    private int orbCooldown = 60;
    private int summonCooldown = 100;
    private int novaCooldown = 80;
    private int rideTimer = 400;
    private int ridingTicks;
    private int idleTicks;

    public DreadQueen(EntityType<? extends DreadQueenEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            this.setDropChance(slot, 0.0F); // her weapons come from her loot table
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DORMANT, true);
        builder.define(PHASE, 1);
    }

    @Override
    public SpawnGroupData finalizeSpawn(@NotNull ServerLevelAccessor level, @NotNull DifficultyInstance difficulty,
                                        @NotNull MobSpawnType reason, @Nullable SpawnGroupData data) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data);
        this.applyConfig();
        return result;
    }

    /** Health from the config, weapons in hand. Also runs for queens placed by structures (no finalizeSpawn). */
    private void applyConfig() {
        if (!this.configApplied) {
            this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(LegendsConfig.get(LegendsConfig.DREAD_QUEEN_HEALTH));
            this.setHealth(this.getMaxHealth());
            this.configApplied = true;
        }
        if (this.getMainHandItem().isEmpty()) {
            this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(IafItems.DREAD_QUEEN_SWORD.get()));
            this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(IafItems.DREAD_QUEEN_STAFF.get()));
        }
    }

    // --- state ---

    public boolean isDormant() {
        return this.entityData.get(DORMANT);
    }

    public void setDormant(boolean dormant) {
        this.entityData.set(DORMANT, dormant);
    }

    public int getPhase() {
        return this.entityData.get(PHASE);
    }

    @Nullable
    public BlockPos getHome() {
        return this.home;
    }

    @Override
    public boolean isNoAi() {
        return this.isDormant() || super.isNoAi();
    }

    @Override
    public boolean isAlliedTo(@NotNull Entity other) {
        return other instanceof BlackFrost || super.isAlliedTo(other);
    }

    // --- ticking ---

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel server)) {
            return;
        }
        if (this.home == null) {
            this.home = this.blockPosition();
        }
        if (this.tickCount == 1) {
            this.applyConfig();
        }
        if (this.isDormant()) {
            if (this.tickCount % 10 == 0) {
                this.checkAwaken(server, server.players());
            }
            return;
        }
        this.fightTick(server);
    }

    private void fightTick(ServerLevel level) {
        LivingEntity target = this.getTarget();
        if (this.getPhase() == 1 && this.getHealth() < this.getMaxHealth() / 2.0F) {
            this.enterPhaseTwo(level);
        }
        if (target == null || !target.isAlive()) {
            // nobody fights her: slowly recover
            if (++this.idleTicks > 600 && this.tickCount % 20 == 0) {
                this.heal(5.0F);
            }
        } else {
            this.idleTicks = 0;
            if (--this.orbCooldown <= 0) {
                this.castFrostOrbs(level, target);
                this.orbCooldown = this.getPhase() == 2 ? 70 : 100;
            }
            if (--this.summonCooldown <= 0) {
                this.summonMinions(level);
                this.summonCooldown = this.getPhase() == 2 ? 240 : 300;
            }
            if (--this.novaCooldown <= 0 && this.distanceTo(target) < NOVA_RANGE) {
                this.frostNova(level);
                this.novaCooldown = 200;
            }
        }
        if (this.getPhase() == 2) {
            if (this.tickCount % 40 == 0) {
                this.blizzard(level);
            }
            this.blackFrostRideTick();
        }
        // leash to the throne
        if (this.home != null && !this.isPassenger() && this.distanceToSqr(Vec3.atBottomCenterOf(this.home)) > LEASH_RANGE * LEASH_RANGE) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 1, this.getZ(), 60, 0.5, 1, 0.5, 0.05);
            this.teleportTo(this.home.getX() + 0.5, this.home.getY(), this.home.getZ() + 0.5);
        }
    }

    // --- awakening ---

    /** Awakens the queen if one of the candidates is a survival/adventure player within the awaken range. */
    public boolean checkAwaken(ServerLevel level, Iterable<? extends Player> candidates) {
        if (!this.isDormant()) {
            return false;
        }
        double range = LegendsConfig.get(LegendsConfig.DREAD_QUEEN_AWAKEN_RANGE);
        Player nearest = null;
        double best = range * range;
        for (Player player : candidates) {
            if (player.level() != level || player.isCreative() || player.isSpectator() || !player.isAlive()) {
                continue;
            }
            double dist = player.distanceToSqr(this);
            if (dist <= best) {
                best = dist;
                nearest = player;
            }
        }
        if (nearest == null) {
            return false;
        }
        this.awaken(level, nearest);
        return true;
    }

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        if (this.isDormant() && this.level() instanceof ServerLevel server && source.getEntity() instanceof Player player) {
            this.awaken(server, player);
        }
        return super.hurt(source, amount);
    }

    /** Awakens the queen and summons Black Frost (exactly once per queen). */
    public void awaken(ServerLevel level, @Nullable Player cause) {
        if (!this.isDormant()) {
            return;
        }
        this.setDormant(false);
        this.applyConfig();
        this.triggerAnim("action", "awaken");
        if (cause != null) {
            this.setTarget(cause);
        }
        level.playSound(null, this.blockPosition(), LegendsSounds.DREAD_QUEEN_ROAR.get(), SoundSource.HOSTILE, 2.0F, 1.0F);
        this.summonBlackFrost(level);
    }

    // --- Black Frost ---

    @Nullable
    public BlackFrost summonBlackFrost(ServerLevel level) {
        if (this.blackFrostSummoned) {
            return null;
        }
        BlackFrost frost = this.spawnBlackFrost(level);
        if (frost != null) {
            this.blackFrostSummoned = true;
        }
        return frost;
    }

    @Nullable
    private BlackFrost spawnBlackFrost(ServerLevel level) {
        BlackFrost frost = LegendsEntities.BLACK_FROST.get().create(level);
        if (frost == null) {
            return null;
        }
        Vec3 at = this.freeSpotForDragon(level, frost);
        frost.moveTo(at.x, at.y, at.z, this.getYRot(), 0.0F);
        frost.finalizeSpawn(level, level.getCurrentDifficultyAt(this.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
        frost.bindToQueen(this);
        if (this.getTarget() != null) {
            frost.setTarget(this.getTarget());
        }
        level.addFreshEntity(frost);
        level.sendParticles(ParticleTypes.SNOWFLAKE, frost.getX(), frost.getY() + 2.0, frost.getZ(), 200, 3.0, 3.0, 3.0, 0.05);
        this.blackFrostId = frost.getUUID();
        return frost;
    }

    /** A spot near the queen where the dragon fits: up in the air and, if the citadel's roof is in the way, further out. */
    private Vec3 freeSpotForDragon(ServerLevel level, BlackFrost frost) {
        net.minecraft.world.phys.AABB box = frost.getBoundingBox().move(-frost.getX(), -frost.getY(), -frost.getZ());
        for (int radius = 0; radius <= 40; radius += 8) {
            for (int step = 0; step < (radius == 0 ? 1 : 8); step++) {
                double angle = step * Math.PI / 4.0 + this.getYRot();
                double x = this.getX() + Math.cos(angle) * radius;
                double z = this.getZ() + Math.sin(angle) * radius;
                for (int up = 6; up <= 24; up += 6) {
                    double y = this.getY() + up;
                    if (level.noCollision(frost, box.move(x, y, z).inflate(1.0))) {
                        return new Vec3(x, y, z);
                    }
                }
            }
        }
        return new Vec3(this.getX(), this.getY() + 30.0, this.getZ());
    }

    @Nullable
    public BlackFrost getBlackFrost() {
        if (this.blackFrostId != null && this.level() instanceof ServerLevel server
                && server.getEntity(this.blackFrostId) instanceof BlackFrost frost && !frost.isTame()) {
            return frost; // a tamed Black Frost is no longer hers
        }
        return null;
    }

    public boolean hasRevivedBlackFrost() {
        return this.blackFrostRevived;
    }

    // --- phase two ---

    public void enterPhaseTwo(ServerLevel level) {
        if (this.getPhase() == 2) {
            return;
        }
        this.entityData.set(PHASE, 2);
        this.triggerAnim("action", "summon");
        level.playSound(null, this.blockPosition(), LegendsSounds.DREAD_QUEEN_ROAR.get(), SoundSource.HOSTILE, 2.0F, 0.8F);
        level.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 1, this.getZ(), 300, 6, 2, 6, 0.1);
        BlackFrost frost = this.getBlackFrost();
        if (this.blackFrostSummoned && !this.blackFrostRevived && (frost == null || !frost.isAlive() || frost.isModelDead())) {
            this.reviveBlackFrost(level);
        }
    }

    /** Raises a fallen Black Frost once, at half health. */
    @Nullable
    public BlackFrost reviveBlackFrost(ServerLevel level) {
        if (this.blackFrostRevived) {
            return null;
        }
        BlackFrost old = this.getBlackFrost();
        if (old != null) {
            old.discard(); // the corpse rises again
        }
        BlackFrost frost = this.spawnBlackFrost(level);
        if (frost != null) {
            frost.setHealth(frost.getMaxHealth() / 2.0F);
            this.blackFrostRevived = true;
        }
        return frost;
    }

    private void blackFrostRideTick() {
        BlackFrost frost = this.getBlackFrost();
        if (this.isPassenger()) {
            if (--this.ridingTicks <= 0 || frost == null || frost.isModelDead()) {
                this.stopRiding();
                this.rideTimer = 600;
            }
            return;
        }
        if (--this.rideTimer <= 0 && frost != null && frost.isAlive() && !frost.isModelDead() && this.distanceTo(frost) < 32) {
            this.mountBlackFrost(frost);
        }
    }

    public boolean mountBlackFrost(BlackFrost frost) {
        if (this.startRiding(frost, true)) {
            this.ridingTicks = 200;
            return true;
        }
        return false;
    }

    // --- abilities ---

    /** Fires a fan of frost orbs at the target: 3 in phase 1, 5 in phase 2. Returns the orbs. */
    public List<FrostOrb> castFrostOrbs(ServerLevel level, LivingEntity target) {
        this.triggerAnim("action", "cast");
        int count = this.getPhase() == 2 ? 5 : 3;
        Vec3 aim = target.getEyePosition().subtract(this.getEyePosition());
        List<FrostOrb> orbs = new java.util.ArrayList<>();
        for (int i = 0; i < count; i++) {
            double spread = (i - (count - 1) / 2.0) * 0.12;
            Vec3 dir = aim.normalize().yRot((float) spread);
            orbs.add(FrostOrb.shoot(level, this, dir, 0.9F));
        }
        level.playSound(null, this.blockPosition(), LegendsSounds.DREAD_QUEEN_CAST.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
        return orbs;
    }

    /** Raises minions around her (Dread Knights in phase 2), up to {@link #MAX_MINIONS}. Returns how many rose. */
    public int summonMinions(ServerLevel level) {
        int alive = this.countMinions(level);
        int wanted = Math.min(3, MAX_MINIONS - alive);
        if (wanted <= 0) {
            return 0;
        }
        this.triggerAnim("action", "summon");
        int raised = 0;
        for (int i = 0; i < wanted; i++) {
            EntityType<? extends DreadMobEntity> type = this.getPhase() == 2
                    ? IafEntities.DREAD_KNIGHT.get()
                    : (this.random.nextBoolean() ? IafEntities.DREAD_THRALL.get() : IafEntities.DREAD_GHOUL.get());
            DreadMobEntity minion = type.create(level);
            if (minion == null) {
                continue;
            }
            double angle = this.random.nextDouble() * Math.PI * 2;
            minion.moveTo(this.getX() + Math.cos(angle) * 3, this.getY(), this.getZ() + Math.sin(angle) * 3, this.random.nextFloat() * 360, 0);
            minion.finalizeSpawn(level, level.getCurrentDifficultyAt(minion.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
            minion.setCommanderId(this.getUUID());
            minion.setPersistenceRequired();
            if (this.getTarget() != null) {
                minion.setTarget(this.getTarget());
            }
            level.addFreshEntity(minion);
            level.sendParticles(ParticleTypes.SOUL, minion.getX(), minion.getY() + 0.5, minion.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
            raised++;
        }
        level.playSound(null, this.blockPosition(), LegendsSounds.DREAD_QUEEN_CAST.get(), SoundSource.HOSTILE, 1.2F, 0.8F);
        return raised;
    }

    public int countMinions(ServerLevel level) {
        UUID me = this.getUUID();
        return level.getEntitiesOfClass(DreadMobEntity.class, this.getBoundingBox().inflate(48),
                m -> m.isAlive() && me.equals(m.getCommanderId())).size();
    }

    /** Freezes everything close to her that is not a Dread creature. Returns how many were hit. */
    public int frostNova(ServerLevel level) {
        int hit = 0;
        AABB area = this.getBoundingBox().inflate(NOVA_RANGE);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area, e -> e != this && !this.isAlliedTo(e) && e.isAlive())) {
            e.hurt(this.damageSources().indirectMagic(this, this), 6.0F);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1), this);
            e.setTicksFrozen(Math.max(e.getTicksFrozen(), 240));
            hit++;
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 0.3, this.getZ(), 150, NOVA_RANGE / 2, 0.2, NOVA_RANGE / 2, 0.05);
        level.playSound(null, this.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.5F, 0.5F);
        return hit;
    }

    /** Phase 2 storm: players near her are slowed and their sight darkens. */
    public void blizzard(ServerLevel level) {
        for (Player player : level.getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(32), p -> !p.isCreative() && !p.isSpectator())) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0), this);
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0), this);
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 6, this.getZ(), 120, 16, 4, 16, 0.2);
    }

    @Override
    public boolean doHurtTarget(@NotNull Entity target) {
        this.triggerAnim("action", "attack");
        this.playSound(LegendsSounds.DREAD_QUEEN_ATTACK.get(), 1.0F, 1.0F);
        return super.doHurtTarget(target);
    }

    @Override
    public void die(@NotNull DamageSource source) {
        super.die(source);
        // Black Frost does not outlive her queen; her minions crumble
        BlackFrost frost = this.getBlackFrost();
        if (frost != null && frost.isAlive() && !frost.isModelDead()) {
            frost.hurt(this.damageSources().genericKill(), Float.MAX_VALUE);
        }
        if (this.level() instanceof ServerLevel level) {
            UUID me = this.getUUID();
            for (DreadMobEntity minion : level.getEntitiesOfClass(DreadMobEntity.class, this.getBoundingBox().inflate(64),
                    m -> me.equals(m.getCommanderId()))) {
                minion.kill();
            }
        }
    }

    // --- save data ---

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Dormant", this.isDormant());
        tag.putInt("Phase", this.getPhase());
        tag.putBoolean("BlackFrostSummoned", this.blackFrostSummoned);
        tag.putBoolean("BlackFrostRevived", this.blackFrostRevived);
        tag.putBoolean("ConfigApplied", this.configApplied);
        if (this.blackFrostId != null) {
            tag.putUUID("BlackFrostUUID", this.blackFrostId);
        }
        if (this.home != null) {
            tag.put("Home", NbtUtils.writeBlockPos(this.home));
        }
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setDormant(!tag.contains("Dormant") || tag.getBoolean("Dormant"));
        this.entityData.set(PHASE, Math.max(1, tag.getInt("Phase")));
        this.blackFrostSummoned = tag.getBoolean("BlackFrostSummoned");
        this.blackFrostRevived = tag.getBoolean("BlackFrostRevived");
        this.configApplied = tag.getBoolean("ConfigApplied");
        this.blackFrostId = tag.hasUUID("BlackFrostUUID") ? tag.getUUID("BlackFrostUUID") : null;
        this.home = NbtUtils.readBlockPos(tag, "Home").orElse(null);
    }

    // --- GeckoLib ---

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 5, this::movement));
        controllers.add(new AnimationController<>(this, "action", 2, state -> PlayState.STOP)
                .triggerableAnim("attack", ATTACK)
                .triggerableAnim("cast", CAST)
                .triggerableAnim("summon", SUMMON)
                .triggerableAnim("awaken", AWAKEN));
    }

    private PlayState movement(AnimationState<DreadQueen> state) {
        if (this.isDormant()) {
            return state.setAndContinue(DORMANT_ANIM);
        }
        return state.setAndContinue(state.isMoving() ? WALK : IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return this.isDormant() ? null : LegendsSounds.DREAD_QUEEN_AMBIENT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return LegendsSounds.DREAD_QUEEN_HURT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return LegendsSounds.DREAD_QUEEN_DEATH.get();
    }
}
