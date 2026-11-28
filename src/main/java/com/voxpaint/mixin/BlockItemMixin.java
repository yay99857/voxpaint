package com.voxpaint.mixin;

import com.voxpaint.ModComponents;
import com.voxpaint.data.BlockSurface;
import com.voxpaint.world.SurfaceManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Restores {@link ModComponents#BLOCK_SURFACE} onto the world block when a painted BlockItem is placed.
 * Captures the surface before {@code BlockItem.place} consumes the last item in the stack.
 */
@Mixin(BlockItem.class)
public abstract class BlockItemMixin {
    @Unique
    private static final ThreadLocal<BlockSurface> voxpaint$pendingSurface = new ThreadLocal<>();
    @Unique
    private static final ThreadLocal<BlockPos> voxpaint$pendingPos = new ThreadLocal<>();

    @Inject(method = "place", at = @At("HEAD"))
    private void voxpaint$captureSurface(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
        ItemStack stack = context.getItemInHand();
        BlockSurface surface = stack.get(ModComponents.BLOCK_SURFACE.get());
        if (surface != null && !surface.isEmpty() && context.getLevel() instanceof ServerLevel) {
            voxpaint$pendingSurface.set(surface);
            voxpaint$pendingPos.set(context.getClickedPos().immutable());
        } else {
            voxpaint$pendingSurface.remove();
            voxpaint$pendingPos.remove();
        }
    }

    @Inject(method = "place", at = @At("RETURN"))
    private void voxpaint$applySurface(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
        BlockSurface surface = voxpaint$pendingSurface.get();
        BlockPos pos = voxpaint$pendingPos.get();
        voxpaint$pendingSurface.remove();
        voxpaint$pendingPos.remove();
        if (surface != null && pos != null && cir.getReturnValue().consumesAction()
                && context.getLevel() instanceof ServerLevel serverLevel) {
            SurfaceManager.setSurface(serverLevel, pos, surface);
        }
    }
}
