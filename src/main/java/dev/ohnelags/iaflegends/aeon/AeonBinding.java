package dev.ohnelags.iaflegends.aeon;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.aeon.entity.AeonDragon;
import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.levelgen.feature.EndPodiumFeature;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Ties the Aeon Dragon to the vanilla Ender Dragon of the fight (the "shadow").
 * <p>
 * The shadow keeps everything the fight needs: boss bar, health, crystals, death animation, portal and XP. Here it is
 * made invisible and silent, held in the hovering phase and moved to wherever the Aeon Dragon is. The Aeon Dragon
 * brings the body and the attacks and passes every hit on to the shadow.
 */
@EventBusSubscriber(modid = IafLegends.MOD_ID)
public final class AeonBinding {
    /** Key in the persistent data of the shadow: the UUID of its Aeon Dragon. */
    public static final String AEON_KEY = "iaf_legends_aeon";
    private static final String INIT_KEY = "iaf_legends_aeon_init";

    private AeonBinding() {
    }

    public static boolean isBound(EnderDragon shadow) {
        return shadow.getPersistentData().hasUUID(AEON_KEY);
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof EnderDragon shadow && shadow.level() instanceof ServerLevel level && !level.isClientSide) {
            tick(level, shadow);
        }
    }

    /** One tick of the binding. Public so that tests can drive it by hand. */
    public static void tick(ServerLevel level, EnderDragon shadow) {
        if (!LegendsConfig.get(LegendsConfig.AEON_ENABLED) || shadow.getDragonFight() == null) {
            return;
        }
        prepare(shadow);
        boolean dying = shadow.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.DYING;
        if (!dying) {
            shadow.getPhaseManager().setPhase(EnderDragonPhase.HOVERING);
        }
        AeonDragon aeon = find(level, shadow);
        if (aeon == null) {
            return;
        }
        if (!dying) {
            shadow.setPos(aeon.getX(), aeon.getY() + AeonGeometry.bodyOffset(), aeon.getZ());
            shadow.setYRot(aeon.getYRot());
            shadow.setDeltaMovement(Vec3.ZERO);
        }
        var fight = shadow.getDragonFight();
        if (fight != null && fight.getCrystalsAlive() > 0 && shadow.tickCount % 20 == 0 && shadow.getHealth() < shadow.getMaxHealth()) {
            shadow.heal((float) LegendsConfig.get(LegendsConfig.AEON_CRYSTAL_HEAL));
        }
    }

    /** Makes the vanilla dragon the invisible keeper of the fight. Safe to repeat. */
    private static void prepare(EnderDragon shadow) {
        shadow.setInvisible(true);
        shadow.setSilent(true);
        CompoundTag data = shadow.getPersistentData();
        if (!data.getBoolean(INIT_KEY)) {
            data.putBoolean(INIT_KEY, true);
            shadow.setCustomName(Component.translatable("entity.iaf_legends.aeon_dragon"));
            shadow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(LegendsConfig.get(LegendsConfig.AEON_HEALTH));
            shadow.setHealth(shadow.getMaxHealth());
        }
    }

    /** The Aeon Dragon of this shadow, created when there is none (after the first moments, so a loading one is not doubled). */
    private static @Nullable AeonDragon find(ServerLevel level, EnderDragon shadow) {
        CompoundTag data = shadow.getPersistentData();
        if (data.hasUUID(AEON_KEY) && level.getEntity(data.getUUID(AEON_KEY)) instanceof AeonDragon aeon && aeon.isAlive()) {
            return aeon;
        }
        if (shadow.tickCount < 40 || shadow.tickCount % 20 != 0) {
            return null;
        }
        for (AeonDragon candidate : level.getEntitiesOfClass(AeonDragon.class, shadow.getBoundingBox().inflate(400.0),
                a -> shadow.getUUID().equals(a.shadowId()) && a.isAlive())) {
            data.putUUID(AEON_KEY, candidate.getUUID());
            return candidate;
        }
        return spawn(level, shadow);
    }

    public static AeonDragon spawn(ServerLevel level, EnderDragon shadow) {
        AeonDragon aeon = LegendsEntities.AEON_DRAGON.get().create(level);
        aeon.moveTo(shadow.getX(), shadow.getY() - AeonGeometry.bodyOffset(), shadow.getZ(), shadow.getYRot(), 0.0F);
        aeon.bind(shadow);
        if (level.addFreshEntity(aeon)) {
            shadow.getPersistentData().putUUID(AEON_KEY, aeon.getUUID());
        }
        return aeon;
    }

    /** While an End Crystal stands, the Aeon Dragon is wrapped in time and takes a tenth of the damage. */
    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof EnderDragon shadow && isBound(shadow) && shadow.getDragonFight() != null
                && shadow.getDragonFight().getCrystalsAlive() > 0) {
            event.setAmount(event.getAmount() * 0.1F);
        }
    }

    /** The shadow fell: its Aeon Dragon goes with it, and the loot lies on the portal. */
    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof EnderDragon shadow && shadow.level() instanceof ServerLevel level && !level.isClientSide
                && isBound(shadow) && shadow.getRemovalReason() == Entity.RemovalReason.KILLED) {
            if (level.getEntity(shadow.getPersistentData().getUUID(AEON_KEY)) instanceof AeonDragon aeon) {
                aeon.discard();
            }
            AeonLoot.onKilled(level, podium(level, shadow));
        }
    }

    /** The top of the exit portal's fountain, where vanilla puts the dragon egg. */
    public static BlockPos podium(ServerLevel level, EnderDragon shadow) {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, EndPodiumFeature.getLocation(shadow.getFightOrigin()));
    }
}
