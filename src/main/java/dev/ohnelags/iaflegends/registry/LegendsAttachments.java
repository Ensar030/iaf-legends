package dev.ohnelags.iaflegends.registry;

import dev.ohnelags.iaflegends.IafLegends;
import dev.ohnelags.iaflegends.dread.staff.QueenStaff;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class LegendsAttachments {
    public static final DeferredRegister<AttachmentType<?>> REGISTRY = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, IafLegends.MOD_ID);

    /** What the player is doing with the Staff of the Dreaded Queen right now. Not saved, separate on client and server. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<QueenStaff.State>> STAFF_STATE =
            REGISTRY.register("staff_state", () -> AttachmentType.builder(QueenStaff.State::new).build());

    private LegendsAttachments() {
    }
}
