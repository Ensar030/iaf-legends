package dev.ohnelags.iaflegends.aeon;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.registry.LegendsSounds;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * The one thing the Aeon Dragon does differently from the vanilla Ender Dragon: where the vanilla dragon spits fire
 * (the fireball of the strafing run, the breath cloud while it sits on the portal), it fires a violet laser from its
 * mouth. The flight, the phases, the crystals and the death stay vanilla; the fireball or the cloud is simply swapped
 * for the beam at the moment the vanilla phase would have spawned it.
 */
@EventBusSubscriber(modid = IafLegends.MOD_ID)
public final class AeonLaser {
    public static final int CHARGE_TICKS = 30;
    public static final int FIRE_TICKS = 40;
    public static final double WIDTH = 2.0;
    public static final double RANGE = 130.0;
    public static final float TURN = 1.4F;
    /** The beam aims at where the target was this many ticks ago: whoever keeps moving is not hit. */
    public static final int LAG = 14;

    /** What the beam is doing; the numbers go over the wire. */
    public static final int OFF = 0;
    public static final int CHARGE = 1;
    public static final int FIRE = 2;

    private static final class Beam {
        int state = CHARGE;
        int ticks;
        Vec3 aim;
        final ArrayDeque<Vec3> trail = new ArrayDeque<>();
        Vec3 end = Vec3.ZERO;

        Beam(Vec3 aim) {
            this.aim = aim;
        }
    }

    /** Server thread only. */
    private static final Map<UUID, Beam> BEAMS = new HashMap<>();
    private static @Nullable Supplier<List<ServerPlayer>> playerSource;

    private AeonLaser() {
    }

