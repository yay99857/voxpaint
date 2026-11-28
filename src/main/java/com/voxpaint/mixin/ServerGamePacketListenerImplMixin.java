package com.voxpaint.mixin;

import com.voxpaint.ModComponents;
import com.voxpaint.VoxPaintConfig;
import com.voxpaint.data.BlockSurface;
import com.voxpaint.world.SurfaceManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundPickItemFromBlockPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Copies the block's {@link BlockSurface} onto middle-click Pick Block stacks when enabled.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
    @Shadow
    public ServerPlayer player;

    @Unique
    private static final ThreadLocal<BlockPos> voxpaint$pickPos = new ThreadLocal<>();

    @Inject(method = "handlePickItemFromBlock", at = @At("HEAD"))
    private void voxpaint$capturePickPos(ServerboundPickItemFromBlockPacket packet, CallbackInfo ci) {
        voxpaint$pickPos.set(packet.pos());
    }

    @ModifyArg(
            method = "handlePickItemFromBlock",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;tryPickItem(Lnet/minecraft/world/item/ItemStack;)V"),
            index = 0
    )
    private ItemStack voxpaint$attachSurfaceOnPick(ItemStack stack) {
        BlockPos pos = voxpaint$pickPos.get();
        if (pos != null && !stack.isEmpty() && VoxPaintConfig.preserveOnPickBlock()) {
            ServerLevel level = this.player.level();
            BlockSurface surface = SurfaceManager.getSurface(level, pos);
            if (!surface.isEmpty()) {
                stack.set(ModComponents.BLOCK_SURFACE.get(), surface);
            }
        }
        return stack;
    }

    @Inject(method = "handlePickItemFromBlock", at = @At("RETURN"))
    private void voxpaint$clearPickPos(ServerboundPickItemFromBlockPacket packet, CallbackInfo ci) {
        voxpaint$pickPos.remove();
    }
}
