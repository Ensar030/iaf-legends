package dev.ohnelags.iaflegends.dread.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.ohnelags.iaflegends.config.LegendsConfig;
import dev.ohnelags.iaflegends.registry.LegendsItems;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

/**
 * Adds a Dread Portal Shard to mausoleum chests, at most two per mausoleum (see {@link PortalShardData}).
 * Chests filled outside a real mausoleum (e.g. with /loot or a placed chest) never get one.
 */
public class PortalShardLootModifier extends LootModifier {
    public static final MapCodec<PortalShardLootModifier> CODEC = RecordCodecBuilder.mapCodec(inst -> codecStart(inst).apply(inst, PortalShardLootModifier::new));
    public static final ResourceKey<Structure> MAUSOLEUM = ResourceKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath("iceandfire", "mausoleum"));

    public PortalShardLootModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(@NotNull ObjectArrayList<ItemStack> loot, @NotNull LootContext context) {
        if (!LegendsConfig.DREAD_ENABLED.get()) {
            return loot;
        }
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        ServerLevel level = context.getLevel();
        if (origin == null) {
            return loot;
        }
        StructureStart start = mausoleumAt(level, BlockPos.containing(origin));
        if (start == null) {
            return loot;
        }
        if (PortalShardData.get(level).rollChest(start.getChunkPos().toLong(), context.getRandom(),
                LegendsConfig.PORTAL_SHARD_FIRST_CHANCE.get(), LegendsConfig.PORTAL_SHARD_SECOND_CHANCE.get())) {
            loot.add(new ItemStack(LegendsItems.DREAD_PORTAL_SHARD.get()));
        }
        return loot;
    }

    public static StructureStart mausoleumAt(ServerLevel level, BlockPos pos) {
        Structure structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(MAUSOLEUM);
        if (structure == null) {
            return null;
        }
        StructureStart start = level.structureManager().getStructureWithPieceAt(pos, structure);
        return start.isValid() ? start : null;
    }

    @Override
    public @NotNull MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
