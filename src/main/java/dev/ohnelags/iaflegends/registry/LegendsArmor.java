package dev.ohnelags.iaflegends.registry;

import dev.ohnelags.iaflegends.IafLegends;
import net.minecraft.Util;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.List;

public final class LegendsArmor {
    public static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, IafLegends.MOD_ID);

    /** Crown of the Dread Queen: helmet only. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> DREAD_CROWN = MATERIALS.register("dread_crown", () -> new ArmorMaterial(
            Util.make(new EnumMap<>(ArmorItem.Type.class), m -> {
                m.put(ArmorItem.Type.HELMET, 4);
                m.put(ArmorItem.Type.CHESTPLATE, 0);
                m.put(ArmorItem.Type.LEGGINGS, 0);
                m.put(ArmorItem.Type.BOOTS, 0);
                m.put(ArmorItem.Type.BODY, 0);
            }),
            25, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> Ingredient.of(LegendsItems.DREAD_QUEEN_HEART.get()),
            List.of(new ArmorMaterial.Layer(IafLegends.id("dread_crown"))), 3.0F, 0.1F));

    /** Frostbone: armour from the scales of Black Frost, a little stronger than dragon scale armour. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> FROSTBONE = MATERIALS.register("frostbone", () -> new ArmorMaterial(
            Util.make(new EnumMap<>(ArmorItem.Type.class), m -> {
                m.put(ArmorItem.Type.HELMET, 5);
                m.put(ArmorItem.Type.CHESTPLATE, 9);
                m.put(ArmorItem.Type.LEGGINGS, 7);
                m.put(ArmorItem.Type.BOOTS, 5);
                m.put(ArmorItem.Type.BODY, 11);
            }),
            18, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> Ingredient.of(LegendsItems.BLACK_FROST_SCALES.get()),
            List.of(new ArmorMaterial.Layer(IafLegends.id("frostbone"))), 3.5F, 0.15F));

    /** Moonhide: armour from werewolf pelts. Light, a little tougher than leather. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> MOONHIDE = MATERIALS.register("moonhide", () -> new ArmorMaterial(
            Util.make(new EnumMap<>(ArmorItem.Type.class), m -> {
                m.put(ArmorItem.Type.HELMET, 3);
                m.put(ArmorItem.Type.CHESTPLATE, 7);
                m.put(ArmorItem.Type.LEGGINGS, 5);
                m.put(ArmorItem.Type.BOOTS, 3);
                m.put(ArmorItem.Type.BODY, 8);
            }),
            16, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(LegendsItems.WEREWOLF_PELT.get()),
            List.of(new ArmorMaterial.Layer(IafLegends.id("moonhide"))), 1.5F, 0.05F));

    /** The Vampire Cloak: a chestplate of black silk and a little bat leather. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> VAMPIRE = MATERIALS.register("vampire", () -> new ArmorMaterial(
            Util.make(new EnumMap<>(ArmorItem.Type.class), m -> {
                m.put(ArmorItem.Type.HELMET, 0);
                m.put(ArmorItem.Type.CHESTPLATE, 6);
                m.put(ArmorItem.Type.LEGGINGS, 0);
                m.put(ArmorItem.Type.BOOTS, 0);
                m.put(ArmorItem.Type.BODY, 7);
            }),
            20, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(LegendsItems.VAMPIRE_FANG.get()),
            List.of(new ArmorMaterial.Layer(IafLegends.id("vampire"))), 1.0F, 0.0F));

    /** Dreadsteel: forged from ice dragonsteel and the blood of Black Frost. */
    public static final Tier DREADSTEEL = new SimpleTier(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 4000, 10.0F, 9.0F, 18,
            () -> Ingredient.of(LegendsItems.DREADSTEEL_INGOT.get()));

    /** The crown of the Goblin King: a gold-trimmed helm. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> GOBLIN_CROWN = MATERIALS.register("goblin_crown", () -> new ArmorMaterial(
            Util.make(new EnumMap<>(ArmorItem.Type.class), m -> {
                m.put(ArmorItem.Type.HELMET, 3);
                m.put(ArmorItem.Type.CHESTPLATE, 0);
                m.put(ArmorItem.Type.LEGGINGS, 0);
                m.put(ArmorItem.Type.BOOTS, 0);
                m.put(ArmorItem.Type.BODY, 0);
            }),
            25, SoundEvents.ARMOR_EQUIP_GOLD, () -> Ingredient.of(net.minecraft.world.item.Items.GOLD_INGOT),
            List.of(new ArmorMaterial.Layer(IafLegends.id("goblin_crown"))), 0.0F, 0.0F));

    /** A goblin dagger: poor iron, good poison. */
    public static final Tier GOBLIN = new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL, 200, 6.0F, 1.0F, 10,
            () -> Ingredient.of(net.minecraft.world.item.Items.IRON_NUGGET));

    /** The Sanguine Blade: iron-fast, netherite-hard, and it drinks. */
    public static final Tier SANGUINE = new SimpleTier(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 1800, 8.0F, 4.0F, 20,
            () -> Ingredient.of(LegendsItems.VAMPIRE_FANG.get()));

    private LegendsArmor() {
    }
}
