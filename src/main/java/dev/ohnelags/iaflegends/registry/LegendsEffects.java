package dev.ohnelags.iaflegends.registry;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.dread.staff.FrostbiteEffect;
import dev.ohnelags.iaflegends.unicorn.PurityEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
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
    /** Staged frost from the Staff of the Dreaded Queen. */
    public static final DeferredHolder<MobEffect, FrostbiteEffect> FROSTBITE = EFFECTS.register("frostbite", FrostbiteEffect::new);

    public static final DeferredHolder<Potion, Potion> PURITY_POTION = POTIONS.register("purity",
            () -> new Potion("purity", new MobEffectInstance(PURITY, 1)));

    /** Awkward Potion + Unicorn Horn = Potion of Purity (also as splash and lingering via the vanilla converters). */
    public static void registerBrewing(RegisterBrewingRecipesEvent event) {
        event.getBuilder().addMix(Potions.AWKWARD, LegendsItems.UNICORN_HORN.get(), PURITY_POTION);
    }

    private LegendsEffects() {
    }
}
