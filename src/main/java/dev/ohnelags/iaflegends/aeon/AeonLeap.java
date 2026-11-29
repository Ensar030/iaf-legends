package dev.ohnelags.iaflegends.aeon;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.aeon.entity.AeonTamed;
import dev.ohnelags.iaflegends.config.LegendsConfig;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The dimension leap of the tamed Aeon Dragon. Whoever rides a full-grown one presses the leap key: the rider becomes a
 * free camera that flies fast through everything (spectator mode, so the world loads around it) while the dragon waits
 * in the air. Pressing the key again dissolves the dragon in violet particles; it reappears, rider and all, where the
 * camera is. The leap has a long cooldown.
 */
@EventBusSubscriber(modid = IafLegends.MOD_ID)
public final class AeonLeap {
    /** Persistent data of the dragon: the game time at which it may leap again, and whether a leap holds it frozen. */
    public static final String READY_KEY = "iaf_legends_leap_ready";
    public static final String FROZEN_KEY = "iaf_legends_leap_frozen";
    private static final float CAMERA_SPEED = 0.35F;

    private record Session(UUID dragon, Vec3 dragonPos, Vec3 playerPos, long started, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension) {
    }

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private AeonLeap() {
    }

    public static void clearAll() {
        SESSIONS.clear();
    }

    public static boolean hasSession(ServerPlayer player) {
        return SESSIONS.containsKey(player.getUUID());
    }

    /** True while a leap session holds this dragon frozen (so that a stale freeze can be told from a live one). */
    public static boolean holds(AeonTamed dragon) {
        return SESSIONS.values().stream().anyMatch(s -> s.dragon().equals(dragon.getUUID()));
    }

    public static long readyAt(AeonTamed dragon) {
        return dragon.getPersistentData().getLong(READY_KEY);
    }

    /** The key was pressed: start the leap, or end it where the camera is. */
    public static void toggle(ServerPlayer player) {
        if (hasSession(player)) {
            finish(player);
        } else {
            start(player);
        }
    }

    /** Starts the free camera of the dragon the player rides. Returns false if the player may not leap now. */
    public static boolean start(ServerPlayer player) {
        return player.getVehicle() instanceof AeonTamed dragon && start(player, dragon);
    }

