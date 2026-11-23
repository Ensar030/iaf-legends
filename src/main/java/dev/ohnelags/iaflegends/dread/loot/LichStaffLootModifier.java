package dev.ohnelags.iaflegends.dread.loot;

import com.iafenvoy.iceandfire.registry.IafItems;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.ohnelags.iaflegends.config.LegendsConfig;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

/** Liches killed by a player drop their staff (Ice and Fire CE registers the Lich Staff but never drops it). */
public class LichStaffLootModifier extends LootModifier {
    public static final MapCodec<LichStaffLootModifier> CODEC = RecordCodecBuilder.mapCodec(inst -> codecStart(inst).apply(inst, LichStaffLootModifier::new));

    public LichStaffLootModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(@NotNull ObjectArrayList<ItemStack> loot, @NotNull LootContext context) {
        if (LegendsConfig.DREAD_ENABLED.get() && context.getRandom().nextDouble() < LegendsConfig.LICH_STAFF_CHANCE.get()) {
            loot.add(new ItemStack(IafItems.LICH_STAFF.get()));
        }
        return loot;
    }

    @Override
    public @NotNull MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
