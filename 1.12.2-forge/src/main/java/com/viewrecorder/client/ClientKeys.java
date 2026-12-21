package com.viewrecorder.client;

import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import org.lwjgl.input.Keyboard;

/** F9, registered as an in-game key binding. */
public final class ClientKeys {
    public static final KeyBinding TOGGLE = new KeyBinding(
            "key.viewrecorder.toggle", Keyboard.KEY_F9, "key.categories.viewrecorder");

    public static void register() {
        ClientRegistry.registerKeyBinding(TOGGLE);
    }

    private ClientKeys() {
    }
}
