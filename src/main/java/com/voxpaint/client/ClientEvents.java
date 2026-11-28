package com.voxpaint.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.voxpaint.ModComponents;
import com.voxpaint.VoxPaint;
import com.voxpaint.VoxPaintConfig;
import com.voxpaint.client.gui.WheelUi;
import com.voxpaint.data.BlockSurface;
import com.voxpaint.data.BrushSettings;
import com.voxpaint.item.BrushItem;
import com.voxpaint.network.UpdateBrushPayload;
import com.voxpaint.registry.PaintColor;
import com.voxpaint.registry.PaintPaletteRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;

/**
 * Client lifecycle hooks: radial wheel keybind, Shift+Scroll area cycling, item tinting, HUD badge, and tooltips.
 */
@EventBusSubscriber(modid = VoxPaint.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    public static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(VoxPaint.id("main"));
    public static final KeyMapping OPEN_WHEEL = new KeyMapping(
            "key.voxpaint.wheel",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_R,
            CATEGORY
    );

    private static int hudDisplayColor = 0xFF3A52C8;
    private static long lastHudFrameMs = 0L;
    private static long hudPulseUntilMs = 0L;

    private ClientEvents() {
    }

    @SubscribeEvent
    static void registerKeys(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        event.register(OPEN_WHEEL);
    }

    @SubscribeEvent
    static void registerItemTintSources(RegisterColorHandlersEvent.ItemTintSources event) {
        event.register(VoxPaint.id("brush_color"), BrushColorTintSource.MAP_CODEC);
    }

    @SubscribeEvent
    static void registerClientReloadListeners(AddClientReloadListenersEvent event) {
        event.addListener(VoxPaint.id("clear_render_cache"),
                (ResourceManagerReloadListener) manager -> SurfaceRenderHelper.clearCaches());
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }
        while (OPEN_WHEEL.consumeClick()) {
            if (mc.gui.screen() != null) continue;
            if (player.getMainHandItem().is(VoxPaint.BRUSH.get())) {
                ClientHooks.openBrushWheel(InteractionHand.MAIN_HAND, true);
            } else if (player.getOffhandItem().is(VoxPaint.BRUSH.get())) {
                ClientHooks.openBrushWheel(InteractionHand.OFF_HAND, true);
            }
        }
    }

    @SubscribeEvent
    static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (mc.gui.screen() != null || player == null || mc.level == null || event.getScrollDeltaY() == 0) {
            return;
        }
        if (!mc.hasShiftDown() && !player.isShiftKeyDown()) {
            return;
        }

        InteractionHand hand = null;
        if (player.getMainHandItem().is(VoxPaint.BRUSH.get())) {
            hand = InteractionHand.MAIN_HAND;
        } else if (player.getOffhandItem().is(VoxPaint.BRUSH.get())) {
            hand = InteractionHand.OFF_HAND;
        }
        if (hand == null) {
            return;
        }

        int maxR = VoxPaintConfig.maxRadius();
        int count = maxR + 1;
        int delta = event.getScrollDeltaY() > 0 ? 1 : -1;
        ItemStack stack = player.getItemInHand(hand);

        BrushSettings current = BrushItem.settings(stack);
        int nextR = count <= 1 ? 0 : Math.floorMod(current.radius() + delta, count);
        BrushSettings updated = current.withRadius(nextR);
        stack.set(ModComponents.BRUSH_SETTINGS.get(), updated);
        ClientPacketDistributor.sendToServer(new UpdateBrushPayload(hand == InteractionHand.MAIN_HAND, updated));
        playAreaClick(mc, nextR);
        event.setCanceled(true);
    }

    private static void playAreaClick(Minecraft mc, int radius) {
        hudPulseUntilMs = Util.getMillis() + 700L;
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 0.95f + radius * 0.12f));
    }

    @SubscribeEvent
    static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientSurfaceCache.clearAll();
    }

    @SubscribeEvent
    static void onPlayerClone(ClientPlayerNetworkEvent.Clone event) {
        ClientSurfaceCache.clearAll();
    }

    @SubscribeEvent
    static void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            ClientSurfaceCache.clearChunk(event.getChunk().getPos());
        }
    }

    @SubscribeEvent
    static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.is(VoxPaint.BRUSH.get())) {
            BrushSettings s = BrushItem.settings(stack);
            String colorLabel = s.isClear() ? Component.translatable("color.voxpaint.clear").getString() : s.colorName();
            event.getToolTip().add(Component.translatable("tooltip.voxpaint.brush.color", colorLabel)
                    .withStyle(ChatFormatting.GRAY));
            event.getToolTip().add(Component.translatable(
                    s.coatMode() ? "tooltip.voxpaint.brush.mode_coat" : "tooltip.voxpaint.brush.mode_tint")
                    .withStyle(ChatFormatting.DARK_AQUA));
            event.getToolTip().add(Component.translatable("tooltip.voxpaint.brush.size", s.diameter(), s.diameter())
                    .withStyle(ChatFormatting.GRAY));
            event.getToolTip().add(Component.translatable("tooltip.voxpaint.wheel_hint",
                    OPEN_WHEEL.getTranslatedKeyMessage()).withStyle(ChatFormatting.DARK_GRAY));
            event.getToolTip().add(Component.translatable("tooltip.voxpaint.shift_scroll_hint")
                    .withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        BlockSurface surface = stack.get(ModComponents.BLOCK_SURFACE.get());
        if (surface != null && surface.hasPaint()) {
            PaintColor known = PaintPaletteRegistry.findNearest(surface.paintColor());
            String name = known != null ? known.name() : surface.formatHex();
            event.getToolTip().add(Component.translatable("tooltip.voxpaint.block.painted", name)
                    .withStyle(ChatFormatting.AQUA));
        }
    }

    @SubscribeEvent
    static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.gui.screen() != null || mc.gui.hud.isHidden()) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        if (!held.is(VoxPaint.BRUSH.get())) {
            held = player.getOffhandItem();
            if (!held.is(VoxPaint.BRUSH.get())) {
                return;
            }
        }

        long now = Util.getMillis();
        float dt = lastHudFrameMs == 0L ? 0.016f : Mth.clamp((now - lastHudFrameMs) / 1000.0f, 0.0f, 0.1f);
        lastHudFrameMs = now;
        boolean pulsing = now < hudPulseUntilMs;

        GuiGraphicsExtractor g = event.getGuiGraphics();
        int cx = g.guiWidth() / 2;
        int y = g.guiHeight() - 56;

        BrushSettings s = BrushItem.settings(held);
        int targetColor = s.isClear() ? 0xFF4B322E : (0xFF000000 | s.color());
        hudDisplayColor = WheelUi.lerpArgb(1.0f - (float) Math.exp(-16.0f * dt), hudDisplayColor, targetColor);

        Component text = Component.translatable("hud.voxpaint.brush",
                s.isClear() ? Component.translatable("color.voxpaint.clear") : Component.literal(s.colorName()),
                s.diameter(), s.diameter(), OPEN_WHEEL.getTranslatedKeyMessage());
        int w = mc.font.width(text) + 26;
        int x0 = cx - w / 2;
        WheelUi.drawFramedPill(g, x0, y, w, 15, WheelUi.PILL_WALNUT_BG,
                pulsing ? WheelUi.PILL_ACCENT_GOLD : hudDisplayColor, pulsing);
        g.blit(RenderPipelines.GUI_TEXTURED, WheelUi.SWATCH_FILL,
                x0 + 3, y + 1, 0f, 0f, 13, 13, 24, 24, 24, 24, hudDisplayColor);
        g.blit(RenderPipelines.GUI_TEXTURED, WheelUi.SWATCH_FRAME,
                x0 + 3, y + 1, 0f, 0f, 13, 13, 24, 24, 24, 24);
        g.text(mc.font, text, x0 + 20, y + 4, 0xFFFFFFFF, true);
    }
}
