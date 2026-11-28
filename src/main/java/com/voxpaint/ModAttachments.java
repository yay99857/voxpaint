package com.voxpaint;

import com.voxpaint.data.ChunkSurfaceData;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, VoxPaint.MOD_ID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ChunkSurfaceData>> CHUNK_SURFACES =
            ATTACHMENTS.register("chunk_surfaces", () -> AttachmentType.builder(ChunkSurfaceData::new)
                    .serialize(ChunkSurfaceData.MAP_CODEC, data -> !data.isEmpty())
                    .build());

    private ModAttachments() {
    }
}
