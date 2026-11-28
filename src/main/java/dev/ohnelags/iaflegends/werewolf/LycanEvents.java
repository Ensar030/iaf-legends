package dev.ohnelags.iaflegends.werewolf;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.registry.LegendsAttachments;
import dev.ohnelags.iaflegends.registry.LegendsEffects;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import dev.ohnelags.iaflegends.werewolf.entity.Werewolf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/**
 * The curse and its rules.
 * <ul>
 *     <li>A werewolf's bite (or the claws of a transformed player) may infect; a full moon night always does.</li>
 *     <li>An infected player turns into a werewolf once every night and back at dawn. Not in dimensions without a day
 *     cycle.</li>
 *     <li>Without a Wolf Amulet the wolf is a berserker: it claws everything around it and cannot use items.
 *     With the amulet it keeps its mind and can switch form with a key.</li>
 *     <li>Only dying by a silver weapon cures the curse.</li>
 * </ul>
 */
@EventBusSubscriber(modid = IafLegends.MOD_ID)
public final class LycanEvents {
    public static final double CLAW_RANGE = 3.5;

    private static final ResourceLocation CLAWS = IafLegends.id("lycan_claws");
    private static final ResourceLocation SPEED = IafLegends.id("lycan_speed");
    private static final ResourceLocation LEAP = IafLegends.id("lycan_leap");
    private static final ResourceLocation SCALE = IafLegends.id("lycan_scale");
    private static final ResourceLocation STEP = IafLegends.id("lycan_step");
    private static final ResourceLocation MOONHIDE_LEAP = IafLegends.id("moonhide_leap");

    private LycanEvents() {
    }

    // --- state ---

    public static Lycanthropy get(Player player) {
        return player.getData(LegendsAttachments.LYCANTHROPY.get());
    }

    public static void set(Player player, Lycanthropy value) {
        if (!get(player).equals(value)) {
            player.setData(LegendsAttachments.LYCANTHROPY.get(), value);
        }
    }

    public static boolean hasAmulet(Player player) {
        return player.getInventory().contains(stack -> stack.is(LegendsItems.WOLF_AMULET.get()));
    }

    /** A transformed player without an amulet: the wolf is in charge. */
    public static boolean isBerserk(Player player) {
        return LegendsConfig.BERSERK.get() && get(player).transformed() && !hasAmulet(player);
    }

