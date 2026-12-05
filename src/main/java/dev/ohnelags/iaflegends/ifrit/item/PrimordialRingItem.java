package dev.ohnelags.iaflegends.ifrit.item;

import dev.ohnelags.iaflegends.common.DescribedItem;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/**
 * The Primordial Ring of the Ifrit. Held in the offhand (or in the main hand) it makes its bearer immune to fire and lava
 * and lets him swim through lava; the Pyrokinesis key then commands the flames.
 */
public class PrimordialRingItem extends DescribedItem {
    /** How much faster a bearer moves through lava (the horizontal speed is multiplied by this every tick). */
    public static final double LAVA_BOOST = 1.7;

    public PrimordialRingItem(Properties properties) {
        super(properties);
    }

    /** Is the ring in a hand of this player? */
    public static boolean isHeld(Player player) {
        return player.getMainHandItem().getItem() instanceof PrimordialRingItem || player.getOffhandItem().getItem() instanceof PrimordialRingItem;
    }

    /** The ring that the player holds, or empty. The main hand first. */
    public static ItemStack held(Player player) {
        return player.getMainHandItem().getItem() instanceof PrimordialRingItem ? player.getMainHandItem() : player.getOffhandItem().getItem() instanceof PrimordialRingItem
                ? player.getOffhandItem() : ItemStack.EMPTY;
    }

    @Override
    public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity entity, int slot, boolean selected) {
        // Inventory.tick numbers the offhand 0, like the first hotbar slot: only the stack itself tells where the ring is
        if (!(entity instanceof Player player) || (player.getMainHandItem() != stack && player.getOffhandItem() != stack)) {
            return;
        }
        if (!level.isClientSide && player.tickCount % 20 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 80, 0, true, false, true));
        }
        lavaSwim(player);
    }

    /** Pushes a bearer who swims in lava along (client and server both: the client moves the player). */
    public static void lavaSwim(Player player) {
        if (player.isInLava() && !player.onGround()) {
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x * LAVA_BOOST, motion.y, motion.z * LAVA_BOOST);
        }
    }

    @Override
    public boolean isFoil(@NotNull ItemStack stack) {
        return true;
    }
}
