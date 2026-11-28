package com.voxpaint.gametest;

import com.voxpaint.ModComponents;
import com.voxpaint.VoxPaint;
import com.voxpaint.api.BlockPaintEvent;
import com.voxpaint.api.VoxPaintAPI;
import com.voxpaint.data.BlockSurface;
import com.voxpaint.data.BrushSettings;
import com.voxpaint.item.BrushItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;

import java.util.function.Consumer;

public final class VoxPaintGameTests {
    private VoxPaintGameTests() {
    }

    @ModTest
    public static void paintGrassFlowerAndShortGrass(GameTestHelper helper) {
        BlockPos grassBase = new BlockPos(1, 1, 1);
        BlockPos poppyPos = new BlockPos(1, 2, 1);
        BlockPos shortGrassPos = new BlockPos(2, 2, 1);
        helper.setBlock(grassBase, Blocks.GRASS_BLOCK);
        helper.setBlock(new BlockPos(2, 1, 1), Blocks.GRASS_BLOCK);
        helper.setBlock(poppyPos, Blocks.POPPY);
        helper.setBlock(shortGrassPos, Blocks.SHORT_GRASS);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack brush = new ItemStack(VoxPaint.BRUSH.get());
        brush.set(ModComponents.BRUSH_SETTINGS.get(), new BrushSettings(0xFF3A52C8, "Blue", false, 1));
        player.setItemInHand(InteractionHand.MAIN_HAND, brush);

        useItemOn(helper, player, brush, poppyPos);

        BlockPos absGrass = helper.absolutePos(grassBase);
        BlockPos absPoppy = helper.absolutePos(poppyPos);
        BlockPos absShort = helper.absolutePos(shortGrassPos);

        helper.assertTrue(VoxPaintAPI.getSurface(helper.getLevel(), absPoppy).paintColor() == 0xFF3A52C8,
                "Poppy should be painted blue");
        helper.assertTrue(VoxPaintAPI.getSurface(helper.getLevel(), absShort).paintColor() == 0xFF3A52C8,
                "Short grass in 3x3 area should be painted blue");
        // Grass block is 1 Y lower so unaffected by horizontal Y-plane 3x3; test direct paint on grass block too
        helper.assertTrue(VoxPaintAPI.paintBlock(helper.getLevel(), absGrass, player, 0xFF7B4B2A, true),
                "Grass block should accept coat paint");
        BlockSurface grassSurf = VoxPaintAPI.getSurface(helper.getLevel(), absGrass);
        helper.assertTrue(grassSurf.paintColor() == 0xFF7B4B2A && grassSurf.coatMode(),
                "Grass block should store brown solid coat");
        helper.succeed();
    }

    @ModTest
    public static void paintTallGrassPairsBothHalves(GameTestHelper helper) {
        BlockPos dirt = new BlockPos(1, 1, 1);
        BlockPos lower = new BlockPos(1, 2, 1);
        BlockPos upper = new BlockPos(1, 3, 1);
        helper.setBlock(dirt, Blocks.GRASS_BLOCK);
        helper.setBlock(lower, Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
        helper.setBlock(upper, Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));

        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        ItemStack brush = new ItemStack(VoxPaint.BRUSH.get());
        brush.set(ModComponents.BRUSH_SETTINGS.get(), new BrushSettings(0xFFDF3434, "Red", false, 0));
        player.setItemInHand(InteractionHand.MAIN_HAND, brush);

        useItemOn(helper, player, brush, lower);

        helper.assertTrue(VoxPaintAPI.getSurface(helper.getLevel(), helper.absolutePos(lower)).paintColor() == 0xFFDF3434,
                "Lower tall grass should be painted");
        helper.assertTrue(VoxPaintAPI.getSurface(helper.getLevel(), helper.absolutePos(upper)).paintColor() == 0xFFDF3434,
                "Upper tall grass should automatically be painted together");
        helper.succeed();
    }

