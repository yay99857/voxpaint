package com.voxpaint;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public final class ModTags {
    public static final class Blocks {
        /** Blocks that the Brush cannot paint (vanilla or modded blocks can be added via datapack). */
        public static final TagKey<Block> UNPAINTABLE = tag("unpaintable");
        /**
         * Blocks whose own right-click interaction wins over the Brush (doors, levers, ...).
         * Every other block is painted first, even if it has a menu.
         */
        public static final TagKey<Block> USE_BLOCK_FIRST = tag("use_block_first");

        private static TagKey<Block> tag(String name) {
            return TagKey.create(Registries.BLOCK, VoxPaint.id(name));
        }

        private Blocks() {
        }
    }

    private ModTags() {
    }
}
