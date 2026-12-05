package dev.ohnelags.iaflegends.kraken.entity;

import dev.ohnelags.iaflegends.kraken.TentacleGeometry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.jetbrains.annotations.NotNull;

/**
 * A hitbox of the Kraken: its beak, or the tip of one of its eight tentacles. Parts are never added to the level;
 * the level finds them through {@link Kraken#getParts()}. They forward every hit to the Kraken.
 */
public class KrakenPart extends PartEntity<Kraken> {
    /** 0 = beak, 1..8 = tip of tentacle 0..7, 9..16 = middle of tentacle 0..7. */
    private final int slot;
    private final EntityDimensions dimensions;

    public KrakenPart(Kraken parent, int slot, float size) {
        super(parent);
        this.slot = slot;
        this.dimensions = EntityDimensions.scalable(size, size);
        this.refreshDimensions();
    }

    public boolean isBeak() {
        return this.slot == 0;
    }

    /** The tentacle this part belongs to (0..7), or -1 for the beak. */
    public int tentacle() {
        if (this.slot == 0) {
            return -1;
        }
        return this.slot <= TentacleGeometry.TENTACLES ? this.slot - 1 : this.slot - 1 - TentacleGeometry.TENTACLES;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved() && this.getParent().isAlive();
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        return !this.isInvulnerableTo(source) && this.getParent().hurtPart(this, source, amount);
    }

    @Override
    public boolean is(@NotNull Entity entity) {
        return this == entity || this.getParent() == entity;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public @NotNull EntityDimensions getDimensions(@NotNull Pose pose) {
        return this.dimensions;
    }

    /** Moves the hitbox so that it is centred on {@code centre}. */
    public void placeAt(Vec3 centre) {
        this.xo = this.xOld = this.getX();
        this.yo = this.yOld = this.getY();
        this.zo = this.zOld = this.getZ();
        this.setPos(centre.x, centre.y - this.dimensions.height() / 2.0, centre.z);
    }

    public Vec3 centre() {
        return this.position().add(0.0, this.dimensions.height() / 2.0, 0.0);
    }
}
