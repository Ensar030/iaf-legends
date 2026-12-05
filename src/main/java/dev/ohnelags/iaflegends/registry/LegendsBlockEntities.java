package dev.ohnelags.iaflegends.registry;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.aeon.block.AeonEggBlock;
import dev.ohnelags.iaflegends.dread.portal.DreadPortalKeystoneBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class LegendsBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> REGISTRY = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, IafLegends.MOD_ID);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DreadPortalKeystoneBlockEntity>> DREAD_PORTAL_KEYSTONE =
            REGISTRY.register("dread_portal_keystone", () -> BlockEntityType.Builder
                    .of(DreadPortalKeystoneBlockEntity::new, LegendsBlocks.DREAD_PORTAL_KEYSTONE.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AeonEggBlock.Entity>> AEON_EGG =
            REGISTRY.register("aeon_egg", () -> BlockEntityType.Builder.of(AeonEggBlock.Entity::new, LegendsBlocks.AEON_EGG.get()).build(null));

    private LegendsBlockEntities() {
    }
}
