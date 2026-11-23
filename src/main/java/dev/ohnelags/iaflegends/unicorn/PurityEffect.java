package dev.ohnelags.iaflegends.unicorn;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.InstantenousMobEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Purity (brewed from a Unicorn Horn): instantly removes every harmful effect. */
public class PurityEffect extends InstantenousMobEffect {
    public PurityEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xF6D8F0);
    }

    @Override
    public boolean applyEffectTick(@NotNull LivingEntity entity, int amplifier) {
        cleanse(entity);
        return true;
    }

    @Override
    public void applyInstantenousEffect(@Nullable Entity source, @Nullable Entity indirectSource, @NotNull LivingEntity entity,
                                        int amplifier, double health) {
        cleanse(entity);
    }

    public static int cleanse(LivingEntity entity) {
        List<Holder<MobEffect>> harmful = entity.getActiveEffects().stream()
                .map(MobEffectInstance::getEffect)
                .filter(e -> e.value().getCategory() == MobEffectCategory.HARMFUL)
                .toList();
        harmful.forEach(entity::removeEffect);
        return harmful.size();
    }
}