    @ModTest
    public static void clearPaintRemovesSurface(GameTestHelper helper) {
        BlockPos stonePos = new BlockPos(1, 1, 1);
        helper.setBlock(stonePos, Blocks.STONE);
        BlockPos absStone = helper.absolutePos(stonePos);

        helper.assertTrue(VoxPaintAPI.paintBlock(helper.getLevel(), absStone, null, 0xFFF5F5F5, false),
                "Stone should accept paint");
        helper.assertTrue(VoxPaintAPI.getSurface(helper.getLevel(), absStone).hasPaint(),
                "Stone surface should record paint");

        helper.assertTrue(VoxPaintAPI.paintBlock(helper.getLevel(), absStone, null, 0, false),
                "Clearing paint should succeed");
        helper.assertTrue(VoxPaintAPI.getSurface(helper.getLevel(), absStone).isEmpty(),
                "Surface should be empty after clearing paint");
        helper.succeed();
    }

    @ModTest
    public static void eyedropperAndBlockPlacementPreservesSurface(GameTestHelper helper) {
        BlockPos src = new BlockPos(1, 1, 1);
        BlockPos dst = new BlockPos(2, 1, 1);
        helper.setBlock(src, Blocks.OAK_PLANKS);
        BlockPos absSrc = helper.absolutePos(src);

        VoxPaintAPI.paintBlock(helper.getLevel(), absSrc, null, 0xFFA844CC, true);

        // Eyedropper on Brush
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        ItemStack brush = new ItemStack(VoxPaint.BRUSH.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, brush);
        useItemOn(helper, player, brush, src);
        BrushSettings pickedBrush = BrushItem.settings(brush);
        helper.assertTrue(pickedBrush.color() == 0xFFA844CC && pickedBrush.coatMode(),
                "Brush eyedropper should copy color and coatMode");

        // Place a BlockItem carrying BLOCK_SURFACE onto a solid support at dst.below()
        helper.setBlock(dst.below(), Blocks.STONE);
        player.setShiftKeyDown(false);
        ItemStack plankStack = new ItemStack(Items.OAK_PLANKS);
        BlockSurface carried = new BlockSurface(0xFFA844CC, true);
        plankStack.set(ModComponents.BLOCK_SURFACE.get(), carried);
        player.setItemInHand(InteractionHand.MAIN_HAND, plankStack);

        BlockPos absDst = helper.absolutePos(dst);
        player.setPos(absDst.getX() + 0.5, absDst.getY() + 1.0, absDst.getZ() + 2.0);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absDst.below()), Direction.UP, absDst.below(), false);
        plankStack.useOn(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, plankStack, hit));

        helper.assertBlockPresent(Blocks.OAK_PLANKS, dst);
        helper.assertTrue(VoxPaintAPI.getSurface(helper.getLevel(), absDst).equals(carried),
                "Placed block should retain carried BlockSurface even when last item in stack is consumed");

        // Removing block clears chunk surface
        helper.setBlock(dst, Blocks.AIR);
        helper.assertTrue(VoxPaintAPI.getSurface(helper.getLevel(), absDst).isEmpty(),
                "Setting block to air should clear surface data");
        helper.succeed();
    }

    @ModTest
    public static void addonEventCanCancelPaint(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, Blocks.COBBLESTONE);
        BlockPos absPos = helper.absolutePos(pos);

        Consumer<BlockPaintEvent> paintCancel = e -> {
            if (e.getPos().equals(absPos)) e.setCanceled(true);
        };
        NeoForge.EVENT_BUS.addListener(paintCancel);
        try {
            helper.assertFalse(VoxPaintAPI.paintBlock(helper.getLevel(), absPos, null, 0xFFDF3434, false),
                    "Canceled BlockPaintEvent should block paint");
        } finally {
            NeoForge.EVENT_BUS.unregister(paintCancel);
        }
        helper.succeed();
    }

    /** Functional blocks (with a menu) are painted instead of opening their menu; sneak still eyedrops. */
    @ModTest
    public static void brushWorksOnBlocksWithMenus(GameTestHelper helper) {
        BlockPos furnacePos = new BlockPos(1, 1, 1);
        helper.setBlock(furnacePos, Blocks.FURNACE);
        BlockPos absFurnace = helper.absolutePos(furnacePos);

        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.CREATIVE);
        {
            ItemStack brush = new ItemStack(VoxPaint.BRUSH.get());
            brush.set(ModComponents.BRUSH_SETTINGS.get(), new BrushSettings(0xFF3A52C8, "Blue", false, 0));
            player.setItemInHand(InteractionHand.MAIN_HAND, brush);

            InteractionResult paintResult = realUseItemOn(player, brush, absFurnace);
            helper.assertTrue(paintResult.consumesAction(), "Brush right-click on a furnace should be consumed by the brush");
            helper.assertTrue(VoxPaintAPI.getSurface(helper.getLevel(), absFurnace).paintColor() == 0xFF3A52C8,
                    "Furnace should be painted blue");
            helper.assertTrue(player.containerMenu == player.inventoryMenu, "Brush must not open the furnace menu");

            // Sneak + right-click stays the eyedropper and copies the furnace's paint (mock player: overlay messages are no-ops).
            Player sneaker = helper.makeMockPlayer(GameType.CREATIVE);
            ItemStack picker = new ItemStack(VoxPaint.BRUSH.get());
            picker.set(ModComponents.BRUSH_SETTINGS.get(), new BrushSettings(0xFFDF3434, "Red", false, 0));
            sneaker.setItemInHand(InteractionHand.MAIN_HAND, picker);
            sneaker.setShiftKeyDown(true);
            BlockHitResult sneakHit = new BlockHitResult(Vec3.atCenterOf(absFurnace).add(0, 0.5, 0), Direction.UP, absFurnace, false);
            InteractionResult eyedrop = picker.onItemUseFirst(new UseOnContext(sneaker, InteractionHand.MAIN_HAND, sneakHit));
            helper.assertTrue(eyedrop.consumesAction(), "Sneak + right-click should be handled by the brush first");
            helper.assertTrue(BrushItem.settings(picker).color() == 0xFF3A52C8, "Sneak + right-click should eyedrop blue");
            helper.assertTrue(VoxPaintAPI.getSurface(helper.getLevel(), absFurnace).paintColor() == 0xFF3A52C8,
                    "Eyedropper must not repaint the furnace");
        }
        helper.succeed();
    }

    /** Blocks in #voxpaint:use_block_first (doors, trapdoors, levers...) keep their own interaction. */
    @ModTest
    public static void useBlockFirstTagKeepsBlockInteraction(GameTestHelper helper) {
        BlockPos trapdoorPos = new BlockPos(1, 1, 1);
        helper.setBlock(trapdoorPos, Blocks.OAK_TRAPDOOR);
        BlockPos abs = helper.absolutePos(trapdoorPos);

        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.CREATIVE);
        {
            ItemStack brush = new ItemStack(VoxPaint.BRUSH.get());
            brush.set(ModComponents.BRUSH_SETTINGS.get(), new BrushSettings(0xFF3A52C8, "Blue", false, 0));
            player.setItemInHand(InteractionHand.MAIN_HAND, brush);

            realUseItemOn(player, brush, abs);
            helper.assertTrue(helper.getLevel().getBlockState(abs).getValue(TrapDoorBlock.OPEN),
                    "Trapdoor should open instead of being painted");
            helper.assertTrue(!VoxPaintAPI.getSurface(helper.getLevel(), abs).hasPaint(),
                    "Trapdoor should not be painted by a plain right-click");
        }
        helper.succeed();
    }

    private static InteractionResult realUseItemOn(ServerPlayer player, ItemStack stack, BlockPos absPos) {
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absPos).add(0, 0.5, 0), Direction.UP, absPos, false);
        return player.gameMode.useItemOn(player, player.level(), stack, InteractionHand.MAIN_HAND, hit);
    }

    private static void useItemOn(GameTestHelper helper, Player player, ItemStack stack, BlockPos relPos) {
        BlockPos abs = helper.absolutePos(relPos);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
    }
}
