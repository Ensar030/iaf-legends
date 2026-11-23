package dev.ohnelags.iaflegends.dread;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.DreadMobEntity;
import com.iafenvoy.iceandfire.entity.util.IDreadMob;
import com.iafenvoy.iceandfire.registry.IafItems;
import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.dread.entity.BlackFrost;
import dev.ohnelags.iaflegends.dread.entity.DreadQueen;
import dev.ohnelags.iaflegends.dread.entity.FrostOrb;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.dread.portal.DreadPortalTravel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.UUID;

/** Game events of the Dread content. */
@EventBusSubscriber(modid = IafLegends.MOD_ID)
public final class DreadEvents {
    public static final int STAFF_COOLDOWN = 40;

    private DreadEvents() {
    }

    /** Creatures slain by Black Frost or the queen rise again as her servants (Ice and Fire's necromancy rules). */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level) || victim instanceof IDreadMob || victim instanceof DragonBaseEntity) {
            return;
        }
        Entity killer = event.getSource().getEntity();
        UUID commander = null;
        if (killer instanceof BlackFrost frost) {
            commander = frost.getQueenId();
        } else if (killer instanceof DreadQueen queen) {
            commander = queen.getUUID();
        }
        if (commander == null) {
            return;
        }
        raiseServant(level, victim, commander);
    }

    public static Entity raiseServant(ServerLevel level, LivingEntity victim, UUID commander) {
        Entity servant = DreadMobEntity.necromancyEntity(victim);
        if (servant == null) {
            return null;
        }
        servant.copyPosition(victim);
        if (servant instanceof DreadMobEntity dread) {
            dread.setCommanderId(commander);
        }
        level.addFreshEntity(servant);
        return servant;
    }

    /** Dread creatures ignore whoever wears the Crown of the Dread Queen (the queen herself does not). */
    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof IDreadMob && !(event.getEntity() instanceof DreadQueen) && !(event.getEntity() instanceof BlackFrost)
                && event.getNewAboutToBeSetTarget() instanceof LivingEntity target && wearsCrown(target)
                && target.getLastHurtByMob() != event.getEntity()) {
            event.setCanceled(true);
        }
    }

    public static boolean wearsCrown(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.HEAD).is(LegendsItems.DREAD_QUEEN_CROWN.get());
    }

    /** Full Frostbone armour: whoever strikes the wearer is chilled. */
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        LivingEntity wearer = event.getEntity();
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != wearer && hasFullFrostbone(wearer)) {
            attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), wearer);
            attacker.setTicksFrozen(Math.max(attacker.getTicksFrozen(), 160));
        }
    }

    public static boolean hasFullFrostbone(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.HEAD).is(LegendsItems.FROSTBONE_HELMET.get())
                && entity.getItemBySlot(EquipmentSlot.CHEST).is(LegendsItems.FROSTBONE_CHESTPLATE.get())
                && entity.getItemBySlot(EquipmentSlot.LEGS).is(LegendsItems.FROSTBONE_LEGGINGS.get())
                && entity.getItemBySlot(EquipmentSlot.FEET).is(LegendsItems.FROSTBONE_BOOTS.get());
    }

    /** The Staff of the Dreaded Queen (an Ice and Fire item without function) casts a fan of frost orbs. */
    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(IafItems.DREAD_QUEEN_STAFF.get())) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (event.getLevel() instanceof ServerLevel level) {
            castStaff(level, event.getEntity());
        }
    }

    /** The snowstorm of the Dreadlands freezes players who stand unprotected under the open sky. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level() instanceof ServerLevel level
                && DreadPortalTravel.isDreadlands(level) && LegendsConfig.BLIZZARD_FREEZING.get()) {
            blizzardTick(level, player);
        }
    }

    /** Returns true if the storm chilled the player this tick. */
    public static boolean blizzardTick(ServerLevel level, Player player) {
        if (player.isCreative() || player.isSpectator() || !player.canFreeze() || !exposedToStorm(level, player.blockPosition())) {
            return false;
        }
        // vanilla thaws 2 per tick outside powder snow, so +3 freezes 1 per tick: fully frozen after 7 seconds
        int required = player.getTicksRequiredToFreeze();
        player.setTicksFrozen(Math.min(required + 2, player.getTicksFrozen() + 3));
        if (player.getTicksFrozen() >= required && player.tickCount % 100 == 0) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.iaf_legends.blizzard.freezing"), true);
        }
        return true;
    }

    /** Under the open sky and with no fire, campfire, lava or magma within three blocks. */
    public static boolean exposedToStorm(ServerLevel level, BlockPos pos) {
        // anything solid above (roof, leaves, a cave) shelters from the snow
        if (pos.getY() + 1 < level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ())) {
            return false;
        }
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-3, -2, -3), pos.offset(3, 2, 3))) {
            var state = level.getBlockState(p);
            if (state.is(net.minecraft.tags.BlockTags.FIRE) || state.is(net.minecraft.world.level.block.Blocks.LAVA)
                    || state.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK)
                    || state.is(net.minecraft.tags.BlockTags.CAMPFIRES) && state.getValue(net.minecraft.world.level.block.CampfireBlock.LIT)) {
                return false;
            }
        }
        return true;
    }

    /** Returns the number of orbs cast (0 while on cooldown). */
    public static int castStaff(ServerLevel level, Player player) {
        if (player.getCooldowns().isOnCooldown(IafItems.DREAD_QUEEN_STAFF.get())) {
            return 0;
        }
        Vec3 look = player.getLookAngle();
        for (int i = -1; i <= 1; i++) {
            FrostOrb.shoot(level, player, look.yRot(i * 0.1F), 1.0F);
        }
        player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        level.playSound(null, player.blockPosition(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.0F, 1.2F);
        player.getCooldowns().addCooldown(IafItems.DREAD_QUEEN_STAFF.get(), STAFF_COOLDOWN);
        return 3;
    }
}