    /** Replaces the list of players the dragon aims at (tests: fake players are not part of the level's player list). */
    public static void overridePlayers(@Nullable Supplier<List<ServerPlayer>> source) {
        playerSource = source;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        BEAMS.clear();
        playerSource = null;
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof EnderDragon dragon && !event.getLevel().isClientSide()) {
            BEAMS.remove(dragon.getUUID());
        }
    }

    // --- replacing the vanilla fire ---

    /** The fireball of the strafing run and the breath cloud of the perched dragon become the laser. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !LegendsConfig.get(LegendsConfig.AEON_ENABLED)) {
            return;
        }
        Entity entity = event.getEntity();
        EnderDragon dragon = null;
        Vec3 aim = Vec3.ZERO;
        if (entity instanceof DragonFireball ball && ball.getOwner() instanceof EnderDragon owner) {
            dragon = owner;
            aim = ball.getDeltaMovement();
        } else if (entity instanceof AreaEffectCloud cloud && cloud.getOwner() instanceof EnderDragon owner
                && owner.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.SITTING_FLAMING) {
            dragon = owner;
        }
        if (dragon == null || !AeonBinding.isBound(dragon)) {
            return;
        }
        event.setCanceled(true);
        if (!isActive(dragon)) {
            start(dragon, aim);
        }
    }

    public static boolean isActive(EnderDragon dragon) {
        return BEAMS.containsKey(dragon.getUUID());
    }

    /** What the dragon's beam is doing now: OFF, CHARGE or FIRE. */
    public static int state(EnderDragon dragon) {
        Beam beam = BEAMS.get(dragon.getUUID());
        return beam == null ? OFF : beam.state;
    }

    /** Starts charging. {@code aim} is the direction the vanilla fire would have flown; zero means "at the nearest player". */
    public static void start(EnderDragon dragon, Vec3 aim) {
        if (!(dragon.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 mouth = mouth(dragon);
        Vec3 direction = aim.lengthSqr() > 1.0E-6 ? aim.normalize() : towardsNearest(level, dragon, mouth);
        BEAMS.put(dragon.getUUID(), new Beam(direction));
        level.playSound(null, mouth.x, mouth.y, mouth.z, LegendsSounds.AEON_ROAR.get(), SoundSource.HOSTILE, 12.0F, 1.0F);
    }

    private static Vec3 towardsNearest(ServerLevel level, EnderDragon dragon, Vec3 mouth) {
        ServerPlayer target = nearest(level, dragon);
        return target == null ? heading(dragon) : target.getEyePosition().subtract(mouth).normalize();
    }

    // --- geometry ---

    /** Where the vanilla dragon faces: its head hangs on this side of the body (the opposite of every other entity's forward). */
    public static Vec3 heading(EnderDragon dragon) {
        double yaw = Math.toRadians(dragon.getYRot());
        return new Vec3(Math.sin(yaw), 0.0, -Math.cos(yaw));
    }

    /** Blocks per pixel of the lightning dragon model at the size the Aeon Dragon is drawn in: render size 30, as an Ice and Fire dragon of the last growth stage (the Aeon Dragon was drawn at 12, the end of stage 3, before; it is two stages bigger now). */
    public static final double MODEL_SCALE = 24.0 / 48.0;
    /** From the centre of the vanilla head hitbox (6.5 blocks in front of the body) to the tip of the drawn head (31 model pixels in front of the body). */
    public static final double MOUTH_REACH = 31.0 * MODEL_SCALE - 6.5;

    /** Where the beam leaves: at the mouth of the drawn head, which hangs further out than the vanilla head hitbox. */
    public static Vec3 mouth(EnderDragon dragon) {
        return dragon.head.getBoundingBox().getCenter().add(heading(dragon).scale(MOUTH_REACH));
    }

    // --- the tick ---

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof EnderDragon dragon && dragon.level() instanceof ServerLevel level && !level.isClientSide) {
            tick(level, dragon);
        }
    }

    /** One tick of the beam of this dragon. Public so that tests can drive it by hand. */
    public static void tick(ServerLevel level, EnderDragon dragon) {
        Beam beam = BEAMS.get(dragon.getUUID());
        if (beam == null) {
            return;
        }
        boolean dying = dragon.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.DYING || dragon.getHealth() <= 0.0F;
        if (dying || !dragon.isAlive() || !LegendsConfig.get(LegendsConfig.AEON_ENABLED)) {
            stop(dragon);
            return;
        }
        beam.ticks++;
        hover(dragon, beam.aim);
        Vec3 mouth = mouth(dragon);
        ServerPlayer target = nearest(level, dragon);
        if (target != null) {
            Vec3 now = target.position().add(0.0, target.getBbHeight() / 2.0, 0.0);
            beam.trail.addLast(now);
            Vec3 seen = beam.trail.size() > LAG ? beam.trail.removeFirst() : beam.trail.peekFirst();
            Vec3 wanted = (beam.state == CHARGE ? now : seen).subtract(mouth).normalize();
            beam.aim = beam.state == CHARGE ? wanted : turnVector(beam.aim, wanted, TURN);
        }
        if (beam.state == CHARGE) {
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, mouth.x, mouth.y, mouth.z, 12, 1.5, 1.5, 1.5, 0.3);
            send(dragon, CHARGE, mouth, mouth.add(beam.aim));
            if (beam.ticks >= CHARGE_TICKS) {
                beam.state = FIRE;
                beam.ticks = 0;
            }
            return;
        }
        beam.end = fire(level, dragon, beam, mouth);
        send(dragon, FIRE, mouth, beam.end);
        if (beam.ticks >= FIRE_TICKS || target == null) {
            stop(dragon);
        }
    }

    /** While it charges and fires the dragon hangs in the air, turned towards its aim, instead of flying on. */
    private static void hover(EnderDragon dragon, Vec3 aim) {
        if (dragon.getPhaseManager().getCurrentPhase().isSitting()) {
            return;
        }
        dragon.setDeltaMovement(dragon.getDeltaMovement().scale(0.05));
        if (aim.horizontalDistanceSqr() > 1.0E-4) {
            float wanted = (float) Math.toDegrees(Math.atan2(aim.x, -aim.z));
            float turn = Mth.clamp(Mth.wrapDegrees(wanted - dragon.getYRot()), -HOVER_TURN, HOVER_TURN);
            dragon.setYRot(dragon.getYRot() + turn);
        }
    }

    private static final float HOVER_TURN = 4.0F;

    private static void stop(EnderDragon dragon) {
        if (BEAMS.remove(dragon.getUUID()) != null && !dragon.level().isClientSide) {
            send(dragon, OFF, Vec3.ZERO, Vec3.ZERO);
        }
    }

    private static void send(EnderDragon dragon, int state, Vec3 from, Vec3 to) {
        PacketDistributor.sendToPlayersTrackingEntity(dragon, new AeonNetwork.BeamState(dragon.getId(), state, from, to));
    }

    private static List<ServerPlayer> fightPlayers(ServerLevel level, EnderDragon dragon) {
        List<ServerPlayer> result = new ArrayList<>();
        for (ServerPlayer player : playerSource != null ? playerSource.get() : level.players()) {
            if (player.isAlive() && !player.isSpectator() && player.distanceToSqr(dragon) < RANGE * RANGE * 2.0) {
                result.add(player);
            }
        }
        return result;
    }

    public static @Nullable ServerPlayer nearest(ServerLevel level, EnderDragon dragon) {
        ServerPlayer best = null;
        double bestDistance = Double.MAX_VALUE;
        for (ServerPlayer player : fightPlayers(level, dragon)) {
            double distance = dragon.distanceToSqr(player);
            if (distance < bestDistance) {
                best = player;
                bestDistance = distance;
            }
        }
        return best;
    }

    /** Fires one tick of the beam. Returns where it ends. */
    private static Vec3 fire(ServerLevel level, EnderDragon dragon, Beam beam, Vec3 mouth) {
        Vec3 far = mouth.add(beam.aim.scale(RANGE));
        HitResult hit = level.clip(new ClipContext(mouth, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dragon));
        Vec3 end = hit.getType() == HitResult.Type.MISS ? far : hit.getLocation();
        if (beam.ticks % 5 == 0) {
            DamageSource source = level.damageSources().mobAttack(dragon); // armour counts
            AABB box = new AABB(mouth, end).inflate(WIDTH);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && e != dragon && !(e instanceof EnderDragon)
                    && !(e instanceof Player p && (p.isSpectator() || p.getAbilities().invulnerable)))) {
                if (distanceToSegment(victim.position().add(0.0, victim.getBbHeight() / 2.0, 0.0), mouth, end) <= WIDTH) {
                    victim.hurt(source, (float) LegendsConfig.get(LegendsConfig.AEON_LASER_DAMAGE));
                }
            }
        }
        if (hit.getType() == HitResult.Type.BLOCK && LegendsConfig.get(LegendsConfig.AEON_GRIEFING) && beam.ticks % 2 == 0) {
            burn(level, end);
        }
        level.sendParticles(ParticleTypes.DRAGON_BREATH, end.x, end.y, end.z, 8, 1.0, 0.5, 1.0, 0.05);
        return end;
    }

    // --- pure helpers ---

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

    public static double distanceToSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double length = ab.lengthSqr();
        double t = length < 1.0E-9 ? 0.0 : Math.max(0.0, Math.min(1.0, p.subtract(a).dot(ab) / length));
        return p.distanceTo(a.add(ab.scale(t)));
    }

    /** The beam burns everything the vanilla dragon spares except what holds the End together: end stone is the one exception. */
    public static boolean burns(BlockState state) {
        return !state.isAir() && (!state.is(BlockTags.DRAGON_IMMUNE) || state.is(Blocks.END_STONE));
    }

    /** Burns a crater into the ground where the beam lands. */
    private static void burn(ServerLevel level, Vec3 at) {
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
}
