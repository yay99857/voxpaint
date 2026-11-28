package com.voxpaint.client.gui;

import com.voxpaint.ModComponents;
import com.voxpaint.VoxPaint;
import com.voxpaint.VoxPaintConfig;
import com.voxpaint.client.ClientEvents;
import com.voxpaint.data.BrushSettings;
import com.voxpaint.item.BrushItem;
import com.voxpaint.network.UpdateBrushPayload;
import com.voxpaint.registry.PaintColor;
import com.voxpaint.registry.PaintPaletteRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Handcrafted two-ring radial color wheel for the Artisan's Brush.
 * Uses continuous 360-degree radial sector matching and sticky hover so the ring never fights the cursor.
 */
public class BrushWheelScreen extends Screen {
    private static final double CENTER_RADIUS = 20.0;
    private static final double RING_SPLIT_RADIUS = 55.5;
    private static final double OUTER_LIMIT_RADIUS = 98.0;

    private record SwatchSlot(double cx, double cy, int drawSize, int color, String label, boolean isClear) {
    }

    private final InteractionHand hand;
    private final boolean openedViaKey;
    private final long openedAtMs = Util.getMillis();
    private long lastFrameMs = openedAtMs;

    private BrushSettings settings;
    private final List<SwatchSlot> slots = new ArrayList<>();
    private final List<SwatchSlot> innerRingSlots = new ArrayList<>();
    private final List<SwatchSlot> outerRingSlots = new ArrayList<>();
    private final List<SwatchSlot> ringScrollOrder = new ArrayList<>();
    private float[] swatchScales = new float[0];

    private int centerX;
    private int centerY;
    private WheelUi.PillRect modePill = new WheelUi.PillRect(0, 0, 0, 0);
    private WheelUi.PillRect sizePill = new WheelUi.PillRect(0, 0, 0, 0);

    @Nullable
    private SwatchSlot activeSlot;
    private boolean userInteracted;
    private double lastMouseX = Double.NaN;
    private double lastMouseY = Double.NaN;

    private int displayColor;
    private float ringX;
    private float ringY;
    private boolean ringInitialized;
    private long areaPulseUntilMs;

    public BrushWheelScreen(InteractionHand hand, boolean openedViaKey) {
        super(Component.translatable("screen.voxpaint.brush"));
        this.hand = hand;
        this.openedViaKey = openedViaKey;
        this.settings = BrushItem.settings(heldStack());
        this.displayColor = settings.isClear() ? 0xFF422824 : (0xFF000000 | settings.color());
    }

    private ItemStack heldStack() {
        Player player = minecraft == null ? Minecraft.getInstance().player : minecraft.player;
        return player == null ? ItemStack.EMPTY : player.getItemInHand(hand);
    }

    @Override
    protected void init() {
        slots.clear();
        innerRingSlots.clear();
        outerRingSlots.clear();
        ringScrollOrder.clear();

        centerX = width / 2;
        centerY = Math.min(height / 2 - 12, height - 122);

        slots.add(new SwatchSlot(centerX, centerY, 26, 0,
                Component.translatable("color.voxpaint.clear").getString(), true));

        List<PaintColor> inner = PaintPaletteRegistry.ring(0);
        double rInner = 40.0;
        for (int i = 0; i < inner.size(); i++) {
            double angle = -Math.PI / 2.0 + (2.0 * Math.PI * i / inner.size());
            PaintColor c = inner.get(i);
            SwatchSlot slot = new SwatchSlot(centerX + Math.cos(angle) * rInner, centerY + Math.sin(angle) * rInner,
                    20, c.color(), c.name(), false);
            slots.add(slot);
            innerRingSlots.add(slot);
            ringScrollOrder.add(slot);
        }

        List<PaintColor> outer = PaintPaletteRegistry.ring(1);
        double rOuter = 71.0;
        for (int i = 0; i < outer.size(); i++) {
            double angle = -Math.PI / 2.0 + (2.0 * Math.PI * i / outer.size());
            PaintColor c = outer.get(i);
            SwatchSlot slot = new SwatchSlot(centerX + Math.cos(angle) * rOuter, centerY + Math.sin(angle) * rOuter,
                    20, c.color(), c.name(), false);
            slots.add(slot);
            outerRingSlots.add(slot);
            ringScrollOrder.add(slot);
        }

        swatchScales = new float[slots.size()];
        java.util.Arrays.fill(swatchScales, 1.0f);

        int controlsY = centerY + 89;
        modePill = new WheelUi.PillRect(centerX - 102, controlsY, 108, 17);
        sizePill = new WheelUi.PillRect(centerX + 12, controlsY, 86, 17);

        activeSlot = findSelectedSlot();
        if (activeSlot == null && !slots.isEmpty()) {
            activeSlot = slots.getFirst();
        }
        if (activeSlot != null) {
            ringX = (float) activeSlot.cx();
            ringY = (float) activeSlot.cy();
            ringInitialized = true;
        }
    }

