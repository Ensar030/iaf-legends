package dev.ohnelags.iaflegends.automaton;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.automaton.entity.Automaton;
import dev.ohnelags.iaflegends.automaton.entity.AutomatonCreator;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;

/** Arrows of a machine fly through its friends: the owner, his other machines, and the Creator's side. */
@EventBusSubscriber(modid = IafLegends.MOD_ID)
public final class AutomatonEvents {
    private AutomatonEvents() {
    }

    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent event) {
        if (event.getProjectile() instanceof AbstractArrow arrow && event.getRayTraceResult() instanceof EntityHitResult hit
                && (arrow.getOwner() instanceof Automaton || arrow.getOwner() instanceof AutomatonCreator)
                && Automaton.sameSide(arrow.getOwner(), hit.getEntity())) {
            event.setCanceled(true);
        }
    }
}
