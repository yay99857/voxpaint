package com.voxpaint.network;

import com.voxpaint.VoxPaint;
import com.voxpaint.client.ClientPacketHandlers;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server -> Client: clears cached surface data when a player stops watching a chunk. */
public record ChunkSurfacesClearPayload(ChunkPos chunkPos) implements CustomPacketPayload {
    public static final Type<ChunkSurfacesClearPayload> TYPE = new Type<>(VoxPaint.id("chunk_surfaces_clear"));
    public static final StreamCodec<ByteBuf, ChunkSurfacesClearPayload> STREAM_CODEC = StreamCodec.composite(
            ChunkPos.STREAM_CODEC, ChunkSurfacesClearPayload::chunkPos,
            ChunkSurfacesClearPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ChunkSurfacesClearPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientPacketHandlers.handleChunkClear(payload));
    }
}
