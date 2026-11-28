package com.voxpaint.client;

import com.voxpaint.data.ChunkSurfaceData;
import com.voxpaint.network.ChunkSurfacesClearPayload;
import com.voxpaint.network.ChunkSurfacesSyncPayload;
import com.voxpaint.network.SurfaceUpdatePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;

import java.util.HashSet;
import java.util.Set;

/**
 * Client-only packet handlers separated from payload records to keep dedicated servers safe.
 */
public final class ClientPacketHandlers {
    private ClientPacketHandlers() {
    }

    public static void handleSurfaceUpdate(SurfaceUpdatePayload payload) {
        BlockPos pos = payload.pos();
        ClientSurfaceCache.put(pos, payload.surface());
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            level.setSectionDirtyWithNeighbors(
                    SectionPos.blockToSectionCoord(pos.getX()),
                    SectionPos.blockToSectionCoord(pos.getY()),
                    SectionPos.blockToSectionCoord(pos.getZ())
            );
        }
    }

    public static void handleChunkSync(ChunkSurfacesSyncPayload payload) {
        ClientSurfaceCache.setChunk(payload.chunkPos(), payload.entries());
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && !payload.entries().isEmpty()) {
            Set<Integer> sectionYs = new HashSet<>();
            for (ChunkSurfaceData.Entry entry : payload.entries()) {
                sectionYs.add(SectionPos.blockToSectionCoord(BlockPos.getY(entry.pos())));
            }
            int cx = payload.chunkPos().x();
            int cz = payload.chunkPos().z();
            for (int sy : sectionYs) {
                level.setSectionDirtyWithNeighbors(cx, sy, cz);
            }
        }
    }

    public static void handleChunkClear(ChunkSurfacesClearPayload payload) {
        ClientSurfaceCache.clearChunk(payload.chunkPos());
    }
}
