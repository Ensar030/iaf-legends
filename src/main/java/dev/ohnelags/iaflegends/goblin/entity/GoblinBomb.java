package dev.ohnelags.iaflegends.goblin.entity;

import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.registry.LegendsEntities;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.NotNull;

/** A goblin bomb in flight: it goes off where it lands, or after three seconds. */
public class GoblinBomb extends ThrowableItemProjectile {
    public static final float POWER = 1.8F;

    public GoblinBomb(EntityType<? extends GoblinBomb> type, Level level) {
        super(type, level);
    }

    public GoblinBomb(Level level, LivingEntity thrower) {
        super(LegendsEntities.GOBLIN_BOMB.get(), thrower, level);
    }

    @Override
    protected @NotNull Item getDefaultItem() {
        return LegendsItems.GOBLIN_BOMB.get();
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.tickCount > 60) {
            this.detonate();
        }
    }

    @Override
    protected void onHit(@NotNull HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide) {
            this.detonate();
        }
    }

    public void detonate() {
        if (this.isRemoved()) {
            return;
        }
        Level.ExplosionInteraction interaction = LegendsConfig.get(LegendsConfig.GOBLIN_BOMBS_BREAK_BLOCKS)
                ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE;
        this.level().explode(this, this.getX(), this.getY(0.0625), this.getZ(), POWER, interaction);
        this.discard();
    }
}
