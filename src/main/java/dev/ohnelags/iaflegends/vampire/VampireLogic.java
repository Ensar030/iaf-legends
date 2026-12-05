package dev.ohnelags.iaflegends.vampire;

import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** The rules shared by every vampire: what they shun, how they heal, when the sun burns them. */
public final class VampireLogic {
    private VampireLogic() {
    }

    /** True if a vampire will not hunt this creature: it carries garlic, or wears the Vampire Cloak. */
    public static boolean isProtected(LivingEntity target) {
        if (target.getItemBySlot(EquipmentSlot.CHEST).is(LegendsItems.VAMPIRE_CLOAK.get())) {
            return true;
        }
        if (target instanceof Player player) {
            for (ItemStack stack : player.getInventory().items) {
                if (stack.is(LegendsItems.GARLIC.get())) {
                    return true;
                }
            }
            return player.getOffhandItem().is(LegendsItems.GARLIC.get());
        }
        return false;
    }

    /** Heals a vampire by the share of {@code damage} that its bite gives back. */
    public static void drink(LivingEntity vampire, float damage) {
        float heal = (float) (damage * LegendsConfig.get(LegendsConfig.VAMPIRE_LIFESTEAL));
        if (heal > 0.0F) {
            vampire.heal(heal);
        }
    }

    /** Daylight under the open sky, with nothing on the head and no water: the sun burns. */
    public static boolean sunBurns(Mob vampire) {
        if (!LegendsConfig.get(LegendsConfig.VAMPIRE_BURN_IN_SUN) || vampire.level().isClientSide) {
            return false;
        }
        return vampire.level().isDay() && !vampire.level().isRaining() && vampire.level().canSeeSky(vampire.blockPosition().above())
                && !vampire.isInWaterRainOrBubble() && vampire.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
    }
}
