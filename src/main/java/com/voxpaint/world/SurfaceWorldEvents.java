package com.voxpaint.world;

import com.voxpaint.ModAttachments;
import com.voxpaint.ModComponents;
import com.voxpaint.VoxPaint;
import com.voxpaint.VoxPaintConfig;
import com.voxpaint.data.BlockSurface;
import com.voxpaint.data.ChunkSurfaceData;
import com.voxpaint.network.ChunkSurfacesClearPayload;
import com.voxpaint.network.ChunkSurfacesSyncPayload;
import com.voxpaint.network.SyncRegistriesPayload;
import com.voxpaint.registry.PaintPaletteRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Syncs chunk surfaces to watching players, preserves surfaces on drops, and loads datapack palettes.
 */
@EventBusSubscriber(modid = VoxPaint.MOD_ID)
public final class SurfaceWorldEvents {
    private record PendingKey(ResourceKey<Level> dimension, long pos) {
    }

    private static final Map<PendingKey, BlockSurface> PENDING_BREAKS = new ConcurrentHashMap<>();

    private SurfaceWorldEvents() {
    }

    @SubscribeEvent
    static void onAddReloadListeners(AddServerReloadListenersEvent event) {
        event.addListener(VoxPaint.id("palettes"), PaintPaletteRegistry.reloadListener());
    }

    @SubscribeEvent
    static void onDatapackSync(OnDatapackSyncEvent event) {
        SyncRegistriesPayload payload = new SyncRegistriesPayload(PaintPaletteRegistry.all());
        ServerPlayer player = event.getPlayer();
        if (player != null) {
            PacketDistributor.sendToPlayer(player, payload);
        } else {
            PacketDistributor.sendToAllPlayers(payload);
        }
    }

    @SubscribeEvent
    static void onChunkWatchSent(ChunkWatchEvent.Sent event) {
        LevelChunk chunk = event.getChunk();
        ChunkSurfaceData data = chunk.getExistingDataOrNull(ModAttachments.CHUNK_SURFACES);
        if (data != null && !data.isEmpty()) {
            List<ChunkSurfaceData.Entry> entries = data.toEntries();
            PacketDistributor.sendToPlayer(event.getPlayer(), new ChunkSurfacesSyncPayload(chunk.getPos(), entries));
        }
    }

    @SubscribeEvent
    static void onChunkUnWatch(ChunkWatchEvent.UnWatch event) {
        PacketDistributor.sendToPlayer(event.getPlayer(), new ChunkSurfacesClearPayload(event.getPos()));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onBreakBlock(BreakBlockEvent event) {
        if (event.isCanceled() || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockPos pos = event.getPos();
        BlockSurface surface = SurfaceManager.getSurface(level, pos);
        if (!surface.isEmpty()) {
            PENDING_BREAKS.put(new PendingKey(level.dimension(), pos.asLong()), surface);
        }
    }

    @SubscribeEvent
    static void onBlockDrops(BlockDropsEvent event) {
        ServerLevel level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockSurface surface = PENDING_BREAKS.remove(new PendingKey(level.dimension(), pos.asLong()));
        if (surface == null) {
            surface = SurfaceManager.getSurface(level, pos);
        }
        if (surface.isEmpty()) {
            return;
        }

        // Always clear from chunk when block is broken
        SurfaceManager.clearSurface(level, pos);

        if (!shouldPreserve(level, event.getTool())) {
            return;
        }

        for (ItemEntity entity : event.getDrops()) {
            ItemStack stack = entity.getItem();
            if (stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() == event.getState().getBlock()) {
                stack.set(ModComponents.BLOCK_SURFACE.get(), surface);
            }
        }
    }

    private static boolean shouldPreserve(ServerLevel level, ItemStack tool) {
        return switch (VoxPaintConfig.preserveOnBreak()) {
            case ALWAYS -> true;
            case NEVER -> false;
            case SILK_TOUCH_ONLY -> {
                var silkHolder = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.SILK_TOUCH);
                yield silkHolder.map(h -> tool.getEnchantmentLevel(h) > 0).orElse(false);
            }
        };
    }
}
