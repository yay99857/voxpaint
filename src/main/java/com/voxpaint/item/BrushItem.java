package com.voxpaint.item;

import com.voxpaint.ModComponents;
import com.voxpaint.VoxPaintConfig;
import com.voxpaint.api.VoxPaintAPI;
import com.voxpaint.client.ClientHooks;
import com.voxpaint.data.BlockSurface;
import com.voxpaint.data.BrushSettings;
import com.voxpaint.registry.PaintColor;
import com.voxpaint.registry.PaintPaletteRegistry;
import com.voxpaint.world.SurfaceManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Paint Brush: right-click any block (including grass, flowers, and modded blocks)
 * to paint it, sneak + right-click to eyedrop its color, or right-click in air / press R to open the color wheel.
 */
public class BrushItem extends Item {
    private static final Map<UUID, Integer> DYE_CREDITS = new ConcurrentHashMap<>();

    public BrushItem(Properties properties) {
        super(properties);
    }

    public static BrushSettings settings(ItemStack stack) {
        BrushSettings s = stack.get(ModComponents.BRUSH_SETTINGS.get());
        return s == null ? BrushSettings.DEFAULT : s.clamped();
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            ClientHooks.openBrushWheel(hand, false);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        return ToolUseHelper.useBeforeBlock(context, VoxPaintAPI::canPaint, this::useOn);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();

        if (player == null) {
            return InteractionResult.PASS;
        }

        // Sneak + Right-Click: Eyedropper
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                BlockSurface surface = SurfaceManager.getSurface(level, pos);
                BrushSettings current = settings(stack);
                if (surface.hasPaint()) {
                    PaintColor known = PaintPaletteRegistry.findNearest(surface.paintColor());
                    String name = known != null ? known.name() : surface.formatHex();
                    BrushSettings updated = current.withColor(surface.paintColor(), name).withCoatMode(surface.coatMode());
                    stack.set(ModComponents.BRUSH_SETTINGS.get(), updated);
                    player.sendOverlayMessage(Component.translatable("message.voxpaint.eyedropper.paint", name));
                } else {
                    BlockState state = level.getBlockState(pos);
                    int mapRgb = 0xFF000000 | state.getMapColor(level, pos).col;
                    if ((mapRgb & 0x00FFFFFF) != 0) {
                        PaintColor known = PaintPaletteRegistry.findNearest(mapRgb);
                        String name = known != null ? known.name() : String.format("#%06X", mapRgb & 0x00FFFFFF);
                        stack.set(ModComponents.BRUSH_SETTINGS.get(), current.withColor(mapRgb, name));
                        player.sendOverlayMessage(Component.translatable("message.voxpaint.eyedropper.sample", name));
                    } else {
                        stack.set(ModComponents.BRUSH_SETTINGS.get(), current.withColor(0, "Clear"));
                        player.sendOverlayMessage(Component.translatable("message.voxpaint.eyedropper.clear"));
                    }
                }
                level.playSound(null, pos, SoundEvents.BRUSH_GENERIC, SoundSource.PLAYERS, 0.5f, 1.35f);
            }
            return InteractionResult.SUCCESS;
        }

        BrushSettings brush = settings(stack);
        List<BlockPos> targets = SurfaceManager.collectTargetPositions(
                level, pos, context.getClickedFace(), brush.radius(),
                p -> VoxPaintAPI.canPaint(level, p, level.getBlockState(p)));

        if (targets.isEmpty()) {
            if (!level.isClientSide()) {
                player.sendOverlayMessage(Component.translatable("message.voxpaint.cannot_paint"));
            }
            return InteractionResult.PASS;
        }

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        int changed = 0;
        for (BlockPos target : targets) {
            if (!brush.isClear() && VoxPaintConfig.consumeDyes() && !player.isCreative()) {
                if (!consumeDyeIfNeeded(player, brush.color())) {
                    if (changed == 0) {
                        player.sendOverlayMessage(Component.translatable("message.voxpaint.no_dye"));
                    }
                    break;
                }
            }
            if (VoxPaintAPI.paintBlock(level, target, player, brush.color(), brush.coatMode())) {
                changed++;
                spawnPaintParticles((ServerLevel) level, target, brush.isClear() ? 0xFFEAEAEA : brush.color());
            }
        }

        if (changed > 0) {
            level.playSound(null, pos, SoundEvents.BRUSH_GENERIC, SoundSource.BLOCKS,
                    0.75f, brush.isClear() ? 0.85f : 1.05f + level.getRandom().nextFloat() * 0.15f);
            SurfaceManager.applyToolDurability(stack, player, context.getHand(), changed, VoxPaintConfig.brushDurability());
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    private boolean consumeDyeIfNeeded(Player player, int color) {
        UUID playerId = player.getUUID();
        int credit = DYE_CREDITS.getOrDefault(playerId, 0);
        if (credit > 0) {
            DYE_CREDITS.put(playerId, credit - 1);
            return true;
        }
        PaintColor known = PaintPaletteRegistry.findNearest(color);
        Identifier preferredDye = known != null ? known.dyeItem() : null;

        int foundSlot = -1;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack inv = player.getInventory().getItem(i);
            if (inv.isEmpty()) continue;
            if (preferredDye != null && BuiltInRegistries.ITEM.getKey(inv.getItem()).equals(preferredDye)) {
                foundSlot = i;
                break;
            }
            if (foundSlot == -1 && inv.getItem() instanceof DyeItem) {
                foundSlot = i;
            }
        }
        if (foundSlot == -1) {
            return false;
        }
        player.getInventory().getItem(foundSlot).shrink(1);
        DYE_CREDITS.put(playerId, Math.max(0, VoxPaintConfig.usesPerDye() - 1));
        return true;
    }

    private static void spawnPaintParticles(ServerLevel level, BlockPos pos, int argb) {
        DustParticleOptions dust = new DustParticleOptions(argb & 0x00FFFFFF, 0.9f);
        level.sendParticles(dust, pos.getX() + 0.5, pos.getY() + 0.65, pos.getZ() + 0.5,
                5, 0.35, 0.35, 0.35, 0.02);
    }
}
