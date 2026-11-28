package com.voxpaint;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Synced server config controlling survival dye costs, Brush durability, area limits, and item preservation.
 */
public final class VoxPaintConfig {
    public enum PreserveMode {
        SILK_TOUCH_ONLY,
        ALWAYS,
        NEVER
    }

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue CONSUME_DYES;
    public static final ModConfigSpec.IntValue USES_PER_DYE;
    public static final ModConfigSpec.IntValue BRUSH_DURABILITY;
    public static final ModConfigSpec.IntValue MAX_RADIUS;
    public static final ModConfigSpec.EnumValue<PreserveMode> PRESERVE_ON_BREAK;
    public static final ModConfigSpec.BooleanValue PRESERVE_ON_PICK_BLOCK;
    public static final ModConfigSpec.BooleanValue PAINT_DOUBLE_BLOCKS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        CONSUME_DYES = b.comment("If true, painting in Survival consumes a matching dye (or any dye for custom colors) every usesPerDye blocks.")
                .define("consumeDyes", false);
        USES_PER_DYE = b.comment("Number of blocks painted per dye item consumed when consumeDyes is enabled.")
                .defineInRange("usesPerDye", 16, 1, 256);
        BRUSH_DURABILITY = b.comment("Brush durability in Survival (0 = infinite).")
                .defineInRange("brushDurability", 0, 0, 10000);
        MAX_RADIUS = b.comment("Maximum area radius allowed for the Brush (0 = 1x1, 1 = 3x3, 2 = 5x5, up to 4 = 9x9).")
                .defineInRange("maxRadius", 2, 0, 4);
        PRESERVE_ON_BREAK = b.comment("When breaking a painted block in Survival, preserve its paint on the dropped item.")
                .defineEnum("preserveOnBreak", PreserveMode.SILK_TOUCH_ONLY);
        PRESERVE_ON_PICK_BLOCK = b.comment("Middle-clicking a painted block in Creative copies its paint to the picked item.")
                .define("preserveOnPickBlock", true);
        PAINT_DOUBLE_BLOCKS = b.comment("Automatically paint both halves of tall grass, tall flowers, doors, and beds together.")
                .define("paintDoubleBlocks", true);
        SPEC = b.build();
    }

    public static boolean consumeDyes() {
        return SPEC.isLoaded() && CONSUME_DYES.get();
    }

    public static int usesPerDye() {
        return SPEC.isLoaded() ? USES_PER_DYE.get() : 16;
    }

    public static int brushDurability() {
        return SPEC.isLoaded() ? BRUSH_DURABILITY.get() : 0;
    }

    public static int maxRadius() {
        return SPEC.isLoaded() ? MAX_RADIUS.get() : 2;
    }

    public static PreserveMode preserveOnBreak() {
        return SPEC.isLoaded() ? PRESERVE_ON_BREAK.get() : PreserveMode.SILK_TOUCH_ONLY;
    }

    public static boolean preserveOnPickBlock() {
        return !SPEC.isLoaded() || PRESERVE_ON_PICK_BLOCK.get();
    }

    public static boolean paintDoubleBlocks() {
        return !SPEC.isLoaded() || PAINT_DOUBLE_BLOCKS.get();
    }

    private VoxPaintConfig() {
    }
}
