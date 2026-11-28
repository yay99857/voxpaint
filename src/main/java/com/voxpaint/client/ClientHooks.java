package com.voxpaint.client;

import com.voxpaint.client.gui.BrushWheelScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;

/**
 * Client-only entry points called from common item classes.
 */
public final class ClientHooks {
    private ClientHooks() {
    }

    public static void openBrushWheel(InteractionHand hand, boolean openedViaKey) {
        Minecraft.getInstance().gui.setScreen(new BrushWheelScreen(hand, openedViaKey));
    }
}
