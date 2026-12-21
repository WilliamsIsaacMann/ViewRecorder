package com.viewrecorder.client;

import com.viewrecorder.Constants;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

/**
 * Client event wiring.
 *
 * <p>Capture runs on {@code RenderTickEvent.END}. Verified against the Forge
 * 1.12.x Minecraft.java patch: the event is posted right after
 * {@code EntityRenderer.updateCameraAndRender} (world, hand, HUD and any open
 * GUI screen already drawn) and before the framebuffer is unbound, blitted and
 * swapped - so the main framebuffer is still bound and holds the finished
 * frame.</p>
 */
@Mod.EventBusSubscriber(modid = Constants.MODID, value = Side.CLIENT)
public final class ClientEvents {

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            RecordingController.onFrameRendered();
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        while (ClientKeys.TOGGLE.isPressed()) {
            RecordingController.toggle();
        }
    }

    private ClientEvents() {
    }
}
