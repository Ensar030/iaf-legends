package dev.ohnelags.iaflegends.dread.loot;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

/**
 * Per level: how many Dread Portal Shards each mausoleum still hides and has already given out.
 * <p>
 * The first time a chest of a mausoleum is opened, the mausoleum rolls how many shards it hides:
 * a first one with a fairly high chance, a second one with a very small chance - never more than two.
 * Each opened chest then holds one of the remaining shards with {@link #PER_CHEST_CHANCE}.
 */
public class PortalShardData extends SavedData {
    public static final String NAME = "iaf_legends_portal_shards";
    public static final int MAX_PER_STRUCTURE = 2;
    /** A mausoleum has 17 chests, so a hidden shard is found in practically every fully looted mausoleum. */
    public static final double PER_CHEST_CHANCE = 0.3;

    private final Long2ObjectOpenHashMap<int[]> structures = new Long2ObjectOpenHashMap<>();

    public static PortalShardData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(PortalShardData::new, PortalShardData::load, null), NAME);
    }

    /** Returns true if the chest being filled in the given mausoleum gets a shard. */
    public boolean rollChest(long structureKey, RandomSource random, double firstChance, double secondChance) {
        int[] state = this.structures.computeIfAbsent(structureKey, k -> {
            int hidden = 0;
            if (random.nextDouble() < firstChance) {
                hidden = 1;
                if (random.nextDouble() < secondChance) {
                    hidden = 2;
                }
            }
            this.setDirty();
            return new int[]{hidden, 0};
        });
        if (state[0] > 0 && state[1] < MAX_PER_STRUCTURE && random.nextDouble() < PER_CHEST_CHANCE) {
            state[0]--;
            state[1]++;
            this.setDirty();
            return true;
        }
        return false;
    }

    public int given(long structureKey) {
        int[] state = this.structures.get(structureKey);
        return state == null ? 0 : state[1];
    }

    public int hidden(long structureKey) {
        int[] state = this.structures.get(structureKey);
        return state == null ? 0 : state[0];
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        ListTag list = new ListTag();
        this.structures.long2ObjectEntrySet().forEach(e -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong("Structure", e.getLongKey());
            entry.putInt("Hidden", e.getValue()[0]);
            entry.putInt("Given", e.getValue()[1]);
            list.add(entry);
        });
        tag.put("Mausoleums", list);
        return tag;
    }

    private static PortalShardData load(CompoundTag tag, HolderLookup.Provider registries) {
        PortalShardData data = new PortalShardData();
        for (Tag t : tag.getList("Mausoleums", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) t;
            data.structures.put(entry.getLong("Structure"), new int[]{entry.getInt("Hidden"), entry.getInt("Given")});
        }
        return data;
    }
}
