package dev.ohnelags.iaflegends.werewolf.client;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import dev.ohnelags.iaflegends.werewolf.LycanEvents;
import dev.ohnelags.iaflegends.werewolf.entity.Werewolf;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Draws a transformed player as the werewolf.
 * <p>
 * Each transformed player gets a stand-in {@link Werewolf} that is never added to the world. Every frame it copies the
 * player's position, rotation, pose and walking speed, and the werewolf renderer draws it in place of the player model.
 * Nothing of this is seen by the server: it is purely how the other players (and you, in third person) see the curse.
 */
@EventBusSubscriber(modid = IafLegends.MOD_ID, value = Dist.CLIENT)
public final class WerewolfPlayerRender {
    private static final Map<UUID, Stand> STAND_INS = new HashMap<>();

    private WerewolfPlayerRender() {
    }

    private static final class Stand {
        final Werewolf werewolf;
        int lastClawTick = -1;

        Stand(Werewolf werewolf) {
            this.werewolf = werewolf;
        }
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (!LycanEvents.get(player).transformed()) {
            return;
        }
        Stand stand = STAND_INS.get(player.getUUID());
        if (stand == null || stand.werewolf.level() != player.level()) {
            Werewolf werewolf = LegendsEntities.WEREWOLF.get().create(player.level());
            if (werewolf == null) {
                return; // cannot draw it: leave the player as they are
            }
            werewolf.setTransformed(true);
            werewolf.setVariant(player.getUUID().hashCode());
            stand = new Stand(werewolf);
            STAND_INS.put(player.getUUID(), stand);
        }
        copyPlayerState(stand, player, event.getPartialTick());
        var renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(stand.werewolf);
        renderer.render(stand.werewolf, Mth.lerp(event.getPartialTick(), player.yRotO, player.getYRot()), event.getPartialTick(),
                event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
        event.setCanceled(true);
    }

    private static void copyPlayerState(Stand stand, Player player, float partialTick) {
        Werewolf wolf = stand.werewolf;
        wolf.setPos(player.getX(), player.getY(), player.getZ());
        wolf.xo = player.xo;
        wolf.yo = player.yo;
        wolf.zo = player.zo;
        wolf.xOld = player.xOld;
        wolf.yOld = player.yOld;
        wolf.zOld = player.zOld;
        wolf.setYRot(player.getYRot());
        wolf.yRotO = player.yRotO;
        wolf.setXRot(player.getXRot());
        wolf.xRotO = player.xRotO;
        wolf.yBodyRot = player.yBodyRot;
        wolf.yBodyRotO = player.yBodyRotO;
        wolf.yHeadRot = player.yHeadRot;
        wolf.yHeadRotO = player.yHeadRotO;
        wolf.tickCount = player.tickCount;
        wolf.hurtTime = player.hurtTime;
        wolf.deathTime = player.deathTime;
        wolf.setPose(player.getPose());
        wolf.setSprinting(player.isSprinting());
        wolf.setAggressive(player.isSprinting());
        wolf.walkAnimation.setSpeed(player.walkAnimation.speed(partialTick));
        if (player.swinging && player.swingTime == 0 && stand.lastClawTick != player.tickCount) {
            stand.lastClawTick = player.tickCount;
            wolf.triggerAnim("action", "attack");
        }
    }

    /** The bare human arm in the first person view makes no sense on a wolf. */
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Player player = Minecraft.getInstance().player;
        if (player != null && LycanEvents.get(player).transformed() && player.getMainHandItem().isEmpty()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        STAND_INS.clear();
    }
}
