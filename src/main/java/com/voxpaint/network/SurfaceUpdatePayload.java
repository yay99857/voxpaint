package com.voxpaint.network;

import com.voxpaint.VoxPaint;
import com.voxpaint.client.ClientPacketHandlers;
import com.voxpaint.data.BlockSurface;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server -> Client: single block surface update. */
public record SurfaceUpdatePayload(BlockPos pos, BlockSurface surface) implements CustomPacketPayload {
    public static final Type<SurfaceUpdatePayload> TYPE = new Type<>(VoxPaint.id("surface_update"));
    public static final StreamCodec<ByteBuf, SurfaceUpdatePayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SurfaceUpdatePayload::pos,
            BlockSurface.STREAM_CODEC, SurfaceUpdatePayload::surface,
            SurfaceUpdatePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SurfaceUpdatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientPacketHandlers.handleSurfaceUpdate(payload));
    }
}
