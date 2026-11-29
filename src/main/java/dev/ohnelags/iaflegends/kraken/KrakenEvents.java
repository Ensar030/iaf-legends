package dev.ohnelags.iaflegends.kraken;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.kraken.entity.Kraken;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/** Noise wakes the Kraken: an explosion within earshot of a sleeper. */
@EventBusSubscriber(modid = IafLegends.MOD_ID)
public final class KrakenEvents {
    public static final double EXPLOSION_RANGE = 48.0;

    private KrakenEvents() {
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (event.getLevel().isClientSide) {
            return;
        }
        Vec3 pos = event.getExplosion().center();
        LivingEntity cause = event.getExplosion().getIndirectSourceEntity();
        Kraken.wakeNear(event.getLevel(), pos, EXPLOSION_RANGE, cause);
    }
}
