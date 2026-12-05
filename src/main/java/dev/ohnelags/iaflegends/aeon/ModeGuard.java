package dev.ohnelags.iaflegends.aeon;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.registry.LegendsAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Puts a player into spectator mode for a while (the ghost flight of the End of Eternity, the free camera of the
 * dimension leap) and reliably puts them back: the previous mode is saved with the player, so it is restored on
 * logout, login after a crash, respawn and when the session ends.
 */
@EventBusSubscriber(modid = IafLegends.MOD_ID)
public final class ModeGuard {
    private static final int NONE = -1;
    private static final Set<UUID> ACTIVE = new HashSet<>();

    private ModeGuard() {
    }

    public static void clearAll() {
        ACTIVE.clear();
    }

    /** Lets the spectator fly this fast until {@link #leave} (the old speed comes back with the old mode). */
    public static void setCameraSpeed(ServerPlayer player, float speed) {
        if (player.getData(LegendsAttachments.SAVED_FLY_SPEED) < 0.0F) {
            player.setData(LegendsAttachments.SAVED_FLY_SPEED, player.getAbilities().getFlyingSpeed());
        }
        player.getAbilities().setFlyingSpeed(speed);
        player.onUpdateAbilities();
    }

    public static boolean isActive(ServerPlayer player) {
        return ACTIVE.contains(player.getUUID());
    }

    /** Spectator mode for this player. The mode they had is remembered. Returns false if a session already runs. */
    public static boolean enter(ServerPlayer player) {
        if (!ACTIVE.add(player.getUUID())) {
            return false;
        }
        GameType before = player.gameMode.getGameModeForPlayer();
        player.setData(LegendsAttachments.SAVED_MODE, before == GameType.SPECTATOR ? GameType.SURVIVAL.getId() : before.getId());
        player.setGameMode(GameType.SPECTATOR);
        return true;
    }

    /** Back to the saved mode. Safe to call when nothing is saved. */
    public static void leave(ServerPlayer player) {
        ACTIVE.remove(player.getUUID());
        int saved = player.getData(LegendsAttachments.SAVED_MODE);
        if (saved != NONE) {
            player.setData(LegendsAttachments.SAVED_MODE, NONE);
            player.setGameMode(GameType.byId(saved));
            player.fallDistance = 0.0F;
        }
        float speed = player.getData(LegendsAttachments.SAVED_FLY_SPEED);
        if (speed >= 0.0F) {
            player.setData(LegendsAttachments.SAVED_FLY_SPEED, -1.0F);
            player.getAbilities().setFlyingSpeed(speed);
            player.onUpdateAbilities();
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !isActive(player)) {
            leave(player); // a crash or a kill left them in spectator mode
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            leave(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            leave(player);
        }
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        // a session never survives a trip through a portal
        if (event.getEntity() instanceof ServerPlayer player && isActive(player)) {
            leave(player);
        }
    }
}
