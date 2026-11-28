package com.voxpaint.client;

import com.mojang.serialization.MapCodec;
import com.voxpaint.data.BrushSettings;
import com.voxpaint.item.BrushItem;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Tints the Brush item's bristles (layer 1) to match the currently selected paint color.
 */
public record BrushColorTintSource() implements ItemTintSource {
    public static final BrushColorTintSource INSTANCE = new BrushColorTintSource();
    public static final MapCodec<BrushColorTintSource> MAP_CODEC = MapCodec.unit(INSTANCE);

    @Override
    public int calculate(ItemStack itemStack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
        BrushSettings settings = BrushItem.settings(itemStack);
        return settings.isClear() ? 0xFFEAEAEA : (0xFF000000 | settings.color());
    }

    @Override
    public MapCodec<BrushColorTintSource> type() {
        return MAP_CODEC;
    }
}
