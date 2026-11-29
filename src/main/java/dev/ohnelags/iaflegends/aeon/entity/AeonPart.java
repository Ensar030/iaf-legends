package dev.ohnelags.iaflegends.aeon.entity;

import dev.ohnelags.iaflegends.aeon.AeonGeometry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.jetbrains.annotations.NotNull;

/** A hitbox of the Aeon Dragon. Never added to the level; every hit goes to the dragon. */
public class AeonPart extends PartEntity<AeonDragon> {
    private final int slot;
    private final EntityDimensions dimensions;

    public AeonPart(AeonDragon parent, int slot) {
        super(parent);
        this.slot = slot;
        float size = AeonGeometry.SIZES[slot];
        this.dimensions = EntityDimensions.scalable(size, size);
        this.refreshDimensions();
    }

    public int slot() {
        return this.slot;
    }

    public boolean isHead() {
        return this.slot == AeonGeometry.HEAD;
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
