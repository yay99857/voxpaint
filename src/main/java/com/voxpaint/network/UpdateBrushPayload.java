package com.voxpaint.network;

import com.voxpaint.ModComponents;
import com.voxpaint.VoxPaint;
import com.voxpaint.data.BrushSettings;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client -> Server: updates the held Brush's selected color, coat mode, and area radius. */
public record UpdateBrushPayload(boolean mainHand, BrushSettings settings) implements CustomPacketPayload {
    public static final Type<UpdateBrushPayload> TYPE = new Type<>(VoxPaint.id("update_brush"));
    public static final StreamCodec<ByteBuf, UpdateBrushPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, UpdateBrushPayload::mainHand,
            BrushSettings.STREAM_CODEC, UpdateBrushPayload::settings,
            UpdateBrushPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(UpdateBrushPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            InteractionHand hand = payload.mainHand() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
            ItemStack stack = context.player().getItemInHand(hand);
            if (stack.is(VoxPaint.BRUSH.get())) {
                stack.set(ModComponents.BRUSH_SETTINGS.get(), payload.settings().clamped());
            }
        });
    }
}
