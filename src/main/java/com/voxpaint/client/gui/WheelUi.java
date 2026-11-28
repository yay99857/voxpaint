package com.voxpaint.client.gui;

import com.voxpaint.VoxPaint;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Shared pixel-art GUI sprites, bespoke framed pills, and framerate-independent easing helpers.
 */
public final class WheelUi {
    public static final Identifier SWATCH_FRAME = VoxPaint.id("textures/gui/swatch_frame.png");
    public static final Identifier SWATCH_FILL = VoxPaint.id("textures/gui/swatch_fill.png");
    public static final Identifier SWATCH_RING = VoxPaint.id("textures/gui/swatch_ring.png");

    public static final int PILL_CRIMSON_BG = 0xEE5C1A24;
    public static final int PILL_WALNUT_BG = 0xEE351713;
    public static final int PILL_WALNUT_HOVER = 0xF44C231C;
    public static final int PILL_ACCENT_GOLD = 0xFFFFD866;

    public record PillRect(int x, int y, int w, int h) {
        public boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private WheelUi() {
    }

    /** Framerate-independent exponential smoothing toward {@code target}. */
    public static float damp(float current, float target, float speed, float dt) {
        return Mth.lerp(1.0f - (float) Math.exp(-speed * dt), current, target);
    }

    /** Snappy overshoot curve for radial wheel opening. */
    public static float easeOutBack(float t) {
        float c1 = 1.4f;
        float c3 = c1 + 1.0f;
        float u = Mth.clamp(t, 0.0f, 1.0f) - 1.0f;
        return 1.0f + c3 * u * u * u + c1 * u * u;
    }

    /** Linear per-channel ARGB interpolation. */
    public static int lerpArgb(float t, int from, int to) {
        float k = Mth.clamp(t, 0.0f, 1.0f);
        int a = Math.round(Mth.lerp(k, (from >>> 24) & 0xFF, (to >>> 24) & 0xFF));
        int r = Math.round(Mth.lerp(k, (from >>> 16) & 0xFF, (to >>> 16) & 0xFF));
        int g = Math.round(Mth.lerp(k, (from >>> 8) & 0xFF, (to >>> 8) & 0xFF));
        int b = Math.round(Mth.lerp(k, from & 0xFF, to & 0xFF));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /** Returns {@code argb} with its alpha channel replaced by {@code alpha} (0..255). */
    public static int withAlpha(int argb, int alpha) {
        return ((alpha & 0xFF) << 24) | (argb & 0x00FFFFFF);
    }

    /**
     * Draws a crisp notched pixel-art framed pill (espresso border, wood/crimson body, subtle top bevel).
     */
    public static void drawFramedPill(GuiGraphicsExtractor g, int x, int y, int w, int h,
                                      int bgColor, int highlightColor, boolean hovered) {
        int border = hovered ? 0xFFFFFFFF : 0xFF2B110B;
        int midRim = hovered ? 0xFFE8C888 : 0xFF6B321E;

        // Outer notched silhouette (1px clipped corners)
        g.fill(x + 1, y - 1, x + w - 1, y + h + 1, border);
        g.fill(x - 1, y + 1, x + w + 1, y + h - 1, border);
        g.fill(x, y, x + w, y + h, midRim);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, bgColor);
        // Subtle 1px top highlight bevel
        g.fill(x + 2, y + 1, x + w - 2, y + 2, withAlpha(highlightColor, hovered ? 110 : 55));
    }
}
