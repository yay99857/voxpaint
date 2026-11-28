package com.voxpaint.network;

import com.voxpaint.VoxPaint;
import com.voxpaint.client.ClientPacketHandlers;
import com.voxpaint.data.ChunkSurfaceData;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/** Server -> Client: full surface map for a chunk when a player begins watching it. */
public record ChunkSurfacesSyncPayload(ChunkPos chunkPos, List<ChunkSurfaceData.Entry> entries) implements CustomPacketPayload {
    public static final Type<ChunkSurfacesSyncPayload> TYPE = new Type<>(VoxPaint.id("chunk_surfaces_sync"));
    public static final StreamCodec<ByteBuf, ChunkSurfacesSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ChunkPos.STREAM_CODEC, ChunkSurfacesSyncPayload::chunkPos,
            ChunkSurfaceData.Entry.STREAM_CODEC.apply(ByteBufCodecs.list()), ChunkSurfacesSyncPayload::entries,
            ChunkSurfacesSyncPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ChunkSurfacesSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientPacketHandlers.handleChunkSync(payload));
    }
}