    /** Starts the free camera for {@code player} on {@code dragon} (the rider is taken off it). */
    public static boolean start(ServerPlayer player, AeonTamed dragon) {
        if (!player.getUUID().equals(dragon.getOwnerUUID()) || dragon.getDragonStage() < 6) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        if (now < readyAt(dragon)) {
            player.displayClientMessage(Component.translatable("message.iaf_legends.leap.cooldown", (readyAt(dragon) - now) / 20), true);
            return false;
        }
        player.stopRiding();
        if (!ModeGuard.enter(player)) {
            player.startRiding(dragon, true);
            return false;
        }
        SESSIONS.put(player.getUUID(), new Session(dragon.getUUID(), dragon.position(), player.position(), now, level.dimension()));
        dragon.setNoAi(true);
        dragon.setNoGravity(true);
        dragon.getPersistentData().putBoolean(FROZEN_KEY, true);
        player.getAbilities().flying = true;
        ModeGuard.setCameraSpeed(player, CAMERA_SPEED);
        level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.5F, 0.6F);
        player.displayClientMessage(Component.translatable("message.iaf_legends.leap.camera"), true);
        return true;
    }

    /** Ends the camera and jumps the dragon to it. If there is no room there, the dragon stays and the rider returns. */
    public static boolean finish(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        AeonTamed dragon = dragon(level, session);
        Vec3 target = player.position();
        Vec3 spot = dragon == null ? null : findRoom(level, dragon, target);
        if (dragon == null || spot == null) {
            player.displayClientMessage(Component.translatable("message.iaf_legends.leap.no_room"), true);
            restore(player, session, dragon, false);
            return false;
        }
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, dragon.getX(), dragon.getY() + dragon.getBbHeight() / 2.0, dragon.getZ(), 300,
                dragon.getBbWidth(), dragon.getBbHeight() / 2.0, dragon.getBbWidth(), 0.6);
        level.playSound(null, dragon.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 8.0F, 0.4F);
        SESSIONS.remove(player.getUUID());
        unfreeze(dragon);
        ModeGuard.leave(player);
        dragon.teleportTo(spot.x, spot.y, spot.z);
        move(player, new Vec3(spot.x, spot.y + dragon.getBbHeight(), spot.z));
        player.startRiding(dragon, true);
        dragon.getPersistentData().putLong(READY_KEY, level.getGameTime() + LegendsConfig.AEON_LEAP_COOLDOWN.get());
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, spot.x, spot.y + dragon.getBbHeight() / 2.0, spot.z, 300,
                dragon.getBbWidth(), dragon.getBbHeight() / 2.0, dragon.getBbWidth(), 0.6);
        level.playSound(null, dragon.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.NEUTRAL, 6.0F, 1.2F);
        return true;
    }

    /** Ends the camera without a jump: the rider is back in the saddle, the dragon where it was. Half the cooldown. */
    public static void cancel(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session != null) {
            restore(player, session, dragon(player.serverLevel(), session), true);
        }
    }

    private static void restore(ServerPlayer player, Session session, @Nullable AeonTamed dragon, boolean penalty) {
        SESSIONS.remove(player.getUUID());
        ModeGuard.leave(player);
        ServerLevel home = player.getServer().getLevel(session.dimension());
        if (home != null && player.serverLevel() != home) {
            player.teleportTo(home, session.playerPos().x, session.playerPos().y, session.playerPos().z, player.getYRot(), player.getXRot());
        }
        if (dragon != null) {
            unfreeze(dragon);
            move(player, new Vec3(session.dragonPos().x, session.dragonPos().y + dragon.getBbHeight(), session.dragonPos().z));
            player.startRiding(dragon, true);
            if (penalty) {
                dragon.getPersistentData().putLong(READY_KEY, player.serverLevel().getGameTime() + LegendsConfig.AEON_LEAP_COOLDOWN.get() / 2);
            }
        } else {
            move(player, session.playerPos());
        }
    }

    /** Moves the player; sets the position directly as well, for players without a real connection. */
    private static void move(ServerPlayer player, Vec3 pos) {
        player.teleportTo(pos.x, pos.y, pos.z);
        if (player.position().distanceToSqr(pos) > 0.01) {
            player.setPos(pos);
        }
    }

    private static void unfreeze(AeonTamed dragon) {
        dragon.setNoAi(false);
        dragon.getPersistentData().remove(FROZEN_KEY);
    }

    private static @Nullable AeonTamed dragon(ServerLevel level, Session session) {
        ServerLevel home = level.getServer().getLevel(session.dimension());
        return home != null && home.getEntity(session.dragon()) instanceof AeonTamed d && d.isAlive() ? d : null;
    }

    /** A spot at or above {@code target} where the dragon's body fits: up to 64 blocks higher. */
    public static @Nullable Vec3 findRoom(ServerLevel level, Entity dragon, Vec3 target) {
        for (int up = 0; up <= 64; up += 2) {
            Vec3 spot = target.add(0.0, up, 0.0);
            if (spot.y + dragon.getBbHeight() < level.getMaxBuildHeight()
                    && level.noCollision(dragon, dragon.getBoundingBox().move(spot.subtract(dragon.position())))) {
                return spot;
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Session session = SESSIONS.get(player.getUUID());
        if (session == null) {
            return;
        }
        AeonTamed dragon = dragon(player.serverLevel(), session);
        // the spectator menu can jump to a player in another dimension: that ends the leap, back where it began
        if (dragon == null || player.serverLevel().dimension() != session.dimension()
                || player.serverLevel().getGameTime() - session.started() > LegendsConfig.AEON_LEAP_MAX_TICKS.get()) {
            cancel(player);
        } else {
            dragon.setDeltaMovement(Vec3.ZERO);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Session session = SESSIONS.remove(player.getUUID());
            if (session != null && dragon(player.serverLevel(), session) instanceof AeonTamed dragon) {
                unfreeze(dragon);
            }
        }
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && SESSIONS.containsKey(player.getUUID())) {
            cancel(player);
        }
    }
}
