package dev.ohnelags.iaflegends.kraken.entity;

import dev.ohnelags.iaflegends.registry.LegendsSounds;

import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.kraken.TentacleGeometry;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The Kraken: a mini-boss that sleeps on the sea floor until noise, a lure or a fight wakes it.
 * <ul>
 *     <li>Its body is a multipart entity: a beak and eight tentacles, each with its own hitbox. A tentacle that takes
 *         {@link #TENTACLE_HEALTH} damage is severed (and drops a Kraken Tentacle); it grows back after {@link #REGROW_TICKS}.</li>
 *     <li>Tentacles grab swimmers and drag them to the beak, and wrap boats that carry a player until they splinter.</li>
 *     <li>Below half health it grabs with four tentacles instead of two and inks more often.</li>
 *     <li>It lets go of its prey, and goes back to sleep where it lay, when nobody is left to hunt.</li>
 * </ul>
 */
public class Kraken extends PathfinderMob implements GeoEntity, Enemy {
    public static final double DEFAULT_HEALTH = 400.0;
    public static final float TENTACLE_HEALTH = 40.0F;
    public static final int REGROW_TICKS = 600;
    public static final int BOAT_CRUSH_TICKS = 40;
    public static final float BITE_DAMAGE = 14.0F;
    public static final float CRUSH_DAMAGE = 3.0F;
    /** The beak, the tip of each tentacle and a hitbox halfway along each tentacle (the tube you see is long; you hit it anywhere). */
    private static final int PARTS = 2 * TentacleGeometry.TENTACLES + 1;
    /** Ticks a tentacle holds on before it lets go on its own, and how long the victim is then left alone. */
    public static final int HOLD_TICKS = 160;
    public static final int REGRAB_PAUSE = 100;
    /** Marker in {@code heldId}: the tentacle holds nothing / holds a Sable ship. */
    private static final int NONE = -1;
    private static final int SHIP = -2;

    private static final EntityDataAccessor<Boolean> SLEEPING = SynchedEntityData.defineId(Kraken.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<CompoundTag> TENTACLES = SynchedEntityData.defineId(Kraken.class, EntityDataSerializers.COMPOUND_TAG);

    private static final RawAnimation SLEEP = RawAnimation.begin().thenLoop("animation.kraken.sleep");
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.kraken.idle");
    private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("animation.kraken.swim");
    private static final RawAnimation AWAKEN = RawAnimation.begin().thenPlay("animation.kraken.awaken");
    private static final RawAnimation BITE = RawAnimation.begin().thenPlay("animation.kraken.bite");
    private static final RawAnimation INK = RawAnimation.begin().thenPlay("animation.kraken.ink");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new ServerBossEvent(this.getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
    private final KrakenPart[] parts = new KrakenPart[PARTS];

    /** Per tentacle: the id of what it holds (-1 = nothing), the game time it started reaching, its health, when it regrows. */
    private final int[] heldId = new int[TentacleGeometry.TENTACLES];
    private final long[] reachStart = new long[TentacleGeometry.TENTACLES];
    private final float[] tentacleHealth = new float[TentacleGeometry.TENTACLES];
    private final long[] regrowAt = new long[TentacleGeometry.TENTACLES];
    /** Per tentacle holding a ship: the ship and the point of its hull that the tentacle grips (synced for drawing). */
    private final java.util.UUID[] shipId = new java.util.UUID[TentacleGeometry.TENTACLES];
    private final double[] shipPos = new double[TentacleGeometry.TENTACLES * 3];
    private int severedMask;

    private @Nullable BlockPos home;
    private int awakenTicks;
    private int idleTicks;
    private int biteCooldown;
    private int inkCooldown;
    private int inkStage;

    public Kraken(EntityType<? extends Kraken> type, Level level) {
        super(type, level);
        this.parts[0] = new KrakenPart(this, 0, 1.6F);
        for (int i = 1; i < PARTS; i++) {
            this.parts[i] = new KrakenPart(this, i, i <= TentacleGeometry.TENTACLES ? 2.4F : 2.0F);
        }
        // Like the Ender Dragon: reserve one entity id per part, so server and client agree on every part's id.
        this.setId(ENTITY_COUNTER.getAndAdd(PARTS + 1) + 1);
        for (int i = 0; i < TentacleGeometry.TENTACLES; i++) {
            this.heldId[i] = -1;
            this.tentacleHealth[i] = TENTACLE_HEALTH;
        }
        this.xpReward = 500;
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(LegendsConfig.get(LegendsConfig.KRAKEN_HEALTH));
        this.setHealth(this.getMaxHealth());
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, DEFAULT_HEALTH)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.ATTACK_DAMAGE, BITE_DAMAGE)
                .add(Attributes.FOLLOW_RANGE, 48.0)
                .add(Attributes.MOVEMENT_SPEED, 0.5)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SLEEPING, false);
        builder.define(TENTACLES, new CompoundTag());
    }

    // --- multipart ---

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?> @NotNull [] getParts() {
        return this.parts;
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (this.parts[0] != null) {
            for (int i = 0; i < this.parts.length; i++) {
                this.parts[i].setId(id + i + 1);
            }
        }
    }

    public KrakenPart beakPart() {
        return this.parts[0];
    }

    public KrakenPart tentaclePart(int index) {
        return this.parts[index + 1];
    }

    @Override
    public @NotNull AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(TentacleGeometry.MAX_REACH, 4.0, TentacleGeometry.MAX_REACH);
    }

    public Vec3 centre() {
        return this.position().add(0.0, this.getBbHeight() / 2.0, 0.0);
    }

    public void updateParts() {
        Vec3 centre = this.centre();
        float yaw = this.getYRot();
        long time = this.level().getGameTime();
        this.parts[0].placeAt(TentacleGeometry.beak(centre, yaw));
        for (int i = 0; i < TentacleGeometry.TENTACLES; i++) {
            Vec3 target = null;
            float reach = 0.0F;
            if (this.heldId[i] == SHIP) {
                target = new Vec3(this.shipPos[i * 3], this.shipPos[i * 3 + 1], this.shipPos[i * 3 + 2]);
                reach = Mth.clamp((time - this.reachStart[i]) / 10.0F, 0.0F, 1.0F);
            } else if (this.heldId[i] >= 0) {
                Entity held = this.level().getEntity(this.heldId[i]);
                if (held != null) {
                    target = held.position().add(0.0, held.getBbHeight() / 2.0, 0.0);
                    reach = Mth.clamp((time - this.reachStart[i]) / 10.0F, 0.0F, 1.0F);
                }
            }
            Vec3 tip = TentacleGeometry.tip(i, centre, yaw, time, this.isSleeping(), this.isSevered(i), reach, target);
            this.parts[i + 1].placeAt(tip);
            this.parts[TentacleGeometry.TENTACLES + 1 + i].placeAt(TentacleGeometry.anchor(i, centre, yaw).lerp(tip, 0.5));
        }
    }

    // --- state ---

    public boolean isSleeping() {
        return this.entityData.get(SLEEPING);
    }

    public boolean isSevered(int tentacle) {
        return (this.severedMask & (1 << tentacle)) != 0;
    }

    public int heldBy(int tentacle) {
        return this.heldId[tentacle];
    }

    public float tentacleHealth(int tentacle) {
        return this.tentacleHealth[tentacle];
    }

    public int heldTentacles() {
        int count = 0;
        for (int id : this.heldId) {
            if (id != NONE) {
                count++;
            }
        }
        return count;
    }

    public boolean isEnraged() {
        return this.getHealth() < this.getMaxHealth() * 0.5F;
    }

    public int maxGrabs() {
        return this.isEnraged() ? 4 : 2;
    }

    public void setHome(@Nullable BlockPos pos) {
        this.home = pos;
    }

    public @Nullable BlockPos home() {
        return this.home;
    }

    public void setSleeping(boolean sleeping) {
        this.entityData.set(SLEEPING, sleeping);
        this.bossEvent.setVisible(!sleeping);
        if (sleeping) {
            this.releaseAll();
            this.setTarget(null);
            this.setDeltaMovement(Vec3.ZERO);
            this.idleTicks = 0;
            if (this.home == null) {
                this.home = this.blockPosition();
            }
        }
    }

    /** Wakes the Kraken. Returns false if it was already awake. */
    public boolean wakeUp(@Nullable LivingEntity cause) {
        if (!this.isSleeping() || !LegendsConfig.get(LegendsConfig.KRAKEN_ENABLED)) {
            return false;
        }
        if (this.home == null) {
            this.home = this.blockPosition();
        }
        this.setSleeping(false);
        this.awakenTicks = 50;
        this.idleTicks = 0;
        if (cause != null && this.isEligible(cause)) {
            this.setTarget(cause);
        }
        if (!this.level().isClientSide) {
            this.triggerAnim("main", "awaken");
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), LegendsSounds.KRAKEN_ROAR.get(), SoundSource.HOSTILE, 4.0F, 1.0F);
        }
        return true;
    }

    /** Wakes every sleeping Kraken within {@code range} of {@code pos}. Returns how many woke. */
    public static int wakeNear(Level level, Vec3 pos, double range, @Nullable LivingEntity cause) {
        int woke = 0;
        for (Kraken kraken : level.getEntitiesOfClass(Kraken.class, new AABB(pos, pos).inflate(range))) {
            if (kraken.isSleeping() && kraken.distanceToSqr(pos) <= range * range && kraken.wakeUp(cause)) {
                woke++;
            }
        }
        return woke;
    }

    // --- tick ---

    @Override
    public void aiStep() {
        if (!this.level().isClientSide) {
            this.serverTick();
        }
        super.aiStep();
        this.yBodyRot = this.getYRot();
        this.yHeadRot = this.getYRot();
        this.updateParts();
    }

    @Override
    public void travel(@NotNull Vec3 input) {
        if (this.isSleeping()) {
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }
        if (this.isInWater()) {
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.9));
        } else {
            this.setDeltaMovement(this.getDeltaMovement().add(0.0, -0.04, 0.0));
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.98));
        }
    }

    private void serverTick() {
        if (this.isNoAi()) {
            return;
        }
        ServerLevel level = (ServerLevel) this.level();
        long now = level.getGameTime();
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        this.regrow(now);
        this.setAirSupply(this.getMaxAirSupply());
        if (this.isSleeping()) {
            if (this.tickCount % 10 == 0) {
                this.checkWakeTriggers();
            }
            return;
        }
        this.bossEvent.setVisible(true);
        if (this.biteCooldown > 0) {
            this.biteCooldown--;
        }
        if (this.inkCooldown > 0) {
            this.inkCooldown--;
        }
        if (this.awakenTicks > 0) {
            this.awakenTicks--;
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }
        if (this.tickCount % 10 == 0) {
            this.acquireTarget();
            this.grabNearby(now);
        }
        this.updateGrabs(now);
        this.bite();
        LivingEntity target = this.getTarget();
        if (target != null && this.inkCooldown == 0 && this.distanceToSqr(target) < 24 * 24 && this.random.nextInt(60) == 0) {
            this.ink();
        }
        this.swimToward(target);
        this.checkSleepAgain(target);
    }

    public void regrow(long now) {
        for (int i = 0; i < TentacleGeometry.TENTACLES; i++) {
            if (this.isSevered(i) && now >= this.regrowAt[i]) {
                this.severedMask &= ~(1 << i);
                this.tentacleHealth[i] = TENTACLE_HEALTH;
                this.syncTentacles();
            }
        }
    }

    // --- waking ---

    public void checkWakeTriggers() {
        double radius = LegendsConfig.get(LegendsConfig.KRAKEN_WAKE_RADIUS);
        AABB box = this.getBoundingBox().inflate(radius, 40.0, radius);
        for (Boat boat : this.level().getEntitiesOfClass(Boat.class, box)) {
            for (Entity passenger : boat.getPassengers()) {
                if (passenger instanceof Player player && !player.isSpectator() && this.horizontalDistance(boat) <= radius) {
                    this.wakeUp(player);
                    return;
                }
            }
        }
        if (this.level() instanceof ServerLevel server
                && dev.ohnelags.iaflegends.kraken.compat.ShipHooks.shipWakes(server, this.centre(), radius)) {
            this.wakeUp(null);
            return;
        }
        for (Player player : this.level().getEntitiesOfClass(Player.class, box)) {
            if (this.isEligible(player) && player.isInWater() && this.horizontalDistance(player) <= radius * 0.5) {
                this.wakeUp(player);
                return;
            }
        }
    }

    private double horizontalDistance(Entity other) {
        double dx = other.getX() - this.getX();
        double dz = other.getZ() - this.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    // --- hunting ---

    /** Anything the Kraken may harm at all. */
    private boolean isEligible(LivingEntity entity) {
        if (entity == this || entity instanceof Kraken || !entity.isAlive()) {
            return false;
        }
        if (entity instanceof Player player && (player.isSpectator() || player.getAbilities().invulnerable)) {
            return false;
        }
        return !(entity instanceof WaterAnimal);
    }

    /** What a tentacle may grab: eligible, in the water, and not on a boat (the boat is grabbed first). */
    public boolean isGrabbable(LivingEntity entity) {
        return this.isEligible(entity) && !(entity.getVehicle() instanceof Boat) && entity.isInWaterOrBubble()
                && this.level().getGameTime() >= this.regrabAfter.getOrDefault(entity.getId(), 0L);
    }

    private void acquireTarget() {
        LivingEntity current = this.getTarget();
        if (current != null && this.isEligible(current) && this.distanceToSqr(current) < 48 * 48) {
            return;
        }
        Player best = null;
        double bestDistance = 40 * 40;
        for (Player player : this.level().players()) {
            double distance = this.distanceToSqr(player);
            if (this.isEligible(player) && distance < bestDistance && (player.isInWaterOrBubble() || player.getVehicle() instanceof Boat)) {
                best = player;
                bestDistance = distance;
            }
        }
        this.setTarget(best);
    }

    public void grabNearby(long now) {
        int free = this.maxGrabs() - this.heldTentacles();
        if (free <= 0) {
            return;
        }
        Vec3 centre = this.centre();
        double reach = TentacleGeometry.MAX_REACH - 1.0;
        AABB box = new AABB(centre, centre).inflate(reach);
        List<Entity> candidates = new ArrayList<>();
        if (LegendsConfig.get(LegendsConfig.KRAKEN_DESTROYS_BOATS)) {
            for (Boat boat : this.level().getEntitiesOfClass(Boat.class, box)) {
                if (boat.getPassengers().stream().anyMatch(p -> p instanceof Player pl && !pl.isSpectator()) && !this.isHeld(boat)) {
                    candidates.add(boat);
                }
            }
        }
        for (LivingEntity living : this.level().getEntitiesOfClass(LivingEntity.class, box, this::isGrabbable)) {
            if (!this.isHeld(living)) {
                candidates.add(living);
            }
        }
        free -= this.grabShips(centre, reach, free, now);
        candidates.removeIf(e -> e.position().distanceTo(centre) > reach);
        candidates.sort(Comparator.comparingDouble(e -> e.distanceToSqr(centre)));
        for (Entity candidate : candidates) {
            if (free <= 0) {
                return;
            }
            int tentacle = this.freeTentacleNear(candidate.position());
            if (tentacle < 0) {
                return;
            }
            this.grab(tentacle, candidate, now);
            free--;
        }
    }

    /** Sets tentacles on occupied Sable ships (two per ship). Returns how many tentacles it used. */
    private int grabShips(Vec3 centre, double reach, int free, long now) {
        int used = 0;
        if (free <= 0 || !(this.level() instanceof ServerLevel level)) {
            return 0;
        }
        for (var ship : dev.ohnelags.iaflegends.kraken.compat.ShipHooks.occupiedShipsNear(level, centre, reach)) {
            while (free - used > 0 && this.tentaclesOnShip(ship.id()) < 2) {
                int tentacle = this.freeTentacleNear(ship.point());
                if (tentacle < 0) {
                    return used;
                }
                this.grabShip(tentacle, ship.id(), ship.point(), now);
                used++;
            }
        }
        return used;
    }

    private boolean isHeld(Entity entity) {
        for (int id : this.heldId) {
            if (id == entity.getId()) {
                return true;
            }
        }
        return false;
    }

    private int freeTentacleNear(Vec3 pos) {
        Vec3 centre = this.centre();
        int best = -1;
        double bestDistance = Double.MAX_VALUE;
        for (int i = 0; i < TentacleGeometry.TENTACLES; i++) {
            if (this.isSevered(i) || this.heldId[i] >= 0) {
                continue;
            }
            double distance = TentacleGeometry.idleTip(i, centre, this.getYRot(), this.level().getGameTime(), false).distanceToSqr(pos);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = i;
            }
        }
        return best;
    }

    /** Wraps a tentacle around {@code victim}. */
    public void grab(int tentacle, Entity victim, long now) {
        this.heldId[tentacle] = victim.getId();
        this.reachStart[tentacle] = now;
        this.syncTentacles();
    }

    /** Wraps a tentacle around a Sable ship, gripping its hull at {@code point}. */
    public void grabShip(int tentacle, java.util.UUID ship, Vec3 point, long now) {
        this.heldId[tentacle] = SHIP;
        this.shipId[tentacle] = ship;
        this.setShipPoint(tentacle, point);
        this.reachStart[tentacle] = now;
        this.syncTentacles();
    }

    private void setShipPoint(int tentacle, Vec3 point) {
        this.shipPos[tentacle * 3] = point.x;
        this.shipPos[tentacle * 3 + 1] = point.y;
        this.shipPos[tentacle * 3 + 2] = point.z;
    }

    public int tentaclesOnShip(java.util.UUID ship) {
        int count = 0;
        for (int i = 0; i < TentacleGeometry.TENTACLES; i++) {
            if (this.heldId[i] == SHIP && ship.equals(this.shipId[i])) {
                count++;
            }
        }
        return count;
    }

    public void release(int tentacle) {
        if (this.heldId[tentacle] != NONE) {
            this.heldId[tentacle] = NONE;
            this.shipId[tentacle] = null;
            this.syncTentacles();
        }
    }

    private void releaseAll() {
        for (int i = 0; i < TentacleGeometry.TENTACLES; i++) {
            this.heldId[i] = NONE;
            this.shipId[i] = null;
        }
        this.syncTentacles();
    }

    public void updateGrabs(long now) {
        Vec3 beak = this.beakPart().centre();
        Vec3 centre = this.centre();
        for (int i = 0; i < TentacleGeometry.TENTACLES; i++) {
            if (this.heldId[i] == NONE) {
                continue;
            }
            if (this.heldId[i] == SHIP) {
                this.updateShipGrab(i, now, centre);
                continue;
            }
            Entity held = this.level().getEntity(this.heldId[i]);
            if (held == null || !held.isAlive() || held.position().distanceTo(centre) > TentacleGeometry.MAX_REACH + 4.0) {
                this.release(i);
                continue;
            }
            long heldFor = now - this.reachStart[i];
            if (heldFor > HOLD_TICKS && !(held instanceof Boat)) {
                this.letGo(i, held);
                continue;
            }
            if (held instanceof Boat boat) {
                if (heldFor >= BOAT_CRUSH_TICKS) {
                    boat.ejectPassengers();
                    boat.hurt(this.damageSources().mobAttack(this), 100.0F);
                    this.level().playSound(null, boat.getX(), boat.getY(), boat.getZ(), SoundEvents.WOOD_BREAK, SoundSource.HOSTILE, 3.0F, 0.6F);
                    this.release(i);
                }
            } else if (held instanceof LivingEntity victim) {
                if (heldFor < 10) {
                    continue;
                }
                Vec3 pull = beak.subtract(victim.position().add(0.0, victim.getBbHeight() / 2.0, 0.0));
                if (pull.length() > 2.2) {
                    victim.setDeltaMovement(victim.getDeltaMovement().scale(0.8).add(pull.normalize().scale(0.12)));
                    victim.hurtMarked = true;
                }
                victim.fallDistance = 0.0F;
                if (heldFor % 20 == 0) {
                    victim.hurt(this.damageSources().mobAttack(this), CRUSH_DAMAGE);
                }
            }
        }
    }

    private void updateShipGrab(int tentacle, long now, Vec3 centre) {
        ServerLevel level = (ServerLevel) this.level();
        var target = dev.ohnelags.iaflegends.kraken.compat.ShipHooks.track(level, this.shipId[tentacle], centre, TentacleGeometry.MAX_REACH + 3.0);
        if (target == null) {
            this.release(tentacle);
            return;
        }
        long heldFor = now - this.reachStart[tentacle];
        if (heldFor % 5 == 0) {
            this.setShipPoint(tentacle, target.point());
            this.syncTentacles();
        }
        if (heldFor < 10) {
            return;
        }
        dev.ohnelags.iaflegends.kraken.compat.ShipHooks.pull(level, target.id(), centre);
        if (heldFor % 20 == 0 && dev.ohnelags.iaflegends.kraken.compat.ShipHooks.tearHull(level, target.id(), target.point())) {
            level.playSound(null, target.point().x, target.point().y, target.point().z, SoundEvents.WOOD_BREAK, SoundSource.HOSTILE, 3.0F, 0.5F);
        }
    }

    private void bite() {
        if (this.biteCooldown > 0) {
            return;
        }
        Vec3 beak = this.beakPart().centre();
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, new AABB(beak, beak).inflate(2.2), this::isEligible)) {
            if (victim.position().add(0.0, victim.getBbHeight() / 2.0, 0.0).distanceTo(beak) <= 3.2) {
                victim.hurt(this.damageSources().mobAttack(this), BITE_DAMAGE);
                this.biteCooldown = 40;
                this.triggerAnim("main", "bite");
                this.playSound(LegendsSounds.KRAKEN_SLAM.get(), 3.0F, 1.0F);
                return;
            }
        }
    }

    // --- ink ---

    /** Releases a cloud of ink that blinds everything nearby. */
    public void ink() {
        this.inkCooldown = this.isEnraged() ? 240 : 400;
        this.triggerAnim("main", "ink");
        this.playSound(LegendsSounds.KRAKEN_INK.get(), 4.0F, 1.0F);
        if (this.level() instanceof ServerLevel level) {
            Vec3 c = this.centre();
            level.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y, c.z, 150, 4.0, 2.0, 4.0, 0.06);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(14.0), this::isEligible)) {
                victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 140, 0));
            }
        }
    }

    // --- movement ---

    private void swimToward(@Nullable LivingEntity target) {
        Vec3 goal = null;
        double keep = 0.0;
        if (target != null) {
            goal = target.position();
            keep = 5.0;
        } else if (this.idleTicks > 600 && this.home != null) {
            goal = Vec3.atCenterOf(this.home);
            keep = 1.5;
        }
        if (goal == null) {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.8));
            return;
        }
        Vec3 centre = this.centre();
        Vec3 to = goal.subtract(centre);
        if (to.horizontalDistanceSqr() > 0.01) {
            float yaw = (float) (Mth.atan2(to.z, to.x) * 180.0 / Math.PI) - 90.0F;
            this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, 6.0F));
        }
        Vec3 desired = to.length() <= keep ? Vec3.ZERO : to.normalize().scale(0.2);
        Vec3 ahead = centre.add(desired.scale(8.0)).add(0.0, this.getBbHeight() / 2.0, 0.0);
        if (!this.level().getFluidState(BlockPos.containing(ahead)).is(FluidTags.WATER)) {
            desired = new Vec3(desired.x, Math.min(desired.y, 0.0), desired.z);
            if (!this.level().getFluidState(BlockPos.containing(centre.add(desired.scale(8.0)).add(0.0, this.getBbHeight() / 2.0, 0.0))).is(FluidTags.WATER)) {
                desired = Vec3.ZERO;
            }
        }
        this.setDeltaMovement(this.getDeltaMovement().lerp(desired, 0.1));
    }

    private void checkSleepAgain(@Nullable LivingEntity target) {
        if (target != null || this.heldTentacles() > 0) {
            this.idleTicks = 0;
            return;
        }
        this.idleTicks++;
        if (this.idleTicks > 600 && (this.home == null || this.centre().distanceTo(Vec3.atCenterOf(this.home)) < 3.0)) {
            this.setSleeping(true);
        }
    }

    // --- damage ---

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_DROWNING) || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.FALL)) {
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide) {
            this.wakeUp(source.getEntity() instanceof LivingEntity attacker ? attacker : null);
            float fraction = this.getHealth() / this.getMaxHealth();
            int stage = fraction < 0.25F ? 2 : fraction < 0.5F ? 1 : 0;
            if (stage > this.inkStage) {
                this.inkStage = stage;
                this.ink();
            }
        }
        return hurt;
    }

    /** A hit on the beak or on a tentacle tip. */
    public boolean hurtPart(KrakenPart part, DamageSource source, float amount) {
        if (this.level().isClientSide || this.isDeadOrDying()) {
            return false;
        }
        Entity attacker = source.getEntity();
        if (attacker == this || attacker instanceof KrakenPart) {
            return false;
        }
        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            // a blast reaches every part at once: it hurts the body (once, thanks to its invulnerability frames),
            // but must not empty all eight tentacle pools together
            return this.hurt(source, amount);
        }
        if (part.isBeak()) {
            return this.hurt(source, amount * 1.5F);
        }
        int tentacle = part.tentacle();
        if (this.isSevered(tentacle)) {
            return false;
        }
        this.tentacleHealth[tentacle] -= amount;
        if (this.heldId[tentacle] >= 0 && this.level().getEntity(this.heldId[tentacle]) instanceof LivingEntity held) {
            this.letGo(tentacle, held); // a blow on the tentacle that holds you makes it let go
        }
        this.hurt(source, amount * 0.3F);
        this.playSound(LegendsSounds.KRAKEN_HURT.get(), 2.0F, 1.0F);
        if (this.tentacleHealth[tentacle] <= 0.0F) {
            this.sever(tentacle);
        }
        return true;
    }

    /** A tentacle lets its victim go; for a while no tentacle takes the same victim again. */
    public void letGo(int tentacle, Entity victim) {
        this.regrabAfter.put(victim.getId(), this.level().getGameTime() + REGRAB_PAUSE);
        this.release(tentacle);
    }

    private final java.util.Map<Integer, Long> regrabAfter = new java.util.HashMap<>();

    public void sever(int tentacle) {
        if (this.isSevered(tentacle)) {
            return;
        }
        this.severedMask |= 1 << tentacle;
        this.regrowAt[tentacle] = this.level().getGameTime() + REGROW_TICKS;
        this.heldId[tentacle] = -1;
        this.tentacleHealth[tentacle] = 0.0F;
        this.syncTentacles();
        Vec3 at = this.tentaclePart(tentacle).centre();
        ItemEntity drop = new ItemEntity(this.level(), at.x, at.y, at.z, new ItemStack(LegendsItems.KRAKEN_TENTACLE.get()));
        this.level().addFreshEntity(drop);
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SQUID_INK, at.x, at.y, at.z, 40, 0.6, 0.6, 0.6, 0.05);
        }
        this.playSound(LegendsSounds.KRAKEN_TENTACLE.get(), 3.0F, 1.0F);
    }

    @Override
    public void die(@NotNull DamageSource source) {
        super.die(source);
        this.bossEvent.setVisible(false);
        if (!this.level().isClientSide) {
            this.releaseAll();
        }
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    // --- sync and persistence ---

    private void syncTentacles() {
        if (this.level().isClientSide) {
            return;
        }
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("held", this.heldId.clone());
        tag.putLongArray("start", this.reachStart.clone());
        tag.putInt("severed", this.severedMask);
        ListTag ships = new ListTag();
        for (double value : this.shipPos) {
            ships.add(net.minecraft.nbt.DoubleTag.valueOf(value));
        }
        tag.put("ship", ships);
        this.entityData.set(TENTACLES, tag);
    }

    @Override
    public void onSyncedDataUpdated(@NotNull EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (TENTACLES.equals(key) && this.level().isClientSide) {
            CompoundTag tag = this.entityData.get(TENTACLES);
            int[] held = tag.getIntArray("held");
            long[] start = tag.getLongArray("start");
            for (int i = 0; i < TentacleGeometry.TENTACLES; i++) {
                this.heldId[i] = i < held.length ? held[i] : -1;
                this.reachStart[i] = i < start.length ? start[i] : 0L;
            }
            this.severedMask = tag.getInt("severed");
            ListTag ships = tag.getList("ship", Tag.TAG_DOUBLE);
            for (int i = 0; i < this.shipPos.length && i < ships.size(); i++) {
                this.shipPos[i] = ships.getDouble(i);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Sleeping", this.isSleeping());
        tag.putInt("Severed", this.severedMask);
        tag.putInt("InkStage", this.inkStage);
        if (this.home != null) {
            tag.putLong("Home", this.home.asLong());
        }
        ListTag health = new ListTag();
        for (float value : this.tentacleHealth) {
            health.add(FloatTag.valueOf(value));
        }
        tag.put("TentacleHealth", health);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(SLEEPING, tag.getBoolean("Sleeping"));
        this.bossEvent.setVisible(!tag.getBoolean("Sleeping"));
        this.severedMask = tag.getInt("Severed");
        this.inkStage = tag.getInt("InkStage");
        if (tag.contains("Home")) {
            this.home = BlockPos.of(tag.getLong("Home"));
        }
        ListTag health = tag.getList("TentacleHealth", Tag.TAG_FLOAT);
        for (int i = 0; i < TentacleGeometry.TENTACLES && i < health.size(); i++) {
            this.tentacleHealth[i] = health.getFloat(i);
        }
        long now = this.level().getGameTime();
        for (int i = 0; i < TentacleGeometry.TENTACLES; i++) {
            this.regrowAt[i] = now + REGROW_TICKS;
        }
        this.syncTentacles();
    }

    // --- boss bar ---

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

    // --- sounds ---

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return this.isSleeping() ? null : LegendsSounds.KRAKEN_AMBIENT.get();
    }

    @Override
    protected @Nullable SoundEvent getHurtSound(@NotNull DamageSource source) {
        return LegendsSounds.KRAKEN_HURT.get();
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return LegendsSounds.KRAKEN_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return 0.5F;
    }

    // --- animation ---

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 6, this::movement)
                .triggerableAnim("awaken", AWAKEN)
                .triggerableAnim("bite", BITE)
                .triggerableAnim("ink", INK));
    }

    private PlayState movement(AnimationState<Kraken> state) {
        if (this.isSleeping()) {
            return state.setAndContinue(SLEEP);
        }
        return state.setAndContinue(state.isMoving() ? SWIM : IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
