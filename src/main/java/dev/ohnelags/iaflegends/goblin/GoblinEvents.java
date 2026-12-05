package dev.ohnelags.iaflegends.goblin;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.goblin.entity.Goblin;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

/** Game events of the goblins. */
@EventBusSubscriber(modid = IafLegends.MOD_ID)
public final class GoblinEvents {
    private GoblinEvents() {
    }

    /** A goblin does not turn on a totem or crown bearer, unless that bearer hit it first. Goblins of other tribes stay fair game. */
    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof Goblin goblin && event.getNewAboutToBeSetTarget() instanceof LivingEntity target
                && !(target instanceof Goblin) && GoblinLogic.isProtected(target) && goblin.getLastHurtByMob() != target) {
            event.setCanceled(true);
        }
    }
}
