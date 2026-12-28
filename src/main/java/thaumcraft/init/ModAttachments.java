package thaumcraft.init;

import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import thaumcraft.Thaumcraft;
import thaumcraft.common.lib.capabilities.PlayerKnowledge;
import thaumcraft.common.lib.capabilities.PlayerWarp;

import java.util.function.Supplier;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Thaumcraft.MODID);

    public static final Supplier<AttachmentType<PlayerKnowledge.DefaultImpl>> KNOWLEDGE =
            ATTACHMENT_TYPES.register("knowledge", () -> AttachmentType.serializable(PlayerKnowledge.DefaultImpl::new)
                    .copyOnDeath()
                    .build());

    public static final Supplier<AttachmentType<PlayerWarp.DefaultImpl>> WARP =
            ATTACHMENT_TYPES.register("warp", () -> AttachmentType.serializable(PlayerWarp.DefaultImpl::new)
                    .copyOnDeath()
                    .build());

    private ModAttachments() {
    }
}
