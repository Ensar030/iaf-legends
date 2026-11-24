package dev.ohnelags.iaflegends.registry;

import com.mojang.serialization.Codec;
import dev.ohnelags.iaflegends.IafLegends;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class LegendsDataComponents {
    public static final DeferredRegister.DataComponents REGISTRY = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, IafLegends.MOD_ID);

    /** Stamina of the Staff of the Dreaded Queen (missing = full). Saved with the item and synced to the client for its bar. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> STAFF_STAMINA =
            REGISTRY.registerComponentType("staff_stamina", builder -> builder.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    private LegendsDataComponents() {
    }
}
