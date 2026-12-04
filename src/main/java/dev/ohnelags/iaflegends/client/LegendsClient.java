package dev.ohnelags.iaflegends.client;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.dread.client.BlackFrostRenderer;
import dev.ohnelags.iaflegends.dread.client.DreadQueenRenderer;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import dev.ohnelags.iaflegends.unicorn.client.UnicornRenderer;
import dev.ohnelags.iaflegends.werewolf.client.WerewolfRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = IafLegends.MOD_ID, value = Dist.CLIENT)
public final class LegendsClient {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(LegendsEntities.DREAD_QUEEN.get(), DreadQueenRenderer::new);
        event.registerEntityRenderer(LegendsEntities.BLACK_FROST.get(), BlackFrostRenderer::new);
        event.registerEntityRenderer(LegendsEntities.UNICORN.get(), UnicornRenderer::new);
        event.registerEntityRenderer(LegendsEntities.FOREST_GOBLIN.get(), dev.ohnelags.iaflegends.goblin.client.GoblinRenderer::new);
        event.registerEntityRenderer(LegendsEntities.CAVE_GOBLIN.get(), dev.ohnelags.iaflegends.goblin.client.GoblinRenderer::new);
        event.registerEntityRenderer(LegendsEntities.GOBLIN_CHIEF.get(), dev.ohnelags.iaflegends.goblin.client.GoblinRenderer::new);
        event.registerEntityRenderer(LegendsEntities.GOBLIN_KING.get(), dev.ohnelags.iaflegends.goblin.client.GoblinRenderer::new);
        event.registerEntityRenderer(LegendsEntities.GOBLIN_BOMB.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        event.registerEntityRenderer(LegendsEntities.CAVE_VAMPIRE.get(), dev.ohnelags.iaflegends.vampire.client.VampireRenderers.Cave::new);
        event.registerEntityRenderer(LegendsEntities.CASTLE_VAMPIRE.get(), dev.ohnelags.iaflegends.vampire.client.VampireRenderers.Castle::new);
        event.registerEntityRenderer(LegendsEntities.VAMPIRE_LORD.get(), dev.ohnelags.iaflegends.vampire.client.VampireRenderers.Lord::new);
        event.registerEntityRenderer(LegendsEntities.AEON_DRAGON.get(), dev.ohnelags.iaflegends.aeon.client.AeonRenderer::new);
        event.registerEntityRenderer(net.minecraft.world.entity.EntityType.ENDER_DRAGON, dev.ohnelags.iaflegends.aeon.client.ShadowDragonRenderer::new);
        event.registerEntityRenderer(LegendsEntities.AEON_TAMED.get(), dev.ohnelags.iaflegends.aeon.client.AeonTamedRenderer::new);
        event.registerEntityRenderer(LegendsEntities.BARB_WHEEL.get(), dev.ohnelags.iaflegends.automaton.client.AutomatonRenderers.Machine::new);
        event.registerEntityRenderer(LegendsEntities.BLADESEEKER.get(), dev.ohnelags.iaflegends.automaton.client.AutomatonRenderers.Machine::new);
        event.registerEntityRenderer(LegendsEntities.AUTOMATON_CREATOR.get(), dev.ohnelags.iaflegends.automaton.client.AutomatonRenderers.Creator::new);
        event.registerEntityRenderer(LegendsEntities.IFRIT.get(), dev.ohnelags.iaflegends.ifrit.client.IfritRenderer::new);
        event.registerEntityRenderer(LegendsEntities.IFRIT_CLONE.get(), dev.ohnelags.iaflegends.ifrit.client.IfritRenderer::new);
        event.registerEntityRenderer(LegendsEntities.KRAKEN.get(), dev.ohnelags.iaflegends.kraken.client.KrakenRenderer::new);
        event.registerEntityRenderer(LegendsEntities.WEREWOLF.get(), WerewolfRenderer::new);
        event.registerEntityRenderer(LegendsEntities.FROST_ORB.get(), ctx -> new com.iafenvoy.iceandfire.render.entity.DragonChargeEntityRenderer(ctx, false));
        event.registerEntityRenderer(LegendsEntities.GLACIAL_ORB.get(), ctx -> new com.iafenvoy.iceandfire.render.entity.DragonChargeEntityRenderer(ctx, false));
        event.registerEntityRenderer(LegendsEntities.ICE_SHARD.get(), net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
    }

    private LegendsClient() {
    }
}
