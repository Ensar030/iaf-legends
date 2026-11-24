package dev.ohnelags.iaflegends.dread.staff;

import dev.ohnelags.iaflegends.IafLegends;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.NotNull;

/**
 * Frostbite: the creeping cold of the Dread Queen's staff. Every hit raises it by one stage (amplifier 0-4):
 * each stage slows by another 15 % and frosts the victim further; at the fifth stage the victim is frozen solid
 * (vanilla freezing: frosted screen and freeze damage) and can barely move.
 */
public class FrostbiteEffect extends MobEffect {
    public static final int MAX_AMPLIFIER = 4;

    public FrostbiteEffect() {
        super(MobEffectCategory.HARMFUL, 0x9FD8FF);
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, IafLegends.id("frostbite_slow"), -0.15, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        this.addAttributeModifier(Attributes.ATTACK_SPEED, IafLegends.id("frostbite_stiff"), -0.08, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(@NotNull LivingEntity entity, int amplifier) {
        // frost grows with the stage; the fifth stage freezes the victim completely
        int required = entity.getTicksRequiredToFreeze();
        int target = amplifier >= MAX_AMPLIFIER ? required + 2 : required * (amplifier + 1) / (MAX_AMPLIFIER + 1);
        if (entity.getTicksFrozen() < target) {
            entity.setTicksFrozen(target);
        }
        return true;
    }
}
