package com.voxpaint.registry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * A color entry on the Brush radial wheel.
 *
 * @param id      Unique identifier (e.g. {@code voxpaint:brown}).
 * @param name    Display name shown at the top of the radial wheel.
 * @param color   ARGB color {@code 0xFFRRGGBB}.
 * @param ring    0 = inner ring (neutrals/accents), 1 = outer ring (vivid spectrum).
 * @param order   Sort order within the ring.
 * @param dyeItem Optional item/dye ID used when {@code consumeDyes = true}.
 */
public record PaintColor(Identifier id, String name, int color, int ring, int order, @Nullable Identifier dyeItem) {
    public static final Codec<PaintColor> JSON_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("name").forGetter(PaintColor::name),
            Codec.STRING.fieldOf("hex").forGetter(c -> String.format("#%06X", c.color & 0x00FFFFFF)),
            Codec.INT.optionalFieldOf("ring", 1).forGetter(PaintColor::ring),
            Codec.INT.optionalFieldOf("order", 100).forGetter(PaintColor::order),
            Identifier.CODEC.optionalFieldOf("dye").forGetter(c -> Optional.ofNullable(c.dyeItem))
    ).apply(instance, (name, hex, ring, order, dye) ->
            new PaintColor(Identifier.fromNamespaceAndPath("voxpaint", "custom"), name, parseHex(hex), ring, order, dye.orElse(null))));

    public static final StreamCodec<ByteBuf, PaintColor> STREAM_CODEC = StreamCodec.composite(
            Identifier.STREAM_CODEC, PaintColor::id,
            ByteBufCodecs.STRING_UTF8, PaintColor::name,
            ByteBufCodecs.INT, PaintColor::color,
            ByteBufCodecs.VAR_INT, PaintColor::ring,
            ByteBufCodecs.VAR_INT, PaintColor::order,
            ByteBufCodecs.optional(Identifier.STREAM_CODEC), c -> Optional.ofNullable(c.dyeItem),
            (id, name, color, ring, order, dye) -> new PaintColor(id, name, color, ring, order, dye.orElse(null))
    );

    public PaintColor withId(Identifier actualId) {
        return new PaintColor(actualId, name, 0xFF000000 | (color & 0x00FFFFFF), ring, order, dyeItem);
    }

    public static int parseHex(String hex) {
        String clean = hex.startsWith("#") ? hex.substring(1) : hex;
        if (clean.length() > 6) {
            clean = clean.substring(clean.length() - 6);
        }
        return 0xFF000000 | Integer.parseInt(clean, 16);
    }
}
