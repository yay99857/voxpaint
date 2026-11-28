package com.voxpaint.api;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import org.jspecify.annotations.Nullable;

/**
 * Fired on {@link net.neoforged.neoforge.common.NeoForge#EVENT_BUS} before a block is painted or stripped of paint.
 * Addon mods can cancel this event or adjust the applied color/coat mode.
 */
public class BlockPaintEvent extends Event implements ICancellableEvent {
    private final Level level;
    private final BlockPos pos;
    private final BlockState state;
    @Nullable
    private final Player player;
    private int color;
    private boolean coatMode;

    public BlockPaintEvent(Level level, BlockPos pos, BlockState state, @Nullable Player player, int color, boolean coatMode) {
        this.level = level;
        this.pos = pos;
        this.state = state;
        this.player = player;
        this.color = color;
        this.coatMode = coatMode;
    }

    public Level getLevel() {
        return level;
    }

    public BlockPos getPos() {
        return pos;
    }

    public BlockState getState() {
        return state;
    }

    @Nullable
    public Player getPlayer() {
        return player;
    }

    public int getColor() {
        return color;
    }

    public void setColor(int color) {
        this.color = color;
    }

    public boolean isCoatMode() {
        return coatMode;
    }

    public void setCoatMode(boolean coatMode) {
        this.coatMode = coatMode;
    }
}
