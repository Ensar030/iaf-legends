package dev.ohnelags.iaflegends.aeon.entity;

import dev.ohnelags.iaflegends.aeon.AeonBrain;
import dev.ohnelags.iaflegends.aeon.AeonGeometry;
import dev.ohnelags.iaflegends.aeon.Singularity;
import dev.ohnelags.iaflegends.config.LegendsConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The Aeon Dragon: the body, the eyes and the attacks of the End boss. The health, the boss bar, the crystals and the
 * death belong to a vanilla Ender Dragon, the "shadow", that this entity is bound to (see AeonBinding).
 * It never lands: it hangs high over the island, keeps its distance, jumps away from fliers, fires a violet laser and
 * now and then draws everyone in sight of it up into the sky with a gravitational singularity.
 */
public class AeonDragon extends Mob implements GeoEntity {
    public enum State {IDLE, LASER_CHARGE, LASER_FIRE, SINGULARITY, DYING}

    public static final int LASER_CHARGE_TICKS = 30;
    public static final int LASER_FIRE_TICKS = 40;
    public static final double LASER_WIDTH = 2.5;
    public static final double LASER_RANGE = 130.0;
    public static final float LASER_TURN = 1.4F;
    /** The beam aims at where the target was this many ticks ago: whoever keeps moving is not hit. */
    public static final int LASER_LAG = 14;
    public static final int BLINK_COOLDOWN = 80;

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(AeonDragon.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SHIELDED = SynchedEntityData.defineId(AeonDragon.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Vector3f> BEAM_END = SynchedEntityData.defineId(AeonDragon.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> BLINKED = SynchedEntityData.defineId(AeonDragon.class, EntityDataSerializers.INT);

    private static final RawAnimation HOVER = RawAnimation.begin().thenLoop("animation.aeon.hover");
    private static final RawAnimation CHARGE = RawAnimation.begin().thenLoop("animation.aeon.charge");
    private static final RawAnimation FIRE = RawAnimation.begin().thenLoop("animation.aeon.fire");
    private static final RawAnimation SINGULARITY = RawAnimation.begin().thenLoop("animation.aeon.singularity");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final AeonPart[] parts = new AeonPart[AeonGeometry.PARTS];

    private @Nullable UUID shadowId;
    private int shadowMissing;
    private Vec3 velocity = Vec3.ZERO;
    private int laserTicks;
    private int laserCooldown = 100;
    private int blinkCooldown = 40;
    private int singularityCooldown;
    private Vec3 aim = new Vec3(0.0, -0.3, 1.0).normalize();
    private final java.util.ArrayDeque<Vec3> trail = new java.util.ArrayDeque<>();
    private @Nullable Singularity singularity;
    private @Nullable java.util.function.Supplier<List<ServerPlayer>> playerSource;

    public AeonDragon(EntityType<? extends AeonDragon> type, Level level) {
        super(type, level);
        for (int i = 0; i < parts.length; i++) {
            this.parts[i] = new AeonPart(this, i);
        }
        // like the Ender Dragon: one reserved entity id per part, so server and client agree on every part's id
        this.setId(ENTITY_COUNTER.getAndAdd(AeonGeometry.PARTS + 1) + 1);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setPersistenceRequired();
        this.xpReward = 0;
        this.singularityCooldown = 1200;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 1000.0).add(Attributes.FOLLOW_RANGE, 160.0);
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

    public AeonPart part(int slot) {
        return this.parts[slot];
    }

    @Override
    public @NotNull AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(60.0, 20.0, 60.0);
    }

    /** The centre of the body part. The entity's own position is its lower edge. */
    public Vec3 bodyCentre() {
        return this.position().add(0.0, AeonGeometry.bodyOffset(), 0.0);
    }

    public void updateParts() {
        Vec3 body = this.bodyCentre();
        long time = this.level().getGameTime();
        for (int i = 0; i < this.parts.length; i++) {
            this.parts[i].placeAt(AeonGeometry.partCentre(i, body, this.getYRot(), time));
        }
    }

    public Vec3 mouth() {
        return AeonGeometry.mouth(this.bodyCentre(), this.getYRot(), this.level().getGameTime());
    }

    // --- state ---

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, State.IDLE.ordinal());
        builder.define(SHIELDED, false);
        builder.define(BEAM_END, new Vector3f());
        builder.define(BLINKED, 0);
    }

    public State state() {
        State[] all = State.values();
        return all[Math.floorMod(this.entityData.get(STATE), all.length)];
    }

