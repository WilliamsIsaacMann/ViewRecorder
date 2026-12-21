package com.viewrecorder.client;

import com.viewrecorder.Constants;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Client keys and lifecycle. F9 is registered as an in-game key mapping, so it
 * toggles recording only while no GUI screen is open - which matches the
 * recorder's pause rule.
 */
@Mod.EventBusSubscriber(modid = Constants.MODID, value = Dist.CLIENT,
        bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientKeys {
    public static final KeyMapping TOGGLE = new KeyMapping(
            "key.viewrecorder.toggle",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_F9,
            "key.categories.viewrecorder");

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        Runtime.getRuntime().addShutdownHook(
                new Thread(RecordingController::shutdown, "viewrecorder-shutdown"));
    }

    private ClientKeys() {
    }
}
