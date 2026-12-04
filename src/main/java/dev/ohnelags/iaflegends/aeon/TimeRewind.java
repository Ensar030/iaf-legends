package dev.ohnelags.iaflegends.aeon;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The rewind of the End of Eternity. Held in the offhand, it stops a deadly blow: the holder turns into an
 * invulnerable ghost that glides through everything back to where they stood five seconds ago, and is whole again
 * there. It takes a lot of experience; without it, the blow kills as usual.
 */
@EventBusSubscriber(modid = IafLegends.MOD_ID)
public final class TimeRewind {
    public static final int HISTORY_TICKS = 100;
    public static final int COOLDOWN = 1200;

    /** Where a player was, and how they were. */
    public record Snapshot(ResourceKey<Level> dimension, Vec3 pos, float yaw, float pitch, float health, int food) {
    }

    private record Flight(Snapshot target, Vec3 start, int total, int age) {
    }

    private static final Map<UUID, ArrayDeque<Snapshot>> HISTORY = new HashMap<>();
    private static final Map<UUID, Flight> FLIGHTS = new HashMap<>();
    /** Players who carried the artifact at their last check. */
    private static final java.util.Set<UUID> CARRIERS = new java.util.HashSet<>();

    private TimeRewind() {
    }

    public static boolean isGhost(ServerPlayer player) {
        return FLIGHTS.containsKey(player.getUUID());
    }

    public static Snapshot snapshot(ServerPlayer player) {
        return new Snapshot(player.level().dimension(), player.position(), player.getYRot(), player.getXRot(), player.getHealth(),
                player.getFoodData().getFoodLevel());
    }

    /** Remembers where the player is now. Called every tick for players who carry the artifact. */
    public static void record(ServerPlayer player) {
        ArrayDeque<Snapshot> history = HISTORY.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
        history.addLast(snapshot(player));
        while (history.size() > HISTORY_TICKS) {
            history.removeFirst();
        }
    }

    /** The oldest remembered moment in the player's current dimension, or null. */
    public static Snapshot oldest(ServerPlayer player) {
        ArrayDeque<Snapshot> history = HISTORY.get(player.getUUID());
        if (history == null) {
            return null;
        }
        for (Snapshot snapshot : history) {
            if (snapshot.dimension().equals(player.level().dimension())) {
                return snapshot;
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (FLIGHTS.containsKey(player.getUUID())) {
            fly(player);
            return;
        }
        // looking through the whole inventory every tick is dear: the answer is renewed once a second
        if (player.tickCount % 20 == 0) {
            if (player.getInventory().hasAnyMatching(stack -> stack.is(LegendsItems.END_OF_ETERNITY.get()))) {
                CARRIERS.add(player.getUUID());
            } else {
                CARRIERS.remove(player.getUUID());
                HISTORY.remove(player.getUUID());
                CARRIERS.remove(player.getUUID());
            }
        }
        if (CARRIERS.contains(player.getUUID())) {
            record(player);
        }
    }

    /** A blow that would kill the holder: the rewind steps in. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDamage(LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof ServerPlayer player && !event.getSource().is(DamageTypes.GENERIC_KILL)
                && tryRescue(player, event.getNewDamage())) {
            event.setNewDamage(0.0F);
        }
    }

    /**
     * Starts the rewind if {@code damage} would kill the player and everything is in place: the artifact in the
     * offhand, enough levels, a remembered moment, and no cooldown. Returns true if the blow is to be cancelled.
     */
    public static boolean tryRescue(ServerPlayer player, float damage) {
        if (isGhost(player) || player.getHealth() + player.getAbsorptionAmount() - damage > 0.0F
                || !player.getItemInHand(InteractionHand.OFF_HAND).is(LegendsItems.END_OF_ETERNITY.get())
                || player.getCooldowns().isOnCooldown(LegendsItems.END_OF_ETERNITY.get())) {
            return false;
        }
        Snapshot target = oldest(player);
        int cost = LegendsConfig.AEON_REWIND_COST.get();
        boolean free = player.getAbilities().instabuild;
        if (target == null || (!free && player.experienceLevel < cost)) {
            return false;
        }
        if (!ModeGuard.enter(player)) {
            return false;
        }
        if (!free) {
            player.giveExperienceLevels(-cost);
        }
        player.getCooldowns().addCooldown(LegendsItems.END_OF_ETERNITY.get(), COOLDOWN);
        Vec3 start = player.position();
        int total = Mth.clamp((int) (start.distanceTo(target.pos()) / 1.2), 20, 80);
        FLIGHTS.put(player.getUUID(), new Flight(target, start, total, 0));
        player.setHealth(Math.max(1.0F, player.getHealth()));
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 2.0F, 0.5F);
        player.displayClientMessage(Component.translatable("message.iaf_legends.eternity.rewind"), true);
        return true;
    }

    public static void clearAll() {
        HISTORY.clear();
        CARRIERS.clear();
        FLIGHTS.clear();
    }

    private static void fly(ServerPlayer player) {
        Flight flight = FLIGHTS.get(player.getUUID());
        if (!player.level().dimension().equals(flight.target().dimension())) {
            land(player, flight.target()); // the spectator menu took them elsewhere: the flight ends where it was headed
            return;
        }
        int age = flight.age() + 1;
        double t = age / (double) flight.total();
        double eased = t * t * (3.0 - 2.0 * t);
        Vec3 pos = flight.start().lerp(flight.target().pos(), Math.min(1.0, eased));
        ServerLevel level = player.serverLevel();
        player.teleportTo(pos.x, pos.y, pos.z);
        if (player.position().distanceToSqr(pos) > 0.01) {
            player.setPos(pos); // players without a real connection
        }
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0F;
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.x, pos.y + 1.0, pos.z, 12, 0.3, 0.6, 0.3, 0.05);
        level.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y + 1.0, pos.z, 3, 0.2, 0.4, 0.2, 0.01);
        if (age >= flight.total()) {
            land(player, flight.target());
        } else {
            FLIGHTS.put(player.getUUID(), new Flight(flight.target(), flight.start(), flight.total(), age));
        }
    }

    private static void land(ServerPlayer player, Snapshot target) {
        FLIGHTS.remove(player.getUUID());
        ModeGuard.leave(player);
        ServerLevel home = player.getServer().getLevel(target.dimension());
        player.teleportTo(home != null ? home : player.serverLevel(), target.pos().x, target.pos().y, target.pos().z, target.yaw(), target.pitch());
        if (player.position().distanceToSqr(target.pos()) > 0.01) {
            player.setPos(target.pos());
        }
        player.setHealth(Math.max(target.health(), Math.min(6.0F, player.getMaxHealth())));
        player.getFoodData().setFoodLevel(Math.max(target.food(), player.getFoodData().getFoodLevel()));
        player.fallDistance = 0.0F;
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 4, false, true));
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 2.0F, 1.2F);
        HISTORY.remove(player.getUUID());
        CARRIERS.remove(player.getUUID());
    }

    /** Stops a flight without a landing (the player left, died, or changed dimension). */
    public static void abort(ServerPlayer player) {
        if (FLIGHTS.remove(player.getUUID()) != null) {
            ModeGuard.leave(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            abort(player);
            HISTORY.remove(player.getUUID());
            CARRIERS.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            abort(player);
        }
    }
}