    public static boolean hasFullMoonhide(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.HEAD).is(LegendsItems.MOONHIDE_HELMET.get())
                && entity.getItemBySlot(EquipmentSlot.CHEST).is(LegendsItems.MOONHIDE_CHESTPLATE.get())
                && entity.getItemBySlot(EquipmentSlot.LEGS).is(LegendsItems.MOONHIDE_LEGGINGS.get())
                && entity.getItemBySlot(EquipmentSlot.FEET).is(LegendsItems.MOONHIDE_BOOTS.get());
    }

    // --- infection ---

    /** Rolls an infection for a bitten player. Returns true if they are now infected. */
    public static boolean tryInfect(ServerPlayer victim, double chanceFactor) {
        if (!LegendsConfig.WEREWOLF_ENABLED.get() || victim.isCreative() || victim.isSpectator()
                || get(victim).infected() || victim.hasEffect(LegendsEffects.WOLFSBANE)) {
            return false;
        }
        ServerLevel level = victim.serverLevel();
        boolean fullMoon = level.getMoonPhase() == 0 && Lycanthropy.isNight(level.getDayTime());
        double chance = fullMoon ? 1.0 : LegendsConfig.INFECTION_CHANCE.get() * chanceFactor;
        if (victim.getRandom().nextDouble() >= chance) {
            return false;
        }
        infect(victim);
        return true;
    }

    public static void infect(ServerPlayer victim) {
        set(victim, get(victim).infect());
        victim.displayClientMessage(Component.translatable("message.iaf_legends.lycan.bitten"), false);
        award(victim, "bitten");
    }

    // --- cure: dying by silver ---

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && get(player).infected() && SilverWeapons.isSilverHit(event.getSource())) {
            cure(player);
        }
    }

    public static void cure(ServerPlayer player) {
        set(player, Lycanthropy.NONE);
        applyForm(player, false);
        player.displayClientMessage(Component.translatable("message.iaf_legends.lycan.cured"), false);
        award(player, "cured");
    }

    // --- the change ---

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !LegendsConfig.WEREWOLF_ENABLED.get()) {
            return;
        }
        if (player.tickCount % 20 == 0) {
            tickSecond(player.serverLevel(), player);
        }
        if (player.tickCount % 10 == 0 && isBerserk(player)) {
            berserkStrike(player.serverLevel(), player);
        }
    }

    /** Once a second: the curse's schedule, the form's buffs and the Moonhide bonus. */
    public static void tickSecond(ServerLevel level, ServerPlayer player) {
        Lycanthropy before = get(player);
        Lycanthropy after = before.step(level.getDayTime(), Lycanthropy.cycleRunsIn(level));
        if (!before.equals(after)) {
            set(player, after);
            announceChange(level, player, before, after);
        }
        applyForm(player, after.transformed());
        if (after.transformed()) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, false));
        }
        modifier(player.getAttribute(Attributes.JUMP_STRENGTH), MOONHIDE_LEAP, 0.12, AttributeModifier.Operation.ADD_VALUE, hasFullMoonhide(player));
    }

    private static void announceChange(ServerLevel level, ServerPlayer player, Lycanthropy before, Lycanthropy after) {
        if (!before.transformed() && after.transformed()) {
            level.playSound(null, player.blockPosition(), SoundEvents.WOLF_HOWL, SoundSource.PLAYERS, 2.0F, 0.6F);
            player.displayClientMessage(Component.translatable(hasAmulet(player) ? "message.iaf_legends.lycan.transform_aware"
                    : "message.iaf_legends.lycan.transform"), true);
            if (!hasAmulet(player)) {
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0, true, false, false));
            }
            award(player, "howl");
        } else if (before.transformed() && !after.transformed()) {
            player.displayClientMessage(Component.translatable("message.iaf_legends.lycan.dawn"), true);
        }
    }

    /** The Wolf Amulet's key: switch between forms. Returns true if the form changed. */
    public static boolean toggleForm(ServerPlayer player) {
        Lycanthropy before = get(player);
        Lycanthropy after = before.toggle(hasAmulet(player));
        if (before.equals(after)) {
            return false;
        }
        set(player, after);
        applyForm(player, after.transformed());
        announceChange(player.serverLevel(), player, before, after);
        return true;
    }

    /** Adds or removes the wolf form's buffs. Transient modifiers do not survive a relog, so this runs every second. */
    public static void applyForm(Player player, boolean wolf) {
        modifier(player.getAttribute(Attributes.ATTACK_DAMAGE), CLAWS, 4.0, AttributeModifier.Operation.ADD_VALUE, wolf);
        modifier(player.getAttribute(Attributes.MOVEMENT_SPEED), SPEED, 0.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, wolf);
        modifier(player.getAttribute(Attributes.JUMP_STRENGTH), LEAP, 0.15, AttributeModifier.Operation.ADD_VALUE, wolf);
        modifier(player.getAttribute(Attributes.SCALE), SCALE, 0.12, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, wolf);
        modifier(player.getAttribute(Attributes.STEP_HEIGHT), STEP, 0.4, AttributeModifier.Operation.ADD_VALUE, wolf);
    }

    private static void modifier(@Nullable AttributeInstance attribute, ResourceLocation id, double amount, AttributeModifier.Operation op, boolean on) {
        if (attribute == null) {
            return;
        }
        boolean present = attribute.getModifier(id) != null;
        if (on && !present) {
            attribute.addTransientModifier(new AttributeModifier(id, amount, op));
        } else if (!on && present) {
            attribute.removeModifier(id);
        }
    }

    // --- the berserker ---

    /** Claws the nearest creature in reach. Returns it, or null if there is none. */
    @Nullable
    public static LivingEntity berserkStrike(ServerLevel level, ServerPlayer player) {
        LivingEntity target = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(CLAW_RANGE),
                        e -> isValidTarget(player, e)).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
        if (target != null) {
            claw(level, player, target);
        }
        return target;
    }

    public static boolean isValidTarget(ServerPlayer player, LivingEntity e) {
        return e != player && e.isAlive() && !(e instanceof ArmorStand)
                && !(e instanceof Player other && (other.isCreative() || other.isSpectator()))
                && !(e instanceof OwnableEntity owned && player.getUUID().equals(owned.getOwnerUUID()))
                && !e.isAlliedTo(player) && player.hasLineOfSight(e);
    }

    public static void claw(ServerLevel level, ServerPlayer player, LivingEntity target) {
        float damage = LegendsConfig.CLAW_DAMAGE.get().floatValue();
        if (target.hurt(level.damageSources().playerAttack(player), damage)) {
            target.knockback(0.4, player.getX() - target.getX(), player.getZ() - target.getZ());
            if (target instanceof ServerPlayer bitten) {
                tryInfect(bitten, 0.5);
            }
        }
        player.swing(InteractionHand.MAIN_HAND, true);
        level.playSound(null, player.blockPosition(), SoundEvents.WOLF_GROWL, SoundSource.PLAYERS, 0.8F, 0.7F);
    }

    private static boolean blockedItem(Player player, ItemStack stack) {
        return isBerserk(player) && !stack.isEmpty() && stack.getFoodProperties(player) == null;
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (blockedItem(event.getEntity(), event.getItemStack())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (blockedItem(event.getEntity(), event.getItemStack())) {
            event.setUseItem(TriState.FALSE);
        }
    }

    /** A berserker strikes with its claws, not with what it holds. */
    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isBerserk(player) && event.getTarget() instanceof LivingEntity target) {
            event.setCanceled(true);
            if (player.getAttackStrengthScale(0.5F) >= 0.9F) {
                claw(player.serverLevel(), player, target);
                player.resetAttackStrengthTicker();
            }
        }
    }

    // --- the werewolf mob's weakness ---

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Werewolf wolf && wolf.isTransformed()
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !SilverWeapons.isSilverHit(event.getSource())) {
            event.setAmount(event.getAmount() * LegendsConfig.NON_SILVER_DAMAGE_FACTOR.get().floatValue());
        }
    }

    // --- Moonhide: the hunter is not noticed ---

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof Mob mob && event.getNewAboutToBeSetTarget() instanceof Player player
                && player.isShiftKeyDown() && hasFullMoonhide(player) && mob.distanceToSqr(player) > 9.0
                && mob.getLastHurtByMob() != player) {
            event.setCanceled(true);
        }
    }

    // --- advancements ---

    public static void award(ServerPlayer player, String criterion) {
        var holder = player.server.getAdvancements().get(IafLegends.id("lycan/" + criterion));
        if (holder != null) {
            player.getAdvancements().award(holder, "event");
        }
    }
}
