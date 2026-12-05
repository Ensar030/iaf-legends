package dev.ohnelags.iaflegends.aeon;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.config.LegendsConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.levelgen.feature.EndPodiumFeature;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Makes the Ender Dragon of the fight the Aeon Dragon. Nothing about how it flies or fights changes: it is the vanilla
 * dragon with its phases, crystals, boss bar and death. What this adds is a name that tells the client to draw it as
 * the Aeon Dragon (the lightning dragon model, see AeonDragonRenderer), the configured health and the loot.
 * The only attack that differs is the fire: see {@link AeonLaser}.
 */
@EventBusSubscriber(modid = IafLegends.MOD_ID)
public final class AeonBinding {
    /** Translation key of the name the dragon carries; the client recognises the Aeon Dragon by it (the name is synced, the config is not). */
    public static final String NAME_KEY = "entity.iaf_legends.aeon_dragon";
    /** Key in the persistent data of the dragon that was made the Aeon Dragon. */
    private static final String INIT_KEY = "iaf_legends_aeon_init";
    /** Older versions kept the Aeon Dragon as a separate entity and made the vanilla dragon an invisible "shadow": the UUID of that entity. */
    private static final String LEGACY_KEY = "iaf_legends_aeon";
    private static final String LOOT_KEY = "iaf_legends_aeon_loot";

    private AeonBinding() {
    }

    /** Forget what waits for a tick: the server stops, or another world loads. */
    @SubscribeEvent
    public static void onServerStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        PENDING.clear();
        TimeRewind.clearAll();
        AeonLeap.clearAll();
        ModeGuard.clearAll();
    }

    /** True for the dragon of a fight that has been made the Aeon Dragon (server side). */
    public static boolean isBound(EnderDragon dragon) {
        return dragon.getPersistentData().getBoolean(INIT_KEY);
    }

    /** True for a dragon that carries the Aeon name: works on the client too. */
    public static boolean looksAeon(EnderDragon dragon) {
        Component name = dragon.getCustomName();
        return name != null && name.getContents() instanceof TranslatableContents translatable && NAME_KEY.equals(translatable.getKey());
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof EnderDragon dragon && dragon.level() instanceof ServerLevel level && !level.isClientSide) {
            tick(level, dragon);
        }
    }

    /** One tick of the binding. Public so that tests can drive it by hand. */
    public static void tick(ServerLevel level, EnderDragon dragon) {
        if (dragon.getDragonFight() == null) {
            return;
        }
        if (!LegendsConfig.get(LegendsConfig.AEON_ENABLED)) {
            release(dragon);
            return;
        }
        prepare(dragon);
        hunt(dragon);
    }

    /** The vanilla dragon circles for a long time before it attacks; the Aeon Dragon flies an attack run at the nearest player at a fixed rhythm. */
    private static void hunt(EnderDragon dragon) {
        int every = LegendsConfig.AEON_STRAFE_INTERVAL.get();
        if (every <= 0 || dragon.tickCount % every != 0 || !isBound(dragon)
                || dragon.getPhaseManager().getCurrentPhase().getPhase() != net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOLDING_PATTERN) {
            return;
        }
        net.minecraft.server.level.ServerPlayer target = dragon.level() instanceof ServerLevel level ? AeonLaser.nearest(level, dragon) : null;
        if (target != null && !target.isCreative()) {
            // the target must be set after the phase begins, which clears it
            dragon.getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.STRAFE_PLAYER);
            dragon.getPhaseManager().getPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.STRAFE_PLAYER).setTarget(target);
        }
    }

    /** The Aeon content was switched off: the dragon is the vanilla dragon again. */
    private static void release(EnderDragon dragon) {
        CompoundTag data = dragon.getPersistentData();
        if (data.getBoolean(INIT_KEY)) {
            data.remove(INIT_KEY);
            data.remove(LEGACY_KEY);
            dragon.setInvisible(false);
            dragon.setSilent(false);
            dragon.setCustomName(null);
            dragon.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
            dragon.setHealth(Math.min(dragon.getHealth(), 200.0F));
        }
    }

    /** Makes the vanilla dragon the Aeon Dragon. Safe to repeat. */
    private static void prepare(EnderDragon dragon) {
        CompoundTag data = dragon.getPersistentData();
        if (data.hasUUID(LEGACY_KEY)) {
            // a world from before the Aeon Dragon became the vanilla dragon itself: show and sound again
            data.remove(LEGACY_KEY);
            dragon.setInvisible(false);
            dragon.setSilent(false);
        }
        if (!data.getBoolean(INIT_KEY)) {
            data.putBoolean(INIT_KEY, true);
            dragon.setCustomName(Component.translatable(NAME_KEY));
            dragon.getAttribute(Attributes.MAX_HEALTH).setBaseValue(LegendsConfig.get(LegendsConfig.AEON_HEALTH));
            dragon.setHealth(dragon.getMaxHealth());
        }
    }

    /** The dragon fell: the loot lies on the portal. */
    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof EnderDragon shadow && shadow.level() instanceof ServerLevel level && !level.isClientSide
                && isBound(shadow) && shadow.getRemovalReason() == Entity.RemovalReason.KILLED && !shadow.getPersistentData().getBoolean(LOOT_KEY)) {
            shadow.getPersistentData().putBoolean(LOOT_KEY, true); // once per dragon, however often the event comes
            // the portal may only be built right after the dragon is removed (the kill command): look at the fountain a moment later
            PENDING.add(new Pending(level, shadow.getFightOrigin(), 0));
        }
    }

    private record Pending(ServerLevel level, BlockPos origin, int age) {
    }

    private static final java.util.List<Pending> PENDING = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** The loot is placed two ticks after the kill, when the portal and the vanilla egg are surely there. */
    @SubscribeEvent
    public static void onLevelTick(net.neoforged.neoforge.event.tick.LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            for (Pending pending : PENDING) {
                if (pending.level() == level) {
                    PENDING.remove(pending);
                    if (pending.age() >= 1) {
                        AeonLoot.onKilled(level, podium(level, pending.origin()));
                    } else {
                        PENDING.add(new Pending(level, pending.origin(), pending.age() + 1));
                    }
                }
            }
        }
    }

    /** Places any waiting loot of this level now (tests, and a server that is shutting down). */
    public static void flushPending(ServerLevel level) {
        for (Pending pending : PENDING) {
            if (pending.level() == level) {
                PENDING.remove(pending);
                AeonLoot.onKilled(level, podium(level, pending.origin()));
            }
        }
    }

    /** The top of the exit portal's fountain, where vanilla puts the dragon egg. */
    public static BlockPos podium(ServerLevel level, EnderDragon shadow) {
        return podium(level, shadow.getFightOrigin());
    }

    public static BlockPos podium(ServerLevel level, BlockPos fightOrigin) {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, EndPodiumFeature.getLocation(fightOrigin));
    }
}
