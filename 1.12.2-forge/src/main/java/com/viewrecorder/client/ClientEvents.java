package com.viewrecorder.client;

import com.viewrecorder.Constants;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

/**
 * Client event wiring.
 *
 * <p>Default capture point is {@code RenderGameOverlayEvent.Pre(ALL)}: the world
 * and the first-person hand are already drawn, but the HUD (hotbar, crosshair,
 * chat) has not been, so the recording contains only the view itself. With
 * {@code captureHud=true} the recorder falls back to {@code RenderTickEvent.END},
 * which is posted after the world, HUD and any open GUI screen and before the
 * framebuffer is unbound, blitted and swapped (verified against the Forge
 * 1.12.x Minecraft.java patch) - the main framebuffer is still bound there.</p>
 */
@Mod.EventBusSubscriber(modid = Constants.MODID, value = Side.CLIENT)
public final class ClientEvents {

    @SubscribeEvent
    public static void onOverlayPre(RenderGameOverlayEvent.Pre event) {
        if (event.getType() == RenderGameOverlayEvent.ElementType.ALL) {
            RecordingController.onFrameRendered(false);
        }
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            RecordingController.onFrameRendered(true);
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
