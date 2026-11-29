package dev.ohnelags.iaflegends.aeon;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.aeon.block.AeonEggBlock;
import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.registry.LegendsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LightningBolt;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** Game events of the Aeon content. */
@EventBusSubscriber(modid = IafLegends.MOD_ID)
public final class AeonEvents {
    private AeonEvents() {
    }

    /** Lightning that strikes within {@code eggLightningRadius} of an Aeon Egg hatches it. */
    @SubscribeEvent
    public static void onLightning(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof LightningBolt bolt && event.getLevel() instanceof ServerLevel level) {
            hatchNear(level, bolt.blockPosition());
        }
    }

    /** Hatches every egg within the configured radius of {@code pos}. Returns how many cracked. */
    public static int hatchNear(ServerLevel level, BlockPos pos) {
        int radius = (int) Math.ceil(LegendsConfig.get(LegendsConfig.AEON_EGG_RADIUS));
        double limit = LegendsConfig.get(LegendsConfig.AEON_EGG_RADIUS);
        int hatched = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-radius, -radius, -radius), pos.offset(radius, radius, radius))) {
            if (p.distSqr(pos) <= limit * limit && level.getBlockState(p).is(LegendsBlocks.AEON_EGG.get())
                    && AeonEggBlock.hatch(level, p.immutable()) != null) {
                hatched++;
            }
        }
        return hatched;
    }
}
