package com.voxpaint.client;

import com.voxpaint.ModComponents;
import com.voxpaint.VoxPaint;
import com.voxpaint.api.VoxPaintAPI;
import com.voxpaint.client.gui.BrushWheelScreen;
import com.voxpaint.data.BrushSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * DEV ONLY (inactive unless -Dvoxpaint.shots=true): sets up a showcase scene and records
 * multi-frame GIF sequences and still screenshots for README.md and CurseForge.
 */
@EventBusSubscriber(modid = VoxPaint.MOD_ID, value = Dist.CLIENT)
public final class ShotDirector {
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    private static final boolean ON = Boolean.getBoolean("voxpaint.shots");
    private static int CX = 1200;
    private static int CZ = 1200;
    private static int groundY;

    private record Step(int delay, Runnable action) {
    }

    private static final List<Step> STEPS = new ArrayList<>();
    private static int index = -1;
    private static int timer = 0;

    private ShotDirector() {
    }

    private static void server(Consumer<ServerPlayer> action) {
        Minecraft mc = Minecraft.getInstance();
        MinecraftServer server = mc.getSingleplayerServer();
        if (server != null && mc.player != null) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
                if (sp != null) action.accept(sp);
            });
        }
    }

    private static void cmd(ServerPlayer p, String command) {
        p.level().getServer().getCommands().performPrefixedCommand(
                p.createCommandSourceStack()
                        .withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER)
                        .withSuppressedOutput(),
                command);
    }

    private static void look(ServerPlayer p, double x, double y, double z, double tx, double ty, double tz) {
        double dx = tx - x, dy = ty - (y + p.getEyeHeight()), dz = tz - z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        p.getAbilities().flying = true;
        p.onUpdateAbilities();
        p.teleportTo(p.level(), x, y, z, Set.of(), yaw, pitch, true);
        p.setDeltaMovement(0, 0, 0);
    }

    private static void shot(String filename) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, filename, mc.gameRenderer.mainRenderTarget(), 1,
                c -> LOG.info("Captured {}", filename));
    }

    private static void add(int delayTicks, Runnable r) {
        STEPS.add(new Step(delayTicks, r));
    }

    private static void buildShowcase(ServerPlayer p) {
        ServerLevel level = p.level();
        groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, CX, CZ);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();

        // Flatten clean 40x40 grass showcase area
        for (int x = -20; x <= 20; x++) {
            for (int z = -20; z <= 20; z++) {
                for (int y = groundY - 4; y <= groundY + 14; y++) {
                    m.set(CX + x, y, CZ + z);
                    VoxPaintAPI.clearSurface(level, m);
                    Block b = y > groundY - 1 ? Blocks.AIR : (y == groundY - 1 ? Blocks.GRASS_BLOCK : Blocks.DIRT);
                    level.setBlock(m, b.defaultBlockState(), 2);
                }
            }
        }
        for (Entity e : level.getEntities((Entity) null,
                new AABB(CX - 28, groundY - 6, CZ - 28, CX + 28, groundY + 20, CZ + 28),
                e -> !(e instanceof Player))) {
            e.discard();
        }

        // Showcase multi-material wall at Z = CZ - 5 (6 materials x 2 columns each = 12 wide, 3 tall)
        Block[] materials = {
                Blocks.OAK_PLANKS,
                Blocks.SMOOTH_STONE,
                Blocks.DIAMOND_BLOCK,
                Blocks.BRICKS,
                Blocks.QUARTZ_BLOCK,
                Blocks.IRON_BLOCK
        };
        for (int i = 0; i < materials.length; i++) {
            int bx0 = CX - 6 + i * 2;
            for (int dx = 0; dx < 2; dx++) {
                for (int dy = 0; dy < 3; dy++) {
                    level.setBlock(new BlockPos(bx0 + dx, groundY + dy, CZ - 5), materials[i].defaultBlockState(), 2);
                }
            }
        }

        // Garden patch in front-left for painting grass + flowers
        Block[] flowers = {Blocks.POPPY, Blocks.DANDELION, Blocks.CORNFLOWER, Blocks.SHORT_GRASS};
        for (int gx = -5; gx <= 5; gx++) {
            for (int gz = -1; gz <= 4; gz++) {
                if ((gx + gz) % 2 == 0 && Math.abs(gx) <= 4) {
                    Block plant = flowers[Math.floorMod(gx * 3 + gz, flowers.length)];
                    level.setBlock(new BlockPos(CX + gx, groundY, CZ + gz), plant.defaultBlockState(), 2);
                }
            }
        }
        // Pair of tall grass bushes on the sides
        for (int tx : new int[]{-5, 5}) {
            BlockPos lower = new BlockPos(CX + tx, groundY, CZ + 1);
            level.setBlock(lower, Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER), 2);
            level.setBlock(lower.above(), Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER), 2);
        }
    }

    private static void setBrushHeld(ServerPlayer p, int color, String name, boolean coat, int radius) {
        ItemStack stack = new ItemStack(VoxPaint.BRUSH.get());
        stack.set(ModComponents.BRUSH_SETTINGS.get(), new BrushSettings(color, name, coat, radius));
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
    }

    private static void paintArea(ServerPlayer p, int cx, int cz, int radius, int color, boolean coat) {
        ServerLevel level = p.level();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                BlockPos ground = new BlockPos(cx + dx, groundY - 1, cz + dz);
                BlockPos plant = new BlockPos(cx + dx, groundY, cz + dz);
                VoxPaintAPI.paintBlock(level, ground, p, color, coat);
                if (!level.getBlockState(plant).isAir()) {
                    VoxPaintAPI.paintBlock(level, plant, p, color, coat);
                }
                BlockPos above = plant.above();
                if (!level.getBlockState(above).isAir()) {
                    VoxPaintAPI.paintBlock(level, above, p, color, coat);
                }
            }
        }
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        if (!ON) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getSingleplayerServer() == null) return;
        if (index < 0) {
            buildSequence();
            index = 0;
            timer = 60;
        }
        if (index >= STEPS.size()) return;
        if (--timer > 0) return;
        STEPS.get(index).action().run();
        index++;
        if (index < STEPS.size()) {
            timer = STEPS.get(index).delay();
        }
    }

    private static void buildSequence() {
        Minecraft mc = Minecraft.getInstance();
        add(1, () -> server(p -> {
            for (String c : List.of(
                    "gamerule doDaylightCycle false",
                    "gamerule doWeatherCycle false",
                    "gamerule doMobSpawning false",
                    "time set 4500",
                    "weather clear",
                    "gamemode creative")) {
                cmd(p, c);
            }
            cmd(p, "forceload add " + (CX - 32) + " " + (CZ - 32) + " " + (CX + 32) + " " + (CZ + 32));
            p.teleportTo(p.level(), CX, 140, CZ + 8, Set.of(), 180, 20, true);
        }));
        add(80, () -> server(ShotDirector::buildShowcase));
        add(40, () -> server(p -> {
            setBrushHeld(p, 0xFF3A52C8, "Blue", false, 1);
            look(p, CX + 0.5, groundY + 4.8, CZ + 9.2, CX + 0.5, groundY + 0.2, CZ + 1.0);
        }));

        // Sequence 1: brush_paint (frames showing vivid colors sweeping across grass & flowers)
        int[][] paintStrokes = {
                {-4, 1, 0xFF3A52C8, 0}, // Blue tint
                {-2, 2, 0xFF3A52C8, 0},
                {0, 1, 0xFFDF3434, 0},  // Red tint
                {2, 2, 0xFFDF3434, 0},
                {4, 1, 0xFFF5A623, 0},  // Amber tint
                {-3, 0, 0xFF5CE0B8, 0}, // Mint tint
                {-1, 0, 0xFFA844CC, 0}, // Purple tint
                {1, 0, 0xFF2D82D6, 1},  // Cerulean Solid Coat
                {3, 0, 0xFFF5CC36, 1},  // Gold Solid Coat
        };
        add(20, () -> shot("vp_paint_00.png"));
        for (int i = 0; i < paintStrokes.length; i++) {
            int[] s = paintStrokes[i];
            int frameNum = i + 1;
            String colorName = "Paint";
            add(5, () -> server(p -> {
                setBrushHeld(p, s[2], colorName, s[3] == 1, 1);
                paintArea(p, CX + s[0], CZ + s[1], 1, s[2], s[3] == 1);
            }));
            add(5, () -> shot(String.format("vp_paint_%02d.png", frameNum)));
        }

        // Sequence 2: brush_wheel (scroll through colors + capture smooth animated ring & crossfade)
        add(10, () -> mc.gui.setScreen(new BrushWheelScreen(InteractionHand.MAIN_HAND, false)));
        add(14, () -> shot("vp_still_brush_wheel.png"));
        int bIdx = 0;
        for (int step = 0; step < 6; step++) {
            for (int sub = 0; sub < 3; sub++) {
                int f = bIdx++;
                add(2, () -> shot(String.format("vp_bwheel_%02d.png", f)));
            }
            add(1, () -> {
                if (mc.gui.screen() instanceof BrushWheelScreen bw) {
                    bw.mouseScrolled(0, 0, 0, -1);
                }
            });
        }
        add(6, () -> {
            if (mc.gui.screen() instanceof BrushWheelScreen bw) {
                bw.mouseScrolled(0, 0, 0, -1);
            }
            mc.gui.setScreen(null);
        });

        // Final scenic overview still (hide HUD cleanly)
        add(10, () -> {
            if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
            server(p -> {
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                look(p, CX + 7.5, groundY + 6.2, CZ + 8.5, CX - 0.5, groundY + 0.6, CZ - 2.0);
            });
        });
        add(30, () -> shot("vp_overview.png"));
        add(15, () -> {
            if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
            LOG.info("VoxPaint shots complete.");
            mc.stop();
        });
    }
}
