package dev.ohnelags.iaflegends.registry;

import com.iafenvoy.iceandfire.registry.IafItems;
import dev.ohnelags.iaflegends.IafLegends;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class LegendsCreativeTab {
    public static final DeferredRegister<CreativeModeTab> REGISTRY = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, IafLegends.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = REGISTRY.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.iaf_legends"))
            .icon(() -> LegendsItems.DREAD_PORTAL_SHARD.get().getDefaultInstance())
            .displayItems((params, output) -> {
                // 1. altars, portal and keys
                output.accept(LegendsItems.DREAD_ALTAR.get());
                output.accept(LegendsItems.IFRIT_ALTAR.get());
                output.accept(LegendsItems.DREAD_PORTAL_SHARD.get());
                output.accept(LegendsItems.DREAD_PORTAL_KEYSTONE.get());
                output.accept(IafItems.DREAD_KEY.get());
                // 2. weapons and tools
                output.accept(LegendsItems.DREADSTEEL_SWORD.get());
                output.accept(IafItems.DREAD_QUEEN_SWORD.get());
                output.accept(IafItems.DREAD_QUEEN_STAFF.get());
                output.accept(IafItems.LICH_STAFF.get());
                output.accept(LegendsItems.SANGUINE_BLADE.get());
                output.accept(LegendsItems.GOBLIN_DAGGER.get());
                output.accept(LegendsItems.GOBLIN_BOMB.get());
                output.accept(LegendsItems.KRAKEN_GRASP.get());
                output.accept(LegendsItems.ABYSSAL_LURE.get());
                output.accept(LegendsItems.CONTROL_ROD.get());
                // 3. armour, trinkets, headgear
                output.accept(LegendsItems.FROSTBONE_HELMET.get());
                output.accept(LegendsItems.FROSTBONE_CHESTPLATE.get());
                output.accept(LegendsItems.FROSTBONE_LEGGINGS.get());
                output.accept(LegendsItems.FROSTBONE_BOOTS.get());
                output.accept(LegendsItems.MOONHIDE_HELMET.get());
                output.accept(LegendsItems.MOONHIDE_CHESTPLATE.get());
                output.accept(LegendsItems.MOONHIDE_LEGGINGS.get());
                output.accept(LegendsItems.MOONHIDE_BOOTS.get());
                output.accept(LegendsItems.VAMPIRE_CLOAK.get());
                output.accept(LegendsItems.KING_CROWN.get());
                output.accept(LegendsItems.DREAD_QUEEN_CROWN.get());
                output.accept(LegendsItems.CHIEF_TOTEM.get());
                output.accept(LegendsItems.WOLF_AMULET.get());
                output.accept(LegendsItems.PRIMORDIAL_RING.get());
                // 4. materials and food
                output.accept(LegendsItems.DREADSTEEL_INGOT.get());
                output.accept(LegendsItems.EYE_OF_THE_DREAD.get());
                output.accept(LegendsItems.DREAD_QUEEN_HEART.get());
                output.accept(LegendsItems.BLACK_FROST_SCALES.get());
                output.accept(LegendsItems.BLACK_FROST_BLOOD.get());
                output.accept(LegendsItems.UNICORN_HORN.get());
                output.accept(LegendsItems.WEREWOLF_PELT.get());
                output.accept(LegendsItems.WEREWOLF_FANG.get());
                output.accept(LegendsItems.WOLFSBANE.get());
                output.accept(LegendsItems.VAMPIRE_FANG.get());
                output.accept(LegendsItems.GARLIC.get());
                output.accept(LegendsItems.KRAKEN_BEAK.get());
                output.accept(LegendsItems.KRAKEN_TENTACLE.get());
                output.accept(LegendsItems.ABYSSAL_INK.get());
                output.accept(LegendsItems.PRIMORDIAL_EMBER.get());
                output.accept(LegendsItems.IFRIT_ASH.get());
                output.accept(LegendsItems.CLOCKWORK_GEAR.get());
                output.accept(LegendsItems.AUTOMATON_CORE.get());
                // 5. potions
                output.accept(LegendsItems.VIAL_OF_BLOOD.get());
                params.holders().lookup(Registries.POTION).flatMap(potions -> potions.get(LegendsEffects.PURITY_POTION.getKey()))
                        .ifPresent(purity -> {
                            output.accept(PotionContents.createItemStack(Items.POTION, purity));
                            output.accept(PotionContents.createItemStack(Items.SPLASH_POTION, purity));
                            output.accept(PotionContents.createItemStack(Items.LINGERING_POTION, purity));
                        });
                params.holders().lookup(Registries.POTION).flatMap(potions -> potions.get(LegendsEffects.WOLFSBANE_POTION.getKey()))
                        .ifPresent(ward -> {
                            output.accept(PotionContents.createItemStack(Items.POTION, ward));
                            output.accept(PotionContents.createItemStack(Items.SPLASH_POTION, ward));
                            output.accept(PotionContents.createItemStack(Items.LINGERING_POTION, ward));
                        });
                // 6. banner patterns
                output.accept(LegendsItems.UNICORN_BANNER_PATTERN.get());
                output.accept(LegendsItems.GOBLIN_BANNER_PATTERN.get());
                output.accept(LegendsItems.VAMPIRE_BANNER_PATTERN.get());
                output.accept(LegendsItems.KRAKEN_BANNER_PATTERN.get());
                // 7. spawn eggs, one creature after the other
                output.accept(LegendsItems.UNICORN_SPAWN_EGG.get());
                output.accept(LegendsItems.WEREWOLF_SPAWN_EGG.get());
                output.accept(LegendsItems.FOREST_GOBLIN_SPAWN_EGG.get());
                output.accept(LegendsItems.CAVE_GOBLIN_SPAWN_EGG.get());
                output.accept(LegendsItems.GOBLIN_CHIEF_SPAWN_EGG.get());
                output.accept(LegendsItems.GOBLIN_KING_SPAWN_EGG.get());
                output.accept(LegendsItems.CAVE_VAMPIRE_SPAWN_EGG.get());
                output.accept(LegendsItems.CASTLE_VAMPIRE_SPAWN_EGG.get());
                output.accept(LegendsItems.VAMPIRE_LORD_SPAWN_EGG.get());
                output.accept(LegendsItems.KRAKEN_SPAWN_EGG.get());
                output.accept(LegendsItems.IFRIT_SPAWN_EGG.get());
                output.accept(LegendsItems.BARB_WHEEL_SPAWN_EGG.get());
                output.accept(LegendsItems.BLADESEEKER_SPAWN_EGG.get());
                output.accept(LegendsItems.AUTOMATON_CREATOR_SPAWN_EGG.get());
                output.accept(LegendsItems.DREAD_QUEEN_SPAWN_EGG.get());
                output.accept(LegendsItems.BLACK_FROST_SPAWN_EGG.get());
            })
            .build());

    private LegendsCreativeTab() {
    }
}
