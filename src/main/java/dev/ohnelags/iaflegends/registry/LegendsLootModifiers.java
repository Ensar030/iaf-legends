package dev.ohnelags.iaflegends.registry;

import com.mojang.serialization.MapCodec;
import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.dread.loot.LichStaffLootModifier;
import dev.ohnelags.iaflegends.dread.loot.PortalShardLootModifier;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class LegendsLootModifiers {
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> REGISTRY =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, IafLegends.MOD_ID);

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<LichStaffLootModifier>> LICH_STAFF =
            REGISTRY.register("lich_staff", () -> LichStaffLootModifier.CODEC);
    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<PortalShardLootModifier>> PORTAL_SHARD =
            REGISTRY.register("portal_shard", () -> PortalShardLootModifier.CODEC);

    private LegendsLootModifiers() {
    }
}
