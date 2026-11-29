package dev.ohnelags.iaflegends.vampire;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.registry.LegendsEffects;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import dev.ohnelags.iaflegends.vampire.entity.CastleVampire;
import dev.ohnelags.iaflegends.vampire.entity.CaveVampire;
import dev.ohnelags.iaflegends.werewolf.SilverWeapons;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Game events of the vampire content. */
@EventBusSubscriber(modid = IafLegends.MOD_ID)
public final class VampireEvents {
    /** Share of the damage dealt that bloodlust gives back as health. */
    public static final float BLOODLUST_HEAL = 0.2F;

    private VampireEvents() {
    }

    public static boolean isVampire(LivingEntity entity) {
        return entity instanceof CaveVampire || entity instanceof CastleVampire;
    }

    /** Silver burns the undead: vampires take {@code silverFactor} times the damage from silver weapons. */
    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (isVampire(event.getEntity()) && SilverWeapons.isSilverHit(event.getSource())) {
            event.setAmount(event.getAmount() * (float) LegendsConfig.get(LegendsConfig.SILVER_VAMPIRE_FACTOR));
        }
    }

    /** A vampire never turns on someone who carries garlic or wears the cloak, unless that someone hurt it first. */
    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (isVampire(event.getEntity()) && event.getNewAboutToBeSetTarget() instanceof LivingEntity target
                && VampireLogic.isProtected(target) && target.getLastHurtByMob() != event.getEntity()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDamageDealt(LivingDamageEvent.Post event) {
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker.hasEffect(LegendsEffects.BLOODLUST)
                && event.getNewDamage() > 0.0F) {
            attacker.heal(event.getNewDamage() * BLOODLUST_HEAL);
        }
    }

    /** The Vampire Cloak billows: sneaking in the air, its wearer drifts down slowly. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide && player.tickCount % 5 == 0 && player.isShiftKeyDown() && !player.onGround()
                && player.getItemBySlot(EquipmentSlot.CHEST).is(LegendsItems.VAMPIRE_CLOAK.get())) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 15, 0, true, false));
        }
    }
}
