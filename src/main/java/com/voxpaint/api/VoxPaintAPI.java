package com.voxpaint.api;

import com.voxpaint.ModTags;
import com.voxpaint.data.BlockSurface;
import com.voxpaint.registry.PaintColor;
import com.voxpaint.registry.PaintPaletteRegistry;
import com.voxpaint.world.SurfaceManager;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import org.jspecify.annotations.Nullable;

/**
 * Public API for addons and companion mods to inspect, apply, or extend VoxPaint colors and block surfaces.
 */
public final class VoxPaintAPI {
    private VoxPaintAPI() {
    }

    /** Returns the surface customization at {@code pos}, or {@link BlockSurface#EMPTY} if none. */
    public static BlockSurface getSurface(Level level, BlockPos pos) {
        return SurfaceManager.getSurface(level, pos);
    }

    /** Directly sets (or clears when empty) the surface customization at {@code pos} on the server and syncs clients. */
    public static void setSurface(Level level, BlockPos pos, @Nullable BlockSurface surface) {
        SurfaceManager.setSurface(level, pos, surface);
    }

    /** Removes paint from {@code pos}. */
    public static boolean clearSurface(Level level, BlockPos pos) {
        return SurfaceManager.clearSurface(level, pos);
    }

    /**
     * Checks whether a block can be painted. True for virtually every vanilla or modded block
     * (including grass, flowers, leaves, stairs, slabs, and BlockEntities), except air, pure fluids,
     * and blocks in {@code #voxpaint:unpaintable}.
     */
    public static boolean canPaint(Level level, BlockPos pos, BlockState state) {
        if (state.isAir()) return false;
        if (!state.getFluidState().isEmpty() && state.getRenderShape() == RenderShape.INVISIBLE) return false;
        return !state.is(ModTags.Blocks.UNPAINTABLE);
    }

    /**
     * Attempts to paint (or clear paint when {@code color == 0}) the block at {@code pos}.
     * Fires {@link BlockPaintEvent} and syncs to tracking clients if changed.
     */
    public static boolean paintBlock(Level level, BlockPos pos, @Nullable Player player, int color, boolean coatMode) {
        BlockState state = level.getBlockState(pos);
        if (!canPaint(level, pos, state)) return false;

        BlockPaintEvent event = new BlockPaintEvent(level, pos, state, player, color, coatMode);
        if (NeoForge.EVENT_BUS.post(event).isCanceled()) return false;

        BlockSurface current = SurfaceManager.getSurface(level, pos);
        BlockSurface next = event.getColor() == 0
                ? current.withoutPaint()
                : current.withPaint(event.getColor(), event.isCoatMode());
        if (next.equals(current)) return false;

        SurfaceManager.setSurface(level, pos, next);
        return true;
    }

    /** Registers a programmatic paint color (preserved across resource/datapack reloads). */
    public static void registerColor(PaintColor color) {
        PaintPaletteRegistry.registerAddonColor(color);
    }
}