    private void setState(State state) {
        this.entityData.set(STATE, state.ordinal());
    }

    public boolean isShielded() {
        return this.entityData.get(SHIELDED);
    }

    public Vec3 beamEnd() {
        Vector3f v = this.entityData.get(BEAM_END);
        return new Vec3(v.x, v.y, v.z);
    }

    /** How many times the dragon has blinked: the client plays an effect whenever this changes. */
    public int blinks() {
        return this.entityData.get(BLINKED);
    }

    public @Nullable UUID shadowId() {
        return this.shadowId;
    }

    public void bind(EnderDragon shadow) {
        this.shadowId = shadow.getUUID();
    }

    public @Nullable EnderDragon shadow() {
        return this.shadowId != null && this.level() instanceof ServerLevel server && server.getEntity(this.shadowId) instanceof EnderDragon dragon ? dragon : null;
    }

    public @Nullable Singularity singularity() {
        return this.singularity;
    }

    public int laserCooldown() {
        return this.laserCooldown;
    }

    public void setCooldowns(int laser, int blink, int singularity) {
        this.laserCooldown = laser;
        this.blinkCooldown = blink;
        this.singularityCooldown = singularity;
    }

    // --- the tick ---

    @Override
    public void aiStep() {
        if (!this.level().isClientSide && !this.isNoAi()) {
            this.serverTick();
        }
        this.setDeltaMovement(Vec3.ZERO); // it flies by setting its position
        super.aiStep();
        this.yBodyRot = this.getYRot();
        this.yHeadRot = this.getYRot();
        this.updateParts();
    }

    private void serverTick() {
        ServerLevel level = (ServerLevel) this.level();
        if (!LegendsConfig.get(LegendsConfig.AEON_ENABLED)) {
            this.discard();
            return;
        }
        EnderDragon shadow = this.shadow();
        if (shadow == null) {
            if (++this.shadowMissing > 200) {
                this.discard(); // its shadow is gone: the fight is over
            }
            return;
        }
        this.shadowMissing = 0;
        if (shadow.getPersistentData().hasUUID(dev.ohnelags.iaflegends.aeon.AeonBinding.AEON_KEY)
                && !shadow.getPersistentData().getUUID(dev.ohnelags.iaflegends.aeon.AeonBinding.AEON_KEY).equals(this.getUUID())) {
            this.discard(); // the shadow belongs to another Aeon Dragon: this one is a duplicate
            return;
        }
        boolean dying = shadow.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.DYING || shadow.getHealth() <= 0.0F;
        if (dying) {
            this.setState(State.DYING);
            this.setPos(shadow.position());
            this.setYRot(shadow.getYRot());
            this.velocity = Vec3.ZERO;
            return;
        }
        boolean crystals = shadow.getDragonFight() != null && shadow.getDragonFight().getCrystalsAlive() > 0;
        if (crystals != this.isShielded()) {
            this.entityData.set(SHIELDED, crystals);
        }
        Vec3 centre = this.centre(shadow);
        List<ServerPlayer> players = this.fightPlayers(level, centre);
        ServerPlayer target = this.nearest(players);
        this.cooldownsTick();
        if (this.singularity != null) {
            this.tickSingularity(level, shadow, players);
        } else if (this.state() == State.LASER_CHARGE || this.state() == State.LASER_FIRE) {
            this.tickLaser(level, target);
        } else {
            this.setState(State.IDLE);
            this.decide(level, players, target, centre, crystals);
            this.fly(target, centre);
        }
    }

    private void cooldownsTick() {
        if (this.laserCooldown > 0) {
            this.laserCooldown--;
        }
        if (this.blinkCooldown > 0) {
            this.blinkCooldown--;
        }
        if (this.singularityCooldown > 0) {
            this.singularityCooldown--;
        }
    }

    private Vec3 centre(EnderDragon shadow) {
        BlockPos origin = shadow.getFightOrigin();
        return new Vec3(origin.getX() + 0.5, 64.0, origin.getZ() + 0.5);
    }

    /** Replaces the list of players the dragon fights (tests: fake players are not part of the level's player list). */
    public void overridePlayers(@Nullable java.util.function.Supplier<List<ServerPlayer>> source) {
        this.playerSource = source;
    }

    private List<ServerPlayer> fightPlayers(ServerLevel level, Vec3 centre) {
        List<ServerPlayer> result = new ArrayList<>();
        for (ServerPlayer player : this.playerSource != null ? this.playerSource.get() : level.players()) {
            if (player.isAlive() && !player.isSpectator() && !player.getAbilities().invulnerable
                    && player.position().distanceTo(centre) < 220.0) {
                result.add(player);
            }
        }
        return result;
    }