    @Nullable
    private SwatchSlot findSelectedSlot() {
        if (settings.isClear()) {
            return slots.isEmpty() ? null : slots.getFirst();
        }
        int rgb = settings.color() & 0x00FFFFFF;
        for (int i = 1; i < slots.size(); i++) {
            if ((slots.get(i).color() & 0x00FFFFFF) == rgb) {
                return slots.get(i);
            }
        }
        return null;
    }

    @Nullable
    private SwatchSlot findRadialSlot(double mx, double my) {
        if (my >= modePill.y() - 4) {
            return null;
        }
        double d = Math.hypot(mx - centerX, my - centerY);
        if (d < CENTER_RADIUS) {
            return slots.isEmpty() ? null : slots.getFirst();
        }
        if (d <= OUTER_LIMIT_RADIUS) {
            List<SwatchSlot> ring = d < RING_SPLIT_RADIUS ? innerRingSlots : outerRingSlots;
            return nearestSlot(ring, mx, my);
        }
        return null;
    }

    @Nullable
    private static SwatchSlot nearestSlot(List<SwatchSlot> candidates, double mx, double my) {
        SwatchSlot best = null;
        double bestDist = Double.MAX_VALUE;
        for (SwatchSlot slot : candidates) {
            double d2 = Mth.square(mx - slot.cx()) + Mth.square(my - slot.cy());
            if (d2 < bestDist) {
                bestDist = d2;
                best = slot;
            }
        }
        return best;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0x38000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        float dt = Mth.clamp((now - lastFrameMs) / 1000.0f, 0.0f, 0.1f);
        lastFrameMs = now;

        if (Double.isNaN(lastMouseX)) {
            lastMouseX = mouseX;
            lastMouseY = mouseY;
        } else if (Math.hypot(mouseX - lastMouseX, mouseY - lastMouseY) > 0.75) {
            lastMouseX = mouseX;
            lastMouseY = mouseY;
            SwatchSlot radial = findRadialSlot(mouseX, mouseY);
            if (radial != null) {
                activeSlot = radial;
                userInteracted = true;
            }
        }

        SwatchSlot focus = activeSlot != null ? activeSlot : findSelectedSlot();
        int targetColor = (focus != null && focus.isClear()) || (focus == null && settings.isClear())
                ? 0xFF422824
                : (focus != null ? (0xFF000000 | focus.color()) : (0xFF000000 | settings.color()));
        displayColor = WheelUi.lerpArgb(1.0f - (float) Math.exp(-18.0f * dt), displayColor, targetColor);

        if (focus != null) {
            if (!ringInitialized) {
                ringX = (float) focus.cx();
                ringY = (float) focus.cy();
                ringInitialized = true;
            } else {
                ringX = WheelUi.damp(ringX, (float) focus.cx(), 32.0f, dt);
                ringY = WheelUi.damp(ringY, (float) focus.cy(), 32.0f, dt);
                if (Math.hypot(ringX - focus.cx(), ringY - focus.cy()) < 0.5f) {
                    ringX = (float) focus.cx();
                    ringY = (float) focus.cy();
                }
            }
        }

        float openT = Mth.clamp((now - openedAtMs) / 140.0f, 0.0f, 1.0f);
        float openScale = openT >= 1.0f ? 1.0f : WheelUi.easeOutBack(openT);

        // Top name pill with live animated color indicator
        String label = focus != null
                ? focus.label()
                : (settings.isClear() ? Component.translatable("color.voxpaint.clear").getString() : settings.colorName());
        int pillW = Math.max(72, font.width(label) + 28);
        int pillX = centerX - pillW / 2;
        int pillY = centerY - 102;
        WheelUi.drawFramedPill(g, pillX, pillY, pillW, 17, WheelUi.PILL_CRIMSON_BG, displayColor, false);
        g.blit(RenderPipelines.GUI_TEXTURED, WheelUi.SWATCH_FILL,
                pillX + 5, pillY + 3, 0f, 0f, 11, 11, 24, 24, 24, 24, displayColor);
        g.blit(RenderPipelines.GUI_TEXTURED, WheelUi.SWATCH_FRAME,
                pillX + 5, pillY + 3, 0f, 0f, 11, 11, 24, 24, 24, 24);
        g.text(font, label, pillX + 20, pillY + 5, 0xFFFFFFFF, true);

        g.pose().pushMatrix();
        g.pose().translate((float) centerX, (float) centerY);
        g.pose().scale(openScale, openScale);
        g.pose().translate((float) -centerX, (float) -centerY);

        float focusScale = 1.0f;
        for (int i = 0; i < slots.size(); i++) {
            SwatchSlot slot = slots.get(i);
            boolean isFocus = slot == focus;
            float targetScale = (i == 0) ? (isFocus ? 1.12f : 1.0f) : (isFocus ? 1.20f : 1.0f);
            swatchScales[i] = WheelUi.damp(swatchScales[i], targetScale, 24.0f, dt);
            if (isFocus) {
                focusScale = swatchScales[i];
            }

            int fillColor = (i == 0) ? displayColor : (0xFF000000 | slot.color());
            boolean showClearSlash = (i == 0) && (focus == slot || (focus == null && settings.isClear()));
            drawMedallion(g, slot, swatchScales[i], fillColor, showClearSlash);
        }

        // Tight, snappy gliding pixel selection halo
        if (focus != null) {
            int ringTint = userInteracted ? 0xFFFFFFFF : WheelUi.PILL_ACCENT_GOLD;
            int baseRingSize = focus.drawSize() + 4;
            int half = baseRingSize / 2;
            g.pose().pushMatrix();
            g.pose().translate(ringX, ringY);
            g.pose().scale(focusScale, focusScale);
            g.blit(RenderPipelines.GUI_TEXTURED, WheelUi.SWATCH_RING,
                    -half, -half, 0f, 0f, baseRingSize, baseRingSize, 28, 28, 28, 28, ringTint);
            g.pose().popMatrix();
        }

        g.pose().popMatrix();

        // Bottom bespoke framed pills (Mode + Area)
        boolean hoverMode = modePill.contains(mouseX, mouseY);
        boolean hoverSize = sizePill.contains(mouseX, mouseY);
        boolean pulseSize = now < areaPulseUntilMs;

        Component modeText = Component.translatable(settings.coatMode()
                ? "screen.voxpaint.mode.coat" : "screen.voxpaint.mode.tint");
        WheelUi.drawFramedPill(g, modePill.x(), modePill.y(), modePill.w(), modePill.h(),
                hoverMode ? WheelUi.PILL_WALNUT_HOVER : WheelUi.PILL_WALNUT_BG, WheelUi.PILL_ACCENT_GOLD, hoverMode);
        g.centeredText(font, modeText, modePill.x() + modePill.w() / 2, modePill.y() + 5, 0xFFFFFFFF);

        Component sizeText = Component.translatable("screen.voxpaint.size", settings.diameter(), settings.diameter());
        WheelUi.drawFramedPill(g, sizePill.x(), sizePill.y(), sizePill.w(), sizePill.h(),
                (hoverSize || pulseSize) ? WheelUi.PILL_WALNUT_HOVER : WheelUi.PILL_WALNUT_BG,
                WheelUi.PILL_ACCENT_GOLD, hoverSize || pulseSize);
        g.centeredText(font, sizeText, sizePill.x() + sizePill.w() / 2, sizePill.y() + 5,
                pulseSize ? WheelUi.PILL_ACCENT_GOLD : 0xFFFFFFFF);
    }

