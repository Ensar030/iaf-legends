package dev.ohnelags.iaflegends.werewolf;

import dev.ohnelags.iaflegends.IafLegends;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Silver is the bane of the werewolf, and its only cure. */
public final class SilverWeapons {
    /** Ice and Fire's silver tools plus the tools of other mods that opt in (data/iaf_legends/tags/item/silver_weapons.json). */
    public static final TagKey<Item> TAG = TagKey.create(Registries.ITEM, IafLegends.id("silver_weapons"));

    private SilverWeapons() {
    }

    public static boolean isSilver(ItemStack stack) {
        return stack.is(TAG);
    }

    /** True if the blow came from a silver weapon (a held tool, or a projectile shot from one). */
    public static boolean isSilverHit(DamageSource source) {
        ItemStack weapon = source.getWeaponItem();
        if (weapon != null && isSilver(weapon)) {
            return true;
        }
        return source.getDirectEntity() instanceof LivingEntity attacker && isSilver(attacker.getMainHandItem());
    }
}
