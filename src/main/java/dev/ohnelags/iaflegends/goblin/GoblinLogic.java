package dev.ohnelags.iaflegends.goblin;

import dev.ohnelags.iaflegends.registry.LegendsItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** What goblins respect. */
public final class GoblinLogic {
    private GoblinLogic() {
    }

    /** A goblin leaves alone anyone who carries a Chief's Totem or wears the King's Crown. */
    public static boolean isProtected(LivingEntity target) {
        if (target.getItemBySlot(EquipmentSlot.HEAD).is(LegendsItems.KING_CROWN.get())) {
            return true;
        }
        if (target instanceof Player player) {
            for (ItemStack stack : player.getInventory().items) {
                if (stack.is(LegendsItems.CHIEF_TOTEM.get())) {
                    return true;
                }
            }
            return player.getOffhandItem().is(LegendsItems.CHIEF_TOTEM.get());
        }
        return false;
    }
}
