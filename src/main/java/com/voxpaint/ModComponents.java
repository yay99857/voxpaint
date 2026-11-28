package com.voxpaint;

import com.voxpaint.data.BlockSurface;
import com.voxpaint.data.BrushSettings;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, VoxPaint.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BrushSettings>> BRUSH_SETTINGS =
            COMPONENTS.registerComponentType("brush_settings", b -> b
                    .persistent(BrushSettings.CODEC)
                    .networkSynchronized(BrushSettings.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BlockSurface>> BLOCK_SURFACE =
            COMPONENTS.registerComponentType("block_surface", b -> b
                    .persistent(BlockSurface.CODEC)
                    .networkSynchronized(BlockSurface.STREAM_CODEC));

    private ModComponents() {
    }
}
