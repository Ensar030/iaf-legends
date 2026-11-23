package dev.ohnelags.iaflegends.dread.portal;

import dev.ohnelags.iaflegends.registry.LegendsBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Remembers the keystone of the portal on the other side, so both portals stay paired. */
public class DreadPortalKeystoneBlockEntity extends BlockEntity {
    @Nullable
    private ResourceKey<Level> linkedLevel;
    @Nullable
    private BlockPos linkedKeystone;

    public DreadPortalKeystoneBlockEntity(BlockPos pos, BlockState state) {
        super(LegendsBlockEntities.DREAD_PORTAL_KEYSTONE.get(), pos, state);
    }

    public void link(ResourceKey<Level> level, BlockPos keystone) {
        this.linkedLevel = level;
        this.linkedKeystone = keystone.immutable();
        this.setChanged();
    }

    @Nullable
    public ResourceKey<Level> getLinkedLevel() {
        return this.linkedLevel;
    }

    @Nullable
    public BlockPos getLinkedKeystone() {
        return this.linkedKeystone;
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        if (this.linkedLevel != null && this.linkedKeystone != null) {
            tag.putString("LinkedLevel", this.linkedLevel.location().toString());
            tag.put("LinkedKeystone", NbtUtils.writeBlockPos(this.linkedKeystone));
        }
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("LinkedLevel")) {
            this.linkedLevel = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(tag.getString("LinkedLevel")));
            this.linkedKeystone = NbtUtils.readBlockPos(tag, "LinkedKeystone").orElse(null);
        }
    }
}
