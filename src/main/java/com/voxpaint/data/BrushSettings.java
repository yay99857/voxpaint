package com.voxpaint.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.voxpaint.VoxPaintConfig;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * Stored on the Brush item stack: selected color (0 = Clear), display name, coat mode, and area radius.
 */
public record BrushSettings(int color, String colorName, boolean coatMode, int radius) {
    public static final BrushSettings DEFAULT = new BrushSettings(0xFF3A52C8, "Blue", false, 0);

    public static final Codec<BrushSettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("color", DEFAULT.color).forGetter(BrushSettings::color),
            Codec.STRING.optionalFieldOf("name", DEFAULT.colorName).forGetter(BrushSettings::colorName),
            Codec.BOOL.optionalFieldOf("coat", false).forGetter(BrushSettings::coatMode),
            Codec.INT.optionalFieldOf("radius", 0).forGetter(BrushSettings::radius)
    ).apply(instance, BrushSettings::new));

    public static final StreamCodec<ByteBuf, BrushSettings> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, BrushSettings::color,
            ByteBufCodecs.STRING_UTF8, BrushSettings::colorName,
            ByteBufCodecs.BOOL, BrushSettings::coatMode,
            ByteBufCodecs.VAR_INT, BrushSettings::radius,
            BrushSettings::new
    );

    public BrushSettings clamped() {
        int clampedColor = color == 0 ? 0 : (0xFF000000 | (color & 0x00FFFFFF));
        String safeName = (colorName == null || colorName.isEmpty()) ? "Custom" : colorName;
        return new BrushSettings(clampedColor, safeName, coatMode, Mth.clamp(radius, 0, VoxPaintConfig.maxRadius()));
    }

    public BrushSettings withColor(int newColor, String newName) {
        return new BrushSettings(newColor, newName, coatMode, radius).clamped();
    }

    public BrushSettings withCoatMode(boolean newCoat) {
        return new BrushSettings(color, colorName, newCoat, radius).clamped();
    }

    public BrushSettings withRadius(int newRadius) {
        return new BrushSettings(color, colorName, coatMode, newRadius).clamped();
    }

    public boolean isClear() {
        return color == 0;
    }

    public int diameter() {
        return radius * 2 + 1;
    }
}
