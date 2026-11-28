package com.voxpaint.mixin;

import com.mojang.blaze3d.vertex.QuadInstance;
import com.voxpaint.client.ClientSurfaceCache;
import com.voxpaint.client.SurfaceRenderHelper;
import com.voxpaint.data.BlockSurface;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Universal client-side block paint renderer:
 * tints the block's original texture (Tint mode) or remaps quads onto a clean matte coat (Solid Coat mode).
 */
@Mixin(ModelBlockRenderer.class)
public abstract class ModelBlockRendererMixin {
    @Shadow
    @Final
    private QuadInstance quadInstance;

    @Inject(method = "putQuadWithTint", at = @At("HEAD"), cancellable = true)
    private void voxpaint$applySurface(BlockQuadOutput output, float x, float y, float z,
                                       BlockAndTintGetter level, BlockState state, BlockPos pos,
                                       BakedQuad quad, CallbackInfo ci) {
        BlockSurface surface = ClientSurfaceCache.get(pos);
        if (surface == null || !surface.hasPaint()) {
            return;
        }

        boolean nonTranslucent = quad.materialInfo().layer() != ChunkSectionLayer.TRANSLUCENT;
        BakedQuad baseQuad = quad;
        if (nonTranslucent && surface.coatMode()) {
            TextureAtlasSprite coatSprite = SurfaceRenderHelper.getBlockSprite(SurfaceRenderHelper.PAINT_COAT_SPRITE);
            if (coatSprite != null) {
                baseQuad = SurfaceRenderHelper.remapQuad(quad, coatSprite, quad.materialInfo().layer());
            }
        }

        this.quadInstance.multiplyColor(surface.paintColor());
        output.put(x, y, z, baseQuad, this.quadInstance);
        ci.cancel();
    }
}
