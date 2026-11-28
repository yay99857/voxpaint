package com.voxpaint.mixin;

import com.voxpaint.ModComponents;
import com.voxpaint.data.BlockSurface;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws a small paint swatch badge on any BlockItem stack carrying {@link ModComponents#BLOCK_SURFACE}.
 */
@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorMixin {
    @Shadow
    public abstract void fill(int x0, int y0, int x1, int y1, int col);

    @Inject(method = "itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V", at = @At("TAIL"))
    private void voxpaint$drawSurfaceBadge(Font font, ItemStack stack, int x, int y, @Nullable String countText, CallbackInfo ci) {
        if (stack.isEmpty()) return;
        BlockSurface surface = stack.get(ModComponents.BLOCK_SURFACE.get());
        if (surface == null || !surface.hasPaint()) return;

        int bx = x + 10;
        int by = y + 1;
        this.fill(bx, by, bx + 5, by + 5, 0xFF1A0E0A);
        this.fill(bx + 1, by + 1, bx + 4, by + 4, 0xFF000000 | surface.paintColor());
    }
}
