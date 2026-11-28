package com.voxpaint.world;

import com.voxpaint.ModAttachments;
import com.voxpaint.VoxPaintConfig;
import com.voxpaint.data.BlockSurface;
import com.voxpaint.data.ChunkSurfaceData;
import com.voxpaint.network.SurfaceUpdatePayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Authoritative chunk-attachment storage and client sync for block paint surfaces.
 */
public final class SurfaceManager {
    private SurfaceManager() {
    }

    public static BlockSurface getSurface(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return BlockSurface.EMPTY;
        }
        LevelChunk chunk = level.getChunkAt(pos);
        ChunkSurfaceData data = chunk.getExistingDataOrNull(ModAttachments.CHUNK_SURFACES);
        if (data == null) {
            return BlockSurface.EMPTY;
        }
        BlockSurface surface = data.get(pos);
        return surface == null ? BlockSurface.EMPTY : surface;
    }

    public static void setSurface(Level level, BlockPos pos, @Nullable BlockSurface surface) {
        if (!(level instanceof ServerLevel serverLevel) || !level.isLoaded(pos)) {
            return;
        }
        LevelChunk chunk = serverLevel.getChunkAt(pos);
        BlockSurface normalized = (surface == null || surface.isEmpty()) ? BlockSurface.EMPTY : surface;

        if (normalized.isEmpty()) {
            ChunkSurfaceData data = chunk.getExistingDataOrNull(ModAttachments.CHUNK_SURFACES);
            if (data == null || !data.clear(pos)) {
                return;
            }
            chunk.markUnsaved();
            PacketDistributor.sendToPlayersTrackingChunk(serverLevel, chunk.getPos(),
                    new SurfaceUpdatePayload(pos.immutable(), BlockSurface.EMPTY));
            return;
        }

        ChunkSurfaceData data = chunk.getData(ModAttachments.CHUNK_SURFACES);
        BlockSurface prev = data.get(pos);
        if (normalized.equals(prev)) {
            return;
        }
        data.set(pos, normalized);
        chunk.markUnsaved();
        PacketDistributor.sendToPlayersTrackingChunk(serverLevel, chunk.getPos(),
                new SurfaceUpdatePayload(pos.immutable(), normalized));
    }

    public static boolean clearSurface(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel serverLevel) || !level.isLoaded(pos)) {
            return false;
        }
        LevelChunk chunk = serverLevel.getChunkAt(pos);
        ChunkSurfaceData data = chunk.getExistingDataOrNull(ModAttachments.CHUNK_SURFACES);
        if (data == null || !data.clear(pos)) {
            return false;
        }
        chunk.markUnsaved();
        PacketDistributor.sendToPlayersTrackingChunk(serverLevel, chunk.getPos(),
                new SurfaceUpdatePayload(pos.immutable(), BlockSurface.EMPTY));
        return true;
    }

    /**
     * Clears any surface entry directly on {@code chunk} when a block is removed or replaced with air.
     */
    public static void onBlockRemoved(ServerLevel level, LevelChunk chunk, BlockPos pos) {
        ChunkSurfaceData data = chunk.getExistingDataOrNull(ModAttachments.CHUNK_SURFACES);
        if (data != null && data.clear(pos)) {
            chunk.markUnsaved();
            PacketDistributor.sendToPlayersTrackingChunk(level, chunk.getPos(),
                    new SurfaceUpdatePayload(pos.immutable(), BlockSurface.EMPTY));
        }
    }

    /**
     * Collects eligible target positions in a square plane perpendicular to {@code clickedFace},
     * optionally pairing multi-block plants/doors/beds.
     */
    public static List<BlockPos> collectTargetPositions(Level level, BlockPos center, Direction clickedFace, int radius,
                                                        Predicate<BlockPos> filter) {
        Set<BlockPos> result = new LinkedHashSet<>();
        int r = Math.max(0, Math.min(radius, VoxPaintConfig.maxRadius()));
        Direction.Axis axis = clickedFace.getAxis();

        for (int a = -r; a <= r; a++) {
            for (int b = -r; b <= r; b++) {
                BlockPos target = switch (axis) {
                    case Y -> center.offset(a, 0, b);
                    case X -> center.offset(0, a, b);
                    case Z -> center.offset(a, b, 0);
                };
                if (!level.isLoaded(target) || !filter.test(target)) {
                    continue;
                }
                result.add(target.immutable());
                if (VoxPaintConfig.paintDoubleBlocks()) {
                    BlockPos twin = findDoubleTwin(level, target);
                    if (twin != null && level.isLoaded(twin) && filter.test(twin)) {
                        result.add(twin.immutable());
                    }
                }
            }
        }
        return new ArrayList<>(result);
    }

    public static void applyToolDurability(ItemStack stack, Player player, InteractionHand hand, int amount, int maxDurability) {
        if (player.isCreative() || maxDurability <= 0 || amount <= 0) {
            return;
        }
        if (!Integer.valueOf(maxDurability).equals(stack.get(DataComponents.MAX_DAMAGE))) {
            stack.set(DataComponents.MAX_DAMAGE, maxDurability);
        }
        if (!stack.has(DataComponents.DAMAGE)) {
            stack.set(DataComponents.DAMAGE, 0);
        }
        EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
        stack.hurtAndBreak(amount, player, slot);
    }

    @Nullable
    private static BlockPos findDoubleTwin(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                && (state.getBlock() instanceof DoublePlantBlock || state.getBlock() instanceof DoorBlock)) {
            DoubleBlockHalf half = state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF);
            BlockPos other = half == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
            if (level.getBlockState(other).is(state.getBlock())) {
                return other;
            }
        }
        if (state.hasProperty(BlockStateProperties.BED_PART) && state.getBlock() instanceof BedBlock) {
            BedPart part = state.getValue(BlockStateProperties.BED_PART);
            Direction facing = state.getValue(BedBlock.FACING);
            BlockPos other = part == BedPart.HEAD ? pos.relative(facing.getOpposite()) : pos.relative(facing);
            if (level.getBlockState(other).is(state.getBlock())) {
                return other;
            }
        }
        return null;
    }
}
