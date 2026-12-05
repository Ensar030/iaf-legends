package dev.ohnelags.iaflegends.registry;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.dread.staff.QueenStaff;
import dev.ohnelags.iaflegends.werewolf.Lycanthropy;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class LegendsAttachments {
    public static final DeferredRegister<AttachmentType<?>> REGISTRY = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, IafLegends.MOD_ID);

    /** What the player is doing with the Staff of the Dreaded Queen right now. Not saved, separate on client and server. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<QueenStaff.State>> STAFF_STATE =
            REGISTRY.register("staff_state", () -> AttachmentType.builder(QueenStaff.State::new).build());

    /** The werewolf curse of a player. Saved, kept through death (a silver death cures it), synced to everyone who sees the player. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Lycanthropy>> LYCANTHROPY =
            REGISTRY.register("lycanthropy", () -> AttachmentType.builder(() -> Lycanthropy.NONE)
                    .serialize(Lycanthropy.CODEC)
                    .sync((holder, to) -> !(to instanceof net.neoforged.neoforge.common.util.FakePlayer), Lycanthropy.STREAM_CODEC)
                    .copyOnDeath()
                    .build());

    /** The game mode a player had before the ghost flight or the free camera put them into spectator mode (-1: none). Saved, so a crash cannot strand them. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> SAVED_MODE =
            REGISTRY.register("saved_mode", () -> AttachmentType.builder(() -> -1).serialize(com.mojang.serialization.Codec.INT).build());

    /** The flying speed a player had before a free camera sped it up (-1: none). Saved with the game mode. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Float>> SAVED_FLY_SPEED =
            REGISTRY.register("saved_fly_speed", () -> AttachmentType.builder(() -> -1.0F).serialize(com.mojang.serialization.Codec.FLOAT).build());

    private LegendsAttachments() {
    }
}
