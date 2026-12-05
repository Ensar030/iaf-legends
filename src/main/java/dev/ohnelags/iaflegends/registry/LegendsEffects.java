package dev.ohnelags.iaflegends.registry;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.dread.staff.FrostbiteEffect;
import dev.ohnelags.iaflegends.unicorn.PurityEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class LegendsEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, IafLegends.MOD_ID);
    public static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(Registries.POTION, IafLegends.MOD_ID);

    public static final DeferredHolder<MobEffect, PurityEffect> PURITY = EFFECTS.register("purity", PurityEffect::new);
    /** Wolfsbane ward: the werewolf curse cannot take hold while it lasts. */
    public static final DeferredHolder<MobEffect, MobEffect> WOLFSBANE = EFFECTS.register("wolfsbane",
            () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x6B5BA8) { });
    /** Staged frost from the Staff of the Dreaded Queen. */
    public static final DeferredHolder<MobEffect, FrostbiteEffect> FROSTBITE = EFFECTS.register("frostbite", FrostbiteEffect::new);

    /** Bloodlust from a Vial of Blood: strength, and a share of every blow's damage comes back as health. */
    public static final DeferredHolder<MobEffect, MobEffect> BLOODLUST = EFFECTS.register("bloodlust",
            () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x9B1B30) { }
                    .addAttributeModifier(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, IafLegends.id("bloodlust"),
                            3.0, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));

    public static final DeferredHolder<Potion, Potion> PURITY_POTION = POTIONS.register("purity",
            () -> new Potion("purity", new MobEffectInstance(PURITY, 1)));

    public static final DeferredHolder<Potion, Potion> WOLFSBANE_POTION = POTIONS.register("wolfsbane",
            () -> new Potion("wolfsbane", new MobEffectInstance(WOLFSBANE, 12000)));

    /** Awkward Potion + Unicorn Horn = Potion of Purity (also as splash and lingering via the vanilla converters). */
    public static void registerBrewing(RegisterBrewingRecipesEvent event) {
        event.getBuilder().addMix(Potions.AWKWARD, LegendsItems.UNICORN_HORN.get(), PURITY_POTION);
        event.getBuilder().addMix(Potions.AWKWARD, LegendsItems.WOLFSBANE.get(), WOLFSBANE_POTION);
    }

    private LegendsEffects() {
    }
}
