package com.voxpaint.client;

import com.voxpaint.data.BlockSurface;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import com.voxpaint.data.ChunkSurfaceData;

/**
 * Lock-free-read client cache of block surface customizations indexed by chunk long key.
 * Checked on every quad in {@link com.voxpaint.mixin.ModelBlockRendererMixin}, so untouched chunks exit in one map lookup.
 */
public final class ClientSurfaceCache {
    private static final ConcurrentHashMap<Long, Long2ObjectMap<BlockSurface>> CHUNKS = new ConcurrentHashMap<>();

    private ClientSurfaceCache() {
    }

    @Nullable
    public static BlockSurface get(BlockPos pos) {
        if (CHUNKS.isEmpty()) {
            return null;
        }
        long chunkKey = ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4);
        Long2ObjectMap<BlockSurface> map = CHUNKS.get(chunkKey);
        return map == null ? null : map.get(pos.asLong());
    }

    public static void put(BlockPos pos, BlockSurface surface) {
        long chunkKey = ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4);
        CHUNKS.compute(chunkKey, (k, existing) -> {
            if (surface == null || surface.isEmpty()) {
                if (existing == null) return null;
                Long2ObjectOpenHashMap<BlockSurface> copy = new Long2ObjectOpenHashMap<>(existing);
                copy.remove(pos.asLong());
                return copy.isEmpty() ? null : copy;
            }
            Long2ObjectOpenHashMap<BlockSurface> copy = existing == null
                    ? new Long2ObjectOpenHashMap<>()
                    : new Long2ObjectOpenHashMap<>(existing);
            copy.put(pos.asLong(), surface);
            return copy;
        });
    }

    public static void setChunk(ChunkPos chunkPos, List<ChunkSurfaceData.Entry> entries) {
        long chunkKey = chunkPos.pack();
        if (entries.isEmpty()) {
            CHUNKS.remove(chunkKey);
            return;
        }
        Long2ObjectOpenHashMap<BlockSurface> map = new Long2ObjectOpenHashMap<>(entries.size());
        for (ChunkSurfaceData.Entry e : entries) {
            if (e.surface() != null && !e.surface().isEmpty()) {
                map.put(e.pos(), e.surface());
            }
        }
        if (map.isEmpty()) {
            CHUNKS.remove(chunkKey);
        } else {
            CHUNKS.put(chunkKey, map);
        }
    }

    public static void clearChunk(ChunkPos chunkPos) {
        CHUNKS.remove(chunkPos.pack());
    }

    public static void clearAll() {
        CHUNKS.clear();
    }
}
