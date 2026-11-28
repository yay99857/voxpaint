package com.voxpaint.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Per-block paint customization stored in a chunk attachment and optionally on picked/dropped BlockItems.
 *
 * @param paintColor 0 if unpainted, otherwise 0xFFRRGGBB.
 * @param coatMode   false = tint the block's original texture; true = replace with solid paint coat.
 */
public record BlockSurface(int paintColor, boolean coatMode) {
    public static final BlockSurface EMPTY = new BlockSurface(0, false);

    public static final Codec<BlockSurface> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("paint", 0).forGetter(BlockSurface::paintColor),
            Codec.BOOL.optionalFieldOf("coat", false).forGetter(BlockSurface::coatMode)
    ).apply(instance, BlockSurface::new));

    public static final StreamCodec<ByteBuf, BlockSurface> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, BlockSurface::paintColor,
            ByteBufCodecs.BOOL, BlockSurface::coatMode,
            BlockSurface::new
    );

    public boolean isEmpty() {
        return !hasPaint();
    }

    public boolean hasPaint() {
        return (paintColor & 0x00FFFFFF) != 0 || (paintColor >>> 24) != 0;
    }

    public BlockSurface withPaint(int color, boolean coat) {
        if (color == 0) {
            return EMPTY;
        }
        return new BlockSurface(0xFF000000 | (color & 0x00FFFFFF), coat);
    }

    public BlockSurface withoutPaint() {
        return EMPTY;
    }

    public String formatHex() {
        return String.format("#%06X", paintColor & 0x00FFFFFF);
    }
}
