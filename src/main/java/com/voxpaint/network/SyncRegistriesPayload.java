package com.voxpaint.network;

import com.voxpaint.VoxPaint;
import com.voxpaint.registry.PaintColor;
import com.voxpaint.registry.PaintPaletteRegistry;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

/** Server -> Client: syncs datapack-loaded palettes on join/reload. */
public record SyncRegistriesPayload(List<PaintColor> colors) implements CustomPacketPayload {
    public static final Type<SyncRegistriesPayload> TYPE = new Type<>(VoxPaint.id("sync_registries"));
    public static final StreamCodec<ByteBuf, SyncRegistriesPayload> STREAM_CODEC = StreamCodec.composite(
            PaintColor.STREAM_CODEC.apply(ByteBufCodecs.list()), SyncRegistriesPayload::colors,
            SyncRegistriesPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncRegistriesPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> PaintPaletteRegistry.applyNetworkSync(payload.colors()));
    }
}
