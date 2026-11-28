package com.voxpaint.mixin;

import com.voxpaint.world.SurfaceManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Clears chunk surface data if a block is replaced with air outside player mining
 * (explosions, flowing water washing away flowers, falling blocks, /setblock).
 */
@Mixin(LevelChunk.class)
public abstract class LevelChunkMixin {
    @Shadow
    @Final
    Level level;

    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void voxpaint$clearOnAir(BlockPos pos, BlockState state, @Block.UpdateFlags int flags,
                                     CallbackInfoReturnable<BlockState> cir) {
        BlockState previous = cir.getReturnValue();
        if (previous != null && state.isAir() && this.level instanceof ServerLevel serverLevel) {
            SurfaceManager.onBlockRemoved(serverLevel, (LevelChunk) (Object) this, pos);
        }
    }
}
