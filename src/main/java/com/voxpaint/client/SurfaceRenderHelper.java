package com.voxpaint.client;

import com.voxpaint.VoxPaint;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sprite lookup and UV remapping for Solid Coat paint mode.
 */
public final class SurfaceRenderHelper {
    public static final Identifier PAINT_COAT_SPRITE = VoxPaint.id("block/paint_coat");

    private record RemapKey(BakedQuad quad, Identifier spriteId, ChunkSectionLayer layer) {
    }

    private static final int MAX_QUAD_CACHE = 8192;
    private static final Map<RemapKey, BakedQuad> REMAPPED_QUADS = new ConcurrentHashMap<>();

    private SurfaceRenderHelper() {
    }

    public static void clearCaches() {
        REMAPPED_QUADS.clear();
    }

    @Nullable
    public static TextureAtlasSprite getBlockSprite(Identifier spriteId) {
        TextureAtlas atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS);
        TextureAtlasSprite sprite = atlas.getSprite(spriteId);
        if (sprite == null || sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation())) {
            return null;
        }
        return sprite;
    }

    /**
     * Proportionally remaps a {@link BakedQuad}'s UVs from its original sprite onto {@code targetSprite}
     * (used for Solid Coat paint mode).
     */
    public static BakedQuad remapQuad(BakedQuad original, TextureAtlasSprite targetSprite, ChunkSectionLayer layer) {
        if (REMAPPED_QUADS.size() > MAX_QUAD_CACHE) {
            REMAPPED_QUADS.clear();
        }
        Identifier targetId = targetSprite.contents().name();
        return REMAPPED_QUADS.computeIfAbsent(new RemapKey(original, targetId, layer),
                k -> buildQuad(original, targetSprite, layer));
    }

    private static BakedQuad buildQuad(BakedQuad orig, TextureAtlasSprite target, ChunkSectionLayer layer) {
        TextureAtlasSprite src = orig.materialInfo().sprite();
        float srcU0 = src.getU0(), srcU1 = src.getU1();
        float srcV0 = src.getV0(), srcV1 = src.getV1();
        float du = srcU1 - srcU0;
        float dv = srcV1 - srcV0;

        long uv0 = remapVertexUV(orig.packedUV0(), srcU0, srcV0, du, dv, target);
        long uv1 = remapVertexUV(orig.packedUV1(), srcU0, srcV0, du, dv, target);
        long uv2 = remapVertexUV(orig.packedUV2(), srcU0, srcV0, du, dv, target);
        long uv3 = remapVertexUV(orig.packedUV3(), srcU0, srcV0, du, dv, target);

        BakedQuad.MaterialInfo origInfo = orig.materialInfo();
        BakedQuad.MaterialInfo newInfo = new BakedQuad.MaterialInfo(
                target,
                layer,
                origInfo.itemRenderType(),
                origInfo.itemGlintRenderType(),
                origInfo.itemGlintSpecialRenderType(),
                -1,
                origInfo.shadeDirectionOverride(),
                origInfo.lightEmission(),
                origInfo.ambientOcclusion()
        );
        return new BakedQuad(
                orig.position0(), orig.position1(), orig.position2(), orig.position3(),
                uv0, uv1, uv2, uv3,
                orig.direction(), newInfo, orig.bakedNormals(), orig.bakedColors()
        );
    }

    private static long remapVertexUV(long packedUV, float srcU0, float srcV0, float du, float dv, TextureAtlasSprite target) {
        float u = UVPair.unpackU(packedUV);
        float v = UVPair.unpackV(packedUV);
        float normU = Math.abs(du) > 1.0e-6f ? (u - srcU0) / du : 0.0f;
        float normV = Math.abs(dv) > 1.0e-6f ? (v - srcV0) / dv : 0.0f;
        normU = Math.max(0.0f, Math.min(1.0f, normU));
        normV = Math.max(0.0f, Math.min(1.0f, normV));
        return UVPair.pack(target.getU(normU), target.getV(normV));
    }
}
