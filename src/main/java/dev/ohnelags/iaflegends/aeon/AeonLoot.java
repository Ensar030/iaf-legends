package dev.ohnelags.iaflegends.aeon;

import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.registry.LegendsBlocks;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

/** What the Aeon Dragon leaves on the portal: the End of Eternity and an Aeon Egg. */
public final class AeonLoot {
    private AeonLoot() {
    }

    /** Remembers that the first Aeon Dragon has fallen (for the "first kill only" setting). */
    public static final class Progress extends SavedData {
        private boolean claimed;

        public static Progress load(CompoundTag tag, HolderLookup.Provider provider) {
            Progress progress = new Progress();
            progress.claimed = tag.getBoolean("Claimed");
            return progress;
        }

        @Override
        public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider provider) {
            tag.putBoolean("Claimed", this.claimed);
            return tag;
        }

        public boolean claimed() {
            return this.claimed;
        }

        public void claim() {
            this.claimed = true;
            this.setDirty();
        }
    }

    public static Progress progress(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Progress::new, Progress::load, null), "iaf_legends_aeon");
    }

    /** True if this kill pays out: every kill, or only the first, as configured. */
    public static boolean pays(ServerLevel level) {
        return LegendsConfig.get(LegendsConfig.AEON_LOOT_EVERY_KILL) || !progress(level).claimed();
    }

    /** Called when the dragon of the fight has fallen, with the top of the portal's fountain. */
    public static void onKilled(ServerLevel level, BlockPos podium) {
        boolean pays = pays(level);
        progress(level).claim();
        if (!pays) {
            return;
        }
        // the vanilla dragon egg lies where the fight has just put it (once per world); ours takes its place
        BlockPos spot = level.getBlockState(podium.below()).is(net.minecraft.world.level.block.Blocks.DRAGON_EGG) ? podium.below() : podium;
        level.setBlockAndUpdate(spot, LegendsBlocks.AEON_EGG.get().defaultBlockState());
        ItemEntity artifact = new ItemEntity(level, podium.getX() + 0.5, podium.getY() + 3.0, podium.getZ() + 0.5,
                new ItemStack(LegendsItems.END_OF_ETERNITY.get()));
        artifact.setUnlimitedLifetime();
        artifact.setGlowingTag(true);
        artifact.setDeltaMovement(0.0, 0.1, 0.0);
        level.addFreshEntity(artifact);
    }
}
