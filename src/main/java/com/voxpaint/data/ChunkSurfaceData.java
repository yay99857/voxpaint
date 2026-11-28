package com.voxpaint.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Chunk attachment payload storing customized {@link BlockSurface} entries keyed by {@link BlockPos#asLong()}.
 */
public final class ChunkSurfaceData {
    public record Entry(long pos, BlockSurface surface) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.fieldOf("pos").forGetter(Entry::pos),
                BlockSurface.CODEC.fieldOf("surface").forGetter(Entry::surface)
        ).apply(instance, Entry::new));

        public static final StreamCodec<ByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_LONG, Entry::pos,
                BlockSurface.STREAM_CODEC, Entry::surface,
                Entry::new
        );
    }

    public static final MapCodec<ChunkSurfaceData> MAP_CODEC = Entry.CODEC.listOf()
            .optionalFieldOf("entries", List.of())
            .xmap(ChunkSurfaceData::fromEntries, ChunkSurfaceData::toEntries);

    private final Long2ObjectOpenHashMap<BlockSurface> surfaces = new Long2ObjectOpenHashMap<>();

    public ChunkSurfaceData() {
    }

    private static ChunkSurfaceData fromEntries(List<Entry> entries) {
        ChunkSurfaceData data = new ChunkSurfaceData();
        for (Entry e : entries) {
            if (e.surface() != null && !e.surface().isEmpty()) {
                data.surfaces.put(e.pos(), e.surface());
            }
        }
        return data;
    }

    public List<Entry> toEntries() {
        List<Entry> list = new ArrayList<>(surfaces.size());
        for (Long2ObjectMap.Entry<BlockSurface> e : surfaces.long2ObjectEntrySet()) {
            list.add(new Entry(e.getLongKey(), e.getValue()));
        }
        return list;
    }

    @Nullable
    public BlockSurface get(BlockPos pos) {
        return surfaces.get(pos.asLong());
    }

    public void set(BlockPos pos, @Nullable BlockSurface surface) {
        long key = pos.asLong();
        if (surface == null || surface.isEmpty()) {
            surfaces.remove(key);
        } else {
            surfaces.put(key, surface);
        }
    }

    public boolean clear(BlockPos pos) {
        return surfaces.remove(pos.asLong()) != null;
    }

    public boolean isEmpty() {
        return surfaces.isEmpty();
    }

    public int size() {
        return surfaces.size();
    }

    public Long2ObjectOpenHashMap<BlockSurface> copyMap() {
        return new Long2ObjectOpenHashMap<>(surfaces);
    }
}
