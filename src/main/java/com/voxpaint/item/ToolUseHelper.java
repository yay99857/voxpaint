package com.voxpaint.item;

import com.voxpaint.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Function;

/**
 * Lets the Brush act before the clicked block's own interaction (menus, buttons, etc.),
 * so functional blocks like furnaces, machines or reactor controllers can be painted.
 */
final class ToolUseHelper {
    @FunctionalInterface
    interface TargetCheck {
        boolean test(Level level, BlockPos pos, BlockState state);
    }

    private ToolUseHelper() {
    }

    /**
     * Runs {@code action} ahead of the block's interaction.
     * <ul>
     *   <li>Sneaking always runs the action (eyedropper).</li>
     *   <li>Blocks in {@code #voxpaint:use_block_first} keep their normal interaction (doors, levers, ...).</li>
     *   <li>Blocks the tool can't affect fall back to vanilla handling, so their menu still opens.</li>
     * </ul>
     * A {@code PASS} from the action becomes {@code FAIL} so the block's menu doesn't open as a side effect
     * (for example when the player ran out of dye).
     */
    static InteractionResult useBeforeBlock(UseOnContext context, TargetCheck check,
                                            Function<UseOnContext, InteractionResult> action) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!player.isShiftKeyDown()) {
            if (state.is(ModTags.Blocks.USE_BLOCK_FIRST) || !check.test(level, pos, state)) {
                return InteractionResult.PASS;
            }
        }
        InteractionResult result = action.apply(context);
        return result == InteractionResult.PASS ? InteractionResult.FAIL : result;
    }
}