    private static void drawMedallion(GuiGraphicsExtractor g, SwatchSlot slot, float scale, int fillColor, boolean clearSlash) {
        int s = slot.drawSize();
        g.pose().pushMatrix();
        g.pose().translate((float) slot.cx(), (float) slot.cy());
        g.pose().scale(scale, scale);

        int half = s / 2;
        g.blit(RenderPipelines.GUI_TEXTURED, WheelUi.SWATCH_FILL,
                -half, -half, 0f, 0f, s, s, 24, 24, 24, 24, fillColor);
        g.blit(RenderPipelines.GUI_TEXTURED, WheelUi.SWATCH_FRAME,
                -half, -half, 0f, 0f, s, s, 24, 24, 24, 24);
        if (clearSlash) {
            for (int i = -4; i <= 4; i++) {
                g.fill(i, -i, i + 2, -i + 2, 0xFFE86A5A);
            }
        }
        g.pose().popMatrix();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 || event.button() == 1) {
            if (modePill.contains(event.x(), event.y())) {
                playClickSound(1.05f);
                settings = settings.withCoatMode(!settings.coatMode());
                syncToServer();
                return true;
            }
            if (sizePill.contains(event.x(), event.y())) {
                cycleSize(1);
                return true;
            }
            SwatchSlot hit = findRadialSlot(event.x(), event.y());
            if (hit != null) {
                activeSlot = hit;
                playClickSound(1.0f);
                applySlot(hit);
                onClose();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (scrollY == 0) {
            return super.mouseScrolled(mx, my, scrollX, scrollY);
        }
        if (Minecraft.getInstance().hasShiftDown()) {
            cycleSize(scrollY > 0 ? 1 : -1);
            return true;
        }
        stepColor(scrollY < 0 ? 1 : -1);
        return true;
    }

    private void stepColor(int step) {
        if (ringScrollOrder.isEmpty()) return;
        SwatchSlot ref = activeSlot != null && !activeSlot.isClear() ? activeSlot : findSelectedSlot();
        int currentIdx = ref != null ? ringScrollOrder.indexOf(ref) : -1;
        int nextIdx = currentIdx < 0
                ? (step > 0 ? 0 : ringScrollOrder.size() - 1)
                : Math.floorMod(currentIdx + step, ringScrollOrder.size());
        SwatchSlot next = ringScrollOrder.get(nextIdx);
        activeSlot = next;
        userInteracted = true;
        applySlot(next);
        playClickSound(1.18f);
    }

    private void cycleSize(int delta) {
        int maxR = VoxPaintConfig.maxRadius();
        int count = maxR + 1;
        int nextR = count <= 1 ? 0 : Math.floorMod(settings.radius() + delta, count);
        settings = settings.withRadius(nextR);
        areaPulseUntilMs = Util.getMillis() + 550L;
        playClickSound(0.95f + nextR * 0.12f);
        syncToServer();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (ClientEvents.OPEN_WHEEL.matches(event) && Util.getMillis() - openedAtMs > 180L) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (openedViaKey && ClientEvents.OPEN_WHEEL.matches(event)) {
            long heldMs = Util.getMillis() - openedAtMs;
            if (heldMs >= 220L || (userInteracted && activeSlot != null && activeSlot != findSelectedSlot())) {
                if (activeSlot != null) {
                    playClickSound(1.0f);
                    applySlot(activeSlot);
                }
                onClose();
            }
            return true;
        }
        return super.keyReleased(event);
    }

    private static void playClickSound(float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch));
    }

    private void applySlot(SwatchSlot slot) {
        settings = slot.isClear()
                ? settings.withColor(0, "Clear")
                : settings.withColor(slot.color(), slot.label());
        syncToServer();
    }

    private void syncToServer() {
        ItemStack stack = heldStack();
        if (stack.is(VoxPaint.BRUSH.get())) {
            stack.set(ModComponents.BRUSH_SETTINGS.get(), settings);
            ClientPacketDistributor.sendToServer(new UpdateBrushPayload(hand == InteractionHand.MAIN_HAND, settings));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
