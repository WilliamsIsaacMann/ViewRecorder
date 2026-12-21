package com.viewrecorder.client;

import com.viewrecorder.Constants;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Consumes F9 presses on the client tick and forwards them to the recorder. */
@Mod.EventBusSubscriber(modid = Constants.MODID, value = Dist.CLIENT)
public final class ClientTickHandler {

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        while (ClientKeys.TOGGLE.consumeClick()) {
            RecordingController.toggle();
        }
    }

    private ClientTickHandler() {
    }
}