    private @Nullable ServerPlayer nearest(List<ServerPlayer> players) {
        ServerPlayer best = null;
        double bestDistance = Double.MAX_VALUE;
        for (ServerPlayer player : players) {
            double distance = this.distanceToSqr(player);
            if (distance < bestDistance) {
                best = player;
                bestDistance = distance;
            }
        }
        return best;
    }

    /** Chooses what to do next: jump away from a flier, start a singularity, or fire the laser. */
    private void decide(ServerLevel level, List<ServerPlayer> players, @Nullable ServerPlayer target, Vec3 centre, boolean crystals) {
        if (players.isEmpty()) {
            return;
        }
        if (this.blinkCooldown == 0) {
            for (ServerPlayer player : players) {
                if (AeonBrain.isAerialThreat(player) && this.distanceToSqr(player) < 48.0 * 48.0) {
                    this.blink(AeonBrain.blinkPoint(this.position(), player.position(), centre));
                    return;
                }
            }
        }
        if (this.singularityCooldown == 0) {
            this.startSingularity(centre);
            return;
        }
        if (this.laserCooldown == 0 && target != null && this.distanceToSqr(target) < LASER_RANGE * LASER_RANGE) {
            this.startLaser(target);
        }
    }

    private void fly(@Nullable ServerPlayer target, Vec3 centre) {
        Vec3 goal = target != null ? AeonBrain.hoverPoint(this.position(), target.position(), centre) : new Vec3(centre.x, 120.0, centre.z);
        this.velocity = AeonBrain.steer(this.position(), goal, this.velocity, 1.1);
        this.setPos(this.position().add(this.velocity));
        if (target != null) {
            Vec3 to = target.position().subtract(this.position());
            this.turnTowards(AeonBrain.yawTowards(this.position(), target.position()), 3.0F);
            this.setXRot((float) Math.toDegrees(-Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z))) * 0.3F);
        }
    }

    private void turnTowards(float yaw, float maxStep) {
        float delta = net.minecraft.util.Mth.wrapDegrees(yaw - this.getYRot());
        this.setYRot(this.getYRot() + net.minecraft.util.Mth.clamp(delta, -maxStep, maxStep));
    }

    /** Jumps to {@code goal} in a flash of violet. */
    public void blink(Vec3 goal) {
        this.blinkCooldown = this.shadowCrystals() ? BLINK_COOLDOWN : BLINK_COOLDOWN / 2;
        if (this.level() instanceof ServerLevel level) {
            Vec3 body = this.bodyCentre();
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, body.x, body.y, body.z, 200, 10.0, 4.0, 10.0, 0.4);
            level.playSound(null, body.x, body.y, body.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 8.0F, 0.4F);
            this.setPos(goal);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, goal.x, goal.y + 9, goal.z, 200, 10.0, 4.0, 10.0, 0.4);
        } else {
            this.setPos(goal);
        }
        this.velocity = Vec3.ZERO;
        this.entityData.set(BLINKED, this.blinks() + 1);
    }

    // --- the laser ---

    public void startLaser(LivingEntity target) {
        this.setState(State.LASER_CHARGE);
        this.laserTicks = 0;
        this.aim = target.getEyePosition().subtract(this.mouth()).normalize();
        this.trail.clear();
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 12.0F, 0.4F);
    }

    private void tickLaser(ServerLevel level, @Nullable ServerPlayer target) {
        this.laserTicks++;
        this.velocity = this.velocity.scale(0.8);
        this.setPos(this.position().add(this.velocity));
        Vec3 mouth = this.mouth();
        if (target != null) {
            Vec3 now = target.position().add(0.0, target.getBbHeight() / 2.0, 0.0);
            this.trail.addLast(now);
            Vec3 seen = this.trail.size() > LASER_LAG ? this.trail.removeFirst() : this.trail.peekFirst();
            Vec3 wanted = (this.state() == State.LASER_CHARGE ? now : seen).subtract(mouth).normalize();
            this.aim = this.state() == State.LASER_CHARGE ? wanted : turnVector(this.aim, wanted, LASER_TURN);
            this.turnTowards(AeonBrain.yawTowards(this.position(), target.position()), 4.0F);
        }
        if (this.state() == State.LASER_CHARGE) {
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, mouth.x, mouth.y, mouth.z, 12, 1.5, 1.5, 1.5, 0.3);
            if (this.laserTicks >= LASER_CHARGE_TICKS) {
                this.setState(State.LASER_FIRE);
                this.laserTicks = 0;
            }
            return;
        }
        Vec3 end = this.fireBeam(level, mouth);
        this.entityData.set(BEAM_END, new Vector3f((float) end.x, (float) end.y, (float) end.z));
        if (this.laserTicks >= LASER_FIRE_TICKS || target == null) {
            this.setState(State.IDLE);
            this.laserCooldown = this.shadowCrystals() ? 160 : 90;
        }
    }

    private boolean shadowCrystals() {
        EnderDragon shadow = this.shadow();
        return shadow != null && shadow.getDragonFight() != null && shadow.getDragonFight().getCrystalsAlive() > 0;
    }

    /** Rotates {@code from} towards {@code to} by at most {@code degrees}. */
    public static Vec3 turnVector(Vec3 from, Vec3 to, float degrees) {
        Vec3 a = from.normalize();
        Vec3 b = to.normalize();
        double cos = Math.max(-1.0, Math.min(1.0, a.dot(b)));
        double angle = Math.toDegrees(Math.acos(cos));
        if (angle <= degrees) {
            return b;
        }
        Vec3 perpendicular = b.subtract(a.scale(cos));
        if (perpendicular.lengthSqr() < 1.0E-9) {
            return a;
        }
        perpendicular = perpendicular.normalize();
        double t = Math.toRadians(degrees);
        return a.scale(Math.cos(t)).add(perpendicular.scale(Math.sin(t))).normalize();
    }

    /** Fires one tick of the beam. Returns where it ends. */
    public Vec3 fireBeam(ServerLevel level, Vec3 mouth) {
        Vec3 far = mouth.add(this.aim.scale(LASER_RANGE));
        HitResult hit = level.clip(new ClipContext(mouth, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 end = hit.getType() == HitResult.Type.MISS ? far : hit.getLocation();
        if (this.laserTicks % 5 == 0) {
            DamageSource source = this.damageSources().mobAttack(this); // armour counts
            AABB box = new AABB(mouth, end).inflate(LASER_WIDTH);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && e != this && !(e instanceof EnderDragon)
                    && !(e instanceof Player p && (p.isSpectator() || p.getAbilities().invulnerable)))) {
                if (distanceToSegment(victim.position().add(0.0, victim.getBbHeight() / 2.0, 0.0), mouth, end) <= LASER_WIDTH) {
                    victim.hurt(source, (float) LegendsConfig.get(LegendsConfig.AEON_LASER_DAMAGE));
                }
            }
        }
        if (hit.getType() == HitResult.Type.BLOCK && LegendsConfig.get(LegendsConfig.AEON_GRIEFING) && this.laserTicks % 2 == 0) {
            this.burn(level, end);
        }
        level.sendParticles(ParticleTypes.DRAGON_BREATH, end.x, end.y, end.z, 8, 1.0, 0.5, 1.0, 0.05);
        return end;
    }

    public static double distanceToSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double length = ab.lengthSqr();
        double t = length < 1.0E-9 ? 0.0 : Math.max(0.0, Math.min(1.0, p.subtract(a).dot(ab) / length));
        return p.distanceTo(a.add(ab.scale(t)));
    }

    /** The beam burns everything the vanilla dragon spares except what holds the End together: end stone is the one exception. */
    public static boolean burns(BlockState state) {
        return !state.isAir() && (!state.is(BlockTags.DRAGON_IMMUNE) || state.is(net.minecraft.world.level.block.Blocks.END_STONE));
    }

    /** Burns a crater into the ground where the beam lands. */
    private void burn(ServerLevel level, Vec3 at) {
        BlockPos centre = BlockPos.containing(at);
        int removed = 0;
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-2, -2, -2), centre.offset(2, 2, 2))) {
            if (removed >= 14 || pos.distSqr(centre) > 5) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (burns(state) && state.getDestroySpeed(level, pos) >= 0.0F) {
                level.removeBlock(pos, false);
                removed++;
            }
        }
    }

    // --- the singularity ---

    public void startSingularity(Vec3 centre) {
        this.singularity = new Singularity();
        this.setState(State.SINGULARITY);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 14.0F, 0.3F);
    }

    /** Where the dragon hangs while the singularity runs: high over the portal in the middle of the island. */
    private Vec3 anchor(EnderDragon shadow) {
        BlockPos origin = shadow.getFightOrigin();
        return new Vec3(origin.getX() + 0.5, 120.0, origin.getZ() + 0.5);
    }

    public Vec3 core() {
        return this.bodyCentre().add(0.0, -20.0, 0.0);
    }

    public Vec3 holdPoint() {
        return this.mouth().add(AeonGeometry.forward(this.getYRot()).scale(6.0)).add(0.0, -3.0, 0.0);
    }

    private void tickSingularity(ServerLevel level, EnderDragon shadow, List<ServerPlayer> players) {
        Vec3 goal = this.anchor(shadow);
        boolean arrived = this.position().distanceTo(goal) < 4.0;
        this.velocity = AeonBrain.steer(this.position(), goal, this.velocity, 1.4);
        this.setPos(this.position().add(this.velocity));
        List<Singularity.Target> targets = new ArrayList<>();
        for (ServerPlayer player : players) {
            targets.add(new Singularity.Target(player.getUUID(), player.position().add(0.0, player.getBbHeight() / 2.0, 0.0)));
        }
        Singularity.Output out = this.singularity.tick(arrived, this.core(), this.holdPoint(), targets, this::clear);
        for (var entry : out.pull().entrySet()) {
            ServerPlayer player = byId(players, entry.getKey());
            if (player != null) {
                Vec3 delta = entry.getValue().subtract(player.position().add(0.0, player.getBbHeight() / 2.0, 0.0));
                Vec3 push = delta.length() > 3.0 ? delta.normalize().scale(3.0) : delta;
                player.setDeltaMovement(push.scale(0.5));
                player.hurtMarked = true;
                player.fallDistance = 0.0F;
                player.stopFallFlying();
            }
        }
        Vec3 core = this.core();
        if (this.tickCount % 2 == 0) {
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, core.x, core.y, core.z, 30, 6.0, 6.0, 6.0, 0.6);
        }
        for (java.util.UUID id : out.dropped()) {
            ServerPlayer player = byId(players, id);
            if (player != null) {
                player.fallDistance = 0.0F;
                level.playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 4.0F, 0.5F);
            }
        }
        if (this.singularity.finished()) {
            if (out.callOff()) {
                level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 10.0F, 1.2F);
            }
            this.singularity = null;
            this.setState(State.IDLE);
            int min = LegendsConfig.AEON_SINGULARITY_MIN.get();
            int max = Math.max(min, LegendsConfig.AEON_SINGULARITY_MAX.get());
            this.singularityCooldown = (min + this.random.nextInt(max - min + 1)) * (this.shadowCrystals() ? 10 : 6) / 10;
        }
    }

    private static @Nullable ServerPlayer byId(List<ServerPlayer> players, java.util.UUID id) {
        for (ServerPlayer player : players) {
            if (player.getUUID().equals(id)) {
                return player;
            }
        }
        return null;
    }

    /** True if nothing solid lies between the two points. */
    private boolean clear(Vec3 from, Vec3 to) {
        return this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    // --- damage ---

    /** A hit on one of the parts, or on the body itself: the shadow takes it. */
    public boolean hurtPart(AeonPart part, DamageSource source, float amount) {
        EnderDragon shadow = this.shadow();
        if (this.level().isClientSide || shadow == null) {
            return false;
        }
        var parts = shadow.getSubEntities();
        return shadow.hurt(part.isHead() ? shadow.head : parts[Math.min(2, parts.length - 1)], source, amount);
    }

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount); // /kill and the void
        }
        EnderDragon shadow = this.shadow();
        return shadow != null && !this.level().isClientSide && shadow.hurt(shadow.head, source, amount);
    }

    /** The shadow's wings knock back everything near them, this dragon included: it moves only where it wants to. */
    @Override
    public void push(double x, double y, double z) {
    }

    @Override
    public void push(@NotNull net.minecraft.world.entity.Entity entity) {
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    // --- persistence ---

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.shadowId != null) {
            tag.putUUID("Shadow", this.shadowId);
        }
        tag.putInt("SingularityCooldown", this.singularityCooldown);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.shadowId = tag.hasUUID("Shadow") ? tag.getUUID("Shadow") : null;
        this.singularityCooldown = tag.contains("SingularityCooldown") ? tag.getInt("SingularityCooldown") : 1200;
    }

    // --- animation ---

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 8, this::animate));
    }

    private PlayState animate(AnimationState<AeonDragon> state) {
        return state.setAndContinue(switch (this.state()) {
            case LASER_CHARGE -> CHARGE;
            case LASER_FIRE -> FIRE;
            case SINGULARITY -> SINGULARITY;
            default -> HOVER;
        });
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
