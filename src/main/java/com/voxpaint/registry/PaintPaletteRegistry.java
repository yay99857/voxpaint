package com.voxpaint.registry;

import com.voxpaint.VoxPaint;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Holds the 30 built-in paint colors plus any datapack or addon colors.
 */
public final class PaintPaletteRegistry {
    private static final List<PaintColor> BUILTINS = List.of(
            // Ring 0 — Inner ring (10 neutrals, browns & natural accents)
            builtin("white", "White", 0xFFF5F5F5, 0, 0, "minecraft:white_dye"),
            builtin("light_gray", "Light Gray", 0xFFB8B8C0, 0, 1, "minecraft:light_gray_dye"),
            builtin("dark_gray", "Dark Gray", 0xFF5A5C66, 0, 2, "minecraft:gray_dye"),
            builtin("charcoal", "Charcoal", 0xFF23252B, 0, 3, "minecraft:black_dye"),
            builtin("brown", "Brown", 0xFF7B4B2A, 0, 4, "minecraft:brown_dye"),
            builtin("tan", "Tan", 0xFFC29B6B, 0, 5, "minecraft:brown_dye"),
            builtin("dark_oak", "Dark Wood", 0xFF4A2E1B, 0, 6, "minecraft:brown_dye"),
            builtin("warm_yellow", "Warm Yellow", 0xFFF2D03B, 0, 7, "minecraft:yellow_dye"),
            builtin("sky_cyan", "Sky Cyan", 0xFF45C7E8, 0, 8, "minecraft:light_blue_dye"),
            builtin("moss_green", "Moss Green", 0xFF5FA637, 0, 9, "minecraft:green_dye"),

            // Ring 1 — Outer ring (20 vivid hues arranged clockwise around the wheel)
            builtin("crimson", "Crimson", 0xFFB81D38, 1, 0, "minecraft:red_dye"),
            builtin("red", "Red", 0xFFDF3434, 1, 1, "minecraft:red_dye"),
            builtin("coral", "Coral", 0xFFF06449, 1, 2, "minecraft:orange_dye"),
            builtin("orange", "Orange", 0xFFEC7C26, 1, 3, "minecraft:orange_dye"),
            builtin("amber", "Amber", 0xFFF5A623, 1, 4, "minecraft:orange_dye"),
            builtin("gold", "Gold", 0xFFF5CC36, 1, 5, "minecraft:yellow_dye"),
            builtin("lime", "Lime", 0xFF9CD638, 1, 6, "minecraft:lime_dye"),
            builtin("leaf", "Leaf", 0xFF45B049, 1, 7, "minecraft:lime_dye"),
            builtin("emerald", "Emerald", 0xFF28965A, 1, 8, "minecraft:green_dye"),
            builtin("mint", "Mint", 0xFF5CE0B8, 1, 9, "minecraft:cyan_dye"),
            builtin("teal", "Teal", 0xFF238B96, 1, 10, "minecraft:cyan_dye"),
            builtin("cerulean", "Cerulean", 0xFF2D82D6, 1, 11, "minecraft:light_blue_dye"),
            builtin("blue", "Blue", 0xFF3A52C8, 1, 12, "minecraft:blue_dye"),
            builtin("indigo", "Indigo", 0xFF4B3CC4, 1, 13, "minecraft:blue_dye"),
            builtin("violet", "Violet", 0xFF7B42D6, 1, 14, "minecraft:purple_dye"),
            builtin("purple", "Purple", 0xFFA844CC, 1, 15, "minecraft:purple_dye"),
            builtin("magenta", "Magenta", 0xFFD946A8, 1, 16, "minecraft:magenta_dye"),
            builtin("rose", "Rose", 0xFFEB6E9A, 1, 17, "minecraft:pink_dye"),
            builtin("peach", "Peach", 0xFFF4A582, 1, 18, "minecraft:pink_dye"),
            builtin("cream", "Cream", 0xFFEDE0C8, 1, 19, "minecraft:white_dye")
    );

    private static final Map<Identifier, PaintColor> ADDON_COLORS = new LinkedHashMap<>();
    private static volatile Map<Identifier, PaintColor> allColors = new LinkedHashMap<>();
    private static volatile List<PaintColor> orderedColors = List.of();
    private static volatile List<PaintColor> ring0 = List.of();
    private static volatile List<PaintColor> ring1 = List.of();

    static {
        rebuild(Map.of());
    }

    private PaintPaletteRegistry() {
    }

    private static PaintColor builtin(String path, String name, int color, int ring, int order, String dyeId) {
        return new PaintColor(VoxPaint.id(path), name, color, ring, order, Identifier.parse(dyeId));
    }

    public static synchronized void registerAddonColor(PaintColor color) {
        ADDON_COLORS.put(color.id(), color);
        rebuild(Map.of());
    }

    public static synchronized void applyDatapackReload(Map<Identifier, PaintColor> datapackEntries) {
        rebuild(datapackEntries);
    }

    public static synchronized void applyNetworkSync(List<PaintColor> synced) {
        Map<Identifier, PaintColor> map = new LinkedHashMap<>();
        for (PaintColor c : synced) {
            map.put(c.id(), c);
        }
        setActive(map);
    }

    private static void rebuild(Map<Identifier, PaintColor> datapackEntries) {
        Map<Identifier, PaintColor> merged = new LinkedHashMap<>();
        for (PaintColor c : BUILTINS) {
            merged.put(c.id(), c);
        }
        merged.putAll(ADDON_COLORS);
        datapackEntries.forEach((id, c) -> merged.put(id, c.withId(id)));
        setActive(merged);
    }

    private static void setActive(Map<Identifier, PaintColor> merged) {
        List<PaintColor> sorted = new ArrayList<>(merged.values());
        sorted.sort(Comparator.comparingInt(PaintColor::ring).thenComparingInt(PaintColor::order).thenComparing(c -> c.id().toString()));
        List<PaintColor> r0 = new ArrayList<>();
        List<PaintColor> r1 = new ArrayList<>();
        for (PaintColor c : sorted) {
            if (c.ring() == 0) r0.add(c);
            else r1.add(c);
        }
        allColors = Map.copyOf(merged);
        orderedColors = List.copyOf(sorted);
        ring0 = List.copyOf(r0);
        ring1 = List.copyOf(r1);
    }

    public static List<PaintColor> all() {
        return orderedColors;
    }

    public static List<PaintColor> ring(int ringIndex) {
        return ringIndex == 0 ? ring0 : ring1;
    }

    @Nullable
    public static PaintColor byId(Identifier id) {
        return allColors.get(id);
    }

    @Nullable
    public static PaintColor findNearest(int rgb) {
        int target = rgb & 0x00FFFFFF;
        for (PaintColor c : orderedColors) {
            if ((c.color() & 0x00FFFFFF) == target) return c;
        }
        return null;
    }

    public static ReloadListener reloadListener() {
        return new ReloadListener();
    }

    public static final class ReloadListener extends SimpleJsonResourceReloadListener<PaintColor> {
        public ReloadListener() {
            super(PaintColor.JSON_CODEC, FileToIdConverter.json("voxpaint/palettes"));
        }

        @Override
        protected void apply(Map<Identifier, PaintColor> entries, ResourceManager manager, ProfilerFiller profiler) {
            applyDatapackReload(entries);
        }
    }
}
