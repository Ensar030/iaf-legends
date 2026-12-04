package dev.ohnelags.iaflegends.aeon.entity;

import dev.ohnelags.iaflegends.registry.LegendsSounds;

import com.iafenvoy.iceandfire.entity.LightningDragonEntity;
import com.iafenvoy.iceandfire.registry.IafItems;
import dev.ohnelags.iaflegends.config.LegendsConfig;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * The tamed Aeon Dragon. Built on the Ice and Fire lightning dragon (flight, riding, commands, feeding) like Black Frost, but
 * it does not stop growing at stage 5: from day {@code stageSixAge} on it is a stage 6 dragon, bigger than any other.
 * Its breath is a thin violet beam, and its rider can use the dimension leap (see AeonLeap).
 */
public class AeonTamed extends LightningDragonEntity {
    /** Render size of a full-grown stage 6 dragon (stage 5 ends at 30, the Aeon Dragon itself is stage 7 at 57.5). */
    public static final float STAGE_SIX_SIZE = 42.5F;
    public static final double BEAM_RANGE = 70.0;
    public static final float BEAM_DAMAGE = 7.0F;

    private int beamTicks;

    public AeonTamed(EntityType<? extends LightningDragonEntity> type, Level level) {
        super(type, level);
    }

    public static int stageSixAge() {
        return LegendsConfig.AEON_ADULT_AGE.get();
    }

    /** Days of age, not capped at Ice and Fire's 128 so that the dragon can grow on to stage 6. */
    @Override
    public int getAgeInDays() {
        return Math.max(0, Math.min(stageSixAge(), this.getAgeInTicks() / 24000));
    }

    @Override
    public int getDragonStage() {
        return this.getAgeInDays() >= stageSixAge() ? 6 : super.getDragonStage();
    }

    @Override
    public float getRenderSize() {
        int days = this.getAgeInDays();
        if (days <= 125) {
            return super.getRenderSize();
        }
        float progress = Math.min(1.0F, (days - 125) / (float) Math.max(1, stageSixAge() - 125));
        return 30.0F + (STAGE_SIX_SIZE - 30.0F) * progress;
    }

    @Override
    public void refreshDirtyAttributes() {
        super.refreshDirtyAttributes();
        if (this.getDragonStage() >= 6) {
            this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(this.getAttribute(Attributes.MAX_HEALTH).getBaseValue() * 1.6);
            this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(this.getAttribute(Attributes.ATTACK_DAMAGE).getBaseValue() * 1.5);
        }
    }

    /** Called when the egg cracks: a baby, tamed, and owned by whoever set the egg down. */
    public void hatched(@Nullable UUID owner) {
        this.setAgeInDays(0);
        if (owner != null) {
            this.setTame(true, true);
            this.setOwnerUUID(owner);
        }
        this.refreshDirtyAttributes();
        this.setHealth(this.getMaxHealth());
    }

    /** Ice and Fire stops feeding dragon meal at its own age limit; ours grows on until stage 6. */
    @Override
    public @NotNull InteractionResult mobInteract(@NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(IafItems.DRAGON_MEAL.get()) && this.isTame() && player.getUUID().equals(this.getOwnerUUID()) && !player.isShiftKeyDown()
                && this.getAgeInDays() >= 125 && this.getAgeInDays() < stageSixAge()) {
            this.setAgingDisabled(false);
            this.growDragon(1);
            this.heal(this.getMaxHealth() / 4.0F);
            this.playSound(SoundEvents.GENERIC_EAT, this.getSoundVolume(), this.getVoicePitch());
            if (!player.isCreative()) {
                stack.shrink(1);
            }
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    // --- the violet beam: what the rider's breath key fires ---

    @Override
    public void riderShootFire(@NotNull Entity controller) {
        if (this.isBaby() || !(this.level() instanceof ServerLevel level)) {
            return;
        }
        this.beamTicks++;
        Vec3 from = this.getHeadPosition();
        Vec3 look = controller.getLookAngle();
        Vec3 far = from.add(look.scale(BEAM_RANGE));
        HitResult hit = level.clip(new ClipContext(from, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 end = hit.getType() == HitResult.Type.MISS ? far : hit.getLocation();
        int steps = (int) Math.min(40.0, from.distanceTo(end));
        for (int i = 1; i <= steps; i += 2) {
            Vec3 p = from.lerp(end, i / (double) steps);
            level.sendParticles(ParticleTypes.DRAGON_BREATH, p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0.0);
        }
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, end.x, end.y, end.z, 6, 0.4, 0.4, 0.4, 0.1);
        if (this.beamTicks % 5 == 0) {
            DamageSource source = this.damageSources().indirectMagic(this, controller);
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, end).inflate(1.5),
                    e -> e.isAlive() && e != this && e != controller && !this.isAlliedTo(e) && !this.isOwnedBy(e))) {
                Vec3 centre = victim.position().add(0.0, victim.getBbHeight() / 2.0, 0.0);
                if (dev.ohnelags.iaflegends.aeon.AeonLaser.distanceToSegment(centre, from, end) <= 1.5) {
                    victim.hurt(source, BEAM_DAMAGE * Math.max(1, this.getDragonStage() - 3));
                }
            }
            level.playSound(null, this.blockPosition(), LegendsSounds.AEON_ROAR.get(), SoundSource.NEUTRAL, 1.5F, 1.5F);
        }
    }

    /** A dragon left frozen by a leap that never ended (a crash) wakes up. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide && this.tickCount % 40 == 0 && this.getPersistentData().getBoolean(dev.ohnelags.iaflegends.aeon.AeonLeap.FROZEN_KEY)
                && !dev.ohnelags.iaflegends.aeon.AeonLeap.holds(this)) {
            this.setNoAi(false);
            this.getPersistentData().remove(dev.ohnelags.iaflegends.aeon.AeonLeap.FROZEN_KEY);
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    // --- sounds ---

    @Override
    protected net.minecraft.sounds.@org.jetbrains.annotations.Nullable SoundEvent getAmbientSound() {
        return LegendsSounds.AEON_TAMED_AMBIENT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return LegendsSounds.AEON_TAMED_HURT.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return LegendsSounds.AEON_TAMED_DEATH.get();
    }
}
